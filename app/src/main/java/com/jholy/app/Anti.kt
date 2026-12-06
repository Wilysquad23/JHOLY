package com.jholy.app

import android.content.Context
import android.os.PowerManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Rumus murni (tanpa Android) supaya setiap angka bisa dicek ulang dengan tangan.
 * Tidak ada angka mati untuk daya, kesehatan, atau drain: semuanya dari sensor lewat rumus di bawah.
 */
object Calc {
    const val TEMP_HOT = 40f
    const val TEMP_WARN = 43f
    /** Batas daya cas iQOO Z9 (hanya untuk keterangan; angka Watt yang tampil selalu dari sensor). */
    const val MAX_CHARGE_W = 80

    /** Drain per jam = (baterai awal % - baterai akhir %) / jam jendela. */
    fun drainPerHour(startPct: Double, endPct: Double, hours: Double): Double =
        if (hours > 0.0 && startPct >= endPct) (startPct - endPct) / hours else -1.0

    /** Drain per jam SOT = baterai terpakai % / jam SOT. */
    fun drainPerSotHour(usedPct: Double, sotHours: Double): Double =
        if (sotHours > 0.0 && usedPct > 0.0) usedPct / sotHours else -1.0

    /** Sisa SOT (jam) = sisa baterai % / drain per jam SOT. */
    fun remainSotHours(remainPct: Double, drainSotPerHour: Double): Double =
        if (drainSotPerHour > 0.0) remainPct / drainSotPerHour else -1.0

    /** Kesehatan mAh = kapasitas desain x kesehatan %. */
    fun healthMah(designMah: Int, healthPct: Int): Int =
        if (designMah > 0 && healthPct >= 0) Math.round(designMah * healthPct / 100.0).toInt() else -1

    /** Watt = Volt x Ampere. */
    fun watt(volt: Double, ampere: Double): Double = volt * ampere

    /** 0 = Normal (< 40), 1 = Panas (>= 40), 2 = Warning (>= 43). */
    fun tempLevel(c: Float): Int = if (c >= TEMP_WARN) 2 else if (c >= TEMP_HOT) 1 else 0
    fun tempLabel(c: Float): String = when (tempLevel(c)) { 2 -> "Warning"; 1 -> "Panas"; else -> "Normal" }

    /** Dua desimal DIPOTONG, bukan dibulatkan: 25 / 33,55 = 0,7451 tampil 0,74. Koma Indonesia. */
    fun n2(x: Double): String {
        val t = Math.floor(x * 100.0 + 1e-9) / 100.0
        return String.format(Locale.US, "%.2f", t).replace('.', ',')
    }

    fun n1(x: Double): String = String.format(Locale.US, "%.1f", x).replace('.', ',')

    fun fmtMin(min: Int): String { val m = min.coerceAtLeast(0); return "" + (m / 60) + " jam " + (m % 60) + " menit" }
}

object Anti {
    /** Aturan penanda app boros: background lama, jauh lebih besar dari foreground, dan porsi baterainya besar. */
    const val BG_MIN_MS = 60L * 60_000L
    const val BG_RATIO = 4L
    const val SHARE_MIN = 0.10

    private var lastT = 0L
    private var prevIdle = false
    private var pendIdleMs = 0L
    private var lastFlush = 0L

