package app.calmly.study.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import kotlin.math.abs

object NotificationChannels {
    const val CHANNEL_TIMER_RUNNING = "calmly_timer_running"
    private const val PREFIX_TIMER_DONE = "calmly_timer_done_"
    private const val PREFIX_REMINDERS = "calmly_reminders_"

    fun timerDoneChannelId(soundUri: String): String =
        PREFIX_TIMER_DONE + soundKey(soundUri)

    fun remindersChannelId(soundUri: String): String =
        PREFIX_REMINDERS + soundKey(soundUri)

    private fun soundKey(soundUri: String): String =
        if (soundUri.isBlank()) "default" else abs(soundUri.hashCode()).toString(36)

    fun ensureBaseChannels(context: Context, timerSoundUri: String, reminderSoundUri: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Ongoing silent channel for running focus timer
        val running = NotificationChannel(
            CHANNEL_TIMER_RUNNING,
            "Active Focus Timer",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Shows the live countdown while you focus."
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(running)

        ensureTimerDoneChannel(context, timerSoundUri)
        ensureRemindersChannel(context, reminderSoundUri)
    }

    fun ensureTimerDoneChannel(context: Context, soundUri: String): String {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = timerDoneChannelId(soundUri)
        val uri = resolveSoundUri(soundUri, RingtoneManager.TYPE_NOTIFICATION)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            channelId,
            "Focus Timer Complete",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Gentle alert when your focus session finishes."
            enableVibration(true)
            if (uri != null) {
                setSound(uri, audioAttributes)
            }
        }
        manager.createNotificationChannel(channel)
        return channelId
    }

    fun ensureRemindersChannel(context: Context, soundUri: String): String {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = remindersChannelId(soundUri)
        val uri = resolveSoundUri(soundUri, RingtoneManager.TYPE_NOTIFICATION)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            channelId,
            "Morning & Exam Reminders",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Optional morning summary and 7d / 3d / 1d exam nudges."
            enableVibration(false)
            if (uri != null) {
                setSound(uri, audioAttributes)
            }
        }
        manager.createNotificationChannel(channel)
        return channelId
    }

    fun resolveSoundUri(raw: String, fallbackType: Int): Uri? {
        return when {
            raw == "silent" -> null
            raw.isBlank() -> RingtoneManager.getDefaultUri(fallbackType)
            else -> runCatching { Uri.parse(raw) }.getOrNull()
                ?: RingtoneManager.getDefaultUri(fallbackType)
        }
    }

    fun getSoundDisplayName(context: Context, rawUri: String): String {
        return when {
            rawUri == "silent" -> "Silent"
            rawUri.isBlank() -> "Default gentle chime"
            else -> runCatching {
                val uri = Uri.parse(rawUri)
                RingtoneManager.getRingtone(context, uri)?.getTitle(context)
            }.getOrNull().takeUnless { it.isNullOrBlank() } ?: "Custom sound"
        }
    }
}
