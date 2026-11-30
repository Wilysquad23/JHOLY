package com.jholy.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import java.util.Calendar

/**
 * Mode Tidur: di jam tidur (default 00:00-05:00) jeduk & visualizer dimatikan, Penghemat Baterai sistem dinyalakan
 * (bila izin ada), dan pembaruan notifikasi dijarangkan. Pagi hari semuanya dikembalikan dan dicatat berapa % baterai turun.
 */
object SleepGuard {
    fun enabled(c: Context) = P.bool(c, "sleepOn", true)
    fun startMin(c: Context) = P.int(c, "sleepStart", 0)
    fun endMin(c: Context) = P.int(c, "sleepEnd", 300)
    fun active(c: Context) = P.bool(c, "sleepActive", false)
    fun fmt(m: Int) = String.format("%02d:%02d", m / 60, m % 60)

    private fun nowMin(): Int { val k = Calendar.getInstance(); return k.get(Calendar.HOUR_OF_DAY) * 60 + k.get(Calendar.MINUTE) }

    private fun inWindow(c: Context, m: Int): Boolean {
        val s = startMin(c); val e = endMin(c)
        if (s == e) return false
        return if (s < e) m in s until e else (m >= s || m < e)
    }

    fun tick(c: Context) {
        try {
            val want = enabled(c) && inWindow(c, nowMin())
            val on = active(c)
            if (want && !on) enter(c) else if (!want && on) exit(c)
            schedule(c)
        } catch (e: Exception) { Crash.record(c, e) }
    }

    private fun enter(c: Context) {
        val i = ChargingHelper.read(c)
        P.putBool(c, "sleepActive", true)
        P.putInt(c, "sleepPct", i?.percent ?: -1)
        P.putLong(c, "sleepAt", System.currentTimeMillis())
        var set = false
        if (i != null && !i.charging && ModeManager.hasSecure(c) && !ModeManager.sysSaverOn(c)) {
            try { Settings.Global.putInt(c.contentResolver, "low_power", 1); set = true } catch (_: Exception) {}
        }
        P.putBool(c, "sleepSetSaver", set)
        Dbg.add(c, "mode tidur MULAI " + (i?.percent ?: -1) + "% saver=" + set)
    }

    private fun exit(c: Context) {
        P.putBool(c, "sleepActive", false)
        if (P.bool(c, "sleepSetSaver", false) && !P.bool(c, "modeOn", false)) {
            try { Settings.Global.putInt(c.contentResolver, "low_power", 0) } catch (_: Exception) {}
        }
        P.putBool(c, "sleepSetSaver", false)
        val i = ChargingHelper.read(c)
        val at = P.long(c, "sleepAt", 0L)
        val p0 = P.int(c, "sleepPct", -1); val p1 = i?.percent ?: -1
        val hrs = (System.currentTimeMillis() - at) / 3600000f
        // Menit layar menyala selama jam tidur: kalau HP dipakai, angka drain tidak mewakili tidur.
        val usedMin = try { (UsageStatsHelper.read(c, at).screenMs / 60000L).toInt() } catch (_: Exception) { 0 }
        val clean = p0 >= 0 && p1 >= 0 && p1 < p0 && hrs >= 0.5f && usedMin * 60000L < (hrs * 3600000f * 0.2f)
        val rep = if (p0 < 0 || p1 < 0 || hrs <= 0f) ""
            else if (p1 >= p0) "Tidur terakhir: $p0% \u2192 $p1% (mengisi daya / stabil)"
            else if (!clean) String.format("Jam tidur terakhir: %d%% \u2192 %d%% tetapi layar menyala %d mnt \u2014 tidak dihitung sebagai drain tidur", p0, p1, usedMin)
            else String.format("Tidur terakhir: %d%% \u2192 %d%% (\u2212%d%%) dalam %.1f jam \u2022 %.1f%%/jam", p0, p1, p0 - p1, hrs, (p0 - p1) / hrs)
        P.putStr(c, "sleepReport", rep)
        P.putFloat(c, "sleepRate", if (clean) (p0 - p1) / hrs else -1f)
        Dbg.add(c, "mode tidur SELESAI " + rep)
    }

    /** Alarm hemat daya (tanpa wakeup eksak) agar batas jam tidur terdeteksi walau HP diam. */
    private fun schedule(c: Context) {
        if (!enabled(c)) return
        val k = Calendar.getInstance(); val now = k.timeInMillis
        var best = Long.MAX_VALUE
        for (m in intArrayOf(startMin(c), endMin(c))) {
            val t = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, m / 60); set(Calendar.MINUTE, m % 60); set(Calendar.SECOND, 5); set(Calendar.MILLISECOND, 0) }
            if (t.timeInMillis <= now) t.add(Calendar.DAY_OF_YEAR, 1)
            if (t.timeInMillis < best) best = t.timeInMillis
        }
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(c, 10, Intent(c, BootReceiver::class.java).setAction(BatteryMonitorService.ACT_RESTART),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, best, pi)
    }
}
