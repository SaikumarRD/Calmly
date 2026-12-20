package app.calmly.study.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.calmlyDataStore: DataStore<Preferences> by preferencesDataStore(name = "calmly_prefs")

data class UserSettings(
    val useDynamicColor: Boolean = true,
    val pastelPaletteIndex: Int = 0, // 0=Lavender, 1=Mint, 2=Peach, 3=Sky
    val morningSummaryEnabled: Boolean = true,
    val morningHour: Int = 8,
    val morningMinute: Int = 0,
    val milestoneRemindersEnabled: Boolean = true,
    val timerSoundUri: String = "",
    val reminderSoundUri: String = "",
    val lockedAppPackages: Set<String> = emptySet(),
    val strictLockDefaultOn: Boolean = false,
)

data class ActiveFocusState(
    val isRunning: Boolean = false,
    val endTimeMillis: Long = 0L,
    val startedAtMillis: Long = 0L,
    val durationMinutes: Int = 25,
    val taskTitle: String = "",
    val examId: Long = -1L,
    val topicId: Long = -1L,
    val strictLockEnabled: Boolean = false,
)

data class TodaySelectionOverride(
    val epochDay: Long = -1L,
    val slot0TopicKey: String = "", // "t:<topicId>" or "e:<examId>"
    val slot1TopicKey: String = "",
)

class CalmlyPreferences(private val context: Context) {

    private object Keys {
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val PASTEL_PALETTE = intPreferencesKey("pastel_palette")
        val MORNING_ENABLED = booleanPreferencesKey("morning_enabled")
        val MORNING_HOUR = intPreferencesKey("morning_hour")
        val MORNING_MINUTE = intPreferencesKey("morning_minute")
        val MILESTONES_ENABLED = booleanPreferencesKey("milestones_enabled")
        val TIMER_SOUND_URI = stringPreferencesKey("timer_sound_uri")
        val REMINDER_SOUND_URI = stringPreferencesKey("reminder_sound_uri")
        val LOCKED_PACKAGES = stringSetPreferencesKey("locked_packages")
        val STRICT_LOCK_DEFAULT = booleanPreferencesKey("strict_lock_default")

        // Today 2-task swap override
        val OVERRIDE_DAY = longPreferencesKey("override_day")
        val OVERRIDE_SLOT_0 = stringPreferencesKey("override_slot_0")
        val OVERRIDE_SLOT_1 = stringPreferencesKey("override_slot_1")

        // Active focus timer state (survives process kill)
        val FOCUS_RUNNING = booleanPreferencesKey("focus_running")
        val FOCUS_END_MILLIS = longPreferencesKey("focus_end_millis")
        val FOCUS_START_MILLIS = longPreferencesKey("focus_start_millis")
        val FOCUS_DURATION_MIN = intPreferencesKey("focus_duration_min")
        val FOCUS_TASK_TITLE = stringPreferencesKey("focus_task_title")
        val FOCUS_EXAM_ID = longPreferencesKey("focus_exam_id")
        val FOCUS_TOPIC_ID = longPreferencesKey("focus_topic_id")
        val FOCUS_STRICT_LOCK = booleanPreferencesKey("focus_strict_lock")

        // Reminder deduplication
        val LAST_MORNING_SENT_DAY = longPreferencesKey("last_morning_sent_day")
        val SENT_MILESTONES = stringSetPreferencesKey("sent_milestones")
    }

    val settingsFlow: Flow<UserSettings> = context.calmlyDataStore.data.map { p ->
        UserSettings(
            useDynamicColor = p[Keys.USE_DYNAMIC_COLOR] ?: true,
            pastelPaletteIndex = p[Keys.PASTEL_PALETTE] ?: 0,
            morningSummaryEnabled = p[Keys.MORNING_ENABLED] ?: true,
            morningHour = p[Keys.MORNING_HOUR] ?: 8,
            morningMinute = p[Keys.MORNING_MINUTE] ?: 0,
            milestoneRemindersEnabled = p[Keys.MILESTONES_ENABLED] ?: true,
            timerSoundUri = p[Keys.TIMER_SOUND_URI] ?: "",
            reminderSoundUri = p[Keys.REMINDER_SOUND_URI] ?: "",
            lockedAppPackages = p[Keys.LOCKED_PACKAGES] ?: emptySet(),
            strictLockDefaultOn = p[Keys.STRICT_LOCK_DEFAULT] ?: false,
        )
    }

    val todayOverrideFlow: Flow<TodaySelectionOverride> = context.calmlyDataStore.data.map { p ->
        TodaySelectionOverride(
            epochDay = p[Keys.OVERRIDE_DAY] ?: -1L,
            slot0TopicKey = p[Keys.OVERRIDE_SLOT_0] ?: "",
            slot1TopicKey = p[Keys.OVERRIDE_SLOT_1] ?: "",
        )
    }

