package app.calmly.study.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamDao {
    @Query("SELECT * FROM exams WHERE isArchived = 0 ORDER BY examDateEpochDay ASC, id ASC")
    fun observeActiveExams(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams WHERE isArchived = 0 ORDER BY examDateEpochDay ASC, id ASC")
    suspend fun getActiveExamsOnce(): List<ExamEntity>

    @Query("SELECT * FROM exams WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ExamEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(exam: ExamEntity): Long

    @Update
    suspend fun update(exam: ExamEntity)

    @Delete
    suspend fun delete(exam: ExamEntity)

    @Query("DELETE FROM exams WHERE id = :examId")
    suspend fun deleteById(examId: Long)
}

@Dao
interface TopicDao {
    @Query("SELECT * FROM topics ORDER BY orderIndex ASC, id ASC")
    fun observeAllTopics(): Flow<List<TopicEntity>>

    @Query("SELECT * FROM topics ORDER BY orderIndex ASC, id ASC")
    suspend fun getAllTopicsOnce(): List<TopicEntity>

    @Query("SELECT * FROM topics WHERE examId = :examId ORDER BY orderIndex ASC, id ASC")
    suspend fun getTopicsForExam(examId: Long): List<TopicEntity>

    @Query("SELECT COALESCE(MAX(orderIndex), -1) + 1 FROM topics WHERE examId = :examId")
    suspend fun nextOrderIndex(examId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(topic: TopicEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(topics: List<TopicEntity>)

    @Query("UPDATE topics SET isCompleted = :completed, completedAtMillis = :completedAt WHERE id = :topicId")
    suspend fun setCompleted(topicId: Long, completed: Boolean, completedAt: Long?)

    @Query("DELETE FROM topics WHERE id = :topicId")
    suspend fun deleteById(topicId: Long)
}

@Dao
interface FocusSessionDao {
    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM focus_sessions WHERE completedAtMillis >= :sinceMillis")
    fun observeFocusedMinutesSince(sinceMillis: Long): Flow<Int>

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM focus_sessions WHERE completedAtMillis >= :sinceMillis")
    suspend fun getFocusedMinutesSince(sinceMillis: Long): Int

    @Query("SELECT * FROM focus_sessions ORDER BY completedAtMillis DESC LIMIT 20")
    fun observeRecentSessions(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FocusSessionEntity): Long
}
