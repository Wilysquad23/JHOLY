package com.jholy.app

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings

/** Dokter HP: membaca kondisi, log, sampel baterai dan pemakaian secara otomatis lalu memberi diagnosis + langkah perbaikan (lokal, tanpa internet). */
object Doctor {
    class Finding(val level: Int, val title: String, val fix: String) // 0 baik, 1 perhatian, 2 masalah

    class Result(val score: Int, val items: List<Finding>) {
        fun text(): String {
            val sb = StringBuilder("Skor kesehatan HP: ").append(score).append("/100\n")
            for (f in items) {
                sb.append(if (f.level == 2) "[MASALAH] " else if (f.level == 1) "[PERHATIAN] " else "[OK] ").append(f.title)
                if (f.fix.isNotEmpty()) sb.append(" -> ").append(f.fix)
                sb.append("\n")
            }
            return sb.toString()
        }
    }

    private fun drainRate(c: Context): Float {
        val s = Samples.load(c)
        if (s.size < 3 || s.last().chg) return -1f
        var k = s.size - 1
        while (k > 0 && !s[k - 1].chg) k--
        val a = s[k]; val b = s.last()
        val hrs = (b.t - a.t) / 3600000f
        if (hrs < 0.5f) return -1f
        return (a.pct - b.pct) / hrs
    }

