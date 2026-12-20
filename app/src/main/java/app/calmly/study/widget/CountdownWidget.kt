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
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.calmly.study.CalmlyApp
import app.calmly.study.MainActivity

class CountdownWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as CalmlyApp
        val snapshot = app.repository.getTodaySnapshotOnce()
        val next = snapshot.nextExam

        provideContent {
            CountdownWidgetContent(
                examTitle = next?.exam?.title ?: "No exams",
                daysNumber = when {
                    next == null -> "—"
                    next.daysLeft <= 0L -> "0"
                    else -> next.daysLeft.toString()
                },
                daysCaption = when {
                    next == null -> "Tap to add"
                    next.daysLeft < 0L -> "passed"
                    next.daysLeft == 0L -> "exam today"
                    next.daysLeft == 1L -> "day left"
                    else -> "days left"
                },
                readinessText = when {
                    next == null -> "Calmly"
                    next.totalTopics == 0 -> "Add topics"
                    else -> "${next.completedTopics}/${next.totalTopics} done"
                },
            )
        }
    }
}

@Composable
private fun CountdownWidgetContent(
    examTitle: String,
    daysNumber: String,
    daysCaption: String,
    readinessText: String,
) {
    val bgColor = ColorProvider(
        day = Color(0xFFF2EEFF),
        night = Color(0xFF231F33),
    )
    val inkColor = ColorProvider(
        day = Color(0xFF23202E),
        night = Color(0xFFF4F1FF),
    )
    val mutedColor = ColorProvider(
        day = Color(0xFF665E7D),
        night = Color(0xFFBEB6D9),
    )
    val accentColor = ColorProvider(
        day = Color(0xFF634DD6),
        night = Color(0xFFCBBFFF),
    )

    val openExamsAction = actionStartActivity<MainActivity>(
        parameters = actionParametersOf(
            ActionParameters.Key<String>(MainActivity.EXTRA_ROUTE) to "exams",
        ),
    )

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(bgColor)
            .clickable(openExamsAction)
            .padding(16.dp),
        contentAlignment = Alignment.TopStart,
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Text(
                text = examTitle,
                maxLines = 1,
                style = TextStyle(
                    color = inkColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = daysNumber,
                style = TextStyle(
                    color = accentColor,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                text = daysCaption,
                style = TextStyle(
                    color = mutedColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = readinessText,
                style = TextStyle(
                    color = mutedColor,
                    fontSize = 11.sp,
                ),
            )
        }
    }
}

class CountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CountdownWidget()
}