    private fun dayKey(t: Long) = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(t))
    private fun nightKey(t: Long) = dayKey(t - 12L * 3600000L)
    private fun isNight(t: Long): Boolean {
        val h = Calendar.getInstance().apply { timeInMillis = t }.get(Calendar.HOUR_OF_DAY)
        return h >= 22 || h < 8
    }

    private fun add(c: Context, k: String, v: Float) { if (v != 0f) P.putFloat(c, k, P.float(c, k, 0f) + v) }

    /** Isi awal sekali saja setelah pembaruan: dari data yang sudah ada, supaya angka tidak mulai dari nol. */
    private fun seed(c: Context, pct: Int) {
        val full = P.long(c, "fullAt", 0L)
        if (full > 0L) P.putFloat(c, "disFull", (100 - pct).coerceAtLeast(0).toFloat())
        val first = Samples.load(c).firstOrNull { it.t >= UsageStatsHelper.startOfDay() }
        if (first != null) P.putFloat(c, "disDay", (first.pct - pct).coerceAtLeast(0).toFloat())
    }

    /**
     * Dipanggil tiap pembacaan baterai. Mengumpulkan penurunan % (hanya saat tidak mengisi), dipisah saat layar
     * menyala / mati, dan khusus malam hari saat layar mati (idle drain). Murah: tulis prefs hanya kalau % berubah.
     */
    fun feed(c: Context, i: BatteryInfo) {
        val now = System.currentTimeMillis()
        val pct = i.percent
        val interactive = try { (c.getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive } catch (_: Exception) { true }
        val dk = dayKey(now)
        if (P.str(c, "dDay", "") != dk) {
            P.putStr(c, "dDay", dk)
            P.putFloat(c, "disDay", 0f); P.putFloat(c, "disDayOn", 0f); P.putFloat(c, "disDayOff", 0f)
        }
        val nk = nightKey(now)
        if (P.str(c, "idNight", "") != nk) {
            if (P.long(c, "idMs", 0L) > 0L) {
                P.putFloat(c, "idpDrop", P.float(c, "idDrop", 0f)); P.putLong(c, "idpMs", P.long(c, "idMs", 0L)); P.putStr(c, "idpNight", P.str(c, "idNight", ""))
            }
            P.putStr(c, "idNight", nk); P.putFloat(c, "idDrop", 0f); P.putLong(c, "idMs", 0L)
        }
        if (P.int(c, "dInit", 0) == 0) { seed(c, pct); P.putInt(c, "dInit", 1) }

        val last = P.int(c, "dLast", -1)
        // Idle sejati: layar mati, malam, tidak mengisi, dan TIDAK ada musik. Hanya selang yang kedua ujungnya idle dihitung,
        // sehingga musik saat layar mati atau layar yang sempat menyala tidak dituduh sebagai wakelock.
        val music = try { (c.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager).isMusicActive } catch (_: Exception) { false }
        val idleNow = !interactive && !i.charging && isNight(now) && !music
        val idleSpan = idleNow && prevIdle && lastT > 0L && now - lastT in 1L..(6L * 3600_000L)
        if (idleSpan) pendIdleMs += now - lastT
        prevIdle = idleNow
        lastT = now
        var changed = false
        if (last >= 0 && pct < last && !i.charging) {
            val drop = (last - pct).toFloat()
            add(c, "disFull", drop); add(c, "disDay", drop)
            if (interactive) { add(c, "disFullOn", drop); add(c, "disDayOn", drop) }
            else { add(c, "disFullOff", drop); add(c, "disDayOff", drop) }
            if (idleSpan) add(c, "idDrop", drop)
            changed = true
        }
        if (pct != last) { P.putInt(c, "dLast", pct); changed = true }
        if (pct >= 100 && (P.float(c, "disFull", 0f) != 0f || P.float(c, "disFullOn", 0f) != 0f || P.float(c, "disFullOff", 0f) != 0f)) {
            P.putFloat(c, "disFull", 0f); P.putFloat(c, "disFullOn", 0f); P.putFloat(c, "disFullOff", 0f)
        }
        if (pendIdleMs > 0L && (changed || now - lastFlush > 300_000L)) {
            P.putLong(c, "idMs", P.long(c, "idMs", 0L) + pendIdleMs); pendIdleMs = 0L; lastFlush = now
        }
    }

    // ---------- jendela perhitungan (sama untuk SOT, drain, dan deteksi app) ----------
    /** 1 = sejak terakhir penuh, 0 = hari ini. */
    fun window(c: Context): Int = if (P.int(c, "sotWin", 1) == 1 && P.long(c, "fullAt", 0L) > 0L) 1 else 0
    fun windowStart(c: Context, win: Int = window(c)): Long = if (win == 1) P.long(c, "fullAt", 0L) else UsageStatsHelper.startOfDay()
    fun windowHours(c: Context, win: Int = window(c)): Double = (System.currentTimeMillis() - windowStart(c, win)) / 3600000.0
    fun usedPct(c: Context, win: Int = window(c)): Double = P.float(c, if (win == 1) "disFull" else "disDay", 0f).toDouble()

    /** Drain per jam jendela aktif; -1 kalau jendela belum 15 menit. */
    fun drainHr(c: Context): Double {
        val win = window(c); val hrs = windowHours(c, win)
        if (hrs < 1.0) { val s = Samples.drainPerHour(Samples.load(c)); return if (s > 0f) s.toDouble() else -1.0 }
        val used = usedPct(c, win)
        return Calc.drainPerHour(100.0, 100.0 - used, hrs)
    }

    /** True kalau jendela aktif masih < 1 jam, sehingga angka diambil dari rata-rata 24 jam terakhir (saat tidak mengisi). */
    fun drainIsRolling(c: Context): Boolean = windowHours(c, window(c)) < 1.0 && drainHr(c) > 0.0

    fun drainText(c: Context): String { val d = drainHr(c); return if (d < 0.0) "-" else Calc.n2(d) + "%/jam" }

    // ---------- SOT: satu angka untuk semua layar ----------
    class Sot(val usedMin: Int, val remMin: Int, val totalMin: Int, val drainSot: Double, val usedPct: Double, val measured: Boolean, val sotHours: Double)

    fun sot(c: Context, pct: Int, sotMs: Long, fallbackRemMin: Int): Sot {
        val used = usedPct(c)
        val sotH = sotMs / 3600000.0
        val d = if (used >= 1.0 && sotMs >= 6L * 60_000L) Calc.drainPerSotHour(used, sotH) else -1.0
        val usedMin = (sotMs / 60000L).toInt()
        val rem = (if (d > 0.0) Math.round(Calc.remainSotHours(pct.toDouble(), d) * 60.0).toInt() else fallbackRemMin).coerceAtLeast(0)
        return Sot(usedMin, rem, usedMin + rem, d, used, d > 0.0, sotH)
    }

    /** Teks rumus yang bisa dicek ulang. */
    fun sotFormula(s: Sot, pct: Int): String =
        if (s.measured) "Sisa SOT = sisa baterai " + pct + "% ÷ drain SOT " + Calc.n2(s.drainSot) + "%/jam layar\n" +
            "(drain SOT = " + Calc.n1(s.usedPct) + "% terpakai ÷ " + Calc.n2(s.sotHours) + " jam layar menyala)"
        else "Belum cukup data (butuh minimal 1% terpakai dan 6 menit layar menyala). Sementara memakai perkiraan awal."

    // ---------- Detektor app boros ----------
    class Boros(val app: AppUse, val drainHr: Double, val pct: Double, val flagged: Boolean, val ready: Boolean)

    fun apps(c: Context, apps: List<AppUse>, win: Int = window(c)): List<Boros> {
        val on = P.float(c, if (win == 1) "disFullOn" else "disDayOn", 0f).toDouble()
        val off = P.float(c, if (win == 1) "disFullOff" else "disDayOff", 0f).toDouble()
        val sumFg = apps.sumOf { it.ms }.coerceAtLeast(1L).toDouble()
        val sumBg = apps.sumOf { it.bgMs }.coerceAtLeast(1L).toDouble()
        val hrs = Math.max(windowHours(c, win), 0.25)
        val pools = on + off
        return apps.map { a ->
            val pct = on * (a.ms / sumFg) + off * (a.bgMs / sumBg)
            val share = if (pools >= 2.0) pct / pools else 0.0
            val flag = pools >= 2.0 && a.bgMs >= BG_MIN_MS && a.bgMs >= BG_RATIO * a.ms && share >= SHARE_MIN
            Boros(a, pct / hrs, pct, flag, pools >= 2.0)
        }
    }

    // ---------- Idle drain semalam ----------
    class Idle(val drop: Int, val hours: Double, val perHour: Double, val wakelock: Boolean)

    fun idle(c: Context): Idle? {
        var d = P.float(c, "idDrop", 0f); var ms = P.long(c, "idMs", 0L)
        if (ms < 30L * 60_000L) { d = P.float(c, "idpDrop", 0f); ms = P.long(c, "idpMs", 0L) }
        if (ms < 30L * 60_000L) return null
        val h = ms / 3600000.0
        return Idle(Math.round(d), h, Calc.drainPerHour(d.toDouble(), 0.0, h).let { if (it < 0.0) 0.0 else it }, d > 5f)
    }

    fun idleText(c: Context): String {
        val x = idle(c) ?: return "Belum ada data (butuh layar mati minimal 30 menit di jam 22:00–08:00)"
        return "" + x.drop + "% dalam " + Calc.n1(x.hours) + " jam layar mati (" + Calc.n2(x.perHour) + "%/jam)" +
            (if (x.wakelock) " • DUGAAN WAKELOCK (turun > 5%)" else " • wajar")
    }

    // ---------- Saran Mode Auto ----------
    fun adviceReasons(i: BatteryInfo?, drainHr: Double): List<String> {
        val r = ArrayList<String>()
        if (i != null && i.tempC >= Calc.TEMP_HOT) r.add("Suhu " + Calc.n1(i.tempC.toDouble()) + "°C (batas 40°C)")
        if (drainHr > 10.0) r.add("Drain " + Calc.n2(drainHr) + "%/jam (batas 10%/jam)")
        return r
    }

    fun chargeW(i: BatteryInfo?): Double = if (i != null && i.charging) Calc.watt(i.voltV.toDouble(), i.currentMa / 1000.0) else 0.0

    // ---------- Pengingat batas cas + log otomatis ----------
    fun onTick(c: Context, i: BatteryInfo?) {
        if (i == null) return
        try {
            val lim = P.int(c, "chgLimit", 0)
            if (lim > 0) {
                if (i.charging && i.percent >= lim) {
                    if (!P.bool(c, "chgNotified", false)) {
                        P.putBool(c, "chgNotified", true)
                        NotificationHelper.alert(c, "Baterai sudah " + i.percent + "%", "Batas cas " + lim + "% tercapai. Cabut charger untuk menjaga kesehatan baterai.")
                    }
                } else if (!i.charging || i.percent < lim - 3) {
                    if (P.bool(c, "chgNotified", false)) P.putBool(c, "chgNotified", false)
                }
            }
        } catch (e: Exception) { Crash.record(c, e) }
        autoLog(c)
    }

    /** Satu log per hari tersimpan otomatis di Download/JHOLY_LOGS (jalan di thread terpisah, dicek paling sering tiap 3 jam). */
    private fun autoLog(c: Context) {
        val now = System.currentTimeMillis()
        if (now - P.long(c, "autoLogChk", 0L) < 3L * 3600000L) return
        P.putLong(c, "autoLogChk", now)
        val dk = dayKey(now)
        if (P.str(c, "autoLogDay", "") == dk) return
        P.putStr(c, "autoLogDay", dk)
        Thread {
            try { LogHelper.saveDownloadNamed(c, "JHOLY_auto_" + dk + ".txt", LogHelper.text(c)) }
            catch (e: Exception) { Dbg.add(c, "log otomatis gagal: " + e.javaClass.simpleName) }
        }.start()
    }
}
