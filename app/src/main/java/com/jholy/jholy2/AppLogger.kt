package com.jholy.jholy2
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import kotlinx.coroutines.flow.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
object AppLogger {
    private val fmt = SimpleDateFormat("dd-MM HH:mm:ss", Locale("in", "ID"))
    private val fileFmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale("in", "ID"))
    private val _logs = MutableStateFlow<List<String>>(emptyList())
    fun logs(ctx: Context): Flow<List<String>> = _logs
    fun file(ctx: Context): File { val dir = File(ctx.filesDir, "logs"); if (!dir.exists()) dir.mkdirs(); return File(dir, "jholy_log.txt") }
    fun logText(ctx: Context): String { val f = file(ctx); return if (f.exists()) f.readText() else "(log kosong)" }
    @Synchronized
    fun log(ctx: Context, tag: String, msg: String, level: String = "INFO") {
        val line = "${fmt.format(Date())} [$level][$tag] $msg"
        try { val f = file(ctx); val lines = if (f.exists()) f.readLines() else emptyList(); val kept = (lines + line).takeLast(500); f.writeText(kept.joinToString("\n")); _logs.value = kept.takeLast(100) }
        catch (e: Exception) { _logs.value = (_logs.value + line).takeLast(100) }
    }
    fun error(ctx: Context, tag: String, msg: String, e: Exception? = null) { log(ctx, tag, "$msg ${e?.let { "| ERR: ${it.message}" } ?: ""}", "ERROR") }
    fun deviceInfo(ctx: Context): String { return "Model: ${Build.MODEL} (${Build.MANUFACTURER}) | Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) | App: jholy2 v2.5 (code 6) | AllFiles: ${Environment.isExternalStorageManager()}" }
    fun clear(ctx: Context) { try { file(ctx).writeText("") } catch (e: Exception) {}; _logs.value = emptyList(); log(ctx, "LOG", "Log dihapus user") }
    fun saveToDownloads(ctx: Context): File? {
        return try { val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "JHOLY_LOGS"); if (!dir.exists()) dir.mkdirs(); val out = File(dir, "jholy_log_${fileFmt.format(Date())}.txt"); out.writeText("=== ${deviceInfo(ctx)} ===\nWaktu export: ${Date()}\n\n" + logText(ctx)); log(ctx, "LOG", "Log disimpan ke Download/JHOLY_LOGS/${out.name}"); out }
        catch (e: Exception) { error(ctx, "LOG", "Gagal simpan ke Download", e); null }
    }
    fun fileNameNow(prefix: String = "jholy_log"): String = "${prefix}_${fileFmt.format(Date())}.txt"
    fun writeToUri(ctx: Context, uri: Uri, text: String): Boolean {
        return try { ctx.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }; log(ctx, "LOG", "Log disimpan ke lokasi pilihan user: $uri"); true }
        catch (e: Exception) { error(ctx, "LOG", "Gagal simpan ke URI pilihan", e); false }
    }
    fun shareLog(ctx: Context, text: String) {
        val f = File(ctx.cacheDir, fileNameNow("jholy_log")); f.writeText(text)
        val uri = androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.provider", f)
        val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, "Log jholy2 v2.5"); putExtra(Intent.EXTRA_TEXT, text); putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        ctx.startActivity(Intent.createChooser(i, "Simpan / Upload Log ke..."))
    }
}
