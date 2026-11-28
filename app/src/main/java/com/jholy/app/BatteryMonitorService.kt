package com.jholy.app

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock

/**
 * Pemantau baterai. Bangun saat sistem mengirim ACTION_BATTERY_CHANGED atau tombol notifikasi ditekan.
 * Polling ringan (2 detik) hanya berjalan kalau Mode Jeduk ON; saat musik aktif, notifikasi diperbarui tiap 280 ms.
 */
class BatteryMonitorService : Service() {
    companion object {
        const val ACT_TOGGLE = "com.jholy2.app.TOGGLE_SAVER"
        const val ACT_STOP = "com.jholy2.app.STOP"
        const val ACT_REPOST = "com.jholy2.app.REPOST"
        const val ACT_RESTART = "com.jholy2.app.RESTART"
    }

    private val h = Handler(Looper.getMainLooper())
    private var registered = false
    private var lastSig = ""
    private var lastAt = 0L
    private var lastPct = -1
    private var lastSaver = false
    private var cur: BatteryInfo? = null
    private var jedukShown = false
    private var step = 0

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            try { Tracker.onBattery(this@BatteryMonitorService) } catch (e: Exception) { Crash.record(this@BatteryMonitorService, e) }
            update(false)
        }
    }

    private fun nm() = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

    private fun musicOn(): Boolean = try {
        (getSystemService(AUDIO_SERVICE) as AudioManager).isMusicActive
    } catch (e: Exception) { false }

    private fun jedukOn(): Boolean = P.bool(this, "jeduk", true)

    /** Sisa waktu diperhalus: 80/20 normal, 95/5 saat musik, supaya angka tidak loncat-loncat. */
    private fun readInfo(music: Boolean): BatteryInfo? {
        val i = ChargingHelper.read(this) ?: return null
        if (i.remainingHours < 0f) { P.putFloat(this, "smH", -1f); return i }
        val old = P.float(this, "smH", -1f)
        val a = if (music) 0.05f else 0.2f
        val v = if (old < 0f) i.remainingHours else old * (1f - a) + i.remainingHours * a
        P.putFloat(this, "smH", v)
        return i.copy(remainingHours = v)
    }

    private fun update(force: Boolean) {
        try {
            val now = SystemClock.elapsedRealtime()
            if (!force && now - lastAt < 10_000) return
            val music = musicOn()
            val info = readInfo(music)
            cur = info
            if (jedukShown) return
            val sig = NotificationHelper.signature(this, info)
            val saver = P.bool(this, "modeOn", false)
            val pct = info?.percent ?: -1
            if (!force) {
                if (sig == lastSig) return
                if (music && pct == lastPct && saver == lastSaver && now - lastAt < 120_000) return
            }
            lastSig = sig; lastAt = now; lastPct = pct; lastSaver = saver
            nm().notify(NotificationHelper.ID, NotificationHelper.build(this, info))
        } catch (e: Exception) { Crash.record(this, e) }
    }

    private val beat = object : Runnable {
        override fun run() {
            try {
                val on = jedukOn() && P.bool(this@BatteryMonitorService, "notifOn", true)
                if (on && musicOn()) {
                    if (cur == null) cur = ChargingHelper.read(this@BatteryMonitorService)
                    jedukShown = true
                    step++
                    nm().notify(NotificationHelper.ID, NotificationHelper.buildJeduk(this@BatteryMonitorService, cur, step))
                    h.postDelayed(this, 280)
                    return
                }
                if (jedukShown) { jedukShown = false; update(true) }
                if (on) h.postDelayed(this, 2000)
            } catch (e: Exception) {
                Crash.record(this@BatteryMonitorService, e)
                h.postDelayed(this, 2000)
            }
        }
    }

    private fun startBeat() {
        h.removeCallbacks(beat)
        h.post(beat)
    }

    private fun goForeground(): Boolean {
        return try {
            val info = readInfo(false)
            cur = info
            lastSig = NotificationHelper.signature(this, info); lastAt = SystemClock.elapsedRealtime()
            lastPct = info?.percent ?: -1; lastSaver = P.bool(this, "modeOn", false)
            val n = NotificationHelper.build(this, info)
            if (Build.VERSION.SDK_INT >= 34)
                startForeground(NotificationHelper.ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else startForeground(NotificationHelper.ID, n)
            true
        } catch (e: Exception) { Crash.record(this, e); Dbg.add(this, "goForeground gagal: " + e.message); false }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val act = intent?.action
        Dbg.add(this, "service start act=" + act + " flags=" + flags)
        if (act == ACT_STOP) {
            P.putBool(this, "notifOn", false)
            h.removeCallbacksAndMessages(null)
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
        startBeat()
        return START_STICKY
    }

    /** Aplikasi di-swipe dari Recent Apps: jadwalkan hidup lagi 5 detik kemudian. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        Dbg.add(this, "onTaskRemoved (di-swipe)")
        scheduleRestart(5000L)
        super.onTaskRemoved(rootIntent)
    }

    private fun scheduleRestart(ms: Long) {
        try {
            if (!P.bool(this, "notifOn", true)) return
            val am = getSystemService(ALARM_SERVICE) as AlarmManager
            val pi = PendingIntent.getBroadcast(this, 9,
                Intent(this, BootReceiver::class.java).setAction(ACT_RESTART),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + ms, pi)
        } catch (e: Exception) { Crash.record(this, e) }
    }

    override fun onDestroy() {
        h.removeCallbacksAndMessages(null)
        if (registered) { try { unregisterReceiver(receiver) } catch (_: Exception) {}; registered = false }
        Dbg.add(this, "service onDestroy notifOn=" + P.bool(this, "notifOn", true))
        scheduleRestart(5000L)
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
