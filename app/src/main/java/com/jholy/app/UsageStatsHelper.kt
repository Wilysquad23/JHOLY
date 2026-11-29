package com.jholy.app

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import java.util.Calendar

data class AppUse(val pkg: String, val label: String, val ms: Long)
class Usage(val apps: List<AppUse>, val screenMs: Long)

object UsageStatsHelper {
    fun hasPermission(ctx: Context): Boolean {
        val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        if (mode == AppOpsManager.MODE_DEFAULT)
            return ctx.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /**
     * SOT hari ini per aplikasi, dihitung dari event (RESUMED..PAUSED), dipotong saat layar mati.
     * Lebih presisi daripada queryAndAggregateUsageStats yang diketahui bisa meleset.
     */
    fun startOfDay(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun all(ctx: Context): List<AppUse> = read(ctx, startOfDay()).apps

    /**
     * SOT akurat: waktu layar menyala dihitung dari event SCREEN_INTERACTIVE / SCREEN_NON_INTERACTIVE.
     * Waktu per aplikasi memakai penghitung activity per paket, jadi dua activity yang tumpang tindih tidak dihitung dua kali.
     * Kalau jumlah aplikasi melebihi waktu layar, semuanya diskalakan turun.
     */
    fun read(ctx: Context, from: Long): Usage {
        if (!hasPermission(ctx)) return Usage(emptyList(), 0L)
        return try {
            val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val ev = usm.queryEvents(from, now)
            val e = UsageEvents.Event()
            val resumed = HashMap<String, HashSet<String>>()
            val start = HashMap<String, Long>()
            val total = HashMap<String, Long>()
            var screenOn = false; var screenStart = 0L; var screenTotal = 0L; var sawScreen = false
            fun close(pkg: String, at: Long) {
                val s = start.remove(pkg) ?: return
                if (at > s) total[pkg] = (total[pkg] ?: 0L) + (at - s)
            }
            fun closeAll(at: Long) { for (p in start.keys.toList()) close(p, at); resumed.clear() }
            while (ev.hasNextEvent()) {
                ev.getNextEvent(e)
                val pkg = e.packageName ?: continue
                when (e.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        resumed.getOrPut(pkg) { HashSet<String>() }.add(e.className ?: "")
                        if (!start.containsKey(pkg)) start[pkg] = e.timeStamp
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> {
                        val set = resumed[pkg]
                        if (set != null) {
                            set.remove(e.className ?: "")
                            if (set.isEmpty()) { resumed.remove(pkg); close(pkg, e.timeStamp) }
                        }
                    }
                    UsageEvents.Event.SCREEN_INTERACTIVE -> { screenOn = true; screenStart = e.timeStamp; sawScreen = true }
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                        if (!sawScreen) { screenOn = true; screenStart = from }
                        if (screenOn) screenTotal += (e.timeStamp - screenStart).coerceAtLeast(0L)
                        screenOn = false; sawScreen = true
                        closeAll(e.timeStamp)
                    }
                    UsageEvents.Event.DEVICE_SHUTDOWN -> { closeAll(e.timeStamp); screenOn = false; sawScreen = true }
                }
            }
            if (screenOn) screenTotal += (now - screenStart).coerceAtLeast(0L)
            else if (!sawScreen) {
                val pw = ctx.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                if (pw.isInteractive) screenTotal = now - from
            }
            closeAll(now)
            var sum = 0L
            for (v in total.values) sum += v
            val scale = if (screenTotal > 0L && sum > screenTotal) screenTotal.toDouble() / sum.toDouble() else 1.0
            val pm = ctx.packageManager
            val out = ArrayList<AppUse>()
            for ((pkg, ms0) in total) {
                val ms = (ms0 * scale).toLong()
                if (ms <= 0L || pkg == ctx.packageName) continue
                if (pm.getLaunchIntentForPackage(pkg) == null) continue
                val label = try { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() } catch (e2: Exception) { pkg }
                out.add(AppUse(pkg, label, ms))
            }
            Usage(out.sortedByDescending { it.ms }, screenTotal)
        } catch (e: Exception) { Usage(emptyList(), 0L) }
    }

    fun allOld(ctx: Context): List<AppUse> {
        if (!hasPermission(ctx)) return emptyList()
        return try {
            val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val now = System.currentTimeMillis()
            val ev = usm.queryEvents(cal.timeInMillis, now)
            val e = UsageEvents.Event()
            val open = HashMap<String, Long>()
            val total = HashMap<String, Long>()
            fun close(key: String, at: Long) {
                val s = open.remove(key) ?: return
                val pkg = key.substringBefore('|')
                if (at > s) total[pkg] = (total[pkg] ?: 0L) + (at - s)
            }
            while (ev.hasNextEvent()) {
                ev.getNextEvent(e)
                val key = (e.packageName ?: "") + "|" + (e.className ?: "")
                when (e.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> open[key] = e.timeStamp
                    UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> close(key, e.timeStamp)
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE, UsageEvents.Event.DEVICE_SHUTDOWN ->
                        open.keys.toList().forEach { close(it, e.timeStamp) }
                }
            }
            open.keys.toList().forEach { close(it, now) }
            val pm = ctx.packageManager
            val out = ArrayList<AppUse>()
            for ((pkg, ms) in total) {
                if (ms <= 0L || pkg == ctx.packageName) continue
                if (pm.getLaunchIntentForPackage(pkg) == null) continue
                val label = try { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() } catch (e2: Exception) { pkg }
                out.add(AppUse(pkg, label, ms))
            }
            out.sortedByDescending { it.ms }
        } catch (e: Exception) { emptyList() }
    }

    fun fmt(ms: Long): String {
        val m = ms / 60000
        return if (m >= 60) "${m / 60} jam ${m % 60} mnt" else "$m mnt"
    }
}
