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
    fun all(ctx: Context): List<AppUse> {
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
