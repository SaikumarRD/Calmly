package app.calmly.study.data.repository

import android.content.Context
import app.calmly.study.data.db.CalmlyDatabase
import app.calmly.study.data.db.ExamEntity
import app.calmly.study.data.db.FocusSessionEntity
import app.calmly.study.data.db.TopicEntity
import app.calmly.study.data.prefs.CalmlyPreferences
import app.calmly.study.data.prefs.TodaySelectionOverride
import app.calmly.study.util.DateUtils
import app.calmly.study.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class ExamWithTopics(
    val exam: ExamEntity,
    val topics: List<TopicEntity>,
) {
    val totalTopics: Int get() = topics.size
    val completedTopics: Int get() = topics.count { it.isCompleted }
    val readinessFraction: Float
        get() = if (topics.isEmpty()) 0f else completedTopics.toFloat() / totalTopics.toFloat()
    val daysLeft: Long get() = DateUtils.daysUntil(exam.examDateEpochDay)
    val isUpcoming: Boolean get() = daysLeft >= 0L
}

data class TodayTaskItem(
    val key: String, // "t:<topicId>" or "e:<examId>"
    val examId: Long,
    val topicId: Long?, // null when synthetic exam review item
    val title: String,
    val examTitle: String,
    val daysLeft: Long,
    val accentIndex: Int,
    val isCompleted: Boolean,
)

data class TodaySnapshot(
    val nextExam: ExamWithTopics?,
    val todayTasks: List<TodayTaskItem>, // max 2 calm tasks
    val candidateTasks: List<TodayTaskItem>, // all incomplete options for swapping
    val focusedMinutesToday: Int,
)

