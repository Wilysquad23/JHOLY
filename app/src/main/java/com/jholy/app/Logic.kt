package com.jholy.app

import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object P {
    private fun sp(c: Context) = c.getSharedPreferences("jholy", Context.MODE_PRIVATE)
    fun int(c: Context, k: String, d: Int) = sp(c).getInt(k, d)
    fun putInt(c: Context, k: String, v: Int) { sp(c).edit().putInt(k, v).apply() }
    fun long(c: Context, k: String, d: Long) = sp(c).getLong(k, d)
    fun putLong(c: Context, k: String, v: Long) { sp(c).edit().putLong(k, v).apply() }
    fun bool(c: Context, k: String, d: Boolean) = sp(c).getBoolean(k, d)
    fun putBool(c: Context, k: String, v: Boolean) { sp(c).edit().putBoolean(k, v).apply() }
    fun float(c: Context, k: String, d: Float) = sp(c).getFloat(k, d)
    fun putFloat(c: Context, k: String, v: Float) { sp(c).edit().putFloat(k, v).apply() }
    fun limited(c: Context): MutableSet<String> = HashSet(sp(c).getStringSet("lim", emptySet()) ?: emptySet())
    fun putLimited(c: Context, s: Set<String>) { sp(c).edit().putStringSet("lim", HashSet(s)).apply() }
    fun keys(c: Context): Set<String> = sp(c).all.keys
    fun str(c: Context, k: String, d: String): String = sp(c).getString(k, d) ?: d
    fun putStr(c: Context, k: String, v: String) { sp(c).edit().putString(k, v).apply() }
    fun putStrNow(c: Context, k: String, v: String) { sp(c).edit().putString(k, v).commit() }
}

object Dbg {
    fun add(c: Context, msg: String) {
        try {
            val t = SimpleDateFormat("dd/MM HH:mm:ss", Locale.US).format(Date())
            val n = P.str(c, "dbg", "") + t + " " + msg + "\n"
            P.putStr(c, "dbg", if (n.length > 6000) n.takeLast(6000) else n)
        } catch (_: Exception) {}
    }
}

object Crash {
    fun text(e: Throwable): String = e.javaClass.name + ": " + e.message + "\n" +
        e.stackTrace.take(10).joinToString("\n") { "  at " + it }
    fun record(c: Context, e: Throwable) { P.putStr(c, "lastErr", text(e)) }
    fun recordNow(c: Context, e: Throwable) { P.putStrNow(c, "lastErr", text(e)) }
}

object Cfg {
    const val VERSION = "3.9.2"
    const val BASE_SOT = 322
    val modeNames = arrayOf("Hemat Normal", "Hemat Ekstra", "Ultra Hemat")
    val modeBonus = intArrayOf(0, 160, 310)
    val modeBright = intArrayOf(70, 50, 30)
    /** Batas waktu layar mati saat Mode Hemat aktif (ms): Normal 60 dtk, Ekstra 30 dtk, Ultra 15 dtk. */
    val modeTimeout = intArrayOf(60000, 30000, 15000)
    val modeDesc = arrayOf("Seimbang untuk aktivitas harian", "Perpanjang pemakaian tanpa terasa lambat", "Untuk darurat, hanya fungsi penting")
    val modeDetail = arrayOf("Kecerahan dibatasi 70%", "Kecerahan dibatasi 50%", "Kecerahan dibatasi 30%")
    val netNames = arrayOf("Hemat", "Normal", "Cepat", "Turbo")
    val netMbps = intArrayOf(8, 25, 65, 120)
    val netMul = floatArrayOf(1.1f, 1.02f, 1f, 0.9f)
    val netDesc = arrayOf("Data latar dibatasi, baterai lebih awet", "Seimbang untuk chat & browsing", "Streaming & unduhan lebih ngebut", "Kecepatan penuh, baterai lebih boros")
}

