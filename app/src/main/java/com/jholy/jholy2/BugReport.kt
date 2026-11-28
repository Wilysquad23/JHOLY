package com.jholy.jholy2
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
object BugReport {
    val CHECKLIST = listOf(
        "Penghemat tidak jalan terus / mati sendiri",
        "Toggle Mode Hemat tidak sinkron (ON tapi tulisan OFF)",
        "Notifikasi sisa baterai loncat / tidak sama dengan app",
        "Notifikasi jeduk tidak jalan saat musik",
        "Notifikasi jeduk terlalu cepat / terlalu lambat",
        "SOT terpakai reset ke 0 / tidak akurat",
        "Pembersih Storage 0 KB / tidak ada akses storage",
        "Notifikasi hilang / tidak tampil",
        "App force close / crash",
        "Lainnya (tulis di catatan)"
    )
    fun buildReport(ctx: Context, checked: List<String>, catatan: String): String {
        val sb = StringBuilder()
        sb.appendLine("=== LAPORAN BUG JHOLY2 v2.5 ===")
        sb.appendLine(AppLogger.deviceInfo(ctx))
        sb.appendLine("Waktu: ${java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale("in","ID")).format(java.util.Date())}")
        sb.appendLine(); sb.appendLine("YANG TIDAK BERFUNGSI:")
        if (checked.isEmpty()) sb.appendLine("- (tidak ada yang dicentang)") else checked.forEach { sb.appendLine("- $it") }
        sb.appendLine(); sb.appendLine("CATATAN USER:"); sb.appendLine(if (catatan.isBlank()) "-" else catatan)
        sb.appendLine(); sb.appendLine("=== LOG TERAKHIR 100 BARIS ===")
        val lines = AppLogger.logText(ctx).lines().takeLast(100)
        if (lines.isEmpty() || lines == listOf("(log kosong)")) sb.appendLine("(log kosong)") else lines.forEach { sb.appendLine(it) }
        return sb.toString()
    }
    fun saveReportToDownloads(ctx: Context, report: String): File? {
        return try { val dir = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "JHOLY_LOGS"); if (!dir.exists()) dir.mkdirs(); val out = File(dir, AppLogger.fileNameNow("laporan_jholy2")); out.writeText(report); AppLogger.log(ctx, "LAPORAN", "Laporan disimpan ke Download/JHOLY_LOGS/${out.name}"); out }
        catch (e: Exception) { AppLogger.error(ctx, "LAPORAN", "Gagal simpan laporan ke Download", e); null }
    }
    fun shareReport(ctx: Context, report: String) {
        val f = File(ctx.cacheDir, AppLogger.fileNameNow("laporan_jholy2")); f.writeText(report)
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.provider", f)
        val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, "Laporan Bug jholy2 v2.5"); putExtra(Intent.EXTRA_TEXT, report); putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        ctx.startActivity(Intent.createChooser(i, "Kirim / Upload Laporan ke..."))
    }
    fun copyText(ctx: Context, text: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cm.setPrimaryClip(android.content.ClipData.newPlainText("Laporan jholy2", text))
    }
}