class StudyRepository(
    private val context: Context,
    private val database: CalmlyDatabase,
    val prefs: CalmlyPreferences,
) {
    private val examDao = database.examDao()
    private val topicDao = database.topicDao()
    private val focusSessionDao = database.focusSessionDao()

    val examsWithTopicsFlow: Flow<List<ExamWithTopics>> = combine(
        examDao.observeActiveExams(),
        topicDao.observeAllTopics(),
    ) { exams, topics ->
        val byExam = topics.groupBy { it.examId }
        exams.map { exam ->
            ExamWithTopics(
                exam = exam,
                topics = byExam[exam.id].orEmpty(),
            )
        }
    }

    val focusedMinutesTodayFlow: Flow<Int> =
        focusSessionDao.observeFocusedMinutesSince(DateUtils.startOfTodayMillis())

    val todaySnapshotFlow: Flow<TodaySnapshot> = combine(
        examsWithTopicsFlow,
        prefs.todayOverrideFlow,
        focusedMinutesTodayFlow,
    ) { examsWithTopics, override, focusedMins ->
        buildTodaySnapshot(examsWithTopics, override, focusedMins)
    }

    suspend fun getTodaySnapshotOnce(): TodaySnapshot {
        val exams = examDao.getActiveExamsOnce()
        val topics = topicDao.getAllTopicsOnce()
        val byExam = topics.groupBy { it.examId }
        val examsWithTopics = exams.map { ExamWithTopics(it, byExam[it.id].orEmpty()) }
        val override = prefs.getTodayOverrideOnce()
        val focusedMins = focusSessionDao.getFocusedMinutesSince(DateUtils.startOfTodayMillis())
        return buildTodaySnapshot(examsWithTopics, override, focusedMins)
    }

    private fun buildTodaySnapshot(
        examsWithTopics: List<ExamWithTopics>,
        override: TodaySelectionOverride,
        focusedMinutesToday: Int,
    ): TodaySnapshot {
        val todayDay = DateUtils.todayEpochDay()
        val upcomingExams = examsWithTopics.filter { it.daysLeft >= 0L }
            .sortedBy { it.exam.examDateEpochDay }
        val nextExam = upcomingExams.firstOrNull() ?: examsWithTopics.firstOrNull()

        // Build ordered pool of incomplete study tasks (most urgent exam first)
        val candidates = mutableListOf<TodayTaskItem>()
        val allLookup = mutableMapOf<String, TodayTaskItem>()

        val orderedExams = upcomingExams + examsWithTopics.filter { it.daysLeft < 0L }
        for (bundle in orderedExams) {
            if (bundle.topics.isEmpty()) {
                val key = "e:${bundle.exam.id}"
                val item = TodayTaskItem(
                    key = key,
                    examId = bundle.exam.id,
                    topicId = null,
                    title = "Review ${bundle.exam.title}",
                    examTitle = bundle.exam.title,
                    daysLeft = bundle.daysLeft,
                    accentIndex = bundle.exam.accentIndex,
                    isCompleted = false,
                )
                candidates.add(item)
                allLookup[key] = item
            } else {
                for (topic in bundle.topics) {
                    val key = "t:${topic.id}"
                    val item = TodayTaskItem(
                        key = key,
                        examId = bundle.exam.id,
                        topicId = topic.id,
                        title = topic.title,
                        examTitle = bundle.exam.title,
                        daysLeft = bundle.daysLeft,
                        accentIndex = bundle.exam.accentIndex,
                        isCompleted = topic.isCompleted,
                    )
                    allLookup[key] = item
                    if (!topic.isCompleted) {
                        candidates.add(item)
                    }
                }
            }
        }

        val picked = mutableListOf<TodayTaskItem>()
        val activeOverride = if (override.epochDay == todayDay) override else null

        // Respect today's swapped slots first (even if just checked off today so the card feels stable)
        val slotKeys = listOfNotNull(
            activeOverride?.slot0TopicKey?.takeIf { it.isNotBlank() },
            activeOverride?.slot1TopicKey?.takeIf { it.isNotBlank() },
        )
        for (key in slotKeys) {
            val found = allLookup[key]
            if (found != null && picked.none { it.key == found.key }) {
                picked.add(found)
            }
        }

        // Fill up to 2 slots with most urgent incomplete items
        for (candidate in candidates) {
            if (picked.size >= 2) break
            if (picked.none { it.key == candidate.key }) {
                picked.add(candidate)
            }
        }

        return TodaySnapshot(
            nextExam = nextExam,
            todayTasks = picked.take(2),
            candidateTasks = candidates,
            focusedMinutesToday = focusedMinutesToday,
        )
    }

    suspend fun addExam(
        title: String,
        subjectTag: String,
        examDateEpochDay: Long,
        accentIndex: Int,
        initialTopics: List<String> = emptyList(),
    ): Long {
        val examId = examDao.insert(
            ExamEntity(
                title = title.trim(),
                subjectTag = subjectTag.trim(),
                examDateEpochDay = examDateEpochDay,
                accentIndex = accentIndex % 4,
            ),
        )
        val cleanTopics = initialTopics.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanTopics.isNotEmpty()) {
            topicDao.insertAll(
                cleanTopics.mapIndexed { idx, name ->
                    TopicEntity(examId = examId, title = name, orderIndex = idx)
                },
            )
        }
        WidgetUpdater.refreshAll(context)
        return examId
    }

    suspend fun deleteExam(examId: Long) {
        examDao.deleteById(examId)
        WidgetUpdater.refreshAll(context)
    }

    suspend fun addTopic(examId: Long, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val nextOrder = topicDao.nextOrderIndex(examId)
        topicDao.insert(TopicEntity(examId = examId, title = clean, orderIndex = nextOrder))
        WidgetUpdater.refreshAll(context)
    }

    suspend fun setTopicCompleted(topicId: Long, completed: Boolean) {
        val now = if (completed) System.currentTimeMillis() else null
        topicDao.setCompleted(topicId, completed, now)
        WidgetUpdater.refreshAll(context)
    }

    suspend fun toggleTopicById(topicId: Long) {
        val topic = topicDao.getAllTopicsOnce().firstOrNull { it.id == topicId } ?: return
        setTopicCompleted(topicId, !topic.isCompleted)
    }

    suspend fun deleteTopic(topicId: Long) {
        topicDao.deleteById(topicId)
        WidgetUpdater.refreshAll(context)
    }

    suspend fun swapTodayTask(slotIndex: Int, newTaskKey: String) {
        prefs.setTodaySlotOverride(DateUtils.todayEpochDay(), slotIndex, newTaskKey)
        WidgetUpdater.refreshAll(context)
    }

    suspend fun logFocusSession(
        examId: Long?,
        topicId: Long?,
        taskTitle: String,
        durationMinutes: Int,
        startedAtMillis: Long,
        completedAtMillis: Long,
        usedStrictLock: Boolean,
    ) {
        focusSessionDao.insert(
            FocusSessionEntity(
                examId = examId?.takeIf { it > 0L },
                topicId = topicId?.takeIf { it > 0L },
                taskTitle = taskTitle.ifBlank { "Calm Focus" },
                durationMinutes = durationMinutes,
                startedAtMillis = startedAtMillis,
                completedAtMillis = completedAtMillis,
                usedStrictLock = usedStrictLock,
            ),
        )
        WidgetUpdater.refreshAll(context)
    }
}
