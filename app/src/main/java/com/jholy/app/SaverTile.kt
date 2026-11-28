package com.jholy.app

import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Tile Quick Settings: ketuk untuk Mode Hemat ON/OFF tanpa membuka aplikasi. */
class SaverTile : TileService() {
    override fun onStartListening() { paint() }

    override fun onClick() {
        val on = !P.bool(this, "modeOn", false)
        P.putBool(this, "modeOn", on)
        try { ModeManager.apply(this, on, P.int(this, "mode", 0)) } catch (e: Exception) { Crash.record(this, e) }
        try {
            if (P.bool(this, "notifOn", true))
                startForegroundService(Intent(this, BatteryMonitorService::class.java).setAction(BatteryMonitorService.ACT_REPOST))
        } catch (e: Exception) { Crash.record(this, e) }
        Dbg.add(this, "tile: mode hemat " + (if (on) "ON" else "OFF"))
        paint()
    }

    private fun paint() {
        val t = qsTile ?: return
        val on = P.bool(this, "modeOn", false)
        t.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        t.label = "Mode Hemat"
        t.updateTile()
    }
}
