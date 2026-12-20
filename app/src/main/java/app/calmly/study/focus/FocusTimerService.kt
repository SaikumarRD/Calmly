package app.calmly.study.focus

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.calmly.study.CalmlyApp
import app.calmly.study.R
import app.calmly.study.data.prefs.ActiveFocusState
import app.calmly.study.notifications.CalmlyNotifier
import app.calmly.study.notifications.NotificationChannels
import app.calmly.study.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FocusTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tickJob: Job? = null
    private lateinit var overlay: FocusLockOverlay

    override fun onCreate() {
        super.onCreate()
        overlay = FocusLockOverlay(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val durationMin = intent.getIntExtra(EXTRA_DURATION_MIN, 25).coerceAtLeast(1)
                val taskTitle = intent.getStringExtra(EXTRA_TASK_TITLE).orEmpty()
                val examId = intent.getLongExtra(EXTRA_EXAM_ID, -1L)
                val topicId = intent.getLongExtra(EXTRA_TOPIC_ID, -1L)
                val strictLock = intent.getBooleanExtra(EXTRA_STRICT_LOCK, false)

                val now = System.currentTimeMillis()
                val end = now + durationMin * 60_000L
                val state = ActiveFocusState(
                    isRunning = true,
                    endTimeMillis = end,
                    startedAtMillis = now,
                    durationMinutes = durationMin,
                    taskTitle = taskTitle,
                    examId = examId,
                    topicId = topicId,
                    strictLockEnabled = strictLock,
                )
                startForeground(NOTIF_ID, buildOngoingNotification(state, durationMin * 60_000L))
                serviceScope.launch {
                    (application as CalmlyApp).prefs.saveActiveFocus(state)
                    startLoop(state)
                }
            }

            ACTION_STOP_NO_LOCK -> {
                serviceScope.launch {
                    val app = application as CalmlyApp
                    val current = app.prefs.getActiveFocusOnce()
                    if (current.isRunning && current.strictLockEnabled) {
                        // Strict Lock ignores early cancellation requests.
                        return@launch
                    }
                    app.prefs.clearActiveFocus()
                    mainHandler.post { overlay.hide() }
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }

            else -> {
                // Service restarted by system: resume if a session is still active
                serviceScope.launch {
                    val state = (application as CalmlyApp).prefs.getActiveFocusOnce()
                    if (state.isRunning) {
                        val remaining = state.endTimeMillis - System.currentTimeMillis()
                        startForeground(NOTIF_ID, buildOngoingNotification(state, remaining))
                        startLoop(state)
                    } else {
                        stopSelf()
                    }
                }
            }
        }
        return START_STICKY
    }

    private fun startLoop(state: ActiveFocusState) {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            val app = application as CalmlyApp
            val settings = app.prefs.getSettingsOnce()
            val blockedPackages = settings.lockedAppPackages
            val enforceLock = state.strictLockEnabled &&
                blockedPackages.isNotEmpty() &&
                PermissionHelper.hasStrictLockPermissions(this@FocusTimerService)

            var lastNotifSecond = -1L
            while (isActive) {
                val remaining = state.endTimeMillis - System.currentTimeMillis()
                if (remaining <= 0L) {
                    onSessionCompleted(app, state)
                    break
                }

                // Update ongoing notification once per second
                val sec = remaining / 1000L
                if (sec != lastNotifSecond) {
                    lastNotifSecond = sec
                    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                    manager.notify(NOTIF_ID, buildOngoingNotification(state, remaining))
                }

                // Poll foreground app for Strict Lock
                if (enforceLock) {
                    val fgPkg = AppBlockMonitor.getForegroundPackage(this@FocusTimerService)
                    val shouldBlock = fgPkg != null &&
                        fgPkg in blockedPackages &&
                        !AppBlockMonitor.isSafeSystemApp(this@FocusTimerService, fgPkg)
                    mainHandler.post {
                        if (shouldBlock) {
                            overlay.showOrUpdate(state.taskTitle, remaining)
                        } else if (overlay.isShowing && fgPkg == packageName) {
                            overlay.hide()
                        }
                    }
                }

                delay(750L)
            }
        }
    }

    private suspend fun onSessionCompleted(app: CalmlyApp, state: ActiveFocusState) {
        val completedAt = System.currentTimeMillis()
        app.prefs.clearActiveFocus()
        app.repository.logFocusSession(
            examId = state.examId.takeIf { it > 0L },
            topicId = state.topicId.takeIf { it > 0L },
            taskTitle = state.taskTitle,
            durationMinutes = state.durationMinutes,
            startedAtMillis = state.startedAtMillis,
            completedAtMillis = completedAt,
            usedStrictLock = state.strictLockEnabled,
        )
        val settings = app.prefs.getSettingsOnce()
        CalmlyNotifier.showTimerDone(
            context = this@FocusTimerService,
            taskTitle = state.taskTitle,
            durationMinutes = state.durationMinutes,
            soundUri = settings.timerSoundUri,
        )
        mainHandler.post { overlay.hide() }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildOngoingNotification(state: ActiveFocusState, remainingMillis: Long) =
        NotificationCompat.Builder(this, NotificationChannels.CHANNEL_TIMER_RUNNING)
            .setSmallIcon(R.drawable.ic_stat_calmly)
            .setContentTitle(
                buildString {
                    append(DateUtils.formatMillisShort(remainingMillis))
                    if (state.strictLockEnabled) append(" · Locked")
                },
            )
            .setContentText(state.taskTitle.ifBlank { "Calm focus session" })
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(CalmlyNotifier.launchIntent(this, "focus"))
            .build()

    override fun onDestroy() {
        tickJob?.cancel()
        mainHandler.post { overlay.hide() }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIF_ID = 1001
        const val ACTION_START = "app.calmly.study.action.START_FOCUS"
        const val ACTION_STOP_NO_LOCK = "app.calmly.study.action.STOP_FOCUS"
        const val EXTRA_DURATION_MIN = "extra_duration_min"
        const val EXTRA_TASK_TITLE = "extra_task_title"
        const val EXTRA_EXAM_ID = "extra_exam_id"
        const val EXTRA_TOPIC_ID = "extra_topic_id"
        const val EXTRA_STRICT_LOCK = "extra_strict_lock"

        fun start(
            context: Context,
            durationMinutes: Int,
            taskTitle: String,
            examId: Long?,
            topicId: Long?,
            strictLock: Boolean,
        ) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_DURATION_MIN, durationMinutes)
                putExtra(EXTRA_TASK_TITLE, taskTitle)
                putExtra(EXTRA_EXAM_ID, examId ?: -1L)
                putExtra(EXTRA_TOPIC_ID, topicId ?: -1L)
                putExtra(EXTRA_STRICT_LOCK, strictLock)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopIfUnlocked(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_STOP_NO_LOCK
            }
            context.startService(intent)
        }
    }
}
