// FACTORY-OWNED: do not edit. Theme, top bar and the About screen (source link + Ko-fi) shared by every app.
package io.github.turhe123.plaingpacalc

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell() {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val colors = when {
        Build.VERSION.SDK_INT >= 31 && dark -> dynamicDarkColorScheme(context)
        Build.VERSION.SDK_INT >= 31 -> dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    MaterialTheme(colorScheme = colors) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (showAbout) "About" else stringResource(R.string.app_name)) },
                    navigationIcon = {
                        if (showAbout) IconButton(onClick = { showAbout = false }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (!showAbout) IconButton(onClick = { showAbout = true }) {
                            Icon(Icons.Filled.Info, contentDescription = "About")
                        }
                    },
                )
            },
        ) { padding ->
            if (showAbout) {
                BackHandler { showAbout = false }
                AboutScreen(Modifier.padding(padding))
            } else {
                AppContent(Modifier.padding(padding).fillMaxSize())
            }
        }
    }
}

@Composable
private fun AboutScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val open = { url: String ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        Unit
    }
    val donate = stringResource(R.string.donation_url)
    val source = stringResource(R.string.source_url)
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodyLarge)
        Text(
            "Free and open source (MIT). No ads, no trackers, no accounts. " +
                "This app has no internet permission, so nothing you enter can leave your phone.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "Built with AI: written by Claude Code inside an automated pipeline, then tested on emulators. " +
                "It has had less human review than hand-written software; please report problems.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Button(onClick = { open(donate) }, modifier = Modifier.fillMaxWidth()) { Text("Support on Ko-fi") }
        OutlinedButton(onClick = { open(source) }, modifier = Modifier.fillMaxWidth()) { Text("Source code and bug reports") }
        Text("Version " + BuildInfo.version(context), style = MaterialTheme.typography.labelMedium)
    }
}

private object BuildInfo {
    fun version(context: android.content.Context): String =
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "1.0.0"
}
