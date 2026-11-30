package com.jholy.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent

/** Menerima pengumuman sesi audio dari pemutar musik (cara resmi aplikasi equalizer bekerja). */
class EffectReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { AudioBrain.onSessionIntent(c, i) }
}

/**
 * Audio Cerdas (dipelajari dari jholy-audio-plugin): EQ otomatis menurut perangkat keluaran (TWS / kabel / speaker)
 * dan genre yang dikenali dari spektrum musik, plus belajar selera dan timer tidur musik.
 *
 * PENTING: Android modern mengabaikan efek pada sesi global (0). EQ hanya mengubah suara kalau dipasang pada sesi audio
 * milik pemutar. Sesi didapat dari (1) pengumuman pemutar (OPEN_AUDIO_EFFECT_CONTROL_SESSION) dan (2) pemantauan pemutaran.
 */
object AudioBrain {
    const val TWS = 0; const val WIRED = 1; const val SPEAKER = 2; const val UNK = 3
    const val G_BASS = 0; const val G_VOCAL = 1; const val G_BAL = 2; const val G_SLEEPY = 3; const val G_UNK = 4
    val DEV = arrayOf("TWS / Bluetooth", "Kabel / Type-C", "Speaker HP", "Perangkat ?")
    val GEN = arrayOf("Bass", "Vokal", "Seimbang", "Santai", "belum terdeteksi")
    val HZ = arrayOf("60 Hz", "230 Hz", "910 Hz", "3,6 kHz", "14 kHz")

    class Preset(val name: String, val b: IntArray, val bass: Int)
    private val TWS_ALL = Preset("TWS All-Rounder", intArrayOf(3, 1, 0, 2, 3), 0)
    private val TWS_BASS = Preset("TWS Bass", intArrayOf(5, 2, -1, 1, 3), 300)
    private val WIRED_ALL = Preset("Kabel All-Rounder", intArrayOf(5, 2, 0, 2, 3), 400)
    private val BASS = Preset("Bass / Dangdut / DJ", intArrayOf(6, 2, -1, 1, 3), 500)
    private val VOCAL = Preset("Vokal / Podcast", intArrayOf(0, 1, 2, 3, 2), 0)
    private val SLEEP = Preset("Santai / Tidur", intArrayOf(-1, 1, 1, -1, -4), 0)
    private val SPK = Preset("Speaker Musik Enak", intArrayOf(-2, 2, 2, 3, 1), 0)
    private val SPK_BASS = Preset("Speaker Bass Aman", intArrayOf(-1, 2, 1, 3, 1), 0)
    private val SPK_VOC = Preset("Speaker Vokal Jelas", intArrayOf(-2, 1, 3, 4, 2), 0)

    private class Fx(val eq: Equalizer, val bb: BassBoost?)

    @Volatile var dev = UNK
    @Volatile var genre = G_UNK
    @Volatile var manual: IntArray? = null
    private var started = false
    private var app: Context? = null
    private val fx = HashMap<Int, Fx>()
    private val who = HashMap<Int, String>()
    private var globalState = "belum dicoba"
    private var reflectState = "belum dicoba"
    private var lastLog = ""
    private val votes = IntArray(5)
    private var nVotes = 0
    private var lastVote = 0L
    private var lastSwitch = 0L

