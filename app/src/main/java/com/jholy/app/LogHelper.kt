package com.jholy.app

import android.app.Activity
import android.app.ActivityManager
import android.os.StatFs
import android.provider.Settings
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.MediaStore
import java.io.File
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
        sb.append("\n-- Profil HP --\n")
        try {
            val mi = ActivityManager.MemoryInfo()
            (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
            sb.append("RAM: ").append(mi.totalMem / 1048576).append(" MB total, ").append(mi.availMem / 1048576).append(" MB bebas, lowMemory=").append(mi.lowMemory).append("\n")
            val sf = StatFs(Environment.getDataDirectory().path)
            sb.append("Storage data: ").append(sf.availableBytes / 1048576).append(" MB bebas dari ").append(sf.totalBytes / 1048576).append(" MB\n")
            sb.append("Penghemat Baterai sistem: ").append(ModeManager.sysSaverOn(c)).append(" | izin kontrol: ").append(ModeManager.hasSecure(c)).append("\n")
            sb.append("Mode tidur: ").append(SleepGuard.enabled(c)).append(" ").append(SleepGuard.fmt(SleepGuard.startMin(c))).append("-").append(SleepGuard.fmt(SleepGuard.endMin(c))).append(" aktif=").append(SleepGuard.active(c)).append(" | ").append(P.str(c, "sleepReport", "-")).append("\n")
            sb.append("Kecerahan: ").append(Settings.System.getInt(c.contentResolver, Settings.System.SCREEN_BRIGHTNESS, -1))
                .append("/255, otomatis=").append(Settings.System.getInt(c.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, -1)).append("\n")
            sb.append("Timeout layar: ").append(Settings.System.getInt(c.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, -1) / 1000).append(" dtk\n")
            sb.append("Health 6 bulan terakhir (%): ").append(History.last6(c).joinToString(", ")).append("\n")
        } catch (e: Exception) { sb.append("Profil: gagal baca ").append(e.message).append("\n") }
        try {
            val ud = UsageStatsHelper.read(c, UsageStatsHelper.startOfDay())
            sb.append("SOT hari ini: layar menyala ").append(UsageStatsHelper.fmt(ud.screenMs))
                .append(", jumlah per aplikasi ").append(UsageStatsHelper.fmt(ud.apps.sumOf { it.ms })).append("\n")
            val full = P.long(c, "fullAt", 0L)
            if (full > 0L) {
                val uf = UsageStatsHelper.read(c, full)
                sb.append("SOT sejak terakhir penuh (").append(SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date(full)))
                    .append("): layar menyala ").append(UsageStatsHelper.fmt(uf.screenMs)).append("\n")
            }
            sb.append("Aplikasi teratas hari ini:\n")
            ud.apps.take(10).forEach { sb.append("  - ").append(it.label).append(" (").append(it.pkg).append("): ").append(UsageStatsHelper.fmt(it.ms)).append("\n") }
        } catch (e: Exception) { sb.append("SOT: gagal baca ").append(e.message).append("\n") }
        try { sb.append("\n-- Anti-Boros (angka bisa dicek ulang) --\n").append(antiText(c)) } catch (e: Exception) { sb.append("Anti-Boros: gagal ").append(e.message).append("\n") }
        try { sb.append("\n-- Efek suara sistem --\nPaket vivo audiofx: ").append(VivoFx.installed(c)).append("\n").append(VivoFx.effectsDump()) } catch (_: Exception) {}
        try { sb.append("\n-- Diagnosis otomatis (Dokter HP) --\n").append(Doctor.run(c).text()) } catch (e: Exception) { sb.append("Dokter gagal: ").append(e.message).append("\n") }
        sb.append("\n-- Peristiwa service (terbaru di bawah) --\n")
        sb.append(P.str(c, "dbg", "(kosong)")).append("\n")
        sb.append("-- Error terakhir --\n")
        sb.append(P.str(c, "lastErr", "(tidak ada)")).append("\n")
        return sb.toString()
    }


    /** Semua angka Anti-Boros beserta rumusnya, supaya bisa dicocokkan dengan hitungan tangan. */
    fun antiText(c: Context): String {
        val sb = StringBuilder()
        val i = ChargingHelper.read(c)
        val win = Anti.window(c)
        val from = Anti.windowStart(c, win)
        val hrs = Anti.windowHours(c, win)
        val used = Anti.usedPct(c, win)
        sb.append("Jendela: ").append(if (win == 1) "sejak terakhir penuh" else "hari ini").append(" mulai ")
            .append(SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date(from))).append(" (").append(Calc.n2(hrs)).append(" jam)\n")
        sb.append("Baterai terpakai: ").append(Calc.n1(used)).append("% (akumulasi penurunan, tanpa saat mengisi) | layar nyala ")
            .append(Calc.n1(P.float(c, if (win == 1) "disFullOn" else "disDayOn", 0f).toDouble())).append("% | layar mati ")
            .append(Calc.n1(P.float(c, if (win == 1) "disFullOff" else "disDayOff", 0f).toDouble())).append("%\n")
        sb.append("Drain per jam = ").append(Calc.n1(used)).append(" / ").append(Calc.n2(hrs)).append(" = ").append(Anti.drainText(c)).append(if (Anti.drainIsRolling(c)) " (jendela < 1 jam: memakai rata-rata 24 jam terakhir)" else "").append("\n")
        val ud = UsageStatsHelper.read(c, from)
        if (i != null) {
            val s = Anti.sot(c, i.percent, ud.screenMs, 0)
            sb.append("SOT: terpakai ").append(Calc.fmtMin(s.usedMin)).append(" | ")
            if (s.measured) sb.append("drain SOT = ").append(Calc.n1(s.usedPct)).append(" / ").append(Calc.n2(s.sotHours)).append(" = ").append(Calc.n2(s.drainSot))
                .append("%/jam SOT | sisa SOT = ").append(i.percent).append(" / ").append(Calc.n2(s.drainSot)).append(" = ").append(Calc.fmtMin(s.remMin))
                .append(" | total ").append(Calc.fmtMin(s.totalMin)).append("\n")
            else sb.append("belum cukup data untuk drain SOT\n")
        }
        sb.append("Validasi SOT: layar menyala (event layar) ").append(UsageStatsHelper.fmt(ud.screenMs))
            .append(" | jumlah foreground app (event) ").append(UsageStatsHelper.fmt(ud.apps.sumOf { it.ms }))
            .append(" | totalTimeInForeground (UsageStats) ").append(if (ud.aggFgMs > 0L) UsageStatsHelper.fmt(ud.aggFgMs) else "tidak tersedia (jendela bukan hari penuh)").append("\n")
        if (i != null) {
            sb.append("Kesehatan: ").append(ChargingHelper.DESIGN_MAH).append(" mAh x ").append(i.healthPct).append("% = ")
                .append(Calc.healthMah(ChargingHelper.DESIGN_MAH, i.healthPct)).append(" mAh (kapasitas penuh terukur ").append(i.fullMah).append(" mAh)\n")
            sb.append("Daya cas: ").append(Calc.n2(i.voltV.toDouble())).append(" V x ").append(i.currentMa).append(" mA = ")
                .append(Calc.n1(Anti.chargeW(i))).append(" W (charging=").append(i.charging).append(", batas charger ").append(Calc.MAX_CHARGE_W).append(" W)\n")
            sb.append("Suhu: ").append(Calc.n1(i.tempC.toDouble())).append("\u00B0C = ").append(Calc.tempLabel(i.tempC)).append(" (Panas \u2265 40, Warning \u2265 43)\n")
        }
        sb.append("Idle semalam: ").append(Anti.idleText(c)).append("\n")
        val bad = Anti.apps(c, ud.apps, win).filter { it.flagged }
        sb.append("App terindikasi boros: ").append(if (bad.isEmpty()) "tidak ada" else "").append("\n")
        bad.forEach { sb.append("  - ").append(it.app.label).append(": layar ").append(UsageStatsHelper.fmt(it.app.ms)).append(", latar ")
            .append(UsageStatsHelper.fmt(it.app.bgMs)).append(", perkiraan ").append(Calc.n2(it.drainHr)).append("%/jam\n") }
        sb.append("Pengingat batas cas: ").append(P.int(c, "chgLimit", 0).let { if (it == 0) "mati" else "" + it + "%" }).append("\n")
        return sb.toString()
    }

    /** Pertanyaan siap pakai + log, untuk ditempel ke AI (Claude, ChatGPT, Gemini). */
    fun aiText(c: Context): String =
        "Kamu analis performa dan baterai Android. Di bawah ini log dari aplikasi jholy2 di HP saya (vivo iQOO, OriginOS, Android 16). " +
        "Pelajari kondisi HP saya, lalu jawab dalam bahasa Indonesia yang singkat dan konkret:\n" +
        "1. Apa yang tampak salah atau tidak normal (service mati sendiri, izin kurang, health baterai, suhu, boros)?\n" +
        "2. Aplikasi mana yang paling boros dan apa yang sebaiknya saya lakukan?\n" +
        "3. Langkah pengaturan OriginOS/Android yang tepat, berurutan, untuk memperbaikinya.\n" +
        "4. Periksa bagian 'Diagnosis otomatis' dan beri tahu mana yang paling berdampak, urut dari prioritas tertinggi.\n" +
        "5. Kalau ada baris 'viz:' di peristiwa service, jelaskan apakah sinkron musik jalan.\n\n" + text(c)

    /** Hapus riwayat log di aplikasi dan semua file di Download/JHOLY_LOGS. Mengembalikan jumlah file yang terhapus. */
    fun clearAll(c: Context): Int {
        P.putStr(c, "dbg", ""); P.putStr(c, "lastErr", "")
        var n = 0
        try {
            n += c.contentResolver.delete(MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?", arrayOf("Download/JHOLY_LOGS%"))
        } catch (e: Exception) {}
        try {
            val d = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "JHOLY_LOGS")
            val l = d.listFiles()
            if (l != null) for (f in l) { if (f.delete()) n++ }
        } catch (e: Exception) {}
        return n
    }

    /** Simpan ke Download/JHOLY_LOGS/ (tanpa izin tambahan, lewat MediaStore). */
    fun saveDownload(c: Context, text: String): String = insertDownload(c, fileName(), text)

    /** Simpan dengan nama tetap; kalau sudah ada, tidak membuat salinan ganda. */
    fun saveDownloadNamed(c: Context, name: String, text: String): String {
        val exists = try {
            c.contentResolver.query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, arrayOf(MediaStore.MediaColumns._ID),
                MediaStore.MediaColumns.DISPLAY_NAME + "=? AND " + MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?",
                arrayOf(name, Environment.DIRECTORY_DOWNLOADS + "/JHOLY_LOGS%"), null)?.use { it.count > 0 } ?: false
        } catch (_: Exception) { false }
        return if (exists) "Download/JHOLY_LOGS/" + name else insertDownload(c, name, text)
    }

    private fun insertDownload(c: Context, name: String, text: String): String {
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