object Est {
    data class R(val used: Int, val rem: Int, val total: Int)
    fun calc(pct: Int, usedMin: Int, mode: Int, modeOn: Boolean, net: Int, inetOn: Boolean, limitedShare: Float): R {
        val p = pct.coerceIn(0, 100); val m = mode.coerceIn(0, 2); val n = net.coerceIn(0, 3)
        var mul = Cfg.netMul[n] * (1f + limitedShare.coerceIn(0f, 100f) / 100f * 0.4f)
        if (!inetOn) mul *= 1.15f
        val bonus = if (modeOn) Cfg.modeBonus[m] * p / 100f else 0f
        val rem = (p / 100f * Cfg.BASE_SOT * mul + bonus).roundToInt().coerceAtLeast(0)
        val used = usedMin.coerceAtLeast(0)
        return R(used, rem, used + rem)
    }
    fun fmt(min: Int): String { val m = min.coerceAtLeast(0); return "" + (m / 60) + " jam " + (m % 60) + " menit" }
}

object Health {
    fun full(counterMah: Int, pct: Int): Int = if (pct >= 5 && counterMah > 0) (counterMah.toLong() * 100 / pct).toInt() else 0
    fun pct(full: Int, design: Int): Int = if (full > 0 && design > 0) (full.toLong() * 100 / design).toInt().coerceIn(0, 100) else -1
}

object Shares { fun of(ms: LongArray): FloatArray { val t = ms.sum().coerceAtLeast(1L); return FloatArray(ms.size) { ms[it] * 100f / t } } }
object Clean { fun targets(pkgs: List<String>, self: String): List<String> = pkgs.filter { it != self }.distinct() }

object Typing {
    fun acc(t: String, s: String): Int {
        if (s.isEmpty()) return 100
        var ok = 0
        for (i in s.indices) if (i < t.length && s[i] == t[i]) ok++
        return ok * 100 / s.length
    }
    fun prog(t: String, s: String): Int = if (t.isEmpty()) 0 else minOf(100, s.length * 100 / t.length)
    fun kpm(n: Int, ms: Long): Int { if (n <= 0) return 0; val m = maxOf(ms, 1000L) / 60000.0; return (n / m).toInt() }
}

/** Langkah kalibrasi: 0=belum, 1=cas 100%, 2=pakai sampai 5%, 3=diamkan 30 mnt, 4=cas 100%, 5=selesai */
object Calib {
    fun next(step: Int, pct: Int, charging: Boolean, elapsedMin: Long): Int = when (step) {
        1 -> if (pct >= 100) 2 else 1
        2 -> if (pct <= 5 && !charging) 3 else 2
        3 -> if (elapsedMin >= 30) 4 else 3
        4 -> if (pct >= 100) 5 else 4
        else -> step
    }
    fun update(c: Context, pct: Int, charging: Boolean) {
        val s = P.int(c, "calStep", 0)
        if (s < 1 || s > 4) return
        val now = System.currentTimeMillis()
        val el = (now - P.long(c, "calStart", now)) / 60000
        val n = next(s, pct, charging, el)
        if (n != s) {
            P.putInt(c, "calStep", n); P.putLong(c, "calStart", now)
            if (n == 5) P.putLong(c, "calDone", now)
        }
    }
}

/** Sampel baterai tiap 5 menit, disimpan 24 jam (288 titik). */
object Samples {
    class S(val t: Long, val pct: Int, val chg: Boolean, val temp: Float)
    private const val KEY = "samples"
    private const val MAXN = 288

    fun record(c: Context, i: BatteryInfo) {
        val now = System.currentTimeMillis()
        if (now - P.long(c, "sLast", 0L) < 5 * 60_000L) return
        P.putLong(c, "sLast", now)
        val old = P.str(c, KEY, "")
        val parts = if (old.isEmpty()) ArrayList<String>() else ArrayList<String>(old.split(";"))
        parts.add("" + (now / 1000L) + "," + i.percent + "," + (if (i.charging) 1 else 0) + "," + Math.round(i.tempC * 10f))
        while (parts.size > MAXN) parts.removeAt(0)
        P.putStr(c, KEY, parts.joinToString(";"))
    }

    fun load(c: Context): List<S> {
        val raw = P.str(c, KEY, "")
        if (raw.isEmpty()) return emptyList()
        val out = ArrayList<S>()
        for (p in raw.split(";")) {
            val f = p.split(",")
            if (f.size < 4) continue
            try { out.add(S(f[0].toLong() * 1000L, f[1].toInt(), f[2] == "1", f[3].toInt() / 10f)) } catch (e: Exception) {}
        }
        return out
    }

