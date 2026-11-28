package com.jholy.app

import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock

/**
 * Hemat baterai: tanpa timer, polling, atau wakelock.
 * Bangun hanya saat sistem mengirim ACTION_BATTERY_CHANGED atau saat tombol notifikasi ditekan.
 */
class BatteryMonitorService : Service() {
    companion object {
        const val ACT_TOGGLE = "com.jholy2.app.TOGGLE_SAVER"
        const val ACT_STOP = "com.jholy2.app.STOP"
        const val ACT_REPOST = "com.jholy2.app.REPOST"
    }

    private var registered = false
    private var lastSig = ""
    private var lastAt = 0L

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            try { Tracker.onBattery(this@BatteryMonitorService) } catch (e: Exception) { Crash.record(this@BatteryMonitorService, e) }
            update(false)
        }
    }

    private fun update(force: Boolean) {
        try {
            val now = SystemClock.elapsedRealtime()
            if (!force && now - lastAt < 10_000) return
            val info = ChargingHelper.read(this)
            val sig = NotificationHelper.signature(this, info)
            if (!force && sig == lastSig) return
            lastSig = sig; lastAt = now
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NotificationHelper.ID, NotificationHelper.build(this, info))
        } catch (e: Exception) { Crash.record(this, e) }
    }

    private fun goForeground(): Boolean {
        return try {
            val info = ChargingHelper.read(this)
            lastSig = NotificationHelper.signature(this, info); lastAt = SystemClock.elapsedRealtime()
            val n = NotificationHelper.build(this, info)
            if (Build.VERSION.SDK_INT >= 34)
                startForeground(NotificationHelper.ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else startForeground(NotificationHelper.ID, n)
            true
        } catch (e: Exception) { Crash.record(this, e); false }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val act = intent?.action
        if (act == ACT_STOP) {
            P.putBool(this, "notifOn", false)
            stopForeground(STOP_FOREGROUND_REMOVE); stopSelf()
            return START_NOT_STICKY
        }
        if (act == ACT_TOGGLE) {
            val on = !P.bool(this, "modeOn", false)
            P.putBool(this, "modeOn", on)
            try { ModeManager.apply(this, on, P.int(this, "mode", 0)) } catch (e: Exception) { Crash.record(this, e) }
        }
        if (!goForeground()) { stopSelf(); return START_NOT_STICKY }
        if (!registered) {
            val f = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, f, Context.RECEIVER_NOT_EXPORTED)
            else registerReceiver(receiver, f)
            registered = true
        }
        if (act == ACT_TOGGLE || act == ACT_REPOST) update(true)
        return START_STICKY
    }

    override fun onDestroy() {
        if (registered) { try { unregisterReceiver(receiver) } catch (_: Exception) {}; registered = false }
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
