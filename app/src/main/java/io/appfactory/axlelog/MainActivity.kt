package io.appfactory.axlelog

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.appfactory.axlelog.platform.AppLocaleManager
import io.appfactory.axlelog.ui.AppRoot

class MainActivity : ComponentActivity() {
    private var launchAction by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            launchAction = intent?.action
        }
        val container = (application as AxleLogApplication).appContainer
        setContent {
            AppRoot(
                launchAction = launchAction,
                onLaunchActionHandled = { launchAction = null },
                container = container,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchAction = intent.action
    }

    companion object {
        const val ACTION_LOG_FUEL = "io.appfactory.axlelog.action.LOG_FUEL"
        const val ACTION_LOG_SERVICE = "io.appfactory.axlelog.action.LOG_SERVICE"
        const val ACTION_WARNING_LIGHTS = "io.appfactory.axlelog.action.WARNING_LIGHTS"
    }
}
