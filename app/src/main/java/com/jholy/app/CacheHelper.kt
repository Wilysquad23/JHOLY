package com.jholy.app

import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.Process
import android.os.storage.StorageManager

/** Mengukur cache tiap aplikasi (butuh Akses Penggunaan). Menghapusnya lewat layar resmi sistem ACTION_CLEAR_APP_CACHE. */
object CacheHelper {
    class C(val pkg: String, val label: String, val bytes: Long)

    fun scan(ctx: Context): List<C> {
        if (!UsageStatsHelper.hasPermission(ctx)) return emptyList()
        val ssm = ctx.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
        val pm = ctx.packageManager
        val me = Process.myUserHandle()
        val out = ArrayList<C>()
        for (ai in pm.getInstalledApplications(0)) {
            if (pm.getLaunchIntentForPackage(ai.packageName) == null) continue
            try {
                val st = ssm.queryStatsForPackage(StorageManager.UUID_DEFAULT, ai.packageName, me)
                if (st.cacheBytes > 0L) out.add(C(ai.packageName, pm.getApplicationLabel(ai).toString(), st.cacheBytes))
            } catch (e: Exception) {}
        }
        return out.sortedByDescending { it.bytes }
    }
}