    fun run(c: Context): Result {
        val out = ArrayList<Finding>()
        fun add(l: Int, t: String, f: String = "") { out.add(Finding(l, t, f)) }
        try {
            val i = ChargingHelper.read(c)
            if (i != null) {
                if (i.tempC >= Calc.TEMP_WARN) add(2, "Suhu baterai WARNING " + Calc.n1(i.tempC.toDouble()) + "\u00B0C (\u2265 43\u00B0C)", "Lepas casing, hentikan game/charging, jauhkan dari panas.")
                else if (i.tempC >= Calc.TEMP_HOT) add(1, "Baterai panas " + Calc.n1(i.tempC.toDouble()) + "\u00B0C (\u2265 40\u00B0C)", "Kurangi beban berat sampai suhu turun.")
                else add(0, "Suhu baterai normal (" + Calc.n1(i.tempC.toDouble()) + "\u00B0C, batas panas 40\u00B0C)")
                if (i.healthPct in 1..69) add(2, "Kesehatan baterai rendah (" + i.healthPct + "%)", "Pertimbangkan ganti baterai; batasi charge 80%.")
                else if (i.healthPct in 70..79) add(1, "Kesehatan baterai menurun (" + i.healthPct + "%)", "Aktifkan perlindungan baterai / batas 80%.")
                else if (i.healthPct >= 80) add(0, "Kesehatan baterai baik (" + i.healthPct + "%)")
            }
        } catch (_: Exception) {}
        try {
            val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (!nm.areNotificationsEnabled()) add(2, "Izin notifikasi mati", "Pengaturan > Aplikasi > jholy2 > Notifikasi > izinkan.")
            if (!ModeManager.canWrite(c)) add(1, "Izin ubah pengaturan sistem belum aktif", "Aktifkan di tab Hemat agar kecerahan & layar bisa diatur.")
            if (!UsageStatsHelper.hasPermission(c)) add(1, "Izin akses pemakaian belum aktif", "Perlu untuk SOT & daftar aplikasi boros.")
            if (!(c.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(c.packageName))
                add(2, "Masih dibatasi optimasi baterai", "Izinkan 'Tanpa batasan' agar service tidak dimatikan sistem.")
            if (!ModeManager.hasSecure(c)) add(1, "Penghemat Baterai sistem belum bisa dikontrol", "Beri izin sekali lewat adb (lihat README).")
            else add(0, "Kontrol Penghemat Baterai sistem aktif")
        } catch (_: Exception) {}
        try {
            val d = P.str(c, "dbg", "")
            val lines = d.split("\n").filter { it.isNotBlank() }
            val killed = lines.count { it.contains("onDestroy") }
            val starts = lines.count { it.contains("service start act=null") }
            if (killed >= 3) add(1, "Service dimatikan/restart " + killed + "x baru-baru ini", "Kunci aplikasi di Recent Apps dan izinkan autostart/latar belakang.")
            else if (starts > 0) add(0, "Service stabil")
            val v = lines.lastOrNull { it.contains("viz:") }
            if (v != null && v.contains("gagal")) add(1, "Visualizer musik gagal", "Pakai speaker/kabel; Bluetooth kadang tidak memberi sinyal audio.")
            else if (v != null && v.contains("izin mikrofon")) add(1, "Izin audio (visualizer) belum diberikan", "Izinkan 'Mikrofon' untuk jholy2; hanya untuk membaca spektrum, bukan merekam.")
            else if (v != null) add(0, "Visualizer musik aktif")
        } catch (_: Exception) {}
        if (AudioBrain.enabled(c)) {
            if (P.str(c, "audioEq", "") != "ok") add(1, "EQ Audio Cerdas belum menyentuh suara", "Belum ada pemutar yang mengumumkan sesi audio. Coba Spotify/VLC/Poweramp/Musicolet; YouTube umumnya tidak didukung.")
            else add(0, "Audio Cerdas aktif (" + AudioBrain.DEV[AudioBrain.dev] + ")")
        }
        if (P.str(c, "lastErr", "").isNotEmpty()) add(2, "Ada error tercatat", "Simpan/bagikan log supaya penyebabnya bisa dilacak.")
        val r = drainRate(c)
        if (r >= 0f) {
            val t = String.format("Laju turun baterai %.1f%%/jam", r)
            if (r > 20f) add(2, t, "Sangat boros: cek aplikasi teratas, matikan data/GPS, nyalakan Mode Hemat.")
            else if (r > 10f) add(1, t, "Boros (>10%/jam): kurangi layar menyala & aplikasi latar.")
            else add(0, t)
        }
        val sr = P.float(c, "sleepRate", -1f)
        if (sr >= 0f) {
            if (sr >= 1.5f) add(1, String.format("Drain saat tidur %.1f%%/jam", sr), "Nyalakan Mode Pesawat malam hari & cek aplikasi yang bangun semalam.")
            else add(0, String.format("Drain saat tidur rendah (%.1f%%/jam)", sr))
        }
        val idl = Anti.idle(c)
        if (idl != null) {
            if (idl.wakelock) add(1, "Drain semalam " + idl.drop + "% saat layar mati (dugaan wakelock)", "Cek aplikasi latar (musik, sinkron, lokasi) dan nyalakan Mode Tidur / pesawat malam hari.")
            else add(0, "Drain semalam wajar (" + idl.drop + "%)")
        }
        try {
            val mi = ActivityManager.MemoryInfo()
            (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
            if (mi.lowMemory || mi.availMem * 100 / mi.totalMem < 12) add(1, "RAM hampir penuh", "Tutup aplikasi tak terpakai.")
            val sf = StatFs(Environment.getDataDirectory().path)
            if (sf.availableBytes * 100 / sf.totalBytes < 10) add(1, "Storage hampir penuh (<10%)", "Pakai tab Pembersih.")
            val to = Settings.System.getInt(c.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 60000)
            if (to > 120000) add(1, "Layar mati otomatis lama (" + (if (to > 1800000) "tak pernah" else (to / 60000).toString() + " mnt") + ")", "Turunkan ke 30 dtk–1 mnt di tab Hemat.")
            val br = Settings.System.getInt(c.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 0)
            val auto = Settings.System.getInt(c.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == 1
            if (!auto && br > 200) add(1, "Kecerahan manual tinggi", "Turunkan atau pakai kecerahan otomatis.")
        } catch (_: Exception) {}
        try {
            if (UsageStatsHelper.hasPermission(c)) {
                val u = UsageStatsHelper.read(c, UsageStatsHelper.startOfDay())
                val bad = Anti.apps(c, u.apps, 0).filter { it.flagged }.sortedByDescending { it.pct }
                if (bad.isNotEmpty()) {
                    val b = bad.first()
                    add(1, b.app.label + " terindikasi boros: latar " + UsageStatsHelper.fmt(b.app.bgMs) + ", layar " + UsageStatsHelper.fmt(b.app.ms),
                        "Buka pengaturan baterai aplikasi itu dan batasi latar belakang.")
                }
            }
        } catch (_: Exception) {}
        var score = 100
        for (f in out) score -= if (f.level == 2) 15 else if (f.level == 1) 6 else 0
        return Result(score.coerceIn(0, 100), out.sortedByDescending { it.level })
    }
}
