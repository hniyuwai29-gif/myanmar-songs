package com.myanmarsongs.player.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myanmarsongs.player.R
import com.myanmarsongs.player.core.media.MediaStoreScanner
import com.myanmarsongs.player.player.PlaybackController

private enum class LibraryDestination(
    val labelRes: Int,
    val icon: ImageVector
) {
    SONGS(R.string.nav_all_songs, Icons.Filled.Home),
    ARTISTS(R.string.nav_artists, Icons.Filled.Person),
    ALBUMS(R.string.nav_albums, Icons.Filled.Album),
    SEARCH(R.string.nav_search, Icons.Filled.Search),
    PLAYLISTS(R.string.nav_playlists, Icons.Filled.List),
    FAVORITES(R.string.nav_favorites, Icons.Filled.Favorite)
}

@Composable
fun MyanmarSongsApp(
    viewModel: MediaLibraryViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable {
        mutableStateOf(LibraryDestination.SONGS)
    }

    var permissionRequested by rememberSaveable {
        mutableStateOf(false)
    }

    val playbackController = remember(context.applicationContext) {
        PlaybackHistory.getController(context.applicationContext)
    }

    val lyricsModel: LyricsViewModel = viewModel()

    var playerScreen by rememberSaveable { mutableStateOf(0) }
    BackHandler(enabled = playerScreen != 0) {
        playerScreen = if (playerScreen == 2) 1 else 0
    }

    LaunchedEffect(viewModel, playbackController, uiState.scanCompleted) {
        if (uiState.scanCompleted) viewModel.resumeLastPlayed(playbackController)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionResult(granted)
    }

    LaunchedEffect(Unit) {
        PlaybackHistory.onUiOpened()

        if (
            !MediaStoreScanner.hasPermission(context) &&
            !permissionRequested
        ) {
            permissionRequested = true

            permissionLauncher.launch(
                MediaStoreScanner.requiredPermission()
            )
        }
    }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            PlaybackHistory.onUiClosed()
        }
    }

    val playlists: PlaylistsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    var pickerSong by remember { mutableStateOf<com.myanmarsongs.player.core.model.Song?>(null) }
    val favorites: FavoritesViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val favoriteEntries by favorites.favorites.collectAsStateWithLifecycle()
    val favoriteIds = remember(favoriteEntries) { favoriteEntries.map { it.audioId }.toSet() }
    val favoriteError by favorites.error.collectAsStateWithLifecycle()
    CompositionLocalProvider(
        LocalPlaylistAction provides { song -> pickerSong = song },
        LocalFavoriteIds provides favoriteIds,
        LocalFavoriteAction provides favorites::toggle,
        LocalQueueAction provides playbackController::addToQueue
    ) {
    Scaffold(
        bottomBar = {
            if (playerScreen == 0) Column {
                if (uiState.hasPermission) {
                    MiniPlayer(
                        playbackController = playbackController,
                        onOpenNowPlaying = { playerScreen = 1 },
                        onPlayPauseClick = {
                            playbackController.togglePlayPause()
                        }
                    )
                }
                NavigationBar {
                    LibraryDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentDestination == destination,
                            onClick = { currentDestination = destination },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = null
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(
                                        destination.labelRes
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!uiState.hasPermission) {
                PermissionRequiredContent(
                    permissionRequested = permissionRequested,
                    onRequestPermission = {
                        permissionRequested = true

                        permissionLauncher.launch(
                            MediaStoreScanner.requiredPermission()
                        )
                    },
                    onOpenSettings = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                        ).apply {
                            data = Uri.fromParts(
                                "package",
                                context.packageName,
                                null
                            )
                        }
                        context.startActivity(intent)
                    }
                )
            } else {
                when (playerScreen) {
                    1 -> NowPlayingScreen(playbackController, lyricsModel, onBack = { playerScreen = 0 }, onQueue = { playerScreen = 2 }, libraryState = uiState)
                    3 -> SettingsScreen(viewModel, onBack = { playerScreen = 0 })
                    2 -> QueueScreen(playbackController, uiState.songs, onBack = { playerScreen = 1 }, libraryState = uiState)
                    else -> when (currentDestination) {
                    LibraryDestination.SONGS -> AllSongsScreen(
                        viewModel = viewModel,
                        playbackController = playbackController,
                        onSettings = { playerScreen = 3 }
                    )
                    LibraryDestination.ARTISTS -> ArtistsScreen(
                        viewModel = viewModel,
                        playbackController = playbackController
                    )
                    LibraryDestination.ALBUMS -> AlbumsScreen(
                        viewModel = viewModel,
                        playbackController = playbackController
                    )
                    LibraryDestination.FAVORITES -> FavoritesScreen(uiState, favorites, playbackController)
                    LibraryDestination.PLAYLISTS -> PlaylistsScreen(uiState, playlists, playbackController)
                    LibraryDestination.SEARCH -> SearchScreen(
                        viewModel = viewModel,
                        playbackController = playbackController
                    )
                    }
                }
            }
        }
    }
    val playlistError by playlists.error.collectAsStateWithLifecycle()
    if (playlistError) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { playlists.error.value = false },
            text = { Text(stringResource(R.string.playlist_error)) },
            confirmButton = { Button(onClick = { playlists.error.value = false }) { Text(stringResource(R.string.playlist_cancel)) } }
        )
    }
    if (favoriteError) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { favorites.error.value = false },
            text = { Text(stringResource(R.string.favorites_error)) },
            confirmButton = { Button(onClick = { favorites.error.value = false }) { Text(stringResource(R.string.playlist_cancel)) } }
        )
    }
    pickerSong?.let { song ->
        PlaylistPicker(playlists, song, onDismiss = { pickerSong = null })
    }
    }
}

@Composable
private fun PermissionRequiredContent(
    permissionRequested: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.permission_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.permission_description),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onRequestPermission) {
            Text(text = stringResource(R.string.permission_grant))
        }
        if (permissionRequested) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onOpenSettings) {
                Text(text = stringResource(R.string.permission_open_settings))
            }
        }
    }
}
