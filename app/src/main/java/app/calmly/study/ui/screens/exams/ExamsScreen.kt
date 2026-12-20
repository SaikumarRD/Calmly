package app.calmly.study.ui.screens.exams

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import app.calmly.study.data.repository.ExamWithTopics
import app.calmly.study.ui.components.AddExamDialog
import app.calmly.study.ui.components.AddTopicDialog
import app.calmly.study.ui.components.CalmPill
import app.calmly.study.ui.components.CalmProgressBar
import app.calmly.study.ui.components.ExpressiveEmptyState
import app.calmly.study.ui.theme.CalmlyPastels
import app.calmly.study.util.DateUtils

@Composable
fun ExamsScreen(viewModel: ExamsViewModel) {
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val dark = isSystemInDarkTheme()

    var showAddExam by remember { mutableStateOf(false) }
    var topicTargetExam by remember { mutableStateOf<ExamWithTopics?>(null) }
    var deleteTargetExam by remember { mutableStateOf<ExamWithTopics?>(null) }
    val expandedIds = remember { mutableStateMapOf<Long, Boolean>() }

    if (showAddExam) {
        AddExamDialog(
            onDismiss = { showAddExam = false },
            onSave = { title, tag, epochDay, accent, topics ->
                viewModel.addExam(title, tag, epochDay, accent, topics)
                showAddExam = false
            },
        )
    }

    topicTargetExam?.let { bundle ->
        AddTopicDialog(
            examTitle = bundle.exam.title,
            onDismiss = { topicTargetExam = null },
            onSave = { topicTitle ->
                viewModel.addTopic(bundle.exam.id, topicTitle)
                expandedIds[bundle.exam.id] = true
                topicTargetExam = null
            },
        )
    }

    deleteTargetExam?.let { bundle ->
        AlertDialog(
            onDismissRequest = { deleteTargetExam = null },
            title = { Text("Delete ${bundle.exam.title}?") },
            text = { Text("This also removes its topic checklist from this device.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteExam(bundle.exam.id)
                    deleteTargetExam = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetExam = null }) { Text("Cancel") }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Exams", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Countdowns & simple readiness bars.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalIconButton(onClick = { showAddExam = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add exam")
                }
            }
        }

        if (exams.isEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                ExpressiveEmptyState(
                    icon = Icons.Rounded.School,
                    title = "No upcoming exams",
                    subtitle = "Drop in a date and a few topics. We'll track your calm countdown and readiness.",
                    buttonLabel = "Add exam",
                    onButtonClick = { showAddExam = true },
                )
            }
        } else {
            items(exams, key = { it.exam.id }) { bundle ->
                val isExpanded = expandedIds[bundle.exam.id] ?: (exams.firstOrNull()?.exam?.id == bundle.exam.id)
                ExamCountdownCard(
                    bundle = bundle,
                    dark = dark,
                    expanded = isExpanded,
                    onToggleExpand = { expandedIds[bundle.exam.id] = !isExpanded },
                    onAddTopic = { topicTargetExam = bundle },
                    onDeleteExam = { deleteTargetExam = bundle },
                    onToggleTopic = { topicId, done -> viewModel.toggleTopic(topicId, done) },
                    onDeleteTopic = { topicId -> viewModel.deleteTopic(topicId) },
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun ExamCountdownCard(
    bundle: ExamWithTopics,
    dark: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAddTopic: () -> Unit,
    onDeleteExam: () -> Unit,
    onToggleTopic: (Long, Boolean) -> Unit,
    onDeleteTopic: (Long) -> Unit,
) {
    val bg = CalmlyPastels.cardTint(bundle.exam.accentIndex, dark)
    val accent = CalmlyPastels.accentFor(bundle.exam.accentIndex)

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (bundle.exam.subjectTag.isNotBlank()) {
                            CalmPill(
                                text = bundle.exam.subjectTag,
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = DateUtils.formatCountdownPill(bundle.daysLeft),
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(bundle.exam.title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = buildString {
                            append(DateUtils.formatShortDate(bundle.exam.examDateEpochDay))
                            if (bundle.totalTopics > 0) {
                                append(" · ${bundle.completedTopics}/${bundle.totalTopics} topics done")
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                )
            }

            if (bundle.totalTopics > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                CalmProgressBar(
                    progress = bundle.readinessFraction,
                    fillColor = accent,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    if (bundle.topics.isEmpty()) {
                        Text(
                            text = "No topics added yet. Keep it tiny—2 or 3 is plenty.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            bundle.topics.forEach { topic ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onToggleTopic(topic.id, !topic.isCompleted) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (topic.isCompleted) accent else MaterialTheme.colorScheme.surfaceContainer,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (topic.isCompleted) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = topic.title,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                textDecoration = if (topic.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                            ),
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = { onDeleteTopic(topic.id) },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Remove topic",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalButton(
                            onClick = onAddTopic,
                            shape = RoundedCornerShape(50),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add topic")
                        }
                        IconButton(onClick = onDeleteExam) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete exam",
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
            }
        }
    }
}
