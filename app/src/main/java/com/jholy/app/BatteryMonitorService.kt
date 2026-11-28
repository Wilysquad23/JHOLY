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
 * Hemat baterai: TIDAK pakai timer/polling/wakelock.
 * Service hanya bangun saat sistem mengirim ACTION_BATTERY_CHANGED,
 * lalu update notifikasi jika teksnya berubah (maks 1x per 10 detik).
 */
class BatteryMonitorService : Service() {
    private var registered = false
    private var lastText = ""
    private var lastAt = 0L

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            try { Tracker.onBattery(this@BatteryMonitorService) } catch (_: Exception) {}
            update()
        }
    }

    private fun update() {
        try {
            val now = SystemClock.elapsedRealtime()
            if (now - lastAt < 10_000) return
            val info = ChargingHelper.read(this)
            val t = NotificationHelper.text(info)
            if (t == lastText) return
            lastText = t; lastAt = now
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NotificationHelper.ID, NotificationHelper.build(this, info))
        } catch (_: Exception) {}
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            val info = ChargingHelper.read(this)
            lastText = NotificationHelper.text(info); lastAt = SystemClock.elapsedRealtime()
            val n = NotificationHelper.build(this, info)
            if (Build.VERSION.SDK_INT >= 34)
                startForeground(NotificationHelper.ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else startForeground(NotificationHelper.ID, n)
        } catch (e: Exception) { stopSelf(); return START_NOT_STICKY }
        if (!registered) {
            val f = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, f, Context.RECEIVER_NOT_EXPORTED)
            else registerReceiver(receiver, f)
            registered = true
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (registered) { try { unregisterReceiver(receiver) } catch (_: Exception) {}; registered = false }
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
