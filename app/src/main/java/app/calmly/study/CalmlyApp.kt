package app.calmly.study

import android.app.Application
import app.calmly.study.data.db.CalmlyDatabase
import app.calmly.study.data.prefs.CalmlyPreferences
import app.calmly.study.data.repository.StudyRepository
import app.calmly.study.notifications.NotificationChannels
import app.calmly.study.notifications.ReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CalmlyApp : Application() {

    lateinit var database: CalmlyDatabase
        private set
    lateinit var prefs: CalmlyPreferences
        private set
    lateinit var repository: StudyRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = CalmlyDatabase.getInstance(this)
        prefs = CalmlyPreferences(this)
        repository = StudyRepository(this, database, prefs)

        // Create notification channels using saved custom sound preferences
        appScope.launch {
            val settings = prefs.getSettingsOnce()
            NotificationChannels.ensureBaseChannels(
                context = this@CalmlyApp,
                timerSoundUri = settings.timerSoundUri,
                reminderSoundUri = settings.reminderSoundUri,
            )
        }

        // Schedule quiet periodic morning & milestone reminders (no permission popup on launch)
        ReminderWorker.schedule(this)
    }
}
