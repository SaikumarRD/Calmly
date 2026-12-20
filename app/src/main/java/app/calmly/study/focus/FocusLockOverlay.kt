package app.calmly.study.focus

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import app.calmly.study.MainActivity
import app.calmly.study.util.DateUtils

/**
 * Full-screen strict lock shield shown over blocked apps during an active focus session.
 * Intentionally provides NO early bypass button, while keeping Emergency/Phone access safe.
 */
class FocusLockOverlay(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var rootView: View? = null
    private var countdownView: TextView? = null
    private var taskView: TextView? = null

    val isShowing: Boolean get() = rootView != null

    fun showOrUpdate(taskTitle: String, remainingMillis: Long) {
        if (!PermissionHelper.hasOverlayPermission(context)) return

        if (rootView == null) {
            val view = buildOverlayView(taskTitle, remainingMillis)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT,
            )
            runCatching {
                windowManager.addView(view, params)
                rootView = view
            }
        } else {
            taskView?.text = taskTitle.ifBlank { "Stay with your calm session" }
            countdownView?.text = DateUtils.formatMillisShort(remainingMillis)
        }
    }

    fun hide() {
        val view = rootView ?: return
        runCatching { windowManager.removeView(view) }
        rootView = null
        countdownView = null
        taskView = null
    }

    private fun buildOverlayView(taskTitle: String, remainingMillis: Long): View {
        val density = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F4F1FF"))
            setPadding(dp(32), dp(48), dp(32), dp(48))
        }

        val badge = TextView(context).apply {
            text = "STRICT FOCUS LOCK"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#5B45C6"))
            letterSpacing = 0.08f
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E3DCFF"))
                cornerRadius = dp(20).toFloat()
            }
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }

        val heading = TextView(context).apply {
            text = "This app is resting\nuntil you finish"
            textSize = 26f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#23202E"))
            setPadding(0, dp(24), 0, dp(12))
        }

        val taskLabel = TextView(context).apply {
            text = taskTitle.ifBlank { "Stay with your calm session" }
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#57506B"))
            setPadding(dp(12), dp(4), dp(12), dp(24))
        }.also { taskView = it }

        val timerText = TextView(context).apply {
            text = DateUtils.formatMillisShort(remainingMillis)
            textSize = 52f
            gravity = Gravity.CENTER
            setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
            setTextColor(Color.parseColor("#5B45C6"))
            setPadding(0, 0, 0, dp(32))
        }.also { countdownView = it }

        val backButton = Button(context).apply {
            text = "Back to Calmly"
            isAllCaps = false
            textSize = 16f
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#6C56DA"))
                cornerRadius = dp(28).toFloat()
            }
            setPadding(dp(32), dp(14), dp(32), dp(14))
            setOnClickListener {
                hide()
                val intent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MainActivity.EXTRA_ROUTE, "focus")
                }
                context.startActivity(intent)
            }
        }

        val emergencyLink = TextView(context).apply {
            text = "Emergency dialer"
            textSize = 13f
            setTextColor(Color.parseColor("#7A728F"))
            setPadding(dp(16), dp(24), dp(16), dp(8))
            setOnClickListener {
                hide()
                val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                runCatching { context.startActivity(dialIntent) }
            }
        }

        container.addView(badge)
        container.addView(heading)
        container.addView(taskLabel)
        container.addView(timerText)
        container.addView(backButton)
        container.addView(emergencyLink)
        return container
    }
}