    /** Rata-rata persen terpakai per jam saat tidak mengisi. -1 kalau data belum cukup. */
    fun drainPerHour(l: List<S>): Float {
        var lost = 0f; var ms = 0L
        for (k in 1 until l.size) {
            val a = l[k - 1]; val b = l[k]
            if (!a.chg && !b.chg && b.pct <= a.pct && b.t - a.t < 20L * 60_000L) { lost += (a.pct - b.pct); ms += (b.t - a.t) }
        }
        return if (ms < 30L * 60_000L) -1f else lost * 3600000f / ms
    }
}

object History {
    private fun key() = "h_" + SimpleDateFormat("yyyyMM", Locale.US).format(Date())
    fun record(c: Context, health: Int) {
        if (health <= 0) return
        val old = P.int(c, key(), 0)
        P.putInt(c, key(), if (old == 0) health else (old * 3 + health + 2) / 4)
    }
    fun last6(c: Context): List<Int> = P.keys(c).filter { it.startsWith("h_") }.sorted().takeLast(6).map { P.int(c, it, 0) }
}

object ModeManager {
    fun canWrite(c: Context) = Settings.System.canWrite(c)

    fun hasSecure(c: Context): Boolean =
        c.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == PackageManager.PERMISSION_GRANTED

    fun sysSaverOn(c: Context): Boolean = try {
        (c.getSystemService(Context.POWER_SERVICE) as PowerManager).isPowerSaveMode
    } catch (e: Exception) { false }

    /** Menyalakan/mematikan Penghemat Baterai sistem. Hanya bisa kalau izin WRITE_SECURE_SETTINGS sudah diberikan lewat adb. */
    private fun sysSaver(c: Context, on: Boolean): String {
        if (!hasSecure(c)) return ""
        return try {
            Settings.Global.putInt(c.contentResolver, "low_power", if (on) 1 else 0)
            " \u2022 Penghemat Baterai sistem " + (if (on) "ON" else "OFF")
        } catch (e: Exception) { " \u2022 Penghemat sistem gagal: " + e.message }
    }

    fun apply(c: Context, on: Boolean, mode: Int): String = applyBright(c, on, mode) + sysSaver(c, on)

    private fun capTimeout(c: Context, cr: android.content.ContentResolver, mode: Int) {
        val cap = Cfg.modeTimeout[mode.coerceIn(0, 2)]
        val cur = Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 60000)
        if (P.int(c, "prevTimeout", -1) < 0 && cur != P.int(c, "hemTimeout", -2)) P.putInt(c, "prevTimeout", cur)
        if (cur > cap) { Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, cap); P.putInt(c, "hemTimeout", cap) }
        else P.putInt(c, "hemTimeout", cur)
    }

    /** Mengembalikan waktu layar mati semula, tetapi hanya kalau pengguna belum mengubahnya sendiri selama Mode Hemat. */
    private fun restoreTimeout(c: Context, cr: android.content.ContentResolver) {
        val prev = P.int(c, "prevTimeout", -1)
        if (prev >= 0 && Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, prev) == P.int(c, "hemTimeout", -2))
            Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, prev)
        P.putInt(c, "prevTimeout", -1); P.putInt(c, "hemTimeout", -2)
    }

    private fun applyBright(c: Context, on: Boolean, mode: Int): String {
        if (!canWrite(c)) return "Izin ubah pengaturan sistem belum aktif"
        val cr = c.contentResolver
        return try {
            if (on) {
                if (P.int(c, "prevBright", -1) < 0)
                    P.putInt(c, "prevBright", Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128))
                val cap = 255 * Cfg.modeBright[mode.coerceIn(0, 2)] / 100
                val v = minOf(P.int(c, "prevBright", 128), cap).coerceAtLeast(10)
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, v)
                capTimeout(c, cr, mode)
                val auto = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                "Aktif \u2022 " + Cfg.modeDetail[mode.coerceIn(0, 2)] + " \u2022 layar mati maks " + (Cfg.modeTimeout[mode.coerceIn(0, 2)] / 1000) + " dtk" + (if (auto) " (matikan kecerahan otomatis agar berlaku)" else "")
            } else {
                val prev = P.int(c, "prevBright", -1)
                if (prev >= 0) { Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, prev); P.putInt(c, "prevBright", -1) }
                restoreTimeout(c, cr)
                "Mode hemat mati \u2022 kecerahan dikembalikan"
            }
        } catch (e: Exception) { "Gagal: " + e.message }
    }
}

