package app.calmly.study.ui.screens.settings

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.calmly.study.focus.PermissionHelper
import app.calmly.study.notifications.NotificationChannels
import app.calmly.study.ui.components.AppPickerDialog
import app.calmly.study.ui.components.CalmPill
import app.calmly.study.ui.theme.CalmlyPastels

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()

    var showAppPicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var hasUsageAccess by remember { mutableStateOf(PermissionHelper.hasUsageStatsPermission(context)) }
    var hasOverlay by remember { mutableStateOf(PermissionHelper.hasOverlayPermission(context)) }

    LifecycleResumeEffect(Unit) {
        hasUsageAccess = PermissionHelper.hasUsageStatsPermission(context)
        hasOverlay = PermissionHelper.hasOverlayPermission(context)
        onPauseOrDispose { }
    }

    val timerSoundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            viewModel.setTimerSoundUri(uri?.toString() ?: "silent")
        }
    }

    val reminderSoundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            viewModel.setReminderSoundUri(uri?.toString() ?: "silent")
        }
    }

    if (showAppPicker) {
        AppPickerDialog(
            apps = installedApps,
            initialSelected = settings.lockedAppPackages,
            onDismiss = { showAppPicker = false },
            onSave = { picked ->
                viewModel.saveLockedApps(picked)
                showAppPicker = false
            },
        )
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = settings.morningHour,
            initialMinute = settings.morningMinute,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Morning summary time") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setMorningTime(state.hour, state.minute)
                    showTimePicker = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "100% offline & local on your phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Look & Feel
        item {
            SettingsCard(title = "Look & feel") {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SettingsToggleRow(
                        title = "Material You colors",
                        subtitle = "Match your Android wallpaper automatically",
                        checked = settings.useDynamicColor,
                        onCheckedChange = viewModel::setUseDynamicColor,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Text(
                    text = if (settings.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        "Accent palette (used for task cards)"
                    } else {
                        "Pastel theme palette"
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CalmlyPastels.paletteNames.forEachIndexed { index, name ->
                        val selected = settings.pastelPaletteIndex == index
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { viewModel.setPastelPalette(index) },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CalmlyPastels.cardTint(index, dark))
                                    .border(
                                        width = if (selected) 3.dp else 0.dp,
                                        color = if (selected) CalmlyPastels.accentFor(index) else Color.Transparent,
                                        shape = CircleShape,
                                    ),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Quiet reminders
        item {
            SettingsCard(title = "Quiet reminders") {
                SettingsToggleRow(
                    title = "Morning summary",
                    subtitle = "One calm nudge at %02d:%02d".format(settings.morningHour, settings.morningMinute),
                    checked = settings.morningSummaryEnabled,
                    onCheckedChange = viewModel::setMorningSummaryEnabled,
                )
                if (settings.morningSummaryEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(onClick = { showTimePicker = true }) {
                        Text("Change morning time")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                SettingsToggleRow(
                    title = "Exam milestones",
                    subtitle = "Gentle heads-up at 7, 3, and 1 day left",
                    checked = settings.milestoneRemindersEnabled,
                    onCheckedChange = viewModel::setMilestoneRemindersEnabled,
                )
            }
        }

        // Custom notification sounds
        item {
            SettingsCard(title = "Custom notification sounds") {
                SettingsClickRow(
                    icon = Icons.Rounded.MusicNote,
                    title = "Focus timer done",
                    subtitle = NotificationChannels.getSoundDisplayName(context, settings.timerSoundUri),
                    onClick = {
                        timerSoundLauncher.launch(buildRingtonePickerIntent("Timer done sound", settings.timerSoundUri))
                    },
                )
                Spacer(modifier = Modifier.height(8.dp))
                SettingsClickRow(
                    icon = Icons.Rounded.MusicNote,
                    title = "Morning & exam nudges",
                    subtitle = NotificationChannels.getSoundDisplayName(context, settings.reminderSoundUri),
                    onClick = {
                        reminderSoundLauncher.launch(buildRingtonePickerIntent("Reminder sound", settings.reminderSoundUri))
                    },
                )
            }
        }

        // Strict Focus Lock
        item {
            SettingsCard(title = "Strict Focus Lock") {
                SettingsClickRow(
                    icon = Icons.Rounded.Apps,
                    title = "Distracting apps",
                    subtitle = if (settings.lockedAppPackages.isEmpty()) {
                        "Tap to pick apps to lock"
                    } else {
                        "${settings.lockedAppPackages.size} apps selected"
                    },
                    onClick = {
                        viewModel.loadInstalledApps()
                        showAppPicker = true
                    },
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CalmPill(
                        text = if (hasUsageAccess) "Usage ✓" else "Grant Usage",
                        containerColor = if (hasUsageAccess) CalmlyPastels.cardTint(1, dark) else MaterialTheme.colorScheme.surfaceContainer,
                        onClick = if (!hasUsageAccess) { { PermissionHelper.openUsageAccessSettings(context) } } else null,
                    )
                    CalmPill(
                        text = if (hasOverlay) "Overlay ✓" else "Grant Overlay",
                        containerColor = if (hasOverlay) CalmlyPastels.cardTint(1, dark) else MaterialTheme.colorScheme.surfaceContainer,
                        onClick = if (!hasOverlay) { { PermissionHelper.openOverlaySettings(context) } } else null,
                    )
                }
            }
        }

        item {
            Text(
                text = "Calmly · v1.0 · No ads, no account, no clutter",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            )
        }
    }
}

private fun buildRingtonePickerIntent(title: String, currentUri: String): Intent {
    return Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, title)
        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
        val parsed = if (currentUri.isNotBlank() && currentUri != "silent") {
            runCatching { Uri.parse(currentUri) }.getOrNull()
        } else {
            null
        }
        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, parsed)
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsClickRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
