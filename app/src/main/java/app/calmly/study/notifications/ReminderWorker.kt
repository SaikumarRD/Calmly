package app.calmly.study.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.calmly.study.CalmlyApp
import app.calmly.study.util.DateUtils
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? CalmlyApp ?: return Result.success()
        val settings = app.prefs.getSettingsOnce()
        val today = DateUtils.todayEpochDay()
        val nowTime = LocalTime.now()

        // 1. Optional morning summary (fires once per day at or after preferred morning time)
        if (settings.morningSummaryEnabled) {
            val targetTime = LocalTime.of(settings.morningHour, settings.morningMinute)
            val lastSent = app.prefs.getLastMorningSentDay()
            if (lastSent != today && !nowTime.isBefore(targetTime)) {
                val snapshot = app.repository.getTodaySnapshotOnce()
                if (snapshot.todayTasks.isNotEmpty() || snapshot.nextExam != null) {
                    val examPart = snapshot.nextExam?.let {
                        "${it.exam.title} ${DateUtils.formatCountdownLabel(it.daysLeft)}"
                    } ?: "Stay steady today"
                    val taskCount = snapshot.todayTasks.size
                    val body = when (taskCount) {
                        0 -> "All caught up. Rest or review at your pace."
                        1 -> "1 tiny task today: ${snapshot.todayTasks[0].title}"
                        else -> "Just 2 tiny tasks today · $examPart"
                    }
                    CalmlyNotifier.showMorningSummary(
                        context = applicationContext,
                        title = "Morning calm · Calmly",
                        body = body,
                        soundUri = settings.reminderSoundUri,
                    )
                    app.prefs.setLastMorningSentDay(today)
                }
            }
        }

        // 2. Exam milestone nudges (7d, 3d, 1d left)
        if (settings.milestoneRemindersEnabled) {
            val sent = app.prefs.getSentMilestones()
            val exams = app.database.examDao().getActiveExamsOnce()
            val allTopics = app.database.topicDao().getAllTopicsOnce().groupBy { it.examId }

            for (exam in exams) {
                val daysLeft = DateUtils.daysUntil(exam.examDateEpochDay, today)
                if (daysLeft in setOf(7L, 3L, 1L)) {
                    val key = "${exam.id}_${exam.examDateEpochDay}_$daysLeft"
                    if (key !in sent) {
                        val topics = allTopics[exam.id].orEmpty()
                        val readiness = if (topics.isEmpty()) {
                            "Tap to add quick topics"
                        } else {
                            "${topics.count { it.isCompleted }}/${topics.size} topics done"
                        }
                        CalmlyNotifier.showExamMilestone(
                            context = applicationContext,
                            examId = exam.id,
                            examTitle = exam.title,
                            daysLeft = daysLeft,
                            readinessText = readiness,
                            soundUri = settings.reminderSoundUri,
                        )
                        app.prefs.markMilestoneSent(key)
                    }
                }
            }
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "calmly_reminders_periodic"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(30, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