    private val cb = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>?) { devChanged() }
        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>?) { devChanged() }
    }

    private val rx = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) { onSessionIntent(c, i) }
    }

    private val pb = object : AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
            val a = app ?: return
            if (configs == null) return
            for (cfg in configs) {
                try {
                    val m = cfg.javaClass.getMethod("getClientAudioSessionId")
                    val sid = m.invoke(cfg) as Int
                    if (reflectState != "ok") { reflectState = "ok"; Dbg.add(a, "audio: baca sesi pemutaran OK (sid=" + sid + ")") }
                    if (sid > 0 && !fx.containsKey(sid)) openSession(a, sid, "pemutar", "pantau")
                } catch (e: Throwable) {
                    if (reflectState == "belum dicoba") { reflectState = "ditolak"; Dbg.add(a, "audio: baca sesi pemutaran ditolak sistem (" + e.javaClass.simpleName + ")") }
                    return
                }
            }
        }
    }

    private fun devChanged() { try { app?.let { dev = detect(it); refresh(it) } } catch (_: Exception) {} }

    fun enabled(c: Context) = P.bool(c, "audioOn", false)

    fun onSessionIntent(c: Context, i: Intent) {
        try {
            if (!enabled(c)) return
            val sid = i.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, -1)
            val pkg = i.getStringExtra(AudioEffect.EXTRA_PACKAGE_NAME) ?: "?"
            if (sid <= 0) return
            if (i.action == AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION) {
                if (!started) start(c)
                openSession(c.applicationContext, sid, pkg, "pengumuman")
            } else if (i.action == AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION) closeSession(c.applicationContext, sid)
        } catch (e: Exception) { Crash.record(c, e) }
    }

    fun detect(c: Context): Int {
        return try {
            val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            var bt = false; var wired = false; var spk = false
            for (d in am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                when (d.type) {
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER -> bt = true
                    AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> wired = true
                    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> spk = true
                }
            }
            if (bt) TWS else if (wired) WIRED else if (spk) SPEAKER else UNK
        } catch (_: Exception) { UNK }
    }

    fun start(c: Context) {
        if (started) return
        try {
            val a = c.applicationContext
            app = a
            started = true
            val am = a.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val hd = Handler(Looper.getMainLooper())
            am.registerAudioDeviceCallback(cb, hd)
            try { am.registerAudioPlaybackCallback(pb, hd) } catch (_: Exception) {}
            val f = IntentFilter().apply {
                addAction(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
                addAction(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
            }
            if (Build.VERSION.SDK_INT >= 33) a.registerReceiver(rx, f, Context.RECEIVER_EXPORTED) else a.registerReceiver(rx, f)
            dev = detect(a)
            refresh(a)
        } catch (e: Exception) { Crash.record(c, e) }
    }

    fun stop(c: Context) {
        val a = c.applicationContext
        try {
            val am = a.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.unregisterAudioDeviceCallback(cb)
            am.unregisterAudioPlaybackCallback(pb)
        } catch (_: Exception) {}
        try { a.unregisterReceiver(rx) } catch (_: Exception) {}
        started = false
        release()
        P.putStr(a, "audioStatus", "")
    }

    @Synchronized private fun release() {
        for (e in fx.values) { try { e.eq.release() } catch (_: Exception) {}; try { e.bb?.release() } catch (_: Exception) {} }
        fx.clear(); who.clear()
    }

    fun base(d: Int, g: Int): Preset {
        if (g == G_SLEEPY) return SLEEP
        if (d == SPEAKER) return when (g) { G_BASS -> SPK_BASS; G_VOCAL -> SPK_VOC; else -> SPK }
        val b = if (d == WIRED) WIRED_ALL else TWS_ALL
        return when (g) { G_BASS -> if (d == TWS) TWS_BASS else BASS; G_VOCAL -> VOCAL; else -> b }
    }

    private fun key(d: Int, g: Int) = "" + d + "_" + (if (g == G_UNK) G_BAL else g)

    private fun off(c: Context, d: Int, g: Int): FloatArray {
        val p = P.str(c, "aoff_" + key(d, g), "").split(",")
        if (p.size != 5) return FloatArray(5)
        return try { FloatArray(5) { p[it].toFloat() } } catch (_: Exception) { FloatArray(5) }
    }

    fun tasteCount(c: Context) = P.int(c, "acnt_" + key(dev, genre), 0)

    fun currentBands(c: Context): IntArray {
        manual?.let { return it }
        val b = base(dev, genre).b; val o = off(c, dev, genre)
        return IntArray(5) { (b[it] + Math.round(o[it])).coerceIn(-6, 6) }
    }

    private fun setBands(f: Fx, bands: IntArray, bass: Int) {
        val e = f.eq
        val r = e.bandLevelRange
        for (i in 0 until e.numberOfBands.toInt()) {
            val hz = e.getCenterFreq(i.toShort()) / 1000
            val g = if (hz < 120) 0 else if (hz < 500) 1 else if (hz < 2000) 2 else if (hz < 6000) 3 else 4
            e.setBandLevel(i.toShort(), (bands[g] * 100).coerceIn(r[0].toInt(), r[1].toInt()).toShort())
        }
        try { if (f.bb?.strengthSupported == true) f.bb?.setStrength(bass.toShort()) } catch (_: Exception) {}
    }

    @Synchronized fun openSession(c: Context, sid: Int, pkg: String, src: String) {
        try {
            if (!enabled(c)) return
            fx[sid]?.let { try { it.eq.release() } catch (_: Exception) {}; try { it.bb?.release() } catch (_: Exception) {} }
            val e = Equalizer(0, sid); e.setEnabled(true)
            var b: BassBoost? = null
            try { b = BassBoost(0, sid); b.setEnabled(true) } catch (_: Exception) {}
            val f = Fx(e, b)
            fx[sid] = f; who[sid] = pkg
            if (fx.size > 10) { val old = fx.keys.first { it != sid }; closeSession(c, old) }
            setBands(f, currentBands(c), base(dev, genre).bass)
            Dbg.add(c, "audio: EQ terpasang di sesi " + sid + " (" + pkg + ", " + src + ")")
            refresh(c)
        } catch (ex: Exception) {
            Dbg.add(c, "audio: gagal pasang EQ sesi " + sid + " (" + ex.javaClass.simpleName + ": " + ex.message + ")")
        }
    }

    @Synchronized fun closeSession(c: Context, sid: Int) {
        val f = fx.remove(sid) ?: return
        who.remove(sid)
        try { f.eq.release() } catch (_: Exception) {}
        try { f.bb?.release() } catch (_: Exception) {}
        refresh(c)
    }

    /** Percobaan sesi global (0): hampir selalu diabaikan Android baru, hanya dicatat untuk diagnosis. */
    private fun tryGlobal(c: Context) {
        if (globalState != "belum dicoba") return
        try { val e = Equalizer(0, 0); e.setEnabled(false); e.release(); globalState = "dibuat tapi diabaikan sistem" }
        catch (ex: Exception) { globalState = "ditolak (" + ex.javaClass.simpleName + ")" }
        Dbg.add(c, "audio: sesi global " + globalState)
    }

    @Synchronized fun refresh(c: Context) {
        try {
            val a = c.applicationContext
            if (!enabled(a)) { release(); P.putStr(a, "audioStatus", ""); return }
            tryGlobal(a)
            val pr = base(dev, genre)
            val bands = currentBands(a)
            val dead = ArrayList<Int>()
            for ((sid, f) in fx) { try { setBands(f, bands, pr.bass) } catch (_: Exception) { dead.add(sid) } }
            for (sid in dead) { fx.remove(sid); who.remove(sid) }
            val n = tasteCount(a)
            val line = DEV[dev] + " \u2022 " + GEN[genre] + " \u2022 " + (if (manual != null) "Manual" else pr.name + (if (n > 0) " + selera (" + n + "x)" else ""))
            val st = if (fx.isNotEmpty()) "AKTIF di " + fx.size + " sesi pemutar (" + who.values.distinct().joinToString(", ") + ")"
                else "BELUM mengubah suara \u2014 belum ada pemutar yang mengumumkan sesi audio. Pemutar seperti Spotify, VLC, Poweramp, Musicolet, atau Samsung Music biasanya mengumumkan; YouTube/Chrome umumnya tidak."
            P.putStr(a, "audioStatus", line + "\nEQ: " + st)
            P.putStr(a, "audioEq", if (fx.isNotEmpty()) "ok" else "belum")
            if (line != lastLog) { lastLog = line; Dbg.add(a, "audio: " + line + " sesi=" + fx.size + " global=" + globalState + " pantau=" + reflectState) }
        } catch (e: Exception) { Crash.record(c, e) }
    }

    fun status(c: Context): String = P.str(c, "audioStatus", "")

    fun musicOff() { synchronized(votes) { java.util.Arrays.fill(votes, 0); nVotes = 0 } }

    private fun classify(b: Float, m: Float, t: Float): Int {
        val tot = (b + m + t) / 3f
        if (tot < 4f) return G_UNK
        return when {
            b > m * 1.4f && b > t * 1.3f -> G_BASS
            m > b * 1.3f && m > t * 1.2f -> G_VOCAL
            tot < 8f -> G_SLEEPY
            else -> G_BAL
        }
    }

    /** Dipanggil dari FFT Visualizer. Satu suara per 300 ms; 7 dari 10 suara sama = ganti genre (jeda minimal 15 detik). */
    fun feed(c: Context, b: Float, m: Float, t: Float) {
        if (!started || manual != null) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastVote < 300) return
        lastVote = now
        val g = classify(b, m, t)
        if (g == G_UNK) return
        var switchTo = -1
        synchronized(votes) {
            votes[g]++; nVotes++
            if (nVotes >= 10) {
                var top = 0
                for (i in 1..3) if (votes[i] > votes[top]) top = i
                val cnt = votes[top]
                java.util.Arrays.fill(votes, 0); nVotes = 0
                if (cnt >= 7 && top != genre && now - lastSwitch > 15000) { lastSwitch = now; switchTo = top }
            }
        }
        if (switchTo >= 0) { genre = switchTo; refresh(c) }
    }

    fun setManual(c: Context, bands: IntArray) { manual = bands; refresh(c) }
    fun auto(c: Context) { manual = null; refresh(c) }

    /** Belajar selera: selisih slider terhadap preset otomatis dicampur 50/50 ke offset perangkat+genre. */
    fun saveTaste(c: Context): String {
        val man = manual ?: return "Geser slider dulu, baru simpan."
        val base = base(dev, genre).b; val old = off(c, dev, genre)
        val nw = FloatArray(5) { (old[it] * 0.5f + (man[it] - base[it]) * 0.5f).coerceIn(-4f, 4f) }
        P.putStr(c, "aoff_" + key(dev, genre), nw.joinToString(",") { String.format(java.util.Locale.US, "%.2f", it) })
        P.putInt(c, "acnt_" + key(dev, genre), tasteCount(c) + 1)
        manual = null; refresh(c)
        return "Selera untuk " + DEV[dev] + " + " + GEN[genre] + " disimpan."
    }

    fun resetTaste(c: Context) {
        for (d in 0..3) for (g in 0..4) { P.putStr(c, "aoff_" + d + "_" + g, ""); P.putInt(c, "acnt_" + d + "_" + g, 0) }
        manual = null; refresh(c)
    }
}

