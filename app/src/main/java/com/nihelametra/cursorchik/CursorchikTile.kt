package com.nihelametra.cursorchik

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.nihelametra.cursorchik.service.ServiceSignals
import com.nihelametra.cursorchik.settings.SettingsRepository
import com.nihelametra.cursorchik.settings.SettingsState

class CursorchikTile : TileService() {

    override fun onTileAdded() {
        super.onTileAdded()

        requestListeningState(
            this,
            ComponentName(this, CursorchikTile::class.java)
        )
    }

    override fun onStartListening() {
        super.onStartListening()
        qsTile.state = if (SettingsState.triggersWereAdded.value && SettingsState.triggersWereAdded.value) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        qsTile.label = getString(R.string.app_name)
        qsTile.contentDescription = getString(R.string.app_name)
        qsTile.subtitle =
            if (SettingsState.triggersWereAdded.value && SettingsState.triggersWereAdded.value) getString(R.string.enabled) else getString(R.string.disabled)
        qsTile.updateTile()
    }


    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun startMainActivity() {
        val activityIntent = Intent(this.applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent: PendingIntent? = PendingIntent.getActivity(
            this.applicationContext, 0, activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(pendingIntent!!)
        } else {
            startActivityAndCollapse(activityIntent)
        }
    }

    override fun onClick() {
        super.onClick()

        if (!ServiceSignals.serviceEnabled.value) {
            startMainActivity()
        } else {
            SettingsRepository.setTriggersEnabled(this@CursorchikTile, !SettingsState.triggersWereAdded.value)
            qsTile.state = if (SettingsState.triggersWereAdded.value && SettingsState.triggersWereAdded.value) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            qsTile.subtitle = if (SettingsState.triggersWereAdded.value && SettingsState.triggersWereAdded.value) getString(R.string.enabled) else getString(R.string.disabled)
            qsTile.updateTile()
        }
    }
}
