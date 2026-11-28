package com.mymark.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mymark.app.BuildConfig
import com.mymark.app.editor.AppSettings
import com.mymark.app.editor.EditorViewModel
import com.mymark.app.update.AppUpdater
import com.mymark.app.update.UpdateState
import com.mymark.app.ui.theme.MyMarkGold
import com.mymark.app.ui.theme.MyMarkMotion
import com.mymark.app.ui.theme.fluidClickable

@Composable
fun SettingsScreen(viewModel: EditorViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var defaultsReset by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(scheme.background),
        contentPadding = PaddingValues(start = 24.dp, top = 56.dp, end = 24.dp, bottom = 132.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineLarge, color = scheme.onBackground)
            Spacer(Modifier.size(8.dp))
            Text(
                "Everything here is saved immediately and changes how MyMark works.",
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onBackground.copy(alpha = 0.62f)
            )
            Spacer(Modifier.size(30.dp))
        }

        item { SectionTitle("Brand detection") }
        item {
            SettingsCard {
                SettingSwitch(
                    icon = Icons.Filled.Badge,
                    title = "Auto-detect brand",
                    subtitle = "Read the shooting brand from each new photo",
                    checked = settings.autoDetectBrand,
                    onCheckedChange = { enabled ->
                        viewModel.updateSettings { it.copy(autoDetectBrand = enabled) }
                        if (enabled) viewModel.resetDetection()
                    }
                )
                DividerLine()
                SettingSwitch(
                    icon = Icons.Filled.NotificationsActive,
                    title = "Detection banner",
                    subtitle = "Show the detected logo above the editor",
                    checked = settings.showDetectionBanner,
                    onCheckedChange = { enabled ->
                        viewModel.updateSettings { it.copy(showDetectionBanner = enabled) }
                    }
                )
            }
            Spacer(Modifier.size(22.dp))
        }

        item { SectionTitle("Export quality") }
        item {
            SettingsCard {
                ExportSizeSelector(settings) { px ->
                    viewModel.updateSettings { it.copy(exportMaxPx = px) }
                }
                DividerLine()

                var quality by remember(settings.jpegQuality) { mutableStateOf(settings.jpegQuality.toFloat()) }
                val animatedQuality by animateFloatAsState(
                    targetValue = quality,
                    animationSpec = MyMarkMotion.glide(),
                    label = "jpegQuality"
                )
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingIcon(Icons.Filled.HighQuality)
                    Spacer(Modifier.size(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("JPEG quality", fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                        Text(
                            "Sharper files at higher values",
                            color = scheme.onSurface.copy(alpha = 0.58f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text("${animatedQuality.toInt()}%", color = MyMarkGold, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = quality,
                    onValueChange = { quality = it },
                    onValueChangeFinished = {
                        viewModel.updateSettings { it.copy(jpegQuality = quality.toInt()) }
                    },
                    valueRange = 50f..100f,
                    steps = 49,
                    colors = SliderDefaults.colors(thumbColor = MyMarkGold, activeTrackColor = MyMarkGold)
                )
                DividerLine()
                SettingSwitch(
                    icon = Icons.Filled.Info,
                    title = "Keep EXIF data",
                    subtitle = "Write the photo's EXIF back into exports",
                    checked = settings.keepExifOnExport,
                    onCheckedChange = { enabled ->
                        viewModel.updateSettings { it.copy(keepExifOnExport = enabled) }
                    }
                )
            }
            Spacer(Modifier.size(22.dp))
        }

        item { SectionTitle("Appearance") }
        item {
            SettingsCard {
                SettingSwitch(
                    icon = Icons.Filled.DarkMode,
                    title = "Dark mode",
                    subtitle = "Off reveals MyMark's bright theme",
                    checked = settings.darkMode,
                    onCheckedChange = { enabled ->
                        viewModel.updateSettings { it.copy(darkMode = enabled) }
                    }
                )
                DividerLine()
                Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingIcon(Icons.Filled.GridView)
                        Spacer(Modifier.size(14.dp))
                        Column {
                            Text("Home template grid", fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                            Text(
                                "Columns of template previews on Home",
                                color = scheme.onSurface.copy(alpha = 0.58f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Spacer(Modifier.size(8.dp))
                    listOf(1, 2, 3).forEach { columns ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .fluidClickable { viewModel.updateSettings { it.copy(homeGridColumns = columns) } }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.homeGridColumns == columns,
                                onClick = { viewModel.updateSettings { it.copy(homeGridColumns = columns) } }
                            )
                            Text(
                                when (columns) {
                                    1 -> "Large previews"
                                    2 -> "Mosaic gallery"
                                    else -> "Compact — three across"
                                },
                                color = scheme.onSurface
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.size(22.dp))
        }

        item { SectionTitle("Updates") }
        item {
            SettingsCard {
                SettingSwitch(
                    icon = Icons.Filled.SystemUpdate,
                    title = "Automatic update checks",
                    subtitle = "Check GitHub Releases when MyMark opens",
                    checked = settings.autoCheckUpdates,
                    onCheckedChange = { enabled ->
                        viewModel.updateSettings { it.copy(autoCheckUpdates = enabled) }
                        if (enabled) viewModel.checkForUpdates()
                    }
                )
                DividerLine()
                UpdateSettingsContent(
                    state = updateState,
                    onCheck = viewModel::checkForUpdatesManually,
                    onDownload = viewModel::downloadUpdate,
                    onInstall = viewModel::installDownloadedUpdate
                )
            }
            Spacer(Modifier.size(22.dp))
        }

        item { SectionTitle("About") }
        item {
            SettingsCard {
                AboutRow(
                    "Version",
                    "MyMark ${BuildConfig.VERSION_NAME} • build ${BuildConfig.VERSION_CODE}"
                )
                DividerLine()
                AboutRow("Brand logos", "Real published brand artwork, bundled with the app")
                DividerLine()
                AboutRow("Templates", "Adaptive layouts that follow your photo's ratio")
                DividerLine()
                SettingsButtonRow(
                    icon = Icons.Filled.Image,
                    title = "View releases",
                    subtitle = "Open every MyMark release on GitHub",
                    action = "Open"
                ) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppUpdater.RELEASES_URL)))
                }
                DividerLine()
                SettingsButtonRow(
                    icon = Icons.Filled.Restore,
                    title = "Reset settings",
                    subtitle = "Restore every option above to its default",
                    action = if (defaultsReset) "Done" else "Reset"
                ) {
                    viewModel.resetSettings()
                    defaultsReset = true
                }
            }
            Spacer(Modifier.size(10.dp))
            Text(
                "MyMark never uploads your photos; update checks only ask GitHub whether a newer release exists.",
                color = scheme.onBackground.copy(alpha = 0.48f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun UpdateSettingsContent(
    state: UpdateState,
    onCheck: () -> Unit,
    onDownload: (com.mymark.app.update.UpdateInfo) -> Unit,
    onInstall: (com.mymark.app.update.UpdateInfo, String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingIcon(Icons.Filled.SystemUpdate)
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                Text("In-app updates", fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                Text(
                    when (state) {
                        is UpdateState.Checking -> "Checking GitHub Releases…"
                        is UpdateState.UpToDate -> "You're on the latest version (${state.currentVersion})"
                        is UpdateState.Available -> "Version ${state.info.version} is available"
                        is UpdateState.Downloading -> "Downloading… ${(state.progress * 100).toInt()}%"
                        is UpdateState.ReadyToInstall -> "v${state.info.version} downloaded and ready"
                        is UpdateState.Error -> state.message
                        else -> "Download and install new versions inside MyMark"
                    },
                    color = scheme.onSurface.copy(alpha = 0.58f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (state is UpdateState.Checking) CircularProgressIndicator(Modifier.size(22.dp), color = MyMarkGold)
        }

        AnimatedVisibility(state is UpdateState.Downloading) {
            val progress = (state as? UpdateState.Downloading)?.progress ?: 0f
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                color = MyMarkGold
            )
        }

        Spacer(Modifier.size(12.dp))
        when (state) {
            is UpdateState.Available -> Button(
                onClick = { onDownload(state.info) },
                colors = ButtonDefaults.buttonColors(containerColor = MyMarkGold, contentColor = Color.Black),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Download v${state.info.version}") }

            is UpdateState.ReadyToInstall -> Button(
                onClick = { onInstall(state.info, state.filePath) },
                colors = ButtonDefaults.buttonColors(containerColor = MyMarkGold, contentColor = Color.Black),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Install v${state.info.version}") }

            is UpdateState.Downloading -> OutlinedButton(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Downloading…") }

            else -> OutlinedButton(
                onClick = onCheck,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Check for updates") }
        }
    }
}

@Composable
private fun ExportSizeSelector(settings: AppSettings, onSelect: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingIcon(Icons.Filled.Image)
            Spacer(Modifier.size(14.dp))
            Column {
                Text("Maximum export size", fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                Text(
                    "Longest edge of the exported picture",
                    color = scheme.onSurface.copy(alpha = 0.58f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        Spacer(Modifier.size(8.dp))
        listOf(2000 to "2000 px — smaller files", 3000 to "3000 px — balanced", 4000 to "4000 px — maximum detail").forEach { (px, label) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .fluidClickable { onSelect(px) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = settings.exportMaxPx == px, onClick = { onSelect(px) })
                Text(label, color = scheme.onSurface)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        color = MyMarkGold,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 10.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(scheme.surface)
            .border(1.dp, scheme.outline.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .animateContentSize(MyMarkMotion.glide()),
        content = content
    )
}

@Composable
private fun SettingSwitch(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val scale by animateFloatAsState(if (checked) 1f else 0.94f, MyMarkMotion.glide(), label = "switchIconScale")
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.scale(scale)) { SettingIcon(icon) }
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            Text(subtitle, color = scheme.onSurface.copy(alpha = 0.58f), style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = MyMarkGold,
                uncheckedThumbColor = scheme.onSurface.copy(alpha = 0.8f),
                uncheckedTrackColor = scheme.surfaceVariant
            )
        )
    }
}

@Composable
private fun SettingsButtonRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    action: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .fluidClickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingIcon(icon)
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            Text(subtitle, color = scheme.onSurface.copy(alpha = 0.58f), style = MaterialTheme.typography.bodySmall)
        }
        Text(action, color = MyMarkGold, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = scheme.onSurface.copy(alpha = 0.58f))
        Spacer(Modifier.size(16.dp))
        Text(value, color = scheme.onSurface, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DividerLine() {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().size(1.dp).background(scheme.outline.copy(alpha = 0.65f)))
}

@Composable
private fun SettingIcon(icon: ImageVector) {
    Box(
        Modifier.size(42.dp).clip(CircleShape).background(MyMarkGold.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = MyMarkGold, modifier = Modifier.size(21.dp))
    }
}