/** Timer tidur untuk musik: 2 menit terakhir volume turun pelan, lalu musik dijeda dan volume dikembalikan. */
object MusicSleep {
    private val h = Handler(Looper.getMainLooper())
    private var endAt = 0L
    private var origVol = -1
    private var ctx: Context? = null

    private val tick = object : Runnable {
        override fun run() {
            val c = ctx ?: return
            try {
                val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val rem = endAt - SystemClock.elapsedRealtime()
                if (rem <= 0) {
                    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))
                    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE))
                    val ov = origVol
                    endAt = 0L
                    Dbg.add(c, "timer tidur musik selesai")
                    h.postDelayed({ try { if (ov > 0) am.setStreamVolume(AudioManager.STREAM_MUSIC, ov, 0) } catch (_: Exception) {} }, 2500)
                    return
                }
                if (rem <= 120_000 && origVol > 0) {
                    val t = Math.round(origVol * rem / 120_000f).coerceAtLeast(1)
                    if (am.getStreamVolume(AudioManager.STREAM_MUSIC) > t) am.setStreamVolume(AudioManager.STREAM_MUSIC, t, 0)
                }
            } catch (_: Exception) {}
            h.postDelayed(this, 5000)
        }
    }

    fun active() = endAt > SystemClock.elapsedRealtime()
    fun remainMin(): Int = if (active()) ((endAt - SystemClock.elapsedRealtime()) / 60000L).toInt() + 1 else 0

    fun start(c: Context, minutes: Int) {
        cancel(c)
        ctx = c.applicationContext
        val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        origVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        endAt = SystemClock.elapsedRealtime() + minutes * 60_000L
        Dbg.add(c, "timer tidur musik " + minutes + " mnt")
        h.postDelayed(tick, 5000)
    }

    fun cancel(c: Context) {
        h.removeCallbacks(tick)
        if (endAt > 0L && origVol > 0) { try { (c.getSystemService(Context.AUDIO_SERVICE) as AudioManager).setStreamVolume(AudioManager.STREAM_MUSIC, origVol, 0) } catch (_: Exception) {} }
        endAt = 0L
    }
}