object Tracker {
    fun onBattery(c: Context): BatteryInfo? {
        val i = ChargingHelper.read(c) ?: return null
        val now = System.currentTimeMillis()
        if (now - P.long(c, "tLast", 0) > 60_000) {
            P.putLong(c, "tLast", now)
            if (i.tempC > 0f && i.tempC < 80f) {
                var sum = P.float(c, "tSum", 0f) + i.tempC
                var cnt = P.int(c, "tCnt", 0) + 1
                if (cnt > 2000) { sum /= 2f; cnt /= 2 }
                P.putFloat(c, "tSum", sum); P.putInt(c, "tCnt", cnt)
            }
            History.record(c, i.healthPct)
        }
        Calib.update(c, i.percent, i.charging)
        Samples.record(c, i)
        try { Anti.feed(c, i) } catch (e: Exception) { Crash.record(c, e) }
        if (i.percent >= 100 && System.currentTimeMillis() - P.long(c, "fullAt", 0L) > 60_000L) P.putLong(c, "fullAt", System.currentTimeMillis())
        if (P.bool(c, "modeOn", false) && P.bool(c, "auto", false)) {
            val d = if (i.percent <= 20) 2 else if (i.percent <= 50) 1 else 0
            if (d != P.int(c, "mode", 0)) { P.putInt(c, "mode", d); ModeManager.apply(c, true, d) }
        }
        return i
    }
}

object SelfTest {
    val AREAS = arrayOf("Scan", "Bersihkan", "Hemat", "Toggle", "Internet", "Realtime", "Ketik", "Baterai")
    fun iteration(i: Int): BooleanArray {
        val r = kotlin.random.Random(i); val ok = BooleanArray(8)
        val ms = LongArray(r.nextInt(1, 19)) { r.nextLong(1, 3_600_000) }
        val sh = Shares.of(ms)
        ok[0] = sh.none { it.isNaN() || it < 0f } && abs(sh.sum() - 100f) < 0.5f
        val pk = List(r.nextInt(0, 20)) { "p" + r.nextInt(0, 10) } + "self"
        val t = Clean.targets(pk, "self")
        ok[1] = !t.contains("self") && t.size == t.toSet().size
        val pct = r.nextInt(0, 101); val used = r.nextInt(0, 600); val net = r.nextInt(0, 4)
        ok[2] = Est.calc(pct, used, 2, true, net, true, 0f).rem >= Est.calc(pct, used, 0, true, net, true, 0f).rem
        ok[3] = Est.calc(pct, used, 1, true, net, true, r.nextFloat() * 100f).rem >= Est.calc(pct, used, 1, true, net, true, 0f).rem
        ok[4] = Est.calc(pct, used, 1, true, 3, true, 10f).rem <= Est.calc(pct, used, 1, true, 0, true, 10f).rem
        val e = Est.calc(pct, used, r.nextInt(0, 3), r.nextBoolean(), net, r.nextBoolean(), r.nextFloat() * 100f)
        ok[5] = e.used + e.rem == e.total && e.rem >= 0 && e.total >= 0
        val tgt = "jholy hemat baterai iqoo z9 cepat awet"
        val ty = String(CharArray(r.nextInt(0, 60)) { 'a' + r.nextInt(0, 26) })
        ok[6] = Typing.acc(tgt, ty) in 0..100 && Typing.prog(tgt, ty) in 0..100 && Typing.kpm(ty.length, r.nextLong(0, 60000)) >= 0
        val s = r.nextInt(0, 6)
        val n = Calib.next(s, r.nextInt(0, 101), r.nextBoolean(), r.nextLong(0, 100))
        val hp = Health.pct(Health.full(r.nextInt(0, 7000), r.nextInt(0, 101)), 6000)
        ok[7] = (n == s || n == s + 1) && hp in -1..100 &&
            Calc.n2(Calc.drainPerHour(100.0, 75.0, 33.55)) == "0,74" &&
            Calc.n2(Calc.drainPerSotHour(25.0, 12.67)) == "1,97" &&
            Calc.healthMah(6000, 79) == 4740 && Calc.watt(4.0, 2.0) == 8.0 &&
            Calc.tempLevel(39.9f) == 0 && Calc.tempLevel(40f) == 1 && Calc.tempLevel(43f) == 2
        return ok
    }
}
