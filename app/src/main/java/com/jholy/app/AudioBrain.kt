package com.jholy.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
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
    private val TWS_ALL = Preset("TWS All-Rounder", intArrayOf(2, 1, 0, 1, 2), 0)
    private val TWS_BASS = Preset("TWS Bass", intArrayOf(4, 2, -1, 1, 2), 300)
    private val WIRED_ALL = Preset("Kabel All-Rounder", intArrayOf(3, 1, 0, 1, 2), 300)
    private val BASS = Preset("Bass / Dangdut / DJ", intArrayOf(5, 2, -1, 1, 2), 400)
    private val VOCAL = Preset("Vokal / Podcast", intArrayOf(0, 1, 2, 3, 2), 0)
    private val SLEEP = Preset("Santai / Tidur", intArrayOf(-1, 1, 1, -1, -4), 0)
    private val SPK = Preset("Speaker Musik Enak", intArrayOf(-2, 2, 2, 3, 1), 0)
    private val SPK_BASS = Preset("Speaker Bass Aman", intArrayOf(-1, 2, 1, 3, 1), 0)
    private val SPK_VOC = Preset("Speaker Vokal Jelas", intArrayOf(-2, 1, 3, 4, 2), 0)

    val ROLE = arrayOf("Dentuman", "Bass hangat", "Badan suara", "Kejelasan", "Kilau")
    val INFO = arrayOf(
        "60 Hz \u2022 Dentuman: bass terdalam (kick drum, bass elektrik). Terlalu banyak = bergemuruh dan speaker kecil mudah pecah.",
        "230 Hz \u2022 Bass hangat: isi bass dan kehangatan suara pria/gitar. Berlebih = suara \u201Cboomy\u201D mendengung dan menutupi vokal.",
        "910 Hz \u2022 Badan suara: inti vokal dan hampir semua instrumen. Dikurangi = suara cekung/jauh; ditambah = sengau seperti lewat telepon.",
        "3,6 kHz \u2022 Kejelasan: artikulasi vokal, petikan gitar, snare. Berlebih = tajam, melengking, melelahkan telinga.",
        "14 kHz \u2022 Kilau: simbal, desis, \u201Cudara\u201D ruang. Kurang = tumpul; berlebih = berdesis.")

    class EqPreset(val name: String, val desc: String, val b: IntArray, val cat: String = "Umum")
    val CATS = listOf("Umum", "Bass", "Genre", "Suara & Fungsi")
    val LIB = listOf(
        EqPreset("Flat", "Tanpa perubahan \u2014 suara asli.", intArrayOf(0, 0, 0, 0, 0), "Umum"),
        EqPreset("Harian Enak", "Hangat dan jernih, aman untuk semua lagu.", intArrayOf(2, 1, 0, 1, 2), "Umum"),
        EqPreset("Seimbang Jernih", "Hampir flat, sedikit detail di atas \u2014 cocok untuk dengar lama.", intArrayOf(1, 0, 0, 2, 2), "Umum"),
        EqPreset("Hangat Santai", "Bulat dan empuk, treble halus. Enak untuk earphone yang tajam.", intArrayOf(2, 2, 1, -1, -2), "Umum"),
        EqPreset("Terang & Lapang", "Treble dan udara ruang lebih terbuka, bass tetap rapi.", intArrayOf(1, 0, 0, 3, 4), "Umum"),
        EqPreset("Bass Ringan", "Tambahan bass tipis, tetap bersih.", intArrayOf(3, 2, 0, 0, 0), "Bass"),
        EqPreset("Bass Mantap", "Bass tebal tapi vokal tetap terdengar.", intArrayOf(5, 3, -1, 0, 1), "Bass"),
        EqPreset("Bass Super", "Bass sangat tebal. Anti-pecah otomatis menurunkan level; hati-hati di volume tinggi.", intArrayOf(6, 4, -1, 0, 1), "Bass"),
        EqPreset("Dentuman Dalam", "Fokus sub-bass 60 Hz, bass atas dikurangi supaya tidak boomy.", intArrayOf(6, 0, -1, 1, 2), "Bass"),
        EqPreset("Dangdut / DJ", "Bass dan kendang menonjol, treble berkilau.", intArrayOf(5, 2, -1, 2, 3), "Bass"),
        EqPreset("Club / Dugem", "Kick keras, tengah dikosongkan, hi-hat cerah.", intArrayOf(6, 2, -2, 1, 3), "Bass"),
        EqPreset("Hip-hop", "Bass dalam dengan vokal rap tegas.", intArrayOf(5, 3, 0, 1, 2), "Genre"),
        EqPreset("R&B / Soul", "Bass bulat, vokal halus dan hangat.", intArrayOf(4, 3, 1, 0, 1), "Genre"),
        EqPreset("EDM / Elektronik", "Dentuman kuat dan synth cerah.", intArrayOf(5, 1, 0, 2, 4), "Genre"),
        EqPreset("Pop", "Vokal depan, bass secukupnya.", intArrayOf(1, 2, 2, 2, 1), "Genre"),
        EqPreset("K-pop / Pop Cerah", "Vokal dan rap jernih, hi-hat berkilau, bass padat.", intArrayOf(3, 1, 1, 3, 3), "Genre"),
        EqPreset("Rock", "Bentuk V: gitar dan drum bertenaga.", intArrayOf(4, 2, -1, 2, 4), "Genre"),
        EqPreset("Metal", "V tajam: kick dan distorsi gitar menonjol, tengah dikurangi.", intArrayOf(4, 1, -3, 3, 4), "Genre"),
        EqPreset("Akustik / Jazz", "Natural, hangat, detail petikan terjaga.", intArrayOf(2, 2, 1, 2, 2), "Genre"),
        EqPreset("Klasik", "Lapang dan detail, bass tidak dominan.", intArrayOf(1, 0, -1, 1, 3), "Genre"),
        EqPreset("Lo-fi / Chill", "Hangat dan gelap, treble digulung seperti kaset.", intArrayOf(3, 2, -1, -3, -5), "Genre"),
        EqPreset("Sholawat / Qasidah", "Vokal dan rebana jelas, bass lembut.", intArrayOf(2, 2, 2, 2, 0), "Genre"),
        EqPreset("Live / Konser", "Terasa seperti panggung: bass padat, atmosfer atas terbuka.", intArrayOf(3, 0, -1, 2, 3), "Genre"),
        EqPreset("Vokal / Podcast", "Suara bicara jelas dan dekat.", intArrayOf(-2, 0, 3, 3, 1), "Suara & Fungsi"),
        EqPreset("Vokal Hangat", "Vokal penuh dan dekat, tidak tajam.", intArrayOf(0, 2, 3, 1, -1), "Suara & Fungsi"),
        EqPreset("Film / Bioskop", "Ledakan bertenaga, dialog tetap jelas.", intArrayOf(4, 2, 1, 2, 3), "Suara & Fungsi"),
        EqPreset("Gaming / Langkah Kaki", "Langkah, tembakan, dan arah suara lebih terdengar.", intArrayOf(-2, -1, 1, 4, 3), "Suara & Fungsi"),
        EqPreset("Speaker Jernih", "Untuk speaker HP: bass terlalu dalam dibuang supaya tidak pecah.", intArrayOf(-3, -1, 1, 3, 2), "Suara & Fungsi"),
        EqPreset("Volume Kecil", "Loudness: bass dan treble dibantu saat volume rendah.", intArrayOf(5, 2, 0, 2, 4), "Suara & Fungsi"),
        EqPreset("Dengar Lama", "Lembut dan tidak melelahkan telinga untuk sesi panjang.", intArrayOf(1, 1, 0, -1, -2), "Suara & Fungsi"),
        EqPreset("Malam / Santai", "Lembut, treble diredam supaya tidak capek.", intArrayOf(1, 1, 0, -2, -4), "Suara & Fungsi"))

    @Volatile var manualName = ""
    @Volatile var headroom = true
    @Volatile var bassUser = 0

    private class Fx(val eq: Equalizer, val bb: BassBoost?)

    @Volatile var dev = UNK
    @Volatile var genre = G_UNK
    @Volatile var manual: IntArray? = null
    private var started = false
    private var app: Context? = null
    private val fx = HashMap<Int, Fx>()
    private val who = HashMap<Int, String>()
    private val born = HashMap<Int, Long>()
    private var globalState = "belum dicoba"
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

    private fun devChanged() { try { app?.let { val old = dev; dev = detect(it); if (dev != old) VivoFx.autoApply(it, dev); refresh(it) } } catch (_: Exception) {} }

    fun anySession(): Int = fx.keys.firstOrNull { it > 0 } ?: 0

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
            val f = IntentFilter().apply {
                addAction(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
                addAction(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
            }
            if (Build.VERSION.SDK_INT >= 33) a.registerReceiver(rx, f, Context.RECEIVER_EXPORTED) else a.registerReceiver(rx, f)
            dev = detect(a)
            refresh(a)
            restoreSessions(a)
        } catch (e: Exception) { Crash.record(c, e) }
    }

    fun stop(c: Context) {
        val a = c.applicationContext
        try {
            val am = a.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.unregisterAudioDeviceCallback(cb)
        } catch (_: Exception) {}
        try { a.unregisterReceiver(rx) } catch (_: Exception) {}
        started = false
        release()
        P.putStr(a, "audioStatus", "")
    }

    @Synchronized private fun release() {
        for (e in fx.values) { try { e.eq.release() } catch (_: Exception) {}; try { e.bb?.release() } catch (_: Exception) {} }
        fx.clear(); who.clear(); born.clear()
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

    private fun curBass(): Int = if (bassUser > 0) bassUser * 10 else base(dev, genre).bass

    private fun setBands(f: Fx, bands: IntArray, bass: Int) {
        val e = f.eq
        val shift = if (headroom) -Math.round(bands.max().coerceAtLeast(0) * 0.4f) else 0
        val r = e.bandLevelRange
        for (i in 0 until e.numberOfBands.toInt()) {
            val hz = e.getCenterFreq(i.toShort()) / 1000
            val g = if (hz < 120) 0 else if (hz < 500) 1 else if (hz < 2000) 2 else if (hz < 6000) 3 else 4
            e.setBandLevel(i.toShort(), ((bands[g] + shift) * 100).coerceIn(r[0].toInt(), r[1].toInt()).toShort())
        }
        try { if (f.bb?.strengthSupported == true) f.bb?.setStrength(bass.toShort()) } catch (_: Exception) {}
    }

    @Synchronized fun openSession(c: Context, sid: Int, pkg: String, src: String) {
        try {
            if (!enabled(c)) return
            if (src == "pengumuman" && fx[sid] != null && who[sid] == pkg) return
            fx[sid]?.let { try { it.eq.release() } catch (_: Exception) {}; try { it.bb?.release() } catch (_: Exception) {} }
            val e = Equalizer(0, sid); e.setEnabled(true)
            var b: BassBoost? = null
            try { b = BassBoost(0, sid); b.setEnabled(true) } catch (_: Exception) {}
            val f = Fx(e, b)
            fx[sid] = f; who[sid] = pkg; born.getOrPut(sid) { System.currentTimeMillis() }
            // pemutar tidak selalu mengumumkan penutupan sesi: simpan maks 2 sesi terbaru per aplikasi, lepas yang lebih lama
            val same = fx.keys.filter { it != sid && who[it] == pkg }.sortedBy { born[it] ?: 0L }
            for (o in same.dropLast(1)) closeSession(c, o)
            if (fx.size > 10) { val old = fx.keys.first { it != sid }; closeSession(c, old) }
            setBands(f, currentBands(c), curBass())
            Dbg.add(c, "audio: EQ terpasang di sesi " + sid + " (" + pkg + ", " + src + ")")
            saveSessions(c)
            refresh(c)
        } catch (ex: Exception) {
            Dbg.add(c, "audio: gagal pasang EQ sesi " + sid + " (" + ex.javaClass.simpleName + ": " + ex.message + ")")
        }
    }

    @Synchronized fun closeSession(c: Context, sid: Int) {
        val f = fx.remove(sid) ?: return
        who.remove(sid); born.remove(sid)
        try { f.eq.release() } catch (_: Exception) {}
        try { f.bb?.release() } catch (_: Exception) {}
        saveSessions(c)
        refresh(c)
    }

    private fun saveSessions(c: Context) {
        P.putStr(c, "audioSess", fx.keys.filter { it > 0 }.joinToString(",") { "" + it + ":" + (who[it] ?: "?") })
        P.putLong(c, "audioSessAt", System.currentTimeMillis())
    }

    /** Setelah aplikasi dimulai ulang, pemutar tidak mengumumkan lagi sesi yang sudah berjalan; pulihkan dari catatan (maks 12 jam). */
    private fun restoreSessions(c: Context) {
        if (System.currentTimeMillis() - P.long(c, "audioSessAt", 0L) > 12L * 3600000L) return
        for (e in P.str(c, "audioSess", "").split(",")) {
            val p = e.split(":")
            if (p.size == 2) { val sid = p[0].toIntOrNull() ?: continue; if (!fx.containsKey(sid)) openSession(c, sid, p[1], "pulih") }
        }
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
            headroom = P.bool(a, "antiPecah", true); bassUser = P.int(a, "bassUser", 0)
            val pr = base(dev, genre)
            val bands = currentBands(a)
            val dead = ArrayList<Int>()
            for ((sid, f) in fx) { try { setBands(f, bands, curBass()) } catch (_: Exception) { dead.add(sid) } }
            for (sid in dead) { fx.remove(sid); who.remove(sid) }
            val n = tasteCount(a)
            val line = DEV[dev] + " \u2022 " + GEN[genre] + " \u2022 " + (if (manual != null) "Manual" + (if (manualName.isNotEmpty()) " (" + manualName + ")" else "") else pr.name + (if (n > 0) " + selera (" + n + "x)" else ""))
            val st = if (fx.isNotEmpty()) "AKTIF di " + fx.size + " sesi pemutar (" + who.values.distinct().joinToString(", ") + ")"
                else "BELUM mengubah suara \u2014 belum ada pemutar yang mengumumkan sesi audio. Pemutar seperti Spotify, VLC, Poweramp, Musicolet, atau Samsung Music biasanya mengumumkan; YouTube/Chrome umumnya tidak."
            P.putStr(a, "audioStatus", line + "\nEQ: " + st)
            P.putStr(a, "audioEq", if (fx.isNotEmpty()) "ok" else "belum")
            if (line != lastLog) { lastLog = line; Dbg.add(a, "audio: " + line + " sesi=" + fx.size + " global=" + globalState) }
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

    fun setManual(c: Context, bands: IntArray, name: String = "") { manual = bands; manualName = name; refresh(c) }
    fun applyPreset(c: Context, p: EqPreset) { setManual(c, p.b.copyOf(), p.name) }
    fun auto(c: Context) { manual = null; manualName = ""; refresh(c) }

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
