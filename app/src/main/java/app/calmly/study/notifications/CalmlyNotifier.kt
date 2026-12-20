package app.calmly.study.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.calmly.study.MainActivity
import app.calmly.study.R

object CalmlyNotifier {
    private const val ID_TIMER_DONE = 2001
    private const val ID_MORNING = 2002
    private const val ID_MILESTONE_BASE = 2100

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showTimerDone(
        context: Context,
        taskTitle: String,
        durationMinutes: Int,
        soundUri: String,
    ) {
        if (!canPostNotifications(context)) return
        val channelId = NotificationChannels.ensureTimerDoneChannel(context, soundUri)
        val openIntent = launchIntent(context, "today")

        val title = "Nice work · ${durationMinutes}m done"
        val body = if (taskTitle.isBlank()) {
            "Take a breather — you earned it."
        } else {
            "Finished focusing on \"$taskTitle\". Take a calm break."
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_calmly)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(ID_TIMER_DONE, notification)
        }
    }

    fun showMorningSummary(
        context: Context,
        title: String,
        body: String,
        soundUri: String,
    ) {
        if (!canPostNotifications(context)) return
        val channelId = NotificationChannels.ensureRemindersChannel(context, soundUri)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_calmly)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(launchIntent(context, "today"))
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(ID_MORNING, notification)
        }
    }

    fun showExamMilestone(
        context: Context,
        examId: Long,
        examTitle: String,
        daysLeft: Long,
        readinessText: String,
        soundUri: String,
    ) {
        if (!canPostNotifications(context)) return
        val channelId = NotificationChannels.ensureRemindersChannel(context, soundUri)
        val whenLabel = if (daysLeft == 1L) "is tomorrow" else "is in $daysLeft days"
        val body = "No panic — just 2 calm tasks today. $readinessText."

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_calmly)
            .setContentTitle("$examTitle $whenLabel")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(launchIntent(context, "exams"))
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(ID_MILESTONE_BASE + (examId % 500).toInt(), notification)
        }
    }

    fun launchIntent(context: Context, route: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_ROUTE, route)
        }
        return PendingIntent.getActivity(
            context,
            route.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
