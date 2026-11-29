package com.myanmarsongs.player.ui

import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myanmarsongs.player.R

@Composable
fun SettingsScreen(viewModel: MediaLibraryViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val version = remember(context) {
        // BuildConfig generation is not enabled in the existing Gradle scaffold.
        // Use VERSION_NAME when generated, otherwise the installed package version.
        runCatching {
            Class.forName("com.myanmarsongs.player.BuildConfig").getField("VERSION_NAME").get(null) as String
        }.getOrElse {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) viewModel.changeScanFolder(uri)
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall)
        Button(onClick = viewModel::refreshSongs, enabled = !state.isScanning) {
            Text(stringResource(R.string.settings_refresh))
        }
        if (state.isScanning) LinearProgressIndicator(Modifier.fillMaxWidth())
        HorizontalDivider()
        Text(stringResource(R.string.scan_scope), style = MaterialTheme.typography.titleMedium)
        Row {
            RadioButton(selected = state.folderUri == null, onClick = { viewModel.changeScanFolder(null) })
            Text(stringResource(R.string.scope_whole_phone), Modifier.padding(top = 12.dp))
        }
        Row {
            RadioButton(selected = state.folderUri != null, onClick = { picker.launch(null) })
            Text(stringResource(R.string.scope_folder), Modifier.padding(top = 12.dp))
        }
        state.folderUri?.let { value ->
            val name = runCatching { DocumentsContract.getTreeDocumentId(android.net.Uri.parse(value)) }.getOrDefault(value)
            Text(name)
        }
        OutlinedButton(onClick = { picker.launch(null) }) { Text(stringResource(R.string.choose_folder)) }
        Text(stringResource(R.string.folder_guidance), style = MaterialTheme.typography.bodyMedium)
        if (state.hasError) Text(stringResource(R.string.scan_error), color = MaterialTheme.colorScheme.error)
        HorizontalDivider()
        Text(stringResource(R.string.resume_last_song), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.resume_last_description))
        HorizontalDivider()
        Text(stringResource(R.string.about_app), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.app_name))
        Text(stringResource(R.string.app_version, version))
    }
    if (state.settingsError) {
        AlertDialog(onDismissRequest = viewModel::dismissSettingsError,
            text = { Text(stringResource(R.string.folder_error)) },
            confirmButton = { TextButton(onClick = viewModel::dismissSettingsError) { Text(stringResource(R.string.playlist_cancel)) } })
    }
}
