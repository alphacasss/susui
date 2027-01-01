package id.zoldy.susui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.zoldy.susui.reminder.SusuiIntents
import id.zoldy.susui.ui.AppEvent
import id.zoldy.susui.ui.SusuiRoot
import id.zoldy.susui.ui.theme.SusuiTheme
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

class MainActivity : ComponentActivity() {
    private val viewModel: SusuiViewModel by viewModels { SusuiViewModel.factory(application as SusuiApplication) }
    private val eventChannel = Channel<AppEvent>(Channel.BUFFERED)
    private val events = eventChannel.receiveAsFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            SusuiTheme(themeMode = settings.themeMode, textScale = settings.textScale) {
                SusuiRoot(vm = viewModel, events = events)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-evaluated on every foreground so a missed/failed daily update check can retry
        // without waiting for the process to be killed and restarted.
        (application as SusuiApplication).onAppForegrounded()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(SusuiIntents.EXTRA_OPEN_ALARM, false)) {
            intent.removeExtra(SusuiIntents.EXTRA_OPEN_ALARM)
            eventChannel.trySend(AppEvent.OpenAlarm)
        }
        if (intent.getBooleanExtra(SusuiIntents.EXTRA_OPEN_RECORD, false)) {
            intent.removeExtra(SusuiIntents.EXTRA_OPEN_RECORD)
            eventChannel.trySend(AppEvent.OpenRecord)
        }
    }
}
