package com.jholy.app

import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.Process

/** Mengukur cache tiap aplikasi (butuh Akses Penggunaan) dan mencatat alasan kalau gagal, supaya tidak diam-diam 0 KB. */
object CacheHelper {
    class C(val pkg: String, val label: String, val bytes: Long)
    class Res(val list: List<C>, val tried: Int, val failed: Int, val err: String)

    fun scan(ctx: Context): Res {
        if (!UsageStatsHelper.hasPermission(ctx)) return Res(emptyList(), 0, 0, "Akses Penggunaan belum aktif")
        val ssm = ctx.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
        val pm = ctx.packageManager
        val me = Process.myUserHandle()
        val out = ArrayList<C>()
        var tried = 0; var failed = 0; var err = ""
        for (ai in pm.getInstalledApplications(0)) {
            tried++
            var bytes = -1L
            try { bytes = ssm.queryStatsForPackage(ai.storageUuid, ai.packageName, me).cacheBytes }
            catch (e: Exception) {
                try { bytes = ssm.queryStatsForUid(ai.storageUuid, ai.uid).cacheBytes }
                catch (e2: Exception) { failed++; if (err.isEmpty()) err = e2.javaClass.simpleName + ": " + (e2.message ?: "") }
            }
            if (bytes > 0L) out.add(C(ai.packageName, pm.getApplicationLabel(ai).toString(), bytes))
        }
        Dbg.add(ctx, "cache scan: " + tried + " app, gagal " + failed + ", ketemu " + out.size + (if (err.isNotEmpty()) " err=" + err else ""))
        return Res(out.sortedByDescending { it.bytes }, tried, failed, err)
    }
}
