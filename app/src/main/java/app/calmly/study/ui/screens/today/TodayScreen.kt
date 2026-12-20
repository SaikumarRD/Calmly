package app.calmly.study.ui.screens.today

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.calmly.study.data.repository.TodayTaskItem
import app.calmly.study.ui.components.AddExamDialog
import app.calmly.study.ui.components.CalmPill
import app.calmly.study.ui.components.CalmProgressBar
import app.calmly.study.ui.components.ExpressiveEmptyState
import app.calmly.study.ui.components.SectionHeader
import app.calmly.study.ui.components.SwapTaskDialog
import app.calmly.study.ui.theme.CalmlyPastels
import app.calmly.study.util.DateUtils

@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onStartFocus: (TodayTaskItem) -> Unit,
    onOpenExams: () -> Unit,
) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val dark = isSystemInDarkTheme()

    var showAddExam by remember { mutableStateOf(false) }
    var swapSlotIndex by remember { mutableIntStateOf(-1) }

    if (showAddExam) {
        AddExamDialog(
            onDismiss = { showAddExam = false },
            onSave = { title, tag, epochDay, accent, topics ->
                viewModel.addExam(title, tag, epochDay, accent, topics)
                showAddExam = false
            },
        )
    }

    if (swapSlotIndex >= 0) {
        val currentKey = snapshot.todayTasks.getOrNull(swapSlotIndex)?.key.orEmpty()
        SwapTaskDialog(
            candidates = snapshot.candidateTasks,
            currentKey = currentKey,
            onDismiss = { swapSlotIndex = -1 },
            onPick = { picked ->
                viewModel.swapTask(swapSlotIndex, picked)
                swapSlotIndex = -1
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = DateUtils.greetingForNow(),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "Calmly keeps today small & doable.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalIconButton(onClick = { showAddExam = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add exam")
                }
            }
        }

        val nextExam = snapshot.nextExam
        if (nextExam != null) {
            item {
                val cardBg = CalmlyPastels.cardTint(nextExam.exam.accentIndex, dark)
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = cardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenExams),
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CalmPill(
                                text = nextExam.exam.subjectTag.ifBlank { "Next up" },
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = DateUtils.formatCountdownPill(nextExam.daysLeft),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = nextExam.exam.title,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val readinessText = if (nextExam.totalTopics == 0) {
                            "No topics yet · tap to break it down"
                        } else {
                            "${nextExam.completedTopics}/${nextExam.totalTopics} topics done"
                        }
                        Text(
                            text = "${DateUtils.formatShortDate(nextExam.exam.examDateEpochDay)} · $readinessText",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                        )
                        if (nextExam.totalTopics > 0) {
                            Spacer(modifier = Modifier.height(12.dp))
                            CalmProgressBar(
                                progress = nextExam.readinessFraction,
                                fillColor = CalmlyPastels.accentFor(nextExam.exam.accentIndex),
                            )
                        }
                    }
                }
            }
        }

        if (snapshot.todayTasks.isEmpty() && nextExam == null) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                ExpressiveEmptyState(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Breathe easy — nothing scheduled yet",
                    subtitle = "Add your next exam or assignment and Calmly will quietly pick just 2 small things for today.",
                    buttonLabel = "Add first exam",
                    onButtonClick = { showAddExam = true },
                )
            }
        } else {
            item {
                SectionHeader(
                    title = "Just these 2 today",
                    trailing = {
                        CalmPill(
                            text = "${snapshot.todayTasks.count { it.isCompleted }}/${snapshot.todayTasks.size} done",
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
            }

            if (snapshot.todayTasks.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text("All caught up!", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "You finished your topics. Enjoy your calm break or add more anytime.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                snapshot.todayTasks.forEachIndexed { index, task ->
                    item(key = "${index}_${task.key}") {
                        TodayTaskCard(
                            item = task,
                            dark = dark,
                            onToggle = { viewModel.toggleTask(task) },
                            onSwap = { swapSlotIndex = index },
                            onFocus = { onStartFocus(task) },
                        )
                    }
                }
            }
        }

        // Minimal quiet progress footer
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Focused today",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${snapshot.focusedMinutesToday} min",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                    Text(
                        text = if (snapshot.focusedMinutesToday == 0) {
                            "15 min is a great start"
                        } else {
                            "Steady progress"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun TodayTaskCard(
    item: TodayTaskItem,
    dark: Boolean,
    onToggle: () -> Unit,
    onSwap: () -> Unit,
    onFocus: () -> Unit,
) {
    val accent = CalmlyPastels.accentFor(item.accentIndex)
    val checkBg = if (item.isCompleted) accent else MaterialTheme.colorScheme.surfaceContainer

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(checkBg)
                        .then(
                            if (item.topicId != null) {
                                Modifier.clickable(onClick = onToggle)
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (item.isCompleted) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Done",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = if (item.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${item.examTitle} · ${DateUtils.formatCountdownPill(item.daysLeft)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(onClick = onSwap) {
                    Icon(
                        Icons.Rounded.SwapHoriz,
                        contentDescription = "Swap task",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!item.isCompleted) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CalmlyPastels.cardTint(item.accentIndex, dark),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onFocus),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Focus on this",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
