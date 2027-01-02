package id.zoldy.susui.tile

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import id.zoldy.susui.R
import id.zoldy.susui.SusuiApplication
import id.zoldy.susui.data.Side
import id.zoldy.susui.reminder.ReminderIntents
import id.zoldy.susui.reminder.TimerActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Quick Settings tile: one tap starts the feeding timer with the suggested side, or finishes and
 * saves the running session. Works on the lock screen shade without opening the app.
 */
class TimerTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val app = applicationContext as? SusuiApplication ?: return
        val active = app.container.settings.state.value.activeFeedStart != null
        val action = if (active) ReminderIntents.ACTION_TIMER_FINISH else ReminderIntents.ACTION_TIMER_START
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { TimerActions.handle(app, action) }
            runCatching { requestUpdate(app) }
        }
    }

    private fun refreshTile() {
        val app = applicationContext as? SusuiApplication ?: return
        val tile = qsTile ?: return
        val snapshot = app.container.settings.state.value
        val start = snapshot.activeFeedStart
        tile.state = if (start != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.icon = Icon.createWithResource(this, R.drawable.ic_tile_timer)
        tile.label = getString(R.string.tile_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (start != null) {
                val side = if (snapshot.activeFeedBoth) Side.BOTH else (snapshot.activeFeedSide ?: Side.LEFT)
                "Selesai · ${side.label}"
            } else {
                "Mulai timer"
            }
        }
        tile.updateTile()
    }

    companion object {
        /** Asks the system to re-read the tile label/state after the timer changed. */
        fun requestUpdate(context: Context) {
            runCatching {
                requestListeningState(context, ComponentName(context, TimerTileService::class.java))
            }
        }
    }
}
