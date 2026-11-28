package com.jholy.app

import android.os.Environment
import java.io.File

/** Pemindai file sampah di penyimpanan internal. Hanya menyentuh jenis file yang jelas sementara. */
object Junk {
    class Hit(val file: File, val size: Long, val cat: Int)

    const val C_TMP = 0
    const val C_LOG = 1
    const val C_BAK = 2
    const val C_THUMB = 3
    const val C_APK = 4
    val NAMES = arrayOf("File sementara (.tmp, .temp)", "Log lama (.log)", "Cadangan lama (.bak, .old)", "Thumbnail (.thumbnails)", "APK installer di Download")

    fun scan(): List<Hit> {
        val out = ArrayList<Hit>()
        val root = Environment.getExternalStorageDirectory()
        val walk = root.walkTopDown().maxDepth(8).onEnter { d -> d.name != "Android" && d.name != "JHOLY_LOGS" }
        for (f in walk) {
            if (!f.isFile) continue
            val n = f.name.lowercase()
            val p = f.path.replace('\\', '/')
            val cat = when {
                p.contains("/.thumbnails/") || n.startsWith(".thumbdata") -> C_THUMB
                n.endsWith(".tmp") || n.endsWith(".temp") -> C_TMP
                n.endsWith(".log") -> C_LOG
                n.endsWith(".bak") || n.endsWith(".old") -> C_BAK
                n.endsWith(".apk") && p.contains("/Download/") -> C_APK
                else -> -1
            }
            if (cat >= 0) out.add(Hit(f, f.length(), cat))
            if (out.size >= 5000) break
        }
        return out
    }

    fun delete(hits: List<Hit>): Long {
        var freed = 0L
        for (h in hits) { try { if (h.file.delete()) freed += h.size } catch (_: Exception) {} }
        return freed
    }

    fun mb(b: Long): String = String.format(java.util.Locale.US, "%.1f MB", b / 1048576.0)
}
