package app.calmly.study.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import app.calmly.study.CalmlyApp
import app.calmly.study.MainActivity
import app.calmly.study.data.repository.TodayTaskItem
import app.calmly.study.util.DateUtils

private val TOPIC_ID_KEY = ActionParameters.Key<Long>("widget_topic_id")

class ToggleTopicAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val topicId = parameters[TOPIC_ID_KEY] ?: return
        val app = context.applicationContext as CalmlyApp
        app.repository.toggleTopicById(topicId)
    }
}

class TodayFocusWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as CalmlyApp
        val snapshot = app.repository.getTodaySnapshotOnce()

        provideContent {
            TodayFocusWidgetContent(
                nextExamPill = snapshot.nextExam?.let {
                    "${it.exam.title} · ${DateUtils.formatCountdownPill(it.daysLeft)}"
                },
                tasks = snapshot.todayTasks,
                focusedMinutesToday = snapshot.focusedMinutesToday,
            )
        }
    }
}

@Composable
private fun TodayFocusWidgetContent(
    nextExamPill: String?,
    tasks: List<TodayTaskItem>,
    focusedMinutesToday: Int,
) {
    val bgColor = ColorProvider(day = Color(0xFFF6F4FF), night = Color(0xFF1F1C2B))
    val cardColor = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF2B263B))
    val inkColor = ColorProvider(day = Color(0xFF23202E), night = Color(0xFFF5F2FF))
    val mutedColor = ColorProvider(day = Color(0xFF6B6380), night = Color(0xFFC0B8D9))
    val accentBg = ColorProvider(day = Color(0xFF6C56DA), night = Color(0xFF8C78F0))
    val pillBg = ColorProvider(day = Color(0xFFE5DEFF), night = Color(0xFF393252))
    val mintBg = ColorProvider(day = Color(0xFF9DE2C8), night = Color(0xFF4CA888))

    val openToday = actionStartActivity<MainActivity>(
        parameters = actionParametersOf(
            ActionParameters.Key<String>(MainActivity.EXTRA_ROUTE) to "today",
        ),
    )
    val openFocus = actionStartActivity<MainActivity>(
        parameters = actionParametersOf(
            ActionParameters.Key<String>(MainActivity.EXTRA_ROUTE) to "focus",
        ),
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(bgColor)
            .padding(14.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().clickable(openToday),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Just today",
                    style = TextStyle(
                        color = inkColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    text = nextExamPill ?: "${focusedMinutesToday}m focused today",
                    maxLines = 1,
                    style = TextStyle(color = mutedColor, fontSize = 11.sp),
                )
            }

            Box(
                modifier = GlanceModifier
                    .cornerRadius(18.dp)
                    .background(accentBg)
                    .clickable(openFocus)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Focus",
                    style = TextStyle(
                        color = ColorProvider(day = Color.White, night = Color.White),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        if (tasks.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .cornerRadius(16.dp)
                    .background(cardColor)
                    .clickable(openToday)
                    .padding(12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "Add an exam to get your 2 calm tasks",
                    style = TextStyle(color = mutedColor, fontSize = 12.sp),
                )
            }
        } else {
            tasks.take(2).forEachIndexed { idx, task ->
                val rowAction = if (task.topicId != null) {
                    actionRunCallback<ToggleTopicAction>(
                        parameters = actionParametersOf(TOPIC_ID_KEY to task.topicId),
                    )
                } else {
                    openFocus
                }
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(14.dp)
                        .background(cardColor)
                        .clickable(rowAction)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = GlanceModifier
                            .size(18.dp)
                            .cornerRadius(9.dp)
                            .background(if (task.isCompleted) mintBg else pillBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (task.isCompleted) {
                            Text(
                                text = "✓",
                                style = TextStyle(
                                    color = ColorProvider(Color(0xFF134634), Color(0xFF0E2920)),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Text(
                        text = task.title,
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight(),
                        style = TextStyle(
                            color = if (task.isCompleted) mutedColor else inkColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = DateUtils.formatCountdownPill(task.daysLeft),
                        style = TextStyle(color = mutedColor, fontSize = 10.sp),
                    )
                }
                if (idx == 0 && tasks.size > 1) {
                    Spacer(modifier = GlanceModifier.height(6.dp))
                }
            }
        }
    }
}

class TodayFocusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayFocusWidget()
}
