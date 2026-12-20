package app.calmly.study.focus

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

data class InstalledAppItem(
    val packageName: String,
    val label: String,
)

object AppBlockMonitor {

    // Always allow Calmly, Phone/Emergency, Alarms, and System UI so users are never stranded.
    private val SAFETY_WHITELIST_SUBSTRINGS = listOf(
        "dialer",
        "telecom",
        "phone",
        "emergency",
        "incallui",
        "deskclock",
        "clock",
        "alarm",
        "systemui",
        "permissioncontroller",
    )

    fun getForegroundPackage(context: Context): String? {
        if (!PermissionHelper.hasUsageStatsPermission(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return null

        val end = System.currentTimeMillis()
        val start = end - 10_000L
        val events = runCatching { usm.queryEvents(start, end) }.getOrNull() ?: return null

        var lastPackage: String? = null
        var lastTimestamp = 0L
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isResume = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                @Suppress("DEPRECATION")
                (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
            if (isResume && event.timeStamp >= lastTimestamp && !event.packageName.isNullOrBlank()) {
                lastTimestamp = event.timeStamp
                lastPackage = event.packageName
            }
        }
        return lastPackage
    }

    fun isSafeSystemApp(context: Context, packageName: String): Boolean {
        if (packageName == context.packageName) return true
        val lower = packageName.lowercase()
        return SAFETY_WHITELIST_SUBSTRINGS.any { lower.contains(it) }
    }

    fun listBlockableApps(context: Context): List<InstalledAppItem> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        val seen = mutableSetOf<String>()
        return resolved.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (!seen.add(pkg)) return@mapNotNull null
            if (isSafeSystemApp(context, pkg)) return@mapNotNull null
            val label = info.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
            InstalledAppItem(packageName = pkg, label = label)
        }.sortedBy { it.label.lowercase() }
    }
}
