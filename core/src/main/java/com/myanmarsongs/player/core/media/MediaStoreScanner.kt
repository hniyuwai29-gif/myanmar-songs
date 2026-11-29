package com.myanmarsongs.player.core.media

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.DocumentsContract
import android.os.Environment
import androidx.core.content.ContextCompat
import com.myanmarsongs.player.core.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.yield

class MediaStoreScanner(context: Context) {

    private val appContext = context.applicationContext

    private val resolver = appContext.contentResolver

    private val collectionUri =
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

    private val albumArtBaseUri =
        Uri.parse("content://media/external/audio/albumart")

    companion object {
        const val DEFAULT_BATCH_SIZE = 50

        fun requiredPermission(): String {
            return if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            ) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
        }

        fun hasPermission(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                requiredPermission()
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun scanSongs(
        batchSize: Int = DEFAULT_BATCH_SIZE,
        folderUri: Uri? = null
    ): Flow<List<Song>> = flow {

        require(batchSize > 0) {
            "Batch size must be greater than zero."
        }

        emit(emptyList())

        if (!hasPermission(appContext)) {
            return@flow
        }

        val songs = mutableListOf<Song>()

        val albumArtCache = mutableMapOf<Long, Uri?>()

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DISPLAY_NAME
        ) + if (folderUri == null) emptyArray<String>() else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) arrayOf(MediaStore.Audio.Media.RELATIVE_PATH, MediaStore.Audio.Media.VOLUME_NAME) else arrayOf(MediaStore.Audio.Media.DATA)

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        var folderVolume: String? = null
        var folderPrefix: String? = null
        if (folderUri != null) {
            require(resolver.persistedUriPermissions.any { it.uri == folderUri && it.isReadPermission })
            require(folderUri.authority == "com.android.externalstorage.documents")
            val documentId = DocumentsContract.getTreeDocumentId(folderUri)
            val volume = documentId.substringBefore(':')
            val relative = documentId.substringAfter(':', "").trim('/')
            require(volume.isNotBlank())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                folderVolume = if (volume.equals("primary", true)) "external_primary" else volume.lowercase(java.util.Locale.ROOT)
                folderPrefix = if (relative.isEmpty()) "" else "$relative/"
            } else {
                val root = if (volume.equals("primary", true)) {
                    Environment.getExternalStorageDirectory().absolutePath
                } else {
                    appContext.getExternalFilesDirs(null).filterNotNull()
                        .map { it.absolutePath.substringBefore("/Android/") }
                        .firstOrNull { it.substringAfterLast('/').equals(volume, true) }
                        ?: error("Storage volume unavailable")
                }
                folderPrefix = root.trimEnd('/') + "/" + if (relative.isEmpty()) "" else "$relative/"
            }
        }

        val sortOrder =
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC, " +
                "${MediaStore.Audio.Media._ID} ASC"

        try {
            resolver.query(
                collectionUri,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->

                val idIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media._ID
                )

                val titleIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.TITLE
                )

                val artistIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.ARTIST
                )

                val albumIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.ALBUM
                )

                val albumIdIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.ALBUM_ID
                )

                val durationIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.DURATION
                )

                val dateAddedIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.DATE_ADDED
                )

                val displayNameIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.DISPLAY_NAME
                )

                while (cursor.moveToNext()) {

                    currentCoroutineContext().ensureActive()

                    if (folderUri != null) {
                        val prefix = folderPrefix.orEmpty()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val volume = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.VOLUME_NAME))
                            val relativePath = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)).orEmpty()
                            if (!volume.equals(folderVolume, ignoreCase = true) || !relativePath.startsWith(prefix)) continue
                        } else {
                            val path = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)).orEmpty()
                            if (!path.startsWith(prefix)) continue
                        }
                    }

                    val audioId = cursor.getLong(idIndex)

                    val displayName =
                        normalizeMetadata(
                            cursor.getString(displayNameIndex)
                        )

                    val fallbackTitle = displayName
                        ?.substringBeforeLast('.')
                        ?.takeIf { it.isNotBlank() }
                        ?: Song.UNKNOWN_TITLE

                    val title = normalizeMetadata(
                        cursor.getString(titleIndex)
                    ) ?: fallbackTitle

                    val artist = normalizeMetadata(
                        cursor.getString(artistIndex)
                    ) ?: Song.UNKNOWN_ARTIST

                    val album = normalizeMetadata(
                        cursor.getString(albumIndex)
                    ) ?: Song.UNKNOWN_ALBUM

                    val albumId = if (
                        cursor.isNull(albumIdIndex)
                    ) {
                        null
                    } else {
                        cursor.getLong(albumIdIndex)
                            .takeIf { it > 0L }
                    }

                    val durationMs = cursor
                        .getLong(durationIndex)
                        .coerceAtLeast(0L)

                    val dateAdded = cursor
                        .getLong(dateAddedIndex)
                        .coerceAtLeast(0L)

                    val fileUri = ContentUris.withAppendedId(
                        collectionUri,
                        audioId
                    )

                    val albumArtUri = albumId?.let { id ->

                        if (albumArtCache.containsKey(id)) {

                            albumArtCache[id]

                        } else {

                            findAlbumArtUri(id).also { uri ->
                                albumArtCache[id] = uri
                            }
                        }
                    }

                    songs.add(
                        Song(
                            audioId = audioId,
                            title = title,
                            artist = artist,
                            album = album,
                            durationMs = durationMs,
                            dateAdded = dateAdded,
                            fileUri = fileUri,
                            albumArtUri = albumArtUri,
                            albumId = albumId
                        )
                    )

                    if (songs.size % batchSize == 0) {
                        emit(songs.toList())
                        yield()
                    }
                }
            }

            emit(songs.toList())

        } catch (_: SecurityException) {

            emit(emptyList())
        }

    }.flowOn(Dispatchers.IO)

    fun refreshSongs(
        batchSize: Int = DEFAULT_BATCH_SIZE,
        folderUri: Uri? = null
    ): Flow<List<Song>> {
        return scanSongs(batchSize, folderUri)
    }

    private fun normalizeMetadata(
        value: String?
    ): String? {

        val normalized = value?.trim()

        return normalized?.takeIf {
            it.isNotEmpty() &&
                !it.equals("<unknown>", ignoreCase = true) &&
                !it.equals("unknown", ignoreCase = true)
        }
    }

    private fun findAlbumArtUri(
        albumId: Long
    ): Uri? {

        val uri = ContentUris.withAppendedId(
            albumArtBaseUri,
            albumId
        )

        return try {

            resolver.openAssetFileDescriptor(
                uri,
                "r"
            )?.use {
                uri
            }

        } catch (_: Exception) {

            null
        }
    }
}