    val activeFocusFlow: Flow<ActiveFocusState> = context.calmlyDataStore.data.map { p ->
        val running = p[Keys.FOCUS_RUNNING] ?: false
        val endMillis = p[Keys.FOCUS_END_MILLIS] ?: 0L
        ActiveFocusState(
            isRunning = running && endMillis > System.currentTimeMillis(),
            endTimeMillis = endMillis,
            startedAtMillis = p[Keys.FOCUS_START_MILLIS] ?: 0L,
            durationMinutes = p[Keys.FOCUS_DURATION_MIN] ?: 25,
            taskTitle = p[Keys.FOCUS_TASK_TITLE] ?: "",
            examId = p[Keys.FOCUS_EXAM_ID] ?: -1L,
            topicId = p[Keys.FOCUS_TOPIC_ID] ?: -1L,
            strictLockEnabled = p[Keys.FOCUS_STRICT_LOCK] ?: false,
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()
    suspend fun getActiveFocusOnce(): ActiveFocusState = activeFocusFlow.first()
    suspend fun getTodayOverrideOnce(): TodaySelectionOverride = todayOverrideFlow.first()

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.calmlyDataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setPastelPalette(index: Int) {
        context.calmlyDataStore.edit { it[Keys.PASTEL_PALETTE] = index }
    }

    suspend fun setMorningSummaryEnabled(enabled: Boolean) {
        context.calmlyDataStore.edit { it[Keys.MORNING_ENABLED] = enabled }
    }

    suspend fun setMorningTime(hour: Int, minute: Int) {
        context.calmlyDataStore.edit {
            it[Keys.MORNING_HOUR] = hour.coerceIn(0, 23)
            it[Keys.MORNING_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setMilestoneRemindersEnabled(enabled: Boolean) {
        context.calmlyDataStore.edit { it[Keys.MILESTONES_ENABLED] = enabled }
    }

    suspend fun setTimerSoundUri(uri: String) {
        context.calmlyDataStore.edit { it[Keys.TIMER_SOUND_URI] = uri }
    }

    suspend fun setReminderSoundUri(uri: String) {
        context.calmlyDataStore.edit { it[Keys.REMINDER_SOUND_URI] = uri }
    }

    suspend fun setLockedAppPackages(packages: Set<String>) {
        context.calmlyDataStore.edit { it[Keys.LOCKED_PACKAGES] = packages }
    }

    suspend fun setStrictLockDefault(enabled: Boolean) {
        context.calmlyDataStore.edit { it[Keys.STRICT_LOCK_DEFAULT] = enabled }
    }

    suspend fun setTodaySlotOverride(epochDay: Long, slotIndex: Int, taskKey: String) {
        context.calmlyDataStore.edit {
            if (it[Keys.OVERRIDE_DAY] != epochDay) {
                it[Keys.OVERRIDE_DAY] = epochDay
                it[Keys.OVERRIDE_SLOT_0] = ""
                it[Keys.OVERRIDE_SLOT_1] = ""
            }
            if (slotIndex == 0) {
                it[Keys.OVERRIDE_SLOT_0] = taskKey
            } else {
                it[Keys.OVERRIDE_SLOT_1] = taskKey
            }
        }
    }

    suspend fun saveActiveFocus(state: ActiveFocusState) {
        context.calmlyDataStore.edit {
            it[Keys.FOCUS_RUNNING] = state.isRunning
            it[Keys.FOCUS_END_MILLIS] = state.endTimeMillis
            it[Keys.FOCUS_START_MILLIS] = state.startedAtMillis
            it[Keys.FOCUS_DURATION_MIN] = state.durationMinutes
            it[Keys.FOCUS_TASK_TITLE] = state.taskTitle
            it[Keys.FOCUS_EXAM_ID] = state.examId
            it[Keys.FOCUS_TOPIC_ID] = state.topicId
            it[Keys.FOCUS_STRICT_LOCK] = state.strictLockEnabled
        }
    }

    suspend fun clearActiveFocus() {
        context.calmlyDataStore.edit {
            it[Keys.FOCUS_RUNNING] = false
            it[Keys.FOCUS_END_MILLIS] = 0L
            it[Keys.FOCUS_STRICT_LOCK] = false
        }
    }

    suspend fun getLastMorningSentDay(): Long =
        context.calmlyDataStore.data.first()[Keys.LAST_MORNING_SENT_DAY] ?: -1L

    suspend fun setLastMorningSentDay(epochDay: Long) {
        context.calmlyDataStore.edit { it[Keys.LAST_MORNING_SENT_DAY] = epochDay }
    }

    suspend fun getSentMilestones(): Set<String> =
        context.calmlyDataStore.data.first()[Keys.SENT_MILESTONES] ?: emptySet()

    suspend fun markMilestoneSent(key: String) {
        context.calmlyDataStore.edit {
            val current = it[Keys.SENT_MILESTONES] ?: emptySet()
            it[Keys.SENT_MILESTONES] = current + key
        }
    }
}
