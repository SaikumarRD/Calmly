package app.calmly.study.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val subjectTag: String = "",
    val examDateEpochDay: Long,
    val accentIndex: Int = 0, // 0=lavender, 1=mint, 2=peach, 3=butter
    val isArchived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "topics",
    foreignKeys = [
        ForeignKey(
            entity = ExamEntity::class,
            parentColumns = ["id"],
            childColumns = ["examId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("examId")],
)
data class TopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val examId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val orderIndex: Int = 0,
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val examId: Long? = null,
    val topicId: Long? = null,
    val taskTitle: String,
    val durationMinutes: Int,
    val startedAtMillis: Long,
    val completedAtMillis: Long,
    val usedStrictLock: Boolean = false,
)
