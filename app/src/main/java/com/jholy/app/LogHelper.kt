package com.jholy.app

import android.app.Activity
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LogHelper {
    private fun stamp(): String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    fun fileName(): String = "JHOLY_log_" + stamp() + ".txt"

    fun hasAllFiles(): Boolean = if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager() else true

    fun text(c: Context): String {
        val sb = StringBuilder()
        sb.append("=== JHOLY LOG ===\n")
        sb.append("Waktu   : ").append(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())).append("\n")
        sb.append("Versi   : jholy2 v").append(Cfg.VERSION).append("\n")
        sb.append("HP      : ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL)
            .append(" | Android ").append(Build.VERSION.RELEASE).append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n")
        try {
            val i = ChargingHelper.read(c)
            if (i != null) sb.append("Baterai : ").append(i.percent).append("% ").append(i.tempC).append("C ")
                .append(i.voltV).append("V ").append(i.currentMa).append("mA charging=").append(i.charging)
                .append(" health=").append(i.healthPct).append("% cycle=").append(i.cycle).append("\n")
        } catch (e: Exception) { sb.append("Baterai : gagal baca ").append(e.message).append("\n") }
        sb.append("\n-- Pengaturan --\n")
        sb.append("notifOn=").append(P.bool(c, "notifOn", true))
            .append(" modeOn=").append(P.bool(c, "modeOn", false))
            .append(" mode=").append(P.int(c, "mode", 0))
            .append(" auto=").append(P.bool(c, "auto", false))
            .append(" jeduk=").append(P.bool(c, "jeduk", true)).append("\n")
        try {
            sb.append("Izin notifikasi : ").append((c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).areNotificationsEnabled()).append("\n")
            sb.append("Izin ubah sistem: ").append(ModeManager.canWrite(c)).append("\n")
            sb.append("Izin pemakaian  : ").append(UsageStatsHelper.hasPermission(c)).append("\n")
            sb.append("Akses semua file: ").append(hasAllFiles()).append("\n")
            sb.append("Tanpa batasan baterai: ").append((c.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(c.packageName)).append("\n")
        } catch (e: Exception) { sb.append("Izin: gagal baca ").append(e.message).append("\n") }
        sb.append("\n-- Peristiwa service (terbaru di bawah) --\n")
        sb.append(P.str(c, "dbg", "(kosong)")).append("\n")
        sb.append("-- Error terakhir --\n")
        sb.append(P.str(c, "lastErr", "(tidak ada)")).append("\n")
        return sb.toString()
    }

    /** Simpan ke Download/JHOLY_LOGS/ (tanpa izin tambahan, lewat MediaStore). */
    fun saveDownload(c: Context, text: String): String {
        val name = fileName()
        val v = ContentValues()
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        v.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
        v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/JHOLY_LOGS")
        val uri = c.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)
            ?: throw IllegalStateException("MediaStore menolak membuat file")
        c.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
        return "Download/JHOLY_LOGS/" + name
    }

    /** Tulis ke lokasi yang dipilih lewat File Picker. */
    fun write(c: Context, uri: Uri, text: String) {
        c.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) }
    }

    fun share(a: Activity, subject: String, text: String) {
        val i = Intent(Intent.ACTION_SEND)
        i.type = "text/plain"
        i.putExtra(Intent.EXTRA_SUBJECT, subject)
        i.putExtra(Intent.EXTRA_TEXT, if (text.length > 60000) text.takeLast(60000) else text)
        a.startActivity(Intent.createChooser(i, "Bagikan / Upload"))
    }
}
