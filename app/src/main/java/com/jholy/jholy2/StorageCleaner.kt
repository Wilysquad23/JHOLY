package com.jholy.jholy2
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import java.io.File
object StorageCleaner {
    fun hasAllFilesAccess(): Boolean = Environment.isExternalStorageManager()
    fun requestAllFilesAccess(ctx: Context) {
        AppLogger.log(ctx, "STORAGE", "Minta izin All Files Access, status sebelum=${hasAllFilesAccess()}")
        val i = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${ctx.packageName}"))
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); ctx.startActivity(i)
    }
    fun openSystemStorage(ctx: Context) { ctx.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    fun calcCleanable(ctx: Context): Long {
        var total = 0L
        fun size(f: File?): Long { if (f==null||!f.exists()) return 0L; if (f.isFile) return f.length(); return f.listFiles()?.sumOf { size(it) } ?: 0L }
        total += size(ctx.cacheDir); total += size(ctx.externalCacheDir); total += size(File(ctx.filesDir, "tmp")); return total
    }
    fun cleanOwnCache(ctx: Context): Long {
        val before = calcCleanable(ctx)
        ctx.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        ctx.externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
        AppLogger.log(ctx, "STORAGE", "Bersihkan cache JHOLY: ${before/1024} KB, AllFiles=${hasAllFilesAccess()}")
        return before
    }
}
