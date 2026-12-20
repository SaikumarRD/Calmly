package app.calmly.study.ui.screens.focus

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.calmly.study.focus.PermissionHelper
import app.calmly.study.notifications.CalmlyNotifier
import app.calmly.study.ui.components.AppPickerDialog
import app.calmly.study.ui.components.CalmPill
import app.calmly.study.util.DateUtils
import kotlinx.coroutines.delay

@Composable
fun FocusScreen(
    viewModel: FocusViewModel,
    initialTaskKey: String? = null,
) {
    val context = LocalContext.current
    val active by viewModel.activeFocus.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val snapshot by viewModel.todaySnapshot.collectAsStateWithLifecycle()
    val presetMin by viewModel.selectedPresetMin.collectAsStateWithLifecycle()
    val strictLockChoice by viewModel.strictLockChoice.collectAsStateWithLifecycle()
    val selectedTaskKey by viewModel.selectedTaskKey.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hasUsageAccess by remember { mutableStateOf(PermissionHelper.hasUsageStatsPermission(context)) }
    var hasOverlay by remember { mutableStateOf(PermissionHelper.hasOverlayPermission(context)) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { /* Result handled gracefully — timer works either way */ }

    LaunchedEffect(initialTaskKey) {
        if (!initialTaskKey.isNullOrBlank()) {
            viewModel.selectTaskKey(initialTaskKey)
        }
    }

    LifecycleResumeEffect(Unit) {
        hasUsageAccess = PermissionHelper.hasUsageStatsPermission(context)
        hasOverlay = PermissionHelper.hasOverlayPermission(context)
        onPauseOrDispose { }
    }

    LaunchedEffect(active.isRunning, active.endTimeMillis) {
        while (active.isRunning) {
            nowMillis = System.currentTimeMillis()
            delay(250L)
        }
    }

    val chosenTask = remember(snapshot, selectedTaskKey) {
        val pool = snapshot.todayTasks + snapshot.candidateTasks
        pool.firstOrNull { it.key == selectedTaskKey }
            ?: snapshot.todayTasks.firstOrNull { !it.isCompleted }
            ?: snapshot.todayTasks.firstOrNull()
    }

    val displayTaskTitle = if (active.isRunning) {
        active.taskTitle.ifBlank { "Calm focus session" }
    } else {
        chosenTask?.title ?: "Calm focus session"
    }

    val totalMillis = if (active.isRunning) {
        active.durationMinutes * 60_000L
    } else {
        presetMin * 60_000L
    }
    val remainingMillis = if (active.isRunning) {
        (active.endTimeMillis - nowMillis).coerceAtLeast(0L)
    } else {
        totalMillis
    }
    val progress = if (totalMillis <= 0L) 0f else (remainingMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)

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

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Enable Strict Focus Lock") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Calmly only asks for these permissions when you turn on Strict Lock. Once started, blocked apps stay locked until the timer ends.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    PermissionRow(
                        label = "1. Usage Access",
                        subtitle = "Detects when a blocked app opens",
                        granted = hasUsageAccess,
                        onGrant = { PermissionHelper.openUsageAccessSettings(context) },
                    )
                    PermissionRow(
                        label = "2. Display over other apps",
                        subtitle = "Shows the calm lock screen until done",
                        granted = hasOverlay,
                        onGrant = { PermissionHelper.openOverlaySettings(context) },
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (hasUsageAccess && hasOverlay) {
                            viewModel.setStrictLockChoice(true)
                            showPermissionDialog = false
                            if (settings.lockedAppPackages.isEmpty()) {
                                viewModel.loadInstalledApps()
                                showAppPicker = true
                            }
                        } else {
                            showPermissionDialog = false
                        }
                    },
                    shape = RoundedCornerShape(50),
                ) {
                    Text(if (hasUsageAccess && hasOverlay) "Done" else "Later")
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Focus", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = if (active.isRunning && active.strictLockEnabled) {
                        "Strict Lock active — no early exit until done."
                    } else {
                        "Pick one small task and just start."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Tied task pill selector (only interactive when idle)
        item {
            CalmPill(
                text = displayTaskTitle,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = if (!active.isRunning && snapshot.todayTasks.size > 1) {
                    {
                        val nextIdx = (snapshot.todayTasks.indexOfFirst { it.key == chosenTask?.key } + 1) %
                            snapshot.todayTasks.size
                        viewModel.selectTaskKey(snapshot.todayTasks[nextIdx].key)
                    }
                } else {
                    null
                },
            )
        }

        // Calm circular timer
        item {
            val primary = MaterialTheme.colorScheme.primary
            val track = MaterialTheme.colorScheme.surfaceContainer

            Box(
                modifier = Modifier
                    .size(250.dp)
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = track,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke,
                    )
                    drawArc(
                        color = primary,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = stroke,
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = DateUtils.formatMillisShort(remainingMillis),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 46.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            active.isRunning && active.strictLockEnabled -> "Locked in"
                            active.isRunning -> "Stay steady"
                            else -> "Ready when you are"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 15 / 25 / 45 min presets
        if (!active.isRunning) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(15, 25, 45).forEach { mins ->
                        FilterChip(
                            selected = presetMin == mins,
                            onClick = { viewModel.selectPreset(mins) },
                            label = { Text("${mins} min") },
                            shape = RoundedCornerShape(50),
                        )
                    }
                }
            }
        }

        // Primary action button
        item {
            if (!active.isRunning) {
                Button(
                    onClick = {
                        // Gentle notification permission prompt only when starting timer on Android 13+
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !CalmlyNotifier.canPostNotifications(context)
                        ) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        val lockReady = hasUsageAccess && hasOverlay && settings.lockedAppPackages.isNotEmpty()
                        val useLock = strictLockChoice && lockReady
                        if (strictLockChoice && !lockReady) {
                            if (!hasUsageAccess || !hasOverlay) {
                                showPermissionDialog = true
                                return@Button
                            } else {
                                viewModel.loadInstalledApps()
                                showAppPicker = true
                                return@Button
                            }
                        }
                        viewModel.startSession(
                            taskTitle = displayTaskTitle,
                            examId = chosenTask?.examId,
                            topicId = chosenTask?.topicId,
                            strictLock = useLock,
                        )
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (strictLockChoice) {
                            "Start $presetMin min · Locked"
                        } else {
                            "Start $presetMin min focus"
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            } else if (active.strictLockEnabled) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Strict Lock active · unlocks at 00:00",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { viewModel.stopUnlockedSession() },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("End session early")
                }
            }
        }

        // Opt-in Strict App Lock card
        if (!active.isRunning) {
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = if (strictLockChoice) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Strict App Lock", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "No early bypass until the timer finishes.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(
                                checked = strictLockChoice,
                                onCheckedChange = { enable ->
                                    if (enable && (!hasUsageAccess || !hasOverlay)) {
                                        showPermissionDialog = true
                                    } else {
                                        viewModel.setStrictLockChoice(enable)
                                    }
                                },
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        FilledTonalButton(
                            onClick = {
                                viewModel.loadInstalledApps()
                                showAppPicker = true
                            },
                            shape = RoundedCornerShape(50),
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (settings.lockedAppPackages.isEmpty()) {
                                    "Pick apps to block"
                                } else {
                                    "${settings.lockedAppPackages.size} apps selected"
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    label: String,
    subtitle: String,
    granted: Boolean,
    onGrant: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (!granted) Modifier.clickable(onClick = onGrant) else Modifier),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (granted) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = "Granted",
                    tint = MaterialTheme.colorScheme.primary,
                )
            } else {
                TextButton(onClick = onGrant) { Text("Allow") }
            }
        }
    }
}
