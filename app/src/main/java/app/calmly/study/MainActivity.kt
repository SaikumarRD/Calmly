package app.calmly.study

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.calmly.study.data.prefs.UserSettings
import app.calmly.study.ui.navigation.CalmlyNavHost
import app.calmly.study.ui.theme.CalmlyTheme

class MainActivity : ComponentActivity() {

    private var pendingRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingRoute = intent?.getStringExtra(EXTRA_ROUTE)

        val app = application as CalmlyApp
        setContent {
            val settings by app.prefs.settingsFlow.collectAsStateWithLifecycle(
                initialValue = UserSettings(),
            )
            CalmlyTheme(
                useDynamicColor = settings.useDynamicColor,
                pastelPaletteIndex = settings.pastelPaletteIndex,
            ) {
                CalmlyNavHost(
                    app = app,
                    requestedRoute = pendingRoute,
                    onRouteConsumed = { pendingRoute = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingRoute = intent.getStringExtra(EXTRA_ROUTE)
    }

    companion object {
        const val EXTRA_ROUTE = "app.calmly.study.extra.ROUTE"
    }
}
