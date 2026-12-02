package com.openbeat.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.openbeat.app.R
import com.openbeat.app.data.AudioQuality
import com.openbeat.app.data.ThemeChoice
import com.openbeat.app.ui.theme.LocalPalette

private const val SOURCE_URL = "https://github.com/developerpanditji/openmusic"

private enum class Pick { THEME, QUALITY }
private enum class Clear { SEARCHES, PLAYS }

/** Settings, covering the whole screen. Only what the app really uses. */
@Composable
fun SettingsScreen(
    theme: ThemeChoice,
    onTheme: (ThemeChoice) -> Unit,
    quality: AudioQuality,
    onQuality: (AudioQuality) -> Unit,
    skipSilence: Boolean,
    onSkipSilence: (Boolean) -> Unit,
    onClearSearches: () -> Unit,
    onClearPlays: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalPalette.current
    val context = LocalContext.current
    var picking by remember { mutableStateOf<Pick?>(null) }
    var clearing by remember { mutableStateOf<Clear?>(null) }

    Surface(Modifier.fillMaxSize(), color = palette.background) {
        Column(Modifier.statusBarsPadding().verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconAction(R.drawable.ic_collapse, "Close settings", onClose, Modifier.rotate(90f))
                Text("Settings", style = MaterialTheme.typography.headlineSmall)
            }

            Section("Appearance")
            Setting("Theme", theme.label) { picking = Pick.THEME }

            Section("Playback")
            Setting("Audio quality", quality.label + if (quality == AudioQuality.DATA_SAVER) " · uses less data" else "") {
                picking = Pick.QUALITY
            }
            Setting("Skip silence", "Jump over quiet gaps in songs", trailing = {
                Switch(checked = skipSilence, onCheckedChange = onSkipSilence)
            }) { onSkipSilence(!skipSilence) }

            Section("Privacy")
            Setting("Clear search history", "Removes your recent searches") { clearing = Clear.SEARCHES }
            Setting("Clear play history", "Resets Recently played and your most played") { clearing = Clear.PLAYS }

            Section("About")
            Setting("Version", context.versionName())
            Setting("Source code", "github.com/developerpanditji/openmusic") {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_URL)))
            }
            Text(
                "OpenMusic is not affiliated with YouTube or Google. Everything you save stays on your phone.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )

            Section("Developers")
            Developers()
            Spacer(Modifier.padding(bottom = 32.dp))
        }
    }

    when (picking) {
        Pick.THEME -> ChoiceDialog("Theme", ThemeChoice.entries, theme, { it.label }, onTheme) { picking = null }
        Pick.QUALITY -> ChoiceDialog("Audio quality", AudioQuality.entries, quality, { it.label }, onQuality) {
            picking = null
        }
        null -> Unit
    }
    clearing?.let { what ->
        AlertDialog(
            onDismissRequest = { clearing = null },
            title = { Text(if (what == Clear.SEARCHES) "Clear search history?" else "Clear play history?") },
            text = { Text("This can't be undone. Liked songs and playlists are not touched.") },
            confirmButton = {
                TextButton(onClick = {
                    if (what == Clear.SEARCHES) onClearSearches() else onClearPlays()
                    clearing = null
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { clearing = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = LocalPalette.current.accent,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 4.dp),
    )
}

@Composable
private fun Setting(
    title: String,
    subtitle: String,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 64.dp)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = LocalPalette.current.muted)
        }
        trailing?.invoke()
    }
}

private fun Context.versionName(): String =
    runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: "?"

/** Who made the app: two photos, then the name in Hindi and in English. */
@Composable
private fun Developers() {
    val palette = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)) {
        Image(
            painterResource(R.drawable.developer_photo),
            contentDescription = "Mradul Mishra",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(24.dp)),
        )
        Spacer(Modifier.height(12.dp))
        Image(
            painterResource(R.drawable.developer_family),
            contentDescription = "Mradul Mishra with family",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(24.dp)),
        )
        Spacer(Modifier.height(20.dp))
        Text("मृदुल मिश्रा", style = MaterialTheme.typography.headlineSmall)
        Text("दीप्तिनंदन और सुशीलनंदन", style = MaterialTheme.typography.bodyLarge, color = palette.muted)
        Spacer(Modifier.height(12.dp))
        Text("Mradul Mishra", style = MaterialTheme.typography.titleLarge)
        Text("Son of Deepti and Sushil", style = MaterialTheme.typography.bodyLarge, color = palette.muted)
    }
}
