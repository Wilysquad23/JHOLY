package com.jholy.app

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.audiofx.Visualizer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager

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
    private var viz: Visualizer? = null
    private var vizOk = false
    private var vizTried = false
    private var musicNow = false
    private var avgBass = 0f
    private var lastBeatAt = 0L
    private var lastDraw = 0L
    private val levels = IntArray(10)
    private val hold = IntArray(10)
    private val bandPeak = FloatArray(10) { 4f }
    private val prevBand = FloatArray(10)
    private var pendingBeat = false
    private var fluxAvg = 0f
    private var fluxVar = 0f
    private var drawQueued = false
    private var overlay: EqOverlay? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            try { Tracker.onBattery(this@BatteryMonitorService) } catch (e: Exception) { Crash.record(this@BatteryMonitorService, e) }
            sleepTick()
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

    private fun sleepTick() {
        val was = SleepGuard.active(this)
        SleepGuard.tick(this)
        if (was != SleepGuard.active(this)) { lastAt = 0L; startBeat(); update(true) }
    }

    private fun update(force: Boolean) {
        try {
            val now = SystemClock.elapsedRealtime()
            if (!force && now - lastAt < (if (SleepGuard.active(this)) 60_000 else 10_000)) return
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

    private fun draw() {
        if (cur == null) cur = ChargingHelper.read(this)
        jedukShown = true
        lastDraw = SystemClock.elapsedRealtime()
        nm().notify(NotificationHelper.ID, NotificationHelper.buildJeduk(this, cur, step, if (vizOk) hold else null))
        for (b in 0 until 10) hold[b] = levels[b]
    }

    @Volatile private var drawOk = false
    private val drawNow = Runnable { drawQueued = false; if (drawOk && musicNow && vizOk) draw() }

    /** Maksimal ~4 gambar per detik (batas laju notifikasi Android), tetapi dentuman langsung memicu gambar berikutnya. */
    private fun requestDraw() {
        if (!drawOk || !musicNow || !vizOk) return
        val wait = 200 - (SystemClock.elapsedRealtime() - lastDraw)
        if (wait <= 0) draw() else if (!drawQueued) { drawQueued = true; h.postDelayed(drawNow, wait) }
    }

    private fun overlayWanted(): Boolean = P.bool(this, "eqOverlay", false) && Settings.canDrawOverlays(this)

    private fun showOverlay() {
        if (overlay != null || !overlayWanted()) return
        try {
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, (resources.displayMetrics.density * 40f).toInt(),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT)
            lp.gravity = Gravity.BOTTOM
            val o = EqOverlay(this)
            wm.addView(o, lp)
            overlay = o
            Dbg.add(this, "overlay EQ tampil")
        } catch (e: Exception) { overlay = null; Dbg.add(this, "overlay gagal: " + e.message) }
    }

    private fun hideOverlay() {
        val o = overlay ?: return
        try { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(o) } catch (e: Exception) {}
        overlay = null
    }

    /**
     * Sinkron ke lagu. Tiap pita dinormalisasi ke puncaknya sendiri (AGC), jadi batang suara tinggi ikut bergerak.
     * Dentuman dideteksi dari lonjakan energi spektrum (spectral flux) dan notifikasi digambar tepat saat itu.
     */
    private fun onFft(fft: ByteArray) {
        try {
            if (!musicNow || fft.size < 64) return
            val edges = intArrayOf(1, 2, 4, 7, 12, 20, 35, 60, 100, 180, 350)
            val maxBin = fft.size / 2 - 1
            var flux = 0f
            var aB = 0f; var aM = 0f; var aT = 0f
            for (b in 0 until 10) {
                var sum = 0f; var cnt = 0
                var k = edges[b]
                while (k < edges[b + 1] && k <= maxBin) {
                    val re = fft[2 * k].toInt(); val im = fft[2 * k + 1].toInt()
                    sum += Math.sqrt((re * re + im * im).toDouble()).toFloat(); cnt++; k++
                }
                val m = if (cnt > 0) sum / cnt else 0f
                if (b < 4) aB += m / 4f else if (b < 7) aM += m / 3f else aT += m / 3f
                if (b < 7 && m > prevBand[b]) flux += m - prevBand[b]
                prevBand[b] = m
                bandPeak[b] = maxOf(bandPeak[b] * 0.99f, m, 3f)
                val ratio = (m / bandPeak[b]).coerceIn(0f, 1f)
                val nl = (Math.pow(ratio.toDouble(), 0.8) * 7.6).toInt().coerceIn(0, 7)
                levels[b] = if (nl >= levels[b]) nl else maxOf(nl, levels[b] - 1)
                VizBus.f[b] = ratio
                if (levels[b] > hold[b]) hold[b] = levels[b]
            }
            overlay?.setTarget(levels)
            if (AudioBrain.enabled(this)) AudioBrain.feed(this, aB, aM, aT)
            val now = SystemClock.elapsedRealtime()
            fluxAvg = if (fluxAvg == 0f) flux else fluxAvg * 0.9f + flux * 0.1f
            if (flux > fluxAvg * 1.5f + 2f && now - lastBeatAt > 170) {
                lastBeatAt = now; step++; VizBus.step = step; pendingBeat = true
            }
            if (pendingBeat) { pendingBeat = false; requestDraw() }
        } catch (ex: Exception) { Crash.record(this, ex) }
    }

    private fun startViz() {
        if (viz != null || vizTried) return
        vizTried = true
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Dbg.add(this, "viz: izin mikrofon belum diberikan, pakai ketukan tetap 280 ms"); return
        }
        try {
            val v = Visualizer(0)
            v.setEnabled(false)
            v.setCaptureSize(Visualizer.getCaptureSizeRange()[1])
            v.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(vis: Visualizer?, waveform: ByteArray?, samplingRate: Int) {}
                override fun onFftDataCapture(vis: Visualizer?, fft: ByteArray?, samplingRate: Int) { if (fft != null) onFft(fft) }
            }, Visualizer.getMaxCaptureRate(), false, true)
            v.setEnabled(true)
            viz = v; vizOk = true
            Dbg.add(this, "viz: aktif, jeduk ikut bass lagu")
        } catch (e: Exception) {
            viz = null; vizOk = false
            Dbg.add(this, "viz: gagal (" + e.javaClass.simpleName + ": " + e.message + "), pakai ketukan tetap 280 ms")
        }
    }

    private fun stopViz() {
        try { viz?.setEnabled(false); viz?.release() } catch (_: Exception) {}
        viz = null; vizOk = false; vizTried = false; fluxAvg = 0f; fluxVar = 0f; drawQueued = false; pendingBeat = false
        java.util.Arrays.fill(VizBus.f, 0f); java.util.Arrays.fill(bandPeak, 4f)
    }

    private val beat = object : Runnable {
        override fun run() {
            try {
                sleepTick()
                val sleeping = SleepGuard.active(this@BatteryMonitorService)
                val svc = this@BatteryMonitorService
                val on = jedukOn() && P.bool(svc, "notifOn", true) && !sleeping
                val ui = P.bool(svc, "uiVisible", false)
                val aud = AudioBrain.enabled(svc) && !sleeping
                val playing = musicOn()
                val music = on && playing
                val wantViz = playing && (on || ui || aud)
                musicNow = wantViz
                drawOk = music
                if (wantViz) {
                    startViz()
                    if (overlayWanted()) showOverlay() else hideOverlay()
                    if (!music) {
                        if (jedukShown) { jedukShown = false; update(true) }
                        h.postDelayed(this, 1000)
                        return
                    }
                    if (!vizOk) { step++; draw(); h.postDelayed(this, 280); return }
                    if (!jedukShown) draw()
                    h.postDelayed(this, 450)
                    return
                }
                hideOverlay()
                stopViz()
                AudioBrain.musicOff()
                if (jedukShown) { jedukShown = false; update(true) }
                if (on || ui || aud) h.postDelayed(this, 2000) else if (sleeping) h.postDelayed(this, 120_000)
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
            h.removeCallbacksAndMessages(null); stopViz(); hideOverlay(); AudioBrain.stop(this)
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
        sleepTick()
        if (AudioBrain.enabled(this) || VivoFx.hasAuto(this)) AudioBrain.start(this)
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
        h.removeCallbacksAndMessages(null); stopViz(); hideOverlay()
        if (registered) { try { unregisterReceiver(receiver) } catch (_: Exception) {}; registered = false }
        Dbg.add(this, "service onDestroy notifOn=" + P.bool(this, "notifOn", true))
        scheduleRestart(5000L)
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
