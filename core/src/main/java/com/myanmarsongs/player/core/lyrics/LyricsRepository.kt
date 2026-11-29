package com.myanmarsongs.player.core.lyrics

import android.content.Context
import android.net.Uri
import com.myanmarsongs.player.core.data.local.AppDatabase
import com.myanmarsongs.player.core.data.local.entity.LyricsEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

class LyricsRepository(context: Context) {
    private val app = context.applicationContext
    private val dao = AppDatabase.getInstance(app).lyricsDao()

    suspend fun lookup(
        audioId: Long, artist: String, title: String, album: String, durationMs: Long, uri: Uri
    ): LyricsEntity? = withContext(Dispatchers.IO) {
        val cached = optional { dao.find(audioId) }
        val remote = cached ?: optional { fetch(audioId, artist, title, album, durationMs) }
        currentCoroutineContext().ensureActive()
        if (cached == null && remote != null) optional { dao.save(remote) }
        if (remote?.plainLyrics != null || remote?.syncedLyrics != null) return@withContext remote

        val embedded = optional { app.contentResolver.openInputStream(uri)?.use(EmbeddedLyrics::read) }
            ?: return@withContext null
        LyricsEntity(audioId, embedded, null, System.currentTimeMillis()).also { optional { dao.save(it) } }
    }

    private fun fetch(id: Long, artist: String, title: String, album: String, duration: Long): LyricsEntity? {
        val uri = Uri.parse("https://lrclib.net/api/get").buildUpon()
            .appendQueryParameter("artist_name", artist)
            .appendQueryParameter("track_name", title)
            .appendQueryParameter("album_name", album)
            .appendQueryParameter("duration", (duration.coerceAtLeast(0) / 1000).toString())
            .build()
        val connection = URL(uri.toString()).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 5000
            connection.readTimeout = 12000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "Myanmar Songs (github.com/hniyuwai29-gif/myanmar-songs)")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val json = connection.inputStream.use { input ->
                val bytes = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (bytes.size() + count > 2 * 1024 * 1024) return null
                    bytes.write(buffer, 0, count)
                }
                JSONObject(bytes.toString("UTF-8"))
            }
            fun field(key: String) = (json.opt(key) as? String)?.trim()?.takeIf { it.isNotEmpty() }
            return LyricsEntity(id, field("plainLyrics"), field("syncedLyrics"), System.currentTimeMillis())
        } finally {
            connection.disconnect()
        }
    }

    private inline fun <T> optional(block: () -> T): T? = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
}
