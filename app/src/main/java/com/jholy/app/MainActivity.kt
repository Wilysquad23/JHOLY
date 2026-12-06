package com.jholy.app

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.SoundEffectConstants
import android.view.View
import android.widget.*
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var u: Ui
    private lateinit var scroll: ScrollView
    private lateinit var content: LinearLayout
    private val h = Handler(Looper.getMainLooper())
    private var ticks = 0
    private var apps: List<AppUse> = emptyList()
    private var sotMs = 0L
    private var info: BatteryInfo? = null
    private var filter = 0
    private var query = ""
    private var typed = ""
    private var t0 = 0L
    private var guard = false
    private var testRunning = false
    private var shownStep = -1
    private val TGT = "jholy hemat baterai iqoo z9 cepat awet"

    private lateinit var catTv: TextView
    private lateinit var modeSw: Switch
    private lateinit var notifSw: Switch
    private lateinit var stBtn: Button
    private lateinit var stInfo: TextView
    private var syncing = false
    private var realDrain = -1f
    private lateinit var tDrain: TextView; private lateinit var tIdle: TextView; private lateinit var tvChargeTitle: TextView
    private lateinit var aStatus: TextView; private lateinit var aTag: TextView; private lateinit var aAdvBox: LinearLayout
    private lateinit var aApps: LinearLayout; private lateinit var aIdle: TextView; private lateinit var aLimRow: LinearLayout
    private var boros: Map<String, Anti.Boros> = emptyMap()
    private var lastUsage: Usage? = null
    private var advSig = ""; private var appSig = ""
    private val RC_CACHE = 78
    private lateinit var cacheBox: LinearLayout
    private lateinit var cacheRes: TextView
    private val pages = ArrayList<LinearLayout>()
    private val navBtns = ArrayList<Button>()
    private lateinit var navRow: LinearLayout
    private lateinit var bottomBar: LinearLayout
    private lateinit var setupBox: LinearLayout
    private lateinit var setupTag: TextView
    private var lastSetupSig = ""
    private lateinit var chartView: BatteryChart
    private lateinit var chartInfo: TextView
    private lateinit var micBtn: Button
    private lateinit var boptBtn: Button
    private lateinit var sysInfo: TextView
    private lateinit var junkRes: TextView
    private lateinit var junkDel: Button
    private lateinit var apkDel: Button
    private var junk: List<Junk.Hit> = emptyList()
    private var pendingLog = ""
    private val RC_LOG = 77

    private lateinit var modeCard: LinearLayout
    private lateinit var nTag: TextView; private lateinit var nSub: TextView; private lateinit var nWarn: Button
    private lateinit var modeTag: TextView; private lateinit var modeSub: TextView; private lateinit var modeStatus: TextView
    private lateinit var modesBox: LinearLayout; private lateinit var modeEst: TextView; private lateinit var modeMsg: TextView
    private lateinit var btnWrite: Button
    private lateinit var tvPct: TextView; private lateinit var tvHot: TextView; private lateinit var tvBoros: TextView
    private lateinit var hBar: ProgressBar; private lateinit var hBarTx: TextView
    private lateinit var tTemp: TextView; private lateinit var tHealth: TextView; private lateinit var tEst: TextView
    private lateinit var tvChargeState: TextView; private lateinit var tvChargeSub: TextView; private lateinit var scanMsg: TextView
    private lateinit var calTag: TextView; private lateinit var calProg: TextView; private lateinit var calBar: ProgressBar
    private lateinit var calBox: LinearLayout; private lateinit var calBtn: Button; private lateinit var calInfo: TextView
    private lateinit var hvBig: TextView; private lateinit var hvCalc: TextView; private lateinit var hvDes: TextView
    private lateinit var hvCur: TextView; private lateinit var hvBar: ProgressBar; private lateinit var hvLost: TextView
    private lateinit var tvCycle: TextView; private lateinit var tvAvgT: TextView; private lateinit var tvVolt: TextView
    private lateinit var tvDeg: TextView; private lateinit var tvPred: TextView; private lateinit var chart: LinearLayout; private lateinit var hvMsg: TextView
    private lateinit var netTag: TextView; private lateinit var netInfo: TextView; private lateinit var netBox: LinearLayout
    private lateinit var hapSub: TextView; private lateinit var hapVal: TextView; private lateinit var ksVal: TextView
    private lateinit var tgtTv: TextView; private lateinit var ti: EditText
    private lateinit var kKpm: TextView; private lateinit var kAcc: TextView; private lateinit var kPrg: TextView; private lateinit var kBar: ProgressBar
    private lateinit var kRes: TextView; private lateinit var kbBox: LinearLayout; private lateinit var kbTitle: TextView
    private lateinit var sTag: TextView; private lateinit var sDesc: TextView; private lateinit var sUsed: TextView
    private lateinit var sRem: TextView; private lateinit var sTot: TextView; private lateinit var sBar: ProgressBar; private lateinit var sMsg: TextView
    private lateinit var scanPanel: LinearLayout; private lateinit var cleanPanel: LinearLayout
    private lateinit var tabBtns: List<Button>
    private lateinit var filterBtns: List<Button>
    private lateinit var appsBox: LinearLayout; private lateinit var cntTv: TextView; private lateinit var tmah: TextView
    private lateinit var reviewBox: LinearLayout
    private lateinit var permBtn: Button; private lateinit var cleanRes: TextView
    private lateinit var tBadge: TextView; private lateinit var tProg: TextView; private lateinit var tBar: ProgressBar
    private lateinit var areasBox: LinearLayout; private lateinit var tGo: Button

    private val battReceiver = object : BroadcastReceiver() { override fun onReceive(c: Context?, i: Intent?) { safe { refresh() } } }
    private val loop = object : Runnable {
        override fun run() {
            safe { refresh() }
            if (ticks % 10 == 0) safe { loadUsage(); renderApps(); renderSetup(); renderChart() }
            ticks++
            h.postDelayed(this, 3000)
        }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        u = Ui(this)
        if (P.str(this, "errVer", "") != Cfg.VERSION) { P.putStr(this, "lastErr", ""); P.putStr(this, "errVer", Cfg.VERSION) }
        scroll = ScrollView(this).apply { setBackgroundColor(u.bg); isVerticalScrollBarEnabled = false }
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(u.dp(16), u.dp(12), u.dp(16), u.dp(28)) }
        scroll.addView(content)
        bottomBar = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = u.rr(u.card, 0) }
        val rootLay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(u.bg) }
        rootLay.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        rootLay.addView(View(this).apply { setBackgroundColor(u.line) }, LinearLayout.LayoutParams(-1, 1))
        rootLay.addView(bottomBar, LinearLayout.LayoutParams(-1, -2))
        setContentView(rootLay)
        ViewCompat.setOnApplyWindowInsetsListener(rootLay) { v, ins ->
            val bars = ins.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom); WindowInsetsCompat.CONSUMED
        }
        safe { buildCat() }
        buildNav()
        val root = content
        content = pages[0]; safe { buildHero() }; safe { buildSot() }; safe { buildDoctor() }; safe { buildCrash() }; safe { buildSetup() }
        content = pages[1]; safe { u.pageHead(content, "Hemat", "Mode hemat, tidur, layar, notifikasi") }; safe { buildMode() }; safe { buildAnti() }; safe { buildSleep() }; safe { buildScreen() }; safe { buildNotif() }
        content = pages[2]; safe { u.pageHead(content, "Audio", "Equalizer, preset, efek suara") }; safe { buildEq() }; safe { buildAudio() }; safe { buildFx() }
        content = pages[3]; safe { u.pageHead(content, "Baterai", "Kesehatan dan riwayat baterai") }; safe { buildHealth() }; safe { buildChart() }
        content = pages[4]; safe { u.pageHead(content, "Alat", "Pembersih, log, dan bantuan") }; safe { buildTabs() }; safe { buildLog() }
        content = LinearLayout(this)
        safe { buildDevice() }; safe { buildCalibration() }; safe { buildNet() }; safe { buildTyping() }; safe { buildTest() }; safe { buildApk() }
        content = root
        showPage(P.int(this, "page", 0).coerceIn(0, 4), false)
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    override fun onResume() {
        super.onResume()
        P.putBool(this, "uiVisible", true)
        ticks = 0; shownStep = -1
        val f = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(battReceiver, f, Context.RECEIVER_NOT_EXPORTED) else registerReceiver(battReceiver, f)
        safe {
            loadUsage(); renderApps(); renderModes(); renderNets(); renderHistory(); renderSetup(); renderChart()
            permBtn.visibility = if (UsageStatsHelper.hasPermission(this)) View.GONE else View.VISIBLE
            btnWrite.visibility = if (ModeManager.canWrite(this)) View.GONE else View.VISIBLE
            renderStorage()
        }
        ensureService(); refreshNotifUi()
        h.post(loop)
    }

    override fun onPause() {
        super.onPause(); h.removeCallbacks(loop)
        P.putBool(this, "uiVisible", false)
        try { unregisterReceiver(battReceiver) } catch (_: Exception) {}
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(code, perms, res)
        refreshNotifUi(); ensureService(); safe { renderSetup() }
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == RC_CACHE) {
            toast(if (res == RESULT_OK) "Cache semua aplikasi dibersihkan." else "Pembersihan cache dibatalkan atau tidak lengkap.")
            scanCache()
        }
        if (req == RC_LOG && res == RESULT_OK) {
            val uri = data?.data
            if (uri != null) {
                try { LogHelper.write(this, uri, pendingLog); toast("Log tersimpan di lokasi pilihanmu.") }
                catch (e: Exception) { Crash.record(this, e); toast("Gagal menyimpan log: " + e.message) }
            }
        }
    }

    private fun modeLabel(): String = Cfg.modeNames[P.int(this, "mode", 0).coerceIn(0, 2)] + (if (P.bool(this, "auto", false)) " \u2022 otomatis" else "")

    private fun safe(f: () -> Unit) { try { f() } catch (e: Exception) { Crash.record(this, e) } }

    private val Color_WHITE = android.graphics.Color.WHITE
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun open(i: Intent) { try { startActivity(i) } catch (e: Exception) { toast("Tidak bisa membuka pengaturan") } }
    private fun ensure(parent: LinearLayout, label: String, title: String, desc: String, defOpen: Boolean = true): Pair<LinearLayout, TextView> {
        val tag = TextView(this).apply { textSize = 11f; setTextColor(u.grey); setTypeface(typeface, android.graphics.Typeface.BOLD) }
        val body = u.section(parent, label, title, label, tag, desc, defOpen)
        return Pair(body, tag)
    }

    // ---------- Navigasi 5 halaman ----------
    private fun buildNav() {
        val names = arrayOf("Beranda", "Hemat", "Audio", "Baterai", "Alat")
        val icons = arrayOf("\u2302", "\u263E", "\u266B", "\u26A1", "\u2699")
        navRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setPadding(u.dp(8), u.dp(6), u.dp(8), u.dp(6))
        }
        for (i in names.indices) {
            val b = Button(this).apply {
                text = icons[i] + "\n" + names[i]; isAllCaps = false; textSize = 11f; setTextColor(u.grey)
                minHeight = 0; minimumHeight = 0; setPadding(0, u.dp(4), 0, u.dp(4)); setLineSpacing(0f, 0.95f)
                setOnClickListener { showPage(i, true) }
            }
            navBtns.add(b); navRow.addView(b, LinearLayout.LayoutParams(0, u.dp(52), 1f).apply { leftMargin = u.dp(2); rightMargin = u.dp(2) })
            pages.add(LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE })
        }
        bottomBar.addView(navRow, LinearLayout.LayoutParams(-1, -2))
        for (p in pages) content.addView(p)
    }

    private fun showPage(i: Int, jump: Boolean) {
        for (k in pages.indices) pages[k].visibility = if (k == i) View.VISIBLE else View.GONE
        for (k in navBtns.indices) { navBtns[k].background = if (k == i) u.rr(u.inC, 16, u.blue) else u.rr(u.card, 16); navBtns[k].setTextColor(if (k == i) u.blue else u.grey) }
        P.putInt(this, "page", i)
        if (i == 0) try { renderDoctor() } catch (_: Exception) {}
        if (jump) scroll.post { scroll.scrollTo(0, 0) }
    }

    // ---------- Pemeriksaan Setup ----------
    private fun buildSetup() {
        val (c, tag) = ensure(content, "PEMERIKSAAN SETUP", "Agar Penghemat Jalan Terus",
            "Satu ketukan memperbaiki tiap item yang belum siap. Inilah penyebab utama penghemat mati sendiri di OriginOS.", false)
        setupTag = tag
        setupBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        c.addView(setupBox)
    }

    @Suppress("DEPRECATION")
    private fun serviceAlive(): Boolean = try {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        am.getRunningServices(100).any { it.service.className == BatteryMonitorService::class.java.name }
    } catch (e: Exception) { false }

    private fun item(t: String, ok: Boolean, fix: () -> Unit) = Triple(t, ok, fix)

    private fun renderSetup() {
        val notifOk = (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).areNotificationsEnabled()
        val svcOn = P.bool(this, "notifOn", true)
        val items = listOf(
            item("Izin notifikasi", notifOk) { askNotif() },
            item("Service pemantau hidup", !svcOn || serviceAlive()) { startMonitor() },
            item("Bebas optimasi baterai", (getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(packageName)) {
                open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + packageName)))
            },
            item("Akses penggunaan (SOT per aplikasi)", UsageStatsHelper.hasPermission(this)) { open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
            item("Ubah kecerahan (Mode Hemat)", ModeManager.canWrite(this)) {
                open(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + packageName)))
            },
            item("Visualizer musik (izin \"mikrofon\" Android, tidak merekam)", checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 2)
            },
            item("Akses semua file (Pembersih)", LogHelper.hasAllFiles()) { askAllFiles() }
        )
        val secure = ModeManager.hasSecure(this)
        val sig = items.joinToString("") { if (it.second) "1" else "0" } + (if (secure) "1" else "0")
        if (sig == lastSetupSig) return
        lastSetupSig = sig
        setupBox.removeAllViews()
        for ((label, ok, fix) in items) setupBox.addView(setupRow(label, ok, fix))
        setupBox.addView(setupRow("Kontrol Penghemat sistem (opsional)", secure) {
            toast("Jalankan dari komputer: adb shell pm grant com.jholy2.app android.permission.WRITE_SECURE_SETTINGS")
        })
        val missing = items.count { !it.second }
        setupTag.text = if (missing == 0) "Siap" else "" + missing + " perlu diperbaiki"
        setupTag.setTextColor(if (missing == 0) u.green else u.orange)
    }

    private fun setupRow(label: String, ok: Boolean, fix: () -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(u.dp(12), u.dp(8), u.dp(12), u.dp(8)); background = u.rr(u.inC, 14)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = u.dp(6) }
        }
        row.addView(u.tv((if (ok) "\u2705 " else "\u26A0\uFE0F ") + label, 13f, if (ok) Color_WHITE else u.orange), LinearLayout.LayoutParams(0, -2, 1f))
        if (!ok) {
            val b = Button(this).apply {
                text = "Perbaiki"; isAllCaps = false; setTextColor(Color_WHITE); minHeight = 0; minimumHeight = 0
                background = u.rr(u.blue, 12); setOnClickListener { fix() }
            }
            row.addView(b, LinearLayout.LayoutParams(-2, u.dp(36)))
        }
        return row
    }

    // ---------- Grafik 24 jam ----------
    private fun buildChart() {
        val (c, tag) = ensure(content, "GRAFIK 24 JAM", "Riwayat Baterai",
            "Dicatat tiap 5 menit selama pemantau aktif. Garis hijau = sedang mengisi.")
        tag.text = "24 jam"; tag.setTextColor(u.blue)
        chartView = BatteryChart(this)
        c.addView(chartView, LinearLayout.LayoutParams(-1, u.dp(200)).apply { topMargin = u.dp(8) })
        chartInfo = u.tv("", 12f, u.grey); c.addView(chartInfo)
    }

    private fun renderChart() {
        val d = Samples.load(this)
        chartView.setData(d)
        val dr = Samples.drainPerHour(d)
        realDrain = dr
        val pct = info?.percent ?: -1
        chartInfo.text = (if (dr < 0f) "Belum cukup data untuk grafik 24 jam." else
            "Rata-rata 24 jam terakhir saat tidak mengisi: " + Calc.n2(dr.toDouble()) + "%/jam.") +
            "\nDrain jendela aktif: " + Anti.drainText(this) + " (baterai terpakai \u00F7 jam jendela)."
    }

    // ---------- Header kucing ----------
    private fun buildCat() {
        val c = u.box(content, u.heroBg, 18, 26, 0, u.blue)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        row.addView(TextView(this).apply { text = "\uD83D\uDC31"; textSize = 38f; setPadding(0, 0, u.dp(14), 0) })
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(u.tv("jholy2", 28f, u.blue, false).apply { typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD) })
        col.addView(u.tv("Si Kucing Hemat \u2022 v" + Cfg.VERSION, 11f, u.grey))
        row.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        c.addView(row)
        catTv = u.tv("", 13f, Color_WHITE).apply { setPadding(0, u.dp(10), 0, 0) }
        c.addView(catTv)
        catTv.text = catStatus(P.bool(this, "modeOn", false))
    }

    private fun catStatus(on: Boolean): String =
        if (on) "Meong~ Hemat ON, baterai awet!" else "Meong~ Hemat OFF, aku ngantuk..."

    // ---------- Log & Laporan Bug ----------
    private lateinit var docBox: LinearLayout
    private lateinit var docScore: TextView

    private fun buildDoctor() {
        val c = u.section(content, "DOKTER HP \u2022 OTOMATIS", "Diagnosis HP", "doctor")
        docScore = u.tv("-", 34f, Color_WHITE, false); docScore.typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL)
        c.addView(docScore)
        docBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; c.addView(docBox)
        c.addView(u.btn("Periksa Ulang", false) { renderDoctor() })
        u.fold(c, "Cara kerja diagnosis", "Membaca izin, log service, suhu, health, laju drain, tidur, dan aplikasi boros langsung di HP (tanpa internet). Hasilnya juga tertulis di file log.")
        renderDoctor()
    }

    private fun renderDoctor() {
        try {
            val r = Doctor.run(this)
            docScore.text = "Skor " + r.score + " / 100"
            docScore.setTextColor(if (r.score >= 85) u.green else if (r.score >= 65) u.orange else u.red)
            docBox.removeAllViews()
            for (f in r.items) {
                val col = if (f.level == 2) u.red else if (f.level == 1) u.orange else u.green
                docBox.addView(u.tv((if (f.level == 0) "\u2713 " else if (f.level == 1) "\u26A0 " else "\u2717 ") + f.title, 13f, col, f.level > 0).apply { setPadding(0, u.dp(6), 0, 0) })
                if (f.fix.isNotEmpty()) docBox.addView(u.tv("   " + f.fix, 12f, u.grey))
            }
        } catch (e: Exception) { Crash.record(this, e) }
    }

    private fun buildLog() {
        val (c, tag) = ensure(content, "LOG & LAPORAN BUG", "Log Mudah Diupload",
            "Simpan di mana saja, atau bagikan langsung lewat WA, Gmail, atau Drive.", false)
        tag.text = "v" + Cfg.VERSION; tag.setTextColor(u.blue)
        c.addView(u.btn("Simpan Log Dimana Saja...") {
            pendingLog = LogHelper.text(this)
            val i = Intent(Intent.ACTION_CREATE_DOCUMENT)
            i.addCategory(Intent.CATEGORY_OPENABLE)
            i.type = "text/plain"
            i.putExtra(Intent.EXTRA_TITLE, LogHelper.fileName())
            try { startActivityForResult(i, RC_LOG) } catch (e: Exception) { toast("Gagal membuka pemilih file: " + e.message) }
        })
        c.addView(u.btn("Simpan Log ke Download/JHOLY_LOGS/", false) {
            try { toast("Tersimpan: " + LogHelper.saveDownload(this, LogHelper.text(this))) }
            catch (e: Exception) { Crash.record(this, e); toast("Gagal menyimpan: " + e.message) }
        })
        c.addView(u.btn("Bagikan / Upload Log", false) {
            try { LogHelper.share(this, "Log jholy2", LogHelper.text(this)) } catch (e: Exception) { toast("Gagal membagikan: " + e.message) }
        })
        u.fold(c, "Isi log", "Log berisi model HP, RAM, status izin, daftar aplikasi teratas, dan peristiwa service. Tidak ada isi pesan, kontak, atau foto.")
        c.addView(u.btn("Hapus Log Tersimpan", false) {
            AlertDialog.Builder(this)
                .setTitle("Hapus semua log?")
                .setMessage("Menghapus riwayat peristiwa di aplikasi dan semua file di Download/JHOLY_LOGS. Tidak bisa dikembalikan.")
                .setPositiveButton("Hapus") { _, _ ->
                    val n = LogHelper.clearAll(this)
                    toast("Riwayat log dikosongkan, " + n + " file dihapus.")
                }
                .setNegativeButton("Batal", null)
                .show()
        })
        c.addView(u.tv("Laporan Bug", 15f, Color_WHITE, true).apply { setPadding(0, u.dp(14), 0, u.dp(4)) })
        c.addView(u.tv("Centang yang tidak berfungsi:", 12f, u.grey))
        val issues = arrayOf("Penghemat mati sendiri", "Toggle Mode Hemat tidak sinkron", "Pembersih Storage 0 KB / tidak ada akses",
            "Notifikasi kelap-kelip / Mode Jeduk tidak jalan", "Log tidak bisa disimpan", "Aplikasi menutup sendiri")
        val checks = issues.map { t -> CheckBox(this).apply { text = t; setTextColor(Color_WHITE) } }
        checks.forEach { c.addView(it) }
        val note = EditText(this).apply {
            hint = "Catatan tambahan..."; setTextColor(Color_WHITE); setHintTextColor(u.grey)
            background = u.rr(u.inC, 14, u.line); setPadding(u.dp(14), u.dp(10), u.dp(14), u.dp(10))
        }
        c.addView(note, LinearLayout.LayoutParams(-1, -2).apply { topMargin = u.dp(8) })
        c.addView(u.btn("Bagikan Laporan Bug") {
            val sel = checks.filter { it.isChecked }.joinToString("\n") { "- " + it.text }
            val body = "=== LAPORAN BUG jholy2 ===\nYang tidak berfungsi:\n" + (if (sel.isEmpty()) "(tidak ada yang dicentang)" else sel) +
                "\n\nCatatan: " + note.text.toString() + "\n\n" + LogHelper.text(this)
            try { LogHelper.share(this, "Laporan Bug jholy2", body) } catch (e: Exception) { toast("Gagal membagikan: " + e.message) }
        })
    }

    // ---------- 0. Laporan error + Notifikasi ----------
    private fun buildCrash() {
        val msg = P.str(this, "lastErr", "")
        if (msg.isEmpty()) return
        val c = u.box(content, android.graphics.Color.parseColor("#2A1414"), 14, 16, 12, u.red)
        c.addView(u.tv("Laporan error terakhir", 15f, u.red, true))
        c.addView(u.tv(msg.take(700), 11f, u.grey))
        val cp = u.btn("Salin laporan") {
            (getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager)
                .setPrimaryClip(android.content.ClipData.newPlainText("jholy2", msg))
            toast("Disalin. Kirim ke Claude.")
        }
        val del = u.btn("Hapus", false) { P.putStr(this, "lastErr", ""); c.visibility = View.GONE }
        u.pair(c, cp, del)
    }

    private fun buildNotif() {
        val (c, tag) = ensure(content, "NOTIFIKASI PERSISTEN", "Notifikasi Selalu Tampil",
            "Status baterai realtime di bilah notifikasi, lengkap dengan tombol cepat Mode Hemat.", false)
        nTag = tag
        val sw = u.sw("Tampilkan notifikasi", "", P.bool(this, "notifOn", true)) { v ->
            if (!syncing) {
                P.putBool(this, "notifOn", v)
                if (v) startMonitor() else stopMonitor()
                refreshNotifUi()
            }
        }
        nSub = sw.second; notifSw = sw.third; c.addView(sw.first)
        val jd = u.sw("Mode Jeduk", "Notifikasi berganti warna mengikuti ketukan saat musik jalan", P.bool(this, "jeduk", true)) { v ->
            P.putBool(this, "jeduk", v)
            if (P.bool(this, "notifOn", true)) startMonitor()
        }
        c.addView(jd.first)
        val ov = u.sw("Overlay EQ realtime", "Batang warna mulus di bawah layar saat musik jalan. Aplikasi bank (mis. Livin') bisa menolak terbuka saat overlay tampil.", P.bool(this, "eqOverlay", false)) { v ->
            if (v && !Settings.canDrawOverlays(this)) open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + packageName)))
            P.putBool(this, "eqOverlay", v)
            if (P.bool(this, "notifOn", true)) startMonitor()
        }
        c.addView(ov.first)
        micBtn = u.btn("Izinkan Visualizer Musik") {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 2)
        }
        c.addView(micBtn)
        u.fold(c, "Soal izin mikrofon", "Android menamai izin ini \u201Cmikrofon\u201D, tetapi jholy2 hanya membaca audio yang KELUAR dari HP (speaker, headset, Bluetooth) untuk menggerakkan warna. Mikrofon fisik tidak dipakai, suara tidak direkam atau disimpan.")
        boptBtn = u.btn("Bebaskan dari Optimasi Baterai (anti mati sendiri)") {
            open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + packageName)))
        }
        c.addView(boptBtn)
        nWarn = u.btn("Izinkan Notifikasi") { askNotif() }; c.addView(nWarn)
        u.fold(c, "Tombol notifikasi", "Tombol di notifikasi: Mode Hemat ON/OFF, Buka, dan Matikan. Android 14+ mengizinkan notifikasi digeser; jholy2 memunculkannya lagi otomatis. Pemantau juga menyala sendiri setelah HP restart.")
    }

    private fun startMonitor() {
        try { startForegroundService(Intent(this, BatteryMonitorService::class.java)) }
        catch (e: Exception) { Crash.record(this, e); toast("Gagal menyalakan notifikasi: " + e.message) }
    }
    private fun stopMonitor() { stopService(Intent(this, BatteryMonitorService::class.java)) }
    private fun ensureService() { if (P.bool(this, "notifOn", true)) startMonitor() }

    private fun refreshNotifUi() {
        val on = P.bool(this, "notifOn", true)
        if (notifSw.isChecked != on) { syncing = true; notifSw.isChecked = on; syncing = false }
        val allowed = (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).areNotificationsEnabled()
        nTag.text = if (on && allowed) "Aktif" else if (on) "Diblokir" else "Mati"
        nTag.setTextColor(if (on && allowed) u.green else if (on) u.orange else u.grey)
        nSub.text = if (!on) "Mati" else if (!allowed) "Aktif, tetapi izin notifikasi diblokir" else "Tampil realtime"
        nWarn.visibility = if (on && !allowed) View.VISIBLE else View.GONE
        micBtn.visibility = if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) View.GONE else View.VISIBLE
        val ign = (getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(packageName)
        boptBtn.visibility = if (ign) View.GONE else View.VISIBLE
    }

    private fun askNotif() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        else open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
    }

    // ---------- 1. Perangkat ----------
    private fun buildDevice() {
        val (c, tag) = ensure(content, "PERANGKAT TERHUBUNG", (Build.MANUFACTURER.replaceFirstChar { it.uppercase() }) + " " + Build.MODEL,
            "Android " + Build.VERSION.RELEASE + " \u2022 Baterai " + ChargingHelper.DESIGN_MAH + " mAh")
        tag.text = "Siap Dipindai"; tag.setTextColor(u.green)
        val soc = if (Build.VERSION.SDK_INT >= 31 && Build.SOC_MODEL.isNotEmpty() && Build.SOC_MODEL != "unknown") Build.SOC_MODEL else Build.HARDWARE
        c.addView(u.tv(soc, 14f, u.blue, true))
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        c.addView(box)
        fun draw() {
            box.removeAllViews()
            val os = P.int(this, "os", 0)
            val a = u.opt("OriginOS", "", os == 0) { P.putInt(this, "os", 0); draw() }
            val b = u.opt("Funtouch", "", os == 1) { P.putInt(this, "os", 1); draw() }
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            a.layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = u.dp(4) }
            b.layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = u.dp(4) }
            r.addView(a); r.addView(b); box.addView(r)
        }
        draw()
        c.addView(u.tv("Mengganti tampilan tidak menghapus hasil scan.", 12f, u.grey))
    }

    // ---------- 2. Mode Hemat ----------
    private fun buildMode() {
        val (c, tag) = ensure(content, "MODE HEMAT \u2022 KARTU UTAMA", "Mode Hemat", "OFF / Manual / Otomatis \u2014 pindah mode tidak mereset hasil scan.")
        modeCard = c; modeTag = tag
        val on = P.bool(this, "modeOn", false)
        val sw = u.sw("Mode Hemat", modeLabel(), on) { v ->
            if (!syncing) {
                P.putBool(this, "modeOn", v); modeMsg.text = ModeManager.apply(this, v, P.int(this, "mode", 0)); renderModes(); refresh()
            }
        }
        modeSub = sw.second; modeSw = sw.third; c.addView(sw.first)
        modeStatus = u.tv("", 14f, Color_WHITE, true).apply { gravity = android.view.Gravity.CENTER }; c.addView(modeStatus)
        val a = u.btn("Manual", false) { P.putBool(this, "auto", false); renderModes(); refresh() }
        val b = u.btn("Otomatis", false) { P.putBool(this, "auto", true); renderModes(); refresh() }
        u.pair(c, a, b)
        modesBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; c.addView(modesBox)
        sysInfo = u.tv("", 12f, u.grey); c.addView(sysInfo)
        modeEst = u.tv("", 14f); c.addView(modeEst)
        modeMsg = u.tv("", 12f, u.orange); c.addView(modeMsg)
        btnWrite = u.btn("Izinkan Ubah Kecerahan (diperlukan)") {
            open(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + packageName)))
        }; c.addView(btnWrite)
        c.addView(u.btn("Buka Penghemat Baterai Sistem", false) { open(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) })
        u.fold(c, "Cara kerja mode otomatis", "Mode Otomatis: Ultra \u2264 20%, Ekstra \u2264 50%, selebihnya Normal. Aplikasi mengatur kecerahan. Penghemat Baterai sistem ikut menyala kalau izin khusus sudah diberikan lewat adb (lihat README); kalau belum, nyalakan manual lewat tombol di atas.")
    }

    private fun renderModes() {
        applyKeep()
        val on = P.bool(this, "modeOn", false); val auto = P.bool(this, "auto", false); val cur = P.int(this, "mode", 0)
        modeTag.text = if (auto) "Otomatis" else "Manual"
        modeSub.text = modeLabel()
        modeStatus.text = if (on) "ON \u2014 Hemat aktif" else "OFF \u2014 Hemat mati"
        modesBox.removeAllViews()
        for (i in 0..2) {
            val o = u.opt(Cfg.modeNames[i] + "   +" + Cfg.modeBonus[i] + " mnt" + (if (i == cur) "   \u2022 AKTIF" else ""),
                Cfg.modeDesc[i] + (if (i == cur) "\n\u2713 " + Cfg.modeDetail[i] else ""), i == cur) {
                if (auto) toast("Mode otomatis memilih sendiri") else {
                    P.putInt(this, "mode", i)
                    if (P.bool(this, "modeOn", false)) modeMsg.text = ModeManager.apply(this, true, i)
                    renderModes(); refresh()
                }
            }
            modesBox.addView(o)
        }
    }

    // ---------- 3. Kartu baterai ----------
    private fun buildSleep() {
        val c = u.section(content, "MODE TIDUR", "Hemat Saat Tidur", "my1")
        val st = u.tv("", 12f, u.grey); val rep = u.tv("", 13f, u.green)
        lateinit var b1: Button; lateinit var b2: Button
        val render = {
            b1.text = "Mulai tidur  " + SleepGuard.fmt(SleepGuard.startMin(this))
            b2.text = "Bangun  " + SleepGuard.fmt(SleepGuard.endMin(this))
            st.text = if (!SleepGuard.enabled(this)) "Nonaktif" else if (SleepGuard.active(this)) "\u263E Sedang mode tidur \u2014 jeduk mati, penghemat sistem menyala" else "Siaga \u2014 aktif otomatis pada jam tidur"
            rep.text = P.str(this, "sleepReport", "")
        }
        val sw = u.sw("Aktif otomatis", "Jeduk & visualizer mati, Penghemat Baterai sistem ON (perlu izin adb), notifikasi dijarangkan.", SleepGuard.enabled(this)) { v ->
            P.putBool(this, "sleepOn", v); SleepGuard.tick(this); sleepRender()
        }
        c.addView(sw.first)
        fun pick(key: String, def: Int) {
            val m = P.int(this, key, def)
            android.app.TimePickerDialog(this, { _, hh, mm -> P.putInt(this, key, hh * 60 + mm); SleepGuard.tick(this); sleepRender() }, m / 60, m % 60, true).show()
        }
        b1 = u.btn("", false) { pick("sleepStart", 0) }
        b2 = u.btn("", false) { pick("sleepEnd", 300) }
        u.pair(c, b1, b2)
        c.addView(st); c.addView(rep)
        u.fold(c, "Tips tidur awet", "Tips awet: aktifkan Mode Pesawat/matikan data bila tidak menunggu telepon, jangan charge semalaman (pakai batas 80% / perlindungan baterai di pengaturan vivo), dan biarkan layar mati.")
        sleepRender = render
        render()
    }

    private var sleepRender: () -> Unit = {}
    private var screenRender: () -> Unit = {}
    private var keepNote: TextView? = null

    /** Layar tetap menyala hanya berlaku di luar Mode Hemat; saat Mode Hemat aktif, penahan layar selalu dilepas. */
    private fun applyKeep() {
        val f = android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        val want = P.bool(this, "keepOn", false); val hemat = P.bool(this, "modeOn", false)
        if (want && !hemat) window.addFlags(f) else window.clearFlags(f)
        keepNote?.let {
            if (want && hemat) { it.text = "Mode Hemat aktif: layar tetap menyala dimatikan sementara dan layar akan mati sesuai batas Mode Hemat."; it.visibility = View.VISIBLE }
            else it.visibility = View.GONE
        }
    }

    private fun buildScreen() {
        val c = u.section(content, "LAYAR", "Layar Mati Otomatis", "my2", null, "", false)
        val st = u.tv("", 12f, u.grey)
        val vals = intArrayOf(15000, 30000, 60000, 120000, 300000, 600000, 1800000, Int.MAX_VALUE)
        val names = arrayOf("15 dtk", "30 dtk", "1 mnt", "2 mnt", "5 mnt", "10 mnt", "30 mnt", "Tak pernah")
        val btns = ArrayList<Button>()
        fun cur(): Int = try { Settings.System.getInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 60000) } catch (e: Exception) { 60000 }
        val render = {
            val cv = cur()
            for (k in btns.indices) {
                val sel = if (k == 7) cv > 1800000 else cv == vals[k]
                btns[k].background = if (sel) u.rr(u.blue, 12) else u.rr(u.inC, 12, u.line)
                btns[k].setTextColor(if (sel) u.onAcc else Color_WHITE)
            }
            st.text = if (!ModeManager.canWrite(this)) "Izin ubah pengaturan sistem belum aktif \u2014 ketuk pilihan untuk mengizinkan" else
                "Saat ini: " + (if (cv > 1800000) "tidak pernah mati" else if (cv >= 60000) (cv / 60000).toString() + " menit" else (cv / 1000).toString() + " detik")
        }
        for (row in 0..1) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (k in row * 4 until row * 4 + 4) {
                val b = Button(this).apply {
                    text = names[k]; isAllCaps = false; textSize = 12f; minHeight = 0; minimumHeight = 0; setPadding(0, 0, 0, 0)
                    setOnClickListener {
                        if (!ModeManager.canWrite(this@MainActivity)) {
                            toast("Izinkan ubah pengaturan sistem dulu")
                            open(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + packageName)))
                        } else {
                            try { Settings.System.putInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, vals[k]) } catch (e: Exception) { toast("Gagal: " + e.message) }
                            screenRender()
                        }
                    }
                }
                btns.add(b)
                r.addView(b, LinearLayout.LayoutParams(0, u.dp(44), 1f).apply { leftMargin = u.dp(3); rightMargin = u.dp(3) })
            }
            c.addView(r, LinearLayout.LayoutParams(-1, -2).apply { topMargin = u.dp(8) })
        }
        c.addView(st)
        val keep = u.sw("Layar tetap menyala saat aplikasi dibuka", "Hanya selama jholy2 terlihat di layar; kembali normal saat keluar. Boros baterai.", P.bool(this, "keepOn", false)) { v ->
            P.putBool(this, "keepOn", v); applyKeep()
        }
        c.addView(keep.first)
        keepNote = u.tv("", 12f, u.orange).apply { visibility = View.GONE; setPadding(u.dp(4), u.dp(4), 0, 0) }
        c.addView(keepNote)
        applyKeep()
        u.fold(c, "Soal “Tak pernah”", "\u201CTak pernah\u201D memakai batas waktu maksimum sistem; sebagian HP (mis. vivo) bisa membatasinya. Layar menyala terus = baterai cepat habis, jadi kembalikan setelah selesai.")
        screenRender = render
        render()
    }

    private var audioRender: () -> Unit = {}

    private fun buildAudio() {
        val c = u.section(content, "AUDIO CERDAS", "EQ Otomatis & Selera", "my3")
        val st = u.tv("", 12f, u.grey)
        val sliders = ArrayList<SeekBar>(); val vals = ArrayList<TextView>()
        val sw = u.sw("EQ otomatis", "Memilih EQ menurut perangkat (TWS / kabel / speaker) dan genre musik yang terdengar.", AudioBrain.enabled(this)) { v ->
            P.putBool(this, "audioOn", v)
            if (v) AudioBrain.start(this) else AudioBrain.stop(this)
            audioRender()
        }
        c.addView(sw.first); c.addView(st)
        var updating = false
        var lastLive = 0L
        val render = {
            st.text = if (!AudioBrain.enabled(this)) "Nonaktif" else AudioBrain.status(this).ifEmpty { "Menunggu musik..." }
            updating = true
            val b = AudioBrain.currentBands(this)
            for (k in 0 until 5) { sliders[k].progress = b[k]; vals[k].text = (if (b[k] > 0) "+" else "") + b[k] + " dB" }
            updating = false
        }
        c.addView(u.tv("PILIH EQUALIZER", 11f, u.blue, true).apply { setPadding(0, u.dp(10), 0, u.dp(4)) })
        val pdesc = u.tv("", 12f, u.grey)
        fun chipRow(label: String?): LinearLayout {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            if (label != null) c.addView(u.tv(label.uppercase(), 10f, u.grey, true).apply { setPadding(0, u.dp(8), 0, u.dp(3)) })
            c.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(row) })
            return row
        }
        fun chip(row: LinearLayout, t: String, onClick: () -> Unit) {
            val b = Button(this).apply {
                text = t; isAllCaps = false; textSize = 12f; setTextColor(Color_WHITE); minHeight = 0; minimumHeight = 0
                background = u.rr(u.inC, 16, u.line); setPadding(u.dp(14), 0, u.dp(14), 0); setOnClickListener { onClick() }
            }
            row.addView(b, LinearLayout.LayoutParams(-2, u.dp(38)).apply { rightMargin = u.dp(6) })
        }
        chip(chipRow(null), "\u2728 Otomatis") { AudioBrain.auto(this); pdesc.text = "Otomatis: preset dipilih menurut perangkat dan genre lagu."; audioRender() }
        for (cat in AudioBrain.CATS) {
            val row = chipRow(cat)
            for (p in AudioBrain.LIB.filter { it.cat == cat }) chip(row, p.name) {
                if (!AudioBrain.enabled(this)) { P.putBool(this, "audioOn", true); AudioBrain.start(this) }
                AudioBrain.applyPreset(this, p); pdesc.text = p.name + ": " + p.desc; audioRender()
            }
        }
        c.addView(pdesc)
        c.addView(u.tv("5 PITA SUARA (geser untuk atur sendiri)", 11f, u.blue, true).apply { setPadding(0, u.dp(10), 0, u.dp(2)) })
        for (k in 0 until 5) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
            val lab = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            lab.addView(u.tv(AudioBrain.HZ[k], 12f, Color_WHITE, true))
            lab.addView(u.tv(AudioBrain.ROLE[k], 10f, u.grey))
            row.addView(lab, LinearLayout.LayoutParams(u.dp(84), -2))
            val tvv = u.tv("0 dB", 12f, Color_WHITE, true); vals.add(tvv)
            val sb = u.seek(-6, 6, 0, { p ->
                if (!updating) {
                    tvv.text = (if (p > 0) "+" else "") + p + " dB"
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (now - lastLive > 90) { lastLive = now; AudioBrain.setManual(this, IntArray(5) { sliders[it].progress }) }
                }
            }, {
                if (!updating) AudioBrain.setManual(this, IntArray(5) { sliders[it].progress })
            })
            sliders.add(sb)
            row.addView(sb, LinearLayout.LayoutParams(0, -2, 1f)); row.addView(tvv, LinearLayout.LayoutParams(u.dp(56), -2))
            c.addView(row)
        }
        u.fold(c, "Apa arti tiap pita?", AudioBrain.INFO.joinToString("\n\n"))
        val bassLab = u.tv("", 12f, Color_WHITE, true)
        fun bassTxt(v: Int) { bassLab.text = "Bass tambahan: " + (if (v == 0) "ikut preset" else "" + v + "%") }
        bassTxt(P.int(this, "bassUser", 0))
        c.addView(bassLab.apply { setPadding(0, u.dp(8), 0, 0) })
        c.addView(u.seek(0, 100, P.int(this, "bassUser", 0), { v -> bassTxt(v) }, { }).also { sbb ->
            sbb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) { if (fromUser) bassTxt(p) }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) { P.putInt(this@MainActivity, "bassUser", sbb.progress); AudioBrain.refresh(this@MainActivity) }
            })
        })
        val ap = u.sw("Anti-pecah (headroom)", "Menurunkan sedikit level saat ada boost besar supaya suara tidak distorsi/pecah. Disarankan menyala.", P.bool(this, "antiPecah", true)) { v ->
            P.putBool(this, "antiPecah", v); AudioBrain.refresh(this)
        }
        c.addView(ap.first)
        val b1 = u.btn("Simpan Sebagai Selera", true) { toast(AudioBrain.saveTaste(this)); audioRender() }
        val b2 = u.btn("Otomatis Lagi", false) { AudioBrain.auto(this); audioRender() }
        u.pair(c, b1, b2)
        c.addView(u.btn("Hapus Semua Selera Tersimpan", false) { AudioBrain.resetTaste(this); audioRender(); toast("Selera dihapus.") })
        c.addView(u.tv("TIMER TIDUR MUSIK", 11f, u.blue, true).apply { setPadding(0, u.dp(12), 0, 0) })
        val tm = u.tv("", 12f, u.grey)
        val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (mnt in intArrayOf(30, 60, 90)) {
            val b = Button(this).apply {
                text = "" + mnt + " mnt"; isAllCaps = false; textSize = 12f; setTextColor(Color_WHITE); minHeight = 0; minimumHeight = 0
                background = u.rr(u.inC, 12, u.line)
                setOnClickListener { MusicSleep.start(this@MainActivity, mnt); audioRender() }
            }
            r.addView(b, LinearLayout.LayoutParams(0, u.dp(44), 1f).apply { leftMargin = u.dp(3); rightMargin = u.dp(3) })
        }
        val bc = Button(this).apply {
            text = "Batal"; isAllCaps = false; textSize = 12f; setTextColor(Color_WHITE); minHeight = 0; minimumHeight = 0
            background = u.rr(u.inC, 12, u.line); setOnClickListener { MusicSleep.cancel(this@MainActivity); audioRender() }
        }
        r.addView(bc, LinearLayout.LayoutParams(0, u.dp(44), 1f).apply { leftMargin = u.dp(3); rightMargin = u.dp(3) })
        c.addView(r, LinearLayout.LayoutParams(-1, -2).apply { topMargin = u.dp(8) })
        c.addView(tm)
        u.fold(c, "Cara kerja & batasan", "Slider = EQ manual (otomatis berhenti sampai ketuk \u201COtomatis Lagi\u201D). \u201CSimpan Sebagai Selera\u201D membuat aplikasi belajar: selisih slider dari preset dicampur ke perangkat + genre itu. Timer: 2 menit terakhir volume turun pelan, lalu musik dijeda dan volume dikembalikan. EQ hanya mengubah suara pada pemutar yang mengumumkan sesi audionya (Spotify, VLC, Poweramp, Musicolet, dll.); YouTube/Chrome umumnya tidak. Status jujur tertulis di atas.")
        audioRender = { render(); tm.text = if (MusicSleep.active()) "Timer aktif: sisa sekitar " + MusicSleep.remainMin() + " menit" else "" }
        audioRender()
    }

    private var fxRender: () -> Unit = {}
    private var fxLast: List<VivoFx.Change> = emptyList()

    private fun miniBtn(row: LinearLayout, t: String, cb: () -> Unit) {
        val b = Button(this).apply {
            text = t; isAllCaps = false; textSize = 11f; setTextColor(Color_WHITE); minHeight = 0; minimumHeight = 0
            background = u.rr(u.inC, 12, u.line); setOnClickListener { cb() }
        }
        row.addView(b, LinearLayout.LayoutParams(0, u.dp(38), 1f).apply { leftMargin = u.dp(2); rightMargin = u.dp(2) })
    }

    private fun buildFx() {
        val c = u.section(content, "EFEK SUARA SISTEM", "DeepField vivo / iQOO", "fx", null,
            "Efek bawaan (DeepField, Mega bas, Surround panorama, Suara jernih) hanya aktif saat earphone kabel/TWS tersambung. vivo menyimpan statusnya di dalam aplikasinya sendiri, jadi jholy2 tidak bisa mengubahnya dari luar \u2014 yang tersedia adalah jalan pintas satu ketukan ke panelnya.", false)
        val out = u.tv("", 11f, u.grey).apply { typeface = android.graphics.Typeface.MONOSPACE }
        c.addView(u.btn("Buka DeepField / Efek Suara vivo") { toast(VivoFx.open(this)) })
        c.addView(u.btn("Lihat Efek Audio di HP", false) { out.text = VivoFx.effectsDump() })
        c.addView(u.tv("Tombol cepat: tarik panel notifikasi, ketuk ikon pensil, lalu tambahkan tile \u201CDeepField\u201D.", 11f, u.grey).apply { setPadding(0, u.dp(8), 0, u.dp(4)) })
        val advBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; visibility = android.view.View.GONE }
        c.addView(u.btn("Lanjutan: eksperimen merekam pengaturan", false) {
            advBox.visibility = if (advBox.visibility == android.view.View.GONE) android.view.View.VISIBLE else android.view.View.GONE
        })
        c.addView(advBox)
        advBox.addView(u.tv("CARA MEMPELAJARI", 11f, u.blue, true).apply { setPadding(0, u.dp(10), 0, u.dp(2)) })
        advBox.addView(u.tv("1) Sambungkan earphone, ketuk Rekam Awal.  2) Buka DeepField, pilih efek (mis. Mega bas).  3) Kembali ke sini, ketuk Bandingkan.  4) Simpan sebagai profil, lalu atur otomatis untuk Kabel / TWS.", 12f, u.grey))
        val b1 = u.btn("1. Rekam Awal", false) {
            out.text = "Merekam..."
            Thread {
                val r = VivoFx.snapshot(this); VivoFx.saveSnap(this, r.first)
                runOnUiThread { out.text = "Kondisi awal direkam (" + r.first.size + " pengaturan; " + r.second + ").\nSekarang ubah efek di DeepField, lalu ketuk Bandingkan." }
            }.start()
        }
        val b2 = u.btn("2. Bandingkan", true) {
            out.text = "Membandingkan..."
            Thread {
                val a = VivoFx.loadSnap(this)
                if (a == null) { runOnUiThread { out.text = "Belum ada rekaman awal. Ketuk Rekam Awal dulu." } }
                else {
                    val r = VivoFx.snapshot(this)
                    val ch = VivoFx.diff(a, r.first)
                    runOnUiThread {
                        fxLast = ch
                        val au = ch.count { it.audio }
                        out.text = if (ch.isEmpty()) "Tidak ada perubahan pengaturan sistem terdeteksi (" + r.second + ").\nArtinya status efek disimpan di dalam aplikasi vivo dan tidak bisa dikendalikan dari luar."
                        else "Perubahan: " + ch.size + " (" + au + " berbau audio \u2605)\n" + ch.take(40).joinToString("\n") { (if (it.audio) "\u2605 " else "  ") + it.key + ": " + (it.old ?: "-") + " \u2192 " + (it.now ?: "-") }
                    }
                }
            }.start()
        }
        u.pair(advBox, b1, b2)
        advBox.addView(u.btn("3. Simpan Sebagai Profil", false) {
            if (fxLast.none { it.audio }) toast("Belum ada perubahan audio untuk disimpan. Rekam, ubah efek, lalu Bandingkan.")
            else {
                val et = EditText(this).apply { hint = "Nama profil, mis. Mega bas kabel"; setTextColor(Color_WHITE); setHintTextColor(u.grey) }
                android.app.AlertDialog.Builder(this).setTitle("Nama profil").setView(et)
                    .setPositiveButton("Simpan") { _, _ ->
                        val nm = et.text.toString().trim().ifEmpty { "Profil " + (VivoFx.names(this).size + 1) }
                        val n = VivoFx.saveProfile(this, nm, fxLast)
                        toast("Disimpan: " + n + " pengaturan audio"); fxRender()
                    }.setNegativeButton("Batal", null).show()
            }
        })
        advBox.addView(out)
        advBox.addView(u.tv("PROFIL TERSIMPAN", 11f, u.blue, true).apply { setPadding(0, u.dp(12), 0, 0) })
        val profBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        advBox.addView(profBox)
        advBox.addView(u.tv("Profil menulis ulang pengaturan sistem yang tadi berubah (izin WRITE_SECURE_SETTINGS dari adb sudah dipakai). \u201CKembalikan\u201D memulihkan nilai sebelumnya. Otomatis Kabel/TWS berjalan saat jenis earphone berganti.", 11f, u.grey))
        fxRender = {
            profBox.removeAllViews()
            val names = VivoFx.names(this)
            if (names.isEmpty()) profBox.addView(u.tv("Belum ada profil tersimpan.", 12f, u.grey))
            for (n in names) {
                profBox.addView(u.tv(n, 14f, Color_WHITE, true).apply { setPadding(0, u.dp(10), 0, u.dp(4)) })
                val r1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                miniBtn(r1, "Terapkan") { toast(VivoFx.apply(this, n)) }
                miniBtn(r1, "Kembalikan") { toast(VivoFx.revert(this, n)) }
                miniBtn(r1, "Hapus") { VivoFx.delete(this, n); fxRender() }
                profBox.addView(r1)
                val r2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                miniBtn(r2, "Auto Kabel " + (if (VivoFx.auto(this, AudioBrain.WIRED) == n) "\u2713" else "\u2014")) {
                    VivoFx.setAuto(this, AudioBrain.WIRED, if (VivoFx.auto(this, AudioBrain.WIRED) == n) "" else n); AudioBrain.start(this); fxRender()
                }
                miniBtn(r2, "Auto TWS " + (if (VivoFx.auto(this, AudioBrain.TWS) == n) "\u2713" else "\u2014")) {
                    VivoFx.setAuto(this, AudioBrain.TWS, if (VivoFx.auto(this, AudioBrain.TWS) == n) "" else n); AudioBrain.start(this); fxRender()
                }
                profBox.addView(r2, LinearLayout.LayoutParams(-1, -2).apply { topMargin = u.dp(4) })
            }
        }
        fxRender()
    }

    private fun buildEq() {
        val c = u.section(content, "EQUALIZER LIVE", "Visual Musik", "eqlive", null, "Bergerak mengikuti musik internal / headset (jalan saat musik diputar)")
        val ev = EqView(this)
        c.addView(ev, LinearLayout.LayoutParams(-1, u.dp(70)).apply { topMargin = u.dp(6) })
    }

    private fun buildHero() {
        val c = u.box(content, u.heroBg, 16, 26, 12, u.blue)
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        top.addView(u.tv("BATERAI SAAT INI", 11f, Color_WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
        tvHot = u.pill("Normal"); top.addView(tvHot); c.addView(top)
        tvPct = u.tv("-", 56f, Color_WHITE, false); tvPct.typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL); c.addView(tvPct)
        tvBoros = u.tv("", 13f, Color_WHITE); c.addView(tvBoros)
        hBar = u.bar(Color_WHITE); c.addView(hBar)
        hBarTx = u.tv("", 13f, Color_WHITE, true); c.addView(hBarTx)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun tile(l: String, r: LinearLayout = row): TextView {
            val b = u.box(null, u.card, 10, 16, 10); b.addView(u.tv(l, 11f, u.grey))
            val v = u.tv("-", 15f, Color_WHITE, true); b.addView(v)
            b.layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { topMargin = u.dp(10); leftMargin = u.dp(3); rightMargin = u.dp(3) }
            r.addView(b); return v
        }
        tTemp = tile("Suhu"); tHealth = tile("Kesehatan"); tEst = tile("Sisa SOT"); c.addView(row)
        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tDrain = tile("Drain / jam", row2); tIdle = tile("Idle semalam", row2); c.addView(row2)
        val cb = u.box(c, u.card, 12, 16, 10)
        tvChargeTitle = u.tv("Daya Cas", 16f, Color_WHITE, true); cb.addView(tvChargeTitle)
        cb.addView(u.tv("Watt = Volt \u00D7 Ampere dari sensor baterai", 12f, u.grey))
        tvChargeState = u.tv("", 14f, u.green, true); cb.addView(tvChargeState)
        tvChargeSub = u.tv("", 12f, u.grey); cb.addView(tvChargeSub)
        c.addView(u.btn("Scan Sekarang \u2022 Realtime") {
            scanMsg.text = "Memindai..."; loadUsage(); renderApps()
            val n = boros.values.count { it.flagged }
            scanMsg.text = if (!UsageStatsHelper.hasPermission(this)) "Izin Akses Penggunaan belum aktif" else "Scan selesai \u2022 " + apps.size + " aplikasi \u2022 " + n + " terdeteksi boros"
        }.apply { background = u.rr(android.graphics.Color.parseColor("#10131A"), 14, u.blue); setTextColor(u.blue) })
        scanMsg = u.tv("Scan langsung \u2014 tanpa delay. Tidak mengubah aplikasi asli di HP kamu.", 12f, Color_WHITE); c.addView(scanMsg)
    }

    // ---------- 4. Kalibrasi baterai ----------
    private val calSteps = arrayOf(
        arrayOf("Cas sampai 100% tanpa putus", "Colok charger bawaan, biarkan sampai 100%. Jangan cabut di tengah jalan.", "\u00B148 menit", "Jangan dipakai berat saat mengisi langkah ini."),
        arrayOf("Pakai HP sampai 5% tanpa ngecas", "Pakai seperti biasa sampai sisa 5%. Jangan colok charger sama sekali.", "\u00B1432 menit", "Berhenti di 5% \u2014 jangan dipaksa sampai 0%."),
        arrayOf("Diamkan 30 menit", "Matikan layar, jangan dipakai & jangan dicas selama 30 menit penuh.", "\u00B130 menit", "Biarkan baterai istirahat agar sensor tenang."),
        arrayOf("Cas lagi sampai 100% tanpa putus", "Cas lagi sampai 100% tanpa dicabut. Setelah penuh, kalibrasi selesai.", "\u00B152 menit", "Setelah 100%, cabut charger dan pakai seperti biasa."))

    private fun buildCalibration() {
        val (c, tag) = ensure(content, "KALIBRASI BATERAI \u2022 AMAN", "Kalibrasi Baterai", "Bikin persentase baterai akurat lagi \u2014 tanpa reset scan & tanpa mengubah mode hemat.")
        calTag = tag
        val w = u.box(c, android.graphics.Color.parseColor("#2A2110"), 12, 16, 10, android.graphics.Color.parseColor("#5A4318"))
        w.addView(u.tv("\u26A0 Peringatan penting", 14f, u.orange, true))
        w.addView(u.tv("\u2022 Jangan kalibrasi lebih dari 1\u00D7 sebulan.\n\u2022 Jangan biarkan baterai 0% terlalu lama \u2014 berhenti di 5%.", 13f, u.orange))
        val t = u.box(c, u.inC, 12, 16, 10); t.addView(u.tv("Total waktu \u00B19 jam 22 menit. Siapkan waktu luang \u2014 kalibrasi paling nyaman dilakukan saat kamu tidak butuh HP buru-buru.", 13f, u.grey))
        calProg = u.tv("", 14f, Color_WHITE, true); c.addView(calProg)
        calBar = u.bar(); c.addView(calBar)
        calBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; c.addView(calBox)
        calBtn = u.btn("Mulai Kalibrasi") {
            val s = P.int(this, "calStep", 0)
            val last = P.long(this, "calDone", 0)
            if (s == 0 || s == 5) {
                if (last > 0 && System.currentTimeMillis() - last < 30L * 86400000L) toast("Kalibrasi terakhir kurang dari 30 hari lalu. Disarankan 1\u00D7 sebulan.")
                P.putInt(this, "calStep", 1); P.putLong(this, "calStart", System.currentTimeMillis())
                info?.let { Calib.update(this, it.percent, it.charging) }
                shownStep = -1; refresh()
            } else toast("Langkah " + s + " masih berjalan \u2014 tombol terkunci sampai langkah selesai.")
        }
        c.addView(calBtn)
        val reset = u.btn("Reset Kalibrasi", false) { P.putInt(this, "calStep", 0); shownStep = -1; refresh() }
        val stab = u.btn("Uji Stabilitas 1000\u00D7", false) { startTest() }
        u.pair(c, reset, stab)
        calInfo = u.tv("Langkah maju otomatis saat kondisi baterai terpenuhi. Tombol terkunci selama langkah aktif dan tidak bisa double-click. Reset hanya mereset kalibrasi.", 12f, u.grey); c.addView(calInfo)
    }

    private fun renderCal() {
        val s = P.int(this, "calStep", 0)
        shownStep = s
        val done = if (s >= 5) 4 else if (s <= 0) 0 else s - 1
        calProg.text = "Progres kalibrasi: " + (done * 25) + "% \u2022 " + done + " / 4 langkah"
        calBar.progress = done * 25
        calTag.text = if (s >= 5) "Selesai" else if (s == 0) "Belum Mulai" else "Langkah " + s
        calBtn.text = if (s in 1..4) "Berjalan \u2014 langkah " + s else if (s == 5) "Kalibrasi Ulang" else "Mulai Kalibrasi"
        calBtn.isEnabled = !(s in 1..4)
        calBox.removeAllViews()
        for (i in 0..3) {
            val b = u.box(calBox, u.inC, 12, 16, 8, if (s == i + 1) u.blue else u.line)
            val ok = s > i + 1 || s == 5
            b.addView(u.tv((if (ok) "\u2611 " else "\u2610 ") + "Langkah " + (i + 1) + " \u2022 " + calSteps[i][0], 14f, Color_WHITE, true))
            b.addView(u.tv(calSteps[i][1], 12f, u.grey))
            b.addView(u.tv("\u23F1 " + calSteps[i][2], 12f, Color_WHITE, true))
            b.addView(u.tv(calSteps[i][3], 12f, u.blue, true))
        }
    }

    // ---------- 5. Battery Health ----------
    private fun buildHealth() {
        val (c, tag) = ensure(content, "BATTERY HEALTH \u2022 AKURAT", "Battery Health", "Dihitung dari kapasitas, bukan tebakan.")
        tag.text = "Sehat"; tag.setTextColor(u.green)
        val hero = u.box(c, u.heroBg, 16, 20, 10, u.blue)
        hero.addView(u.tv("KESEHATAN BATERAI", 11f, Color_WHITE, true))
        hvBig = u.tv("-", 54f, Color_WHITE, false); hvBig.typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL); hero.addView(hvBig)
        hero.addView(u.tv("Estimasi dari sensor kapasitas baterai.", 13f, Color_WHITE))
        val calc = u.box(c, u.inC, 14, 16, 10)
        calc.addView(u.tv("PERHITUNGAN TRANSPARAN", 11f, u.grey, true))
        hvCalc = u.tv("-", 17f, Color_WHITE, true); calc.addView(hvCalc)
        hvDes = u.tv("Kapasitas Desain: " + ChargingHelper.DESIGN_MAH + " mAh", 13f, Color_WHITE); calc.addView(hvDes)
        hvCur = u.tv("", 13f, Color_WHITE); calc.addView(hvCur)
        hvBar = u.bar(); calc.addView(hvBar)
        hvLost = u.tv("", 12f, u.grey); calc.addView(hvLost)
        fun stat(l: String, sub: String): TextView {
            val b = u.box(c, u.inC, 12, 16, 8); b.addView(u.tv(l, 12f, u.grey))
            val v = u.tv("-", 22f, Color_WHITE, true); b.addView(v); b.addView(u.tv(sub, 11f, u.grey)); return v
        }
        tvCycle = stat("Cycle Count", "1 siklus = 0% \u2192 100%")
        tvAvgT = stat("Suhu Rata-rata", "Panas mempercepat degradasi")
        tvVolt = stat("Tegangan", "Saat pengecekan terakhir")
        tvDeg = stat("Degradasi / Bulan", "Dari riwayat bulanan yang dicatat")
        val p = u.box(c, u.card, 14, 16, 10)
        p.addView(u.tv("Estimasi Sisa Umur & Prediksi 80%", 15f, Color_WHITE, true))
        tvPred = u.tv("", 13f, Color_WHITE); p.addView(tvPred)
        p.addView(u.tv("Prediksi ini perkiraan dari laju degradasi, bukan janji. Jaga suhu & hindari 0% agar lajunya melambat.", 12f, u.grey))
        c.addView(u.tv("Health Bulan Terakhir", 15f, Color_WHITE, true).apply { setPadding(0, u.dp(12), 0, 0) })
        chart = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.BOTTOM }
        c.addView(chart, LinearLayout.LayoutParams(-1, u.dp(140)))
        c.addView(u.btn("Samakan dengan Pengaturan vivo", false) {
            val et = EditText(this).apply {
                inputType = android.text.InputType.TYPE_CLASS_NUMBER; hint = "mis. 87"; setTextColor(Color_WHITE); setHintTextColor(u.grey)
                val m = P.int(this@MainActivity, "healthManual", 0); if (m > 0) setText("" + m)
            }
            android.app.AlertDialog.Builder(this).setTitle("Kapasitas maksimum (Pengaturan vivo)")
                .setMessage("Buka Pengaturan > Baterai > Kesehatan dan pengisian daya baterai, lalu isi angka \u201CKapasitas baterai maksimum\u201D.")
                .setView(et)
                .setPositiveButton("Simpan") { _, _ ->
                    val v = et.text.toString().trim().toIntOrNull()
                    if (v == null || v !in 50..100) toast("Isi angka 50\u2013100") else { P.putInt(this, "healthManual", v); refresh(); toast("Disamakan: " + v + "%") }
                }
                .setNeutralButton("Pakai ukuran app") { _, _ -> P.putInt(this, "healthManual", 0); refresh(); toast("Kembali ke ukuran app") }
                .setNegativeButton("Batal", null).show()
        })
        c.addView(u.btn("\u21BB Cek Ulang Health") {
            val i = ChargingHelper.read(this); if (i != null) History.record(this, i.healthPct)
            renderHistory(); refresh(); hvMsg.text = "Dihitung ulang dari data yang sama \u2014 riwayat bulan ini diperbarui, tidak diduplikasi."
        })
        hvMsg = u.tv("Riwayat dicatat otomatis tiap bulan selama aplikasi dipakai.", 12f, u.grey); c.addView(hvMsg)
        u.fold(c, "Kenapa akurat?", "Kenapa akurat? Kapasitas penuh terukur dari BATTERY_PROPERTY_CHARGE_COUNTER \u00F7 level baterai, dibagi kapasitas desain = kesehatan %. Kesehatan mAh = kapasitas desain \u00D7 kesehatan %. Cycle count dari Android.")
    }

    private fun renderHistory() {
        val hist = History.last6(this)
        chart.removeAllViews()
        hist.forEachIndexed { i, v ->
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = android.view.Gravity.BOTTOM or android.view.Gravity.CENTER_HORIZONTAL }
            col.addView(u.tv("" + v + "%", 11f, u.blue, true))
            col.addView(View(this).apply { background = u.rr(u.blue, 8); layoutParams = LinearLayout.LayoutParams(u.dp(28), u.dp(((v - 50).coerceIn(4, 50)) * 2)).apply { topMargin = u.dp(4) } })
            col.addView(u.tv("Bln " + (i + 1), 10f, u.grey))
            chart.addView(col, LinearLayout.LayoutParams(0, -1, 1f))
        }
        val cur = info?.healthPct ?: -1
        if (hist.size >= 2) {
            val deg = (hist.first() - hist.last()).toFloat() / (hist.size - 1)
            tvDeg.text = String.format(Locale.US, "%.1f%%", deg)
            if (deg > 0.05f && cur > 80) {
                val cal = Calendar.getInstance(); cal.add(Calendar.MONTH, ((cur - 80) / deg).toInt().coerceAtMost(240))
                val ym = SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(cal.time)
                tvPred.text = "Diprediksi menyentuh 80% sekitar " + ym + " jika pola pakai tidak berubah."
            } else tvPred.text = "Degradasi belum terdeteksi dari riwayat."
        } else {
            tvDeg.text = "-"; tvPred.text = "Butuh data minimal 2 bulan. JHOLY mencatat health tiap bulan otomatis."
        }
    }

    // ---------- 6. Internet ----------
    private fun buildNet() {
        val (c, tag) = ensure(content, "KECEPATAN INTERNET", "Internet Cepat", "Pilih profil \u2014 langsung mengubah estimasi baterai.")
        netTag = tag
        val sw = u.sw("Hitung dengan internet aktif", "Mati = estimasi tanpa data", P.bool(this, "inet", true)) { v -> P.putBool(this, "inet", v); refresh() }
        c.addView(sw.first)
        netInfo = u.tv("", 13f, u.blue, true); c.addView(netInfo)
        netBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; c.addView(netBox)
        c.addView(u.btn("Buka Panel Internet", false) {
            open(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
        })
        u.fold(c, "Soal profil kecepatan", "Kecepatan di atas adalah profil estimasi. Kecepatan sebenarnya ditampilkan dari data sistem. Turbo memakai baterai lebih banyak, Hemat menambah estimasi.")
    }

    private fun renderNets() {
        val cur = P.int(this, "net", 2)
        netBox.removeAllViews()
        for (i in 0..3) netBox.addView(u.opt(Cfg.netNames[i] + "   " + Cfg.netMbps[i] + " Mbps", Cfg.netDesc[i], i == cur) { P.putInt(this, "net", i); renderNets(); refresh() })
    }

    private fun netText(): String {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return "Tidak ada koneksi"
            val type = if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) "Wi-Fi" else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) "Seluler" else "Lainnya"
            type + " \u2022 ~" + (caps.linkDownstreamBandwidthKbps / 1000) + " Mbps (perkiraan sistem)"
        } catch (e: Exception) { "Info jaringan tidak tersedia" }
    }

    // ---------- 7. Kalibrasi ketikan ----------
    @Suppress("DEPRECATION")
    private fun buzz() {
        if (!P.bool(this, "hon", true)) return
        val ms = P.int(this, "hap", 45); if (ms <= 0) return
        try { (getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).vibrate(VibrationEffect.createOneShot(ms.toLong(), VibrationEffect.DEFAULT_AMPLITUDE)) } catch (_: Exception) {}
    }

    private fun buildTyping() {
        val (c, tag) = ensure(content, "KALIBRASI KETIKAN", "Ketikan Biar Enak", "Getar nyala atau mati, kalibrasi tetap bisa jalan. Atur getar & ukuran tombol, lalu tes ketik.")
        tag.text = if (P.bool(this, "hon", true)) "Getar ON" else "Getar OFF"; tag.setTextColor(u.green)
        val sw = u.sw("Getar Saat Mengetik", "", P.bool(this, "hon", true)) { v -> P.putBool(this, "hon", v); tag.text = if (v) "Getar ON" else "Getar OFF"; updHap() }
        hapSub = sw.second; c.addView(sw.first)
        val b = u.box(c, u.card, 14, 16, 10)
        hapVal = u.tv("", 14f, Color_WHITE, true); b.addView(hapVal)
        b.addView(u.seek(0, 50, P.int(this, "hap", 45), { P.putInt(this, "hap", it); updHap() }))
        b.addView(u.tv("0 = sangat halus, 50 = terasa kuat. Coba tekan \"Tes Getar\".", 12f, u.grey))
        b.addView(u.btn("Tes Getar", false) { buzz() })
        ksVal = u.tv("", 14f, Color_WHITE, true); b.addView(ksVal)
        b.addView(u.seek(80, 130, P.int(this, "ks", 121), { P.putInt(this, "ks", it); updHap() }, { renderKeys() }))
        b.addView(u.tv("Tombol lebih besar = lebih gampang kena, tombol lebih kecil = lebih banyak ruang layar.", 12f, u.grey))
        val s2 = u.sw("Suara Ketikan", "", P.bool(this, "snd", false)) { v -> P.putBool(this, "snd", v) }
        s2.second.visibility = View.GONE; b.addView(s2.first)
        c.addView(u.tv("TES KALIBRASI \u2022 KETIK KALIMAT INI", 11f, u.grey, true).apply { setPadding(0, u.dp(12), 0, u.dp(6)) })
        tgtTv = u.tv(TGT, 18f, u.blue); tgtTv.setPadding(u.dp(12), u.dp(12), u.dp(12), u.dp(12)); tgtTv.background = u.rr(u.inC, 14); c.addView(tgtTv)
        ti = EditText(this).apply {
            hint = "Ketik di sini atau pakai keyboard di bawah..."; setTextColor(Color_WHITE); setHintTextColor(u.grey)
            background = u.rr(u.inC, 14, u.line); setPadding(u.dp(14), u.dp(10), u.dp(14), u.dp(10)); isSingleLine = true
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b2: Int, c2: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b2: Int, c2: Int) {}
                override fun afterTextChanged(s: Editable?) { if (guard) return; typed = s?.toString() ?: ""; buzz(); kStat() }
            })
        }
        c.addView(ti, LinearLayout.LayoutParams(-1, -2).apply { topMargin = u.dp(10) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun tile(l: String): TextView {
            val bx = u.box(null, u.inC, 10, 16, 10); bx.addView(u.tv(l, 11f, u.grey)); val v = u.tv("", 16f, Color_WHITE, true); bx.addView(v)
            bx.layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { topMargin = u.dp(10); leftMargin = u.dp(3); rightMargin = u.dp(3) }
            row.addView(bx); return v
        }
        kKpm = tile("KECEPATAN"); kAcc = tile("AKURASI"); kPrg = tile("PROGRES"); c.addView(row)
        kBar = u.bar(); c.addView(kBar)
        kRes = u.tv("", 13f, u.grey); c.addView(kRes)
        val rs = u.btn("Ulangi Kalibrasi") { typed = ""; t0 = 0; setTyped(); kStat() }
        val sv = u.btn("Simpan Pengaturan", false) { toast("Pengaturan tersimpan") }
        u.pair(c, rs, sv)
        c.addView(u.tv("Pengaturan getar & ukuran tombol tersimpan otomatis saat diubah.", 12f, u.grey))
        kbTitle = u.tv("", 14f, Color_WHITE, true).apply { setPadding(0, u.dp(10), 0, 0) }; c.addView(kbTitle)
        kbBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; c.addView(kbBox)
        updHap(); renderKeys(); kStat()
    }

    private fun updHap() {
        val on = P.bool(this, "hon", true); val ms = P.int(this, "hap", 45); val ks = P.int(this, "ks", 121)
        hapSub.text = (if (on) "Nyala" else "Mati") + " \u2022 Kekuatan " + ms + " ms"
        hapVal.text = "Kekuatan Getar: " + ms + " ms"; ksVal.text = "Ukuran Tombol Keyboard: " + ks + "%"; kbTitle.text = "Keyboard Percobaan \u2022 Ukuran " + ks + "%"
    }

    private fun setTyped() { guard = true; ti.setText(typed); ti.setSelection(typed.length); guard = false }

    private fun kStat() {
        if (typed.isEmpty()) t0 = 0 else if (t0 == 0L) t0 = System.currentTimeMillis()
        val acc = Typing.acc(TGT, typed); val prg = Typing.prog(TGT, typed)
        val kpm = if (t0 == 0L) 0 else Typing.kpm(typed.length, System.currentTimeMillis() - t0)
        kKpm.text = "" + kpm + " KPM"; kAcc.text = "" + acc + "%"; kPrg.text = "" + prg + "%"; kBar.progress = prg
        kRes.text = if (prg >= 100) "Hasil kalibrasi: selesai \u2022 " + kpm + " KPM \u2022 akurasi " + acc + "%." else "Hasil kalibrasi: ketik kalimat di atas \u2014 akurasi & kecepatan langsung muncul."
    }

    private fun renderKeys() {
        kbBox.removeAllViews()
        val ks = P.int(this, "ks", 121)
        val rows = arrayOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
        fun key(label: String, w: Float, act: (View) -> Unit) = Button(this).apply {
            text = label; isAllCaps = false; setTextColor(Color_WHITE); minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
            setPadding(0, 0, 0, 0); background = u.rr(u.card, 10, u.line)
            layoutParams = LinearLayout.LayoutParams(0, u.dp(46 * ks / 100), w).apply { setMargins(u.dp(2), u.dp(2), u.dp(2), u.dp(2)) }
            setOnClickListener { v -> buzz(); if (P.bool(this@MainActivity, "snd", false)) v.playSoundEffect(SoundEffectConstants.CLICK); act(v) }
        }
        for (r in rows) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER }
            for (ch in r) row.addView(key(ch.toString(), 1f) { typed += ch.lowercaseChar(); setTyped(); kStat() })
            kbBox.addView(row)
        }
        val last = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        last.addView(key("\u232B Hapus", 2f) { typed = typed.dropLast(1); setTyped(); kStat() })
        last.addView(key("Spasi", 5f) { typed += " "; setTyped(); kStat() })
        last.addView(key("Ulang", 2f) { typed = ""; t0 = 0; setTyped(); kStat() })
        kbBox.addView(last)
    }

    // ---------- 8. SOT ----------
    private fun buildSot() {
        val (c, tag) = ensure(content, "CEK SOT AKURAT", "Screen On Time", "")
        sTag = tag; tag.text = "Belum Dicek"; tag.setTextColor(u.green)
        sDesc = (c.getChildAt(0) as? TextView) ?: u.tv("", 12f, u.grey).also { c.addView(it) }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun tile(l: String, col: Int): TextView {
            val bx = u.box(null, col, 10, 16, 10); bx.addView(u.tv(l, 11f, u.grey)); val v = u.tv("", 15f, Color_WHITE, true); bx.addView(v)
            bx.layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { topMargin = u.dp(10); leftMargin = u.dp(3); rightMargin = u.dp(3) }
            row.addView(bx); return v
        }
        sUsed = tile("TERPAKAI", u.inC); sRem = tile("SISA SOT", u.inC); sRem.setTextColor(u.blue); sTot = tile("TOTAL", u.inC); c.addView(row)
        sBar = u.bar(); c.addView(sBar); sMsg = u.tv("", 12f, u.grey); c.addView(sMsg)
        val w0 = u.btn("Hari ini", false) { P.putInt(this, "sotWin", 0); sTag.text = "Dihitung ulang"; loadUsage(); renderApps(); refresh() }
        val w1 = u.btn("Sejak terakhir penuh", false) { P.putInt(this, "sotWin", 1); sTag.text = "Dihitung ulang"; loadUsage(); renderApps(); refresh() }
        u.pair(c, w0, w1)
    }

    // ---------- 9. Tab + Detektor boros + Pembersih ----------
    private fun buildTabs() {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; background = u.rr(u.card, 22, u.line); setPadding(u.dp(5), u.dp(5), u.dp(5), u.dp(5)) }
        val names = arrayOf("Hasil Scan", "Pembersih", "Mode Hemat")
        tabBtns = names.mapIndexed { i, n ->
            Button(this).apply { text = n; isAllCaps = false; setTextColor(Color_WHITE); minHeight = 0; minimumHeight = 0; setOnClickListener { selTab(i) } }
        }
        tabBtns.forEach { row.addView(it, LinearLayout.LayoutParams(0, u.dp(42), 1f)) }
        content.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = u.dp(12) })
        scanPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        cleanPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE }
        content.addView(scanPanel); content.addView(cleanPanel)

        scanPanel.addView(u.tv("DETEKTOR BOROS \u2022 SEMUA APLIKASI", 11f, u.orange, true).apply { setPadding(0, u.dp(14), 0, 0) })
        val hd = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        hd.addView(u.tv("Semua Aplikasi yang boros baterai", 20f, Color_WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
        tmah = u.pill("", u.orange); hd.addView(tmah); scanPanel.addView(hd)
        scanPanel.addView(u.tv("Boros = latar belakang jauh lebih lama dari layar DAN porsi baterainya besar. Sering dibuka saja tidak dianggap boros. Urut dari pemakaian layar terlama.", 12f, u.grey))
        val c = u.box(scanPanel)
        val fr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        filterBtns = arrayOf("Semua", "Boros Saja", "Normal").mapIndexed { i, n ->
            Button(this).apply { text = n; isAllCaps = false; setTextColor(Color_WHITE); minHeight = 0; minimumHeight = 0; setOnClickListener { filter = i; renderApps() } }
        }
        filterBtns.forEach { fr.addView(it, LinearLayout.LayoutParams(0, u.dp(44), 1f).apply { setMargins(u.dp(2), 0, u.dp(2), 0) }) }
        c.addView(fr)
        c.addView(EditText(this).apply {
            hint = "Cari Aplikasi..."; setTextColor(Color_WHITE); setHintTextColor(u.grey); isSingleLine = true
            background = u.rr(u.inC, 14, u.line); setPadding(u.dp(14), u.dp(10), u.dp(14), u.dp(10))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c2: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c2: Int) {}
                override fun afterTextChanged(s: Editable?) { query = (s?.toString() ?: "").lowercase(); renderApps() }
            })
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = u.dp(10) })
        permBtn = u.btn("Izinkan Akses Penggunaan") { open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }; c.addView(permBtn)
        val la = u.btn("Batasi Semua yang Boros") {
            val s = P.limited(this); var n = 0
            boros.values.filter { it.flagged }.forEach { s.add(it.app.pkg); n++ }
            P.putLimited(this, s); renderApps(); refresh(); toast("$n aplikasi ditandai. Terapkan di sistem lewat tombol 'Atur di pengaturan sistem' pada tiap aplikasi.")
        }
        val fa = u.btn("Bebaskan Semua", false) { P.putLimited(this, emptySet()); renderApps(); refresh() }
        u.pair(c, la, fa)
        cntTv = u.tv("", 12f, u.grey); c.addView(cntTv)
        appsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; scanPanel.addView(appsBox)

        val cc = u.box(cleanPanel)
        cc.addView(u.tv("PEMBERSIH", 11f, u.blue, true)); cc.addView(u.tv("Bersihkan & Tinjau", 22f, Color_WHITE, true))
        u.fold(cc, "Batas pembersihan", "Android 14+ tidak mengizinkan aplikasi lain menghentikan proses aplikasi lain, jadi JHOLY tidak menghapus apa pun di luar dirinya. Yang bisa dilakukan: bersihkan cache JHOLY dan membuka pengaturan sistem yang tepat.")
        cleanRes = u.tv("Siap membersihkan cache JHOLY.", 14f, Color_WHITE); cleanRes.setPadding(0, u.dp(10), 0, 0); cc.addView(cleanRes)
        cc.addView(u.btn("Bersihkan Cache JHOLY") {
            var freed = 0L
            fun del(f: java.io.File?) { if (f == null) return; f.listFiles()?.forEach { x -> if (x.isDirectory) del(x); freed += x.length(); x.delete() } }
            del(cacheDir); del(externalCacheDir)
            cleanRes.text = "Selesai \u2022 " + (freed / 1024) + " KB cache JHOLY dibersihkan."
        })
        stBtn = u.btn("Izinkan Akses Storage (All Files Access)") { askAllFiles() }; cc.addView(stBtn)
        stInfo = u.tv("", 12f, u.grey); stInfo.setPadding(0, u.dp(8), 0, 0); cc.addView(stInfo)
        cc.addView(u.tv("CACHE SEMUA APLIKASI", 11f, u.orange, true).apply { setPadding(0, u.dp(14), 0, 0) })
        cc.addView(u.btn("Pindai Cache Aplikasi") { scanCache() })
        cacheRes = u.tv("", 12f, Color_WHITE); cacheRes.setPadding(0, u.dp(8), 0, 0); cc.addView(cacheRes)
        cacheBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; cc.addView(cacheBox)
        cc.addView(u.btn("Bersihkan Cache Semua Aplikasi") {
            try { startActivityForResult(Intent(android.os.storage.StorageManager.ACTION_CLEAR_APP_CACHE), RC_CACHE) }
            catch (e: Exception) { toast("HP ini tidak punya layar hapus cache massal. Ketuk nama aplikasi di daftar, lalu Penyimpanan, Hapus cache.") }
        })
        u.fold(cc, "Cara kerja", "Memakai layar resmi sistem (butuh Akses Semua File) dan kamu yang mengonfirmasi. Cara lain lewat laptop: adb shell pm trim-caches 999G")
        cc.addView(u.tv("FILE SAMPAH", 11f, u.orange, true).apply { setPadding(0, u.dp(14), 0, 0) })
        cc.addView(u.btn("Pindai File Sampah") { scanJunk() })
        cc.addView(u.btn("Cari File Terbesar (>50 MB)", false) { scanBig() })
        junkRes = u.tv("", 12f, Color_WHITE); junkRes.setPadding(0, u.dp(8), 0, 0); cc.addView(junkRes)
        junkDel = u.btn("Hapus File Sampah") { confirmDelete(false) }; junkDel.visibility = View.GONE; cc.addView(junkDel)
        apkDel = u.btn("Hapus APK Installer di Download", false) { confirmDelete(true) }; apkDel.visibility = View.GONE; cc.addView(apkDel)
        cc.addView(u.btn("Buka Penyimpanan Sistem", false) { open(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) })
        cc.addView(u.btn("Buka Optimasi Baterai Sistem", false) { open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) })
        reviewBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; cc.addView(reviewBox)
        selTab(0)
    }

    private fun askAllFiles() {
        if (Build.VERSION.SDK_INT >= 30) {
            try { startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + packageName))) }
            catch (e: Exception) { open(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
        } else toast("Android ini tidak butuh izin tambahan")
    }

    private fun renderStorage() {
        val ok = LogHelper.hasAllFiles()
        stBtn.visibility = if (ok) View.GONE else View.VISIBLE
        val sf = StatFs(Environment.getExternalStorageDirectory().path)
        val total = sf.blockCountLong * sf.blockSizeLong
        val free = sf.availableBlocksLong * sf.blockSizeLong
        val gb = 1024.0 * 1024.0 * 1024.0
        stInfo.text = String.format(Locale.US, "Penyimpanan: terpakai %.1f GB dari %.1f GB (%.1f GB bebas)\nAkses semua file: %s",
            (total - free) / gb, total / gb, free / gb, if (ok) "AKTIF" else "BELUM diizinkan")
    }

    private fun scanCache() {
        if (!UsageStatsHelper.hasPermission(this)) { cacheRes.text = "Aktifkan dulu Akses Penggunaan di Beranda."; return }
        cacheRes.text = "Memindai cache..."
        Thread {
            val r = try { CacheHelper.scan(this) } catch (e: Exception) { Crash.record(this, e); CacheHelper.Res(emptyList(), 0, 0, e.javaClass.simpleName + ": " + e.message) }
            runOnUiThread {
                cacheBox.removeAllViews()
                val tot = r.list.sumOf { it.bytes }
                cacheRes.text = if (r.list.isEmpty())
                    "Tidak ada cache terbaca (" + r.tried + " aplikasi dicoba, " + r.failed + " ditolak sistem" + (if (r.err.isNotEmpty()) ": " + r.err else "") +
                    "). Pakai tombol \u201CBersihkan Cache Semua Aplikasi\u201D di bawah \u2014 itu memakai layar resmi sistem dan tetap bekerja."
                else "Total cache: " + Junk.mb(tot) + " di " + r.list.size + " aplikasi (dari " + r.tried + "). Ketuk aplikasi untuk membuka Penyimpanan-nya."
                for (ci in r.list.take(10)) {
                    cacheBox.addView(u.btn(ci.label + " \u2022 " + Junk.mb(ci.bytes), false) {
                        open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ci.pkg)))
                    })
                }
            }
        }.start()
    }

    private fun scanBig() {
        if (!LogHelper.hasAllFiles()) { toast("Aktifkan dulu: Izinkan Akses Storage (All Files Access)"); return }
        junkRes.text = "Mencari file besar..."
        Thread {
            val r = try { Junk.big() } catch (e: Exception) { Crash.record(this, e); emptyList() }
            runOnUiThread {
                junkRes.text = if (r.isEmpty()) "Tidak ada file di atas 50 MB." else "File terbesar (hapus manual lewat File Manager):\n" + r.joinToString("\n") { "\u2022 " + Junk.mb(it.second) + "  " + it.first }
            }
        }.start()
    }

    private fun scanJunk() {
        if (!LogHelper.hasAllFiles()) { toast("Aktifkan dulu: Izinkan Akses Storage (All Files Access)"); return }
        junkRes.text = "Memindai..."
        Thread {
            val r = try { Junk.scan() } catch (e: Exception) { Crash.record(this, e); emptyList() }
            runOnUiThread { junk = r; showJunk() }
        }.start()
    }

    private fun showJunk() {
        val sb = StringBuilder()
        var other = 0L; var apk = 0L
        for (cat in 0..5) {
            val l = junk.filter { it.cat == cat }
            val sz = l.sumOf { it.size }
            sb.append("\u2022 " + Junk.NAMES[cat] + ": " + l.size + " file, " + Junk.mb(sz) + "\n")
            if (cat == Junk.C_APK) apk = sz else other += sz
        }
        junkRes.text = sb.toString().trimEnd()
        junkDel.text = "Hapus File Sampah (" + Junk.mb(other) + ")"
        junkDel.visibility = if (other > 0L) View.VISIBLE else View.GONE
        apkDel.text = "Hapus APK Installer di Download (" + Junk.mb(apk) + ")"
        apkDel.visibility = if (apk > 0L) View.VISIBLE else View.GONE
    }

    private fun confirmDelete(apk: Boolean) {
        val l = junk.filter { (it.cat == Junk.C_APK) == apk }
        if (l.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle("Hapus " + l.size + " file?")
            .setMessage("Total " + Junk.mb(l.sumOf { it.size }) + ". File yang dihapus tidak bisa dikembalikan.")
            .setPositiveButton("Hapus") { _, _ ->
                Thread {
                    val freed = Junk.delete(l)
                    runOnUiThread { toast("Selesai, " + Junk.mb(freed) + " dibebaskan."); scanJunk() }
                }.start()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun selTab(i: Int) {
        scanPanel.visibility = if (i == 1) View.GONE else View.VISIBLE
        cleanPanel.visibility = if (i == 1) View.VISIBLE else View.GONE
        tabBtns.forEachIndexed { k, b -> b.background = if (k == i) u.rr(u.blue, 17) else u.rr(u.card, 17); b.setTextColor(if (k == i) u.onAcc else Color_WHITE) }
        if (i == 2) showPage(1, true)
    }

    private fun share(a: AppUse): Float = a.ms * 100f / sotMs.coerceAtLeast(1L)

    private fun sotFrom(): Long {
        val full = P.long(this, "fullAt", 0L)
        return if (P.int(this, "sotWin", 1) == 1 && full > 0L) full else UsageStatsHelper.startOfDay()
    }

    private fun loadUsage() {
        val us = UsageStatsHelper.read(this, Anti.windowStart(this))
        lastUsage = us
        apps = us.apps
        sotMs = if (us.screenMs > 0L) us.screenMs else apps.sumOf { it.ms }
        boros = Anti.apps(this, apps).associateBy { it.app.pkg }
    }

    private fun renderApps() {
        val lim = P.limited(this)
        filterBtns.forEachIndexed { k, b -> b.background = if (k == filter) u.rr(u.blue, 14) else u.rr(u.inC, 14); b.setTextColor(if (k == filter) u.onAcc else Color_WHITE) }
        val list = apps.filter { a ->
            val bad = boros[a.pkg]?.flagged == true
            (filter == 0 || (filter == 1 && bad) || (filter == 2 && !bad)) && a.label.lowercase().contains(query)
        }
        val consumed = info?.let { ((100 - it.percent) / 100f * (if (it.fullMah > 0) it.fullMah else ChargingHelper.DESIGN_MAH)).toInt() } ?: 0
        tmah.text = "" + consumed + " mAh"
        val limShare = apps.filter { lim.contains(it.pkg) }.sumOf { share(it).toDouble() }.toFloat()
        cntTv.text = "Menampilkan " + list.size + " dari " + apps.size + " aplikasi \u2022 " + apps.count { lim.contains(it.pkg) } + " ditandai batasi \u2022 " + boros.values.count { it.flagged } + " terindikasi boros"
        reviewBox.removeAllViews()
        val rv = Clean.targets(apps.map { it.pkg } + packageName, packageName).take(5)
        if (rv.isNotEmpty()) reviewBox.addView(u.tv("Aplikasi terlama dipakai \u2014 tinjau pengaturannya:", 13f, u.grey, true).apply { setPadding(0, u.dp(12), 0, u.dp(4)) })
        for (pk in rv) {
            val ap = apps.firstOrNull { it.pkg == pk } ?: continue
            reviewBox.addView(u.btn(ap.label + " \u2022 " + UsageStatsHelper.fmt(ap.ms), false) { open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pk))) })
        }
        appsBox.removeAllViews()
        if (!UsageStatsHelper.hasPermission(this)) { appsBox.addView(u.tv("Aktifkan Akses Penggunaan untuk melihat daftar aplikasi.", 13f, u.grey)); return }
        for (a in list) {
            val sh = share(a); val isLim = lim.contains(a.pkg)
            val bo = boros[a.pkg]; val isBad = bo?.flagged == true
            val c = u.box(appsBox, u.card, 12, 20, 10)
            val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
            top.addView(ImageView(this).apply {
                try { setImageDrawable(packageManager.getApplicationIcon(a.pkg)) } catch (_: Exception) {}
                layoutParams = LinearLayout.LayoutParams(u.dp(44), u.dp(44)).apply { rightMargin = u.dp(10) }
            })
            val mid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            mid.addView(u.tv(a.label, 16f, Color_WHITE, true))
            mid.addView(u.tv(if (isBad) "\u26A0 Terindikasi boros (latar jauh lebih lama dari layar)" else if (isLim) "Ditandai batasi" else "Normal", 12f, if (isBad) u.red else if (isLim) u.green else u.grey))
            mid.addView(u.tv("Layar " + UsageStatsHelper.fmt(a.ms) + " \u2022 Latar " + UsageStatsHelper.fmt(a.bgMs), 12f, u.grey))
            top.addView(mid, LinearLayout.LayoutParams(0, -2, 1f))
            val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = android.view.Gravity.END }
            right.addView(u.tv(String.format(Locale.US, "%.0f%%", sh), 20f, Color_WHITE, true))
            right.addView(u.tv(if (bo != null && bo.ready) "\u2248 " + Calc.n2(bo.drainHr) + "%/jam" else "\u2013 %/jam", 12f, u.grey))
            top.addView(right); c.addView(top)
            c.addView(u.bar(if (isBad) u.red else if (isLim) u.green else u.blue).apply { progress = sh.toInt().coerceIn(0, 100) })
            val sw = u.sw("Batasi Background", if (isLim) "Ditandai \u2022 terapkan di sistem" else "Background: ON \u2022 Jalan", isLim) { v ->
                val s = P.limited(this)
                if (v) { s.add(a.pkg); toast("Ditandai. Di halaman yang terbuka pilih Baterai > Dibatasi untuk " + a.label); open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.pkg))) } else s.remove(a.pkg)
                P.putLimited(this, s); renderApps(); refresh()
            }
            c.addView(sw.first)
            c.addView(u.tv("Atur di pengaturan sistem \u203A", 12f, u.blue, true).apply {
                setPadding(0, u.dp(8), 0, 0)
                setOnClickListener { open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.pkg))) }
            })
        }
    }

    // ---------- 10. Test 1000x ----------
    private fun buildTest() {
        val (c, tag) = ensure(content, "TEST 1000x \u2022 CEK NO BUG", "Test 1000x - Cek No Bug",
            "Simulasi otomatis 1000\u00D7 untuk 8 area: scan, bersihkan, mode hemat, toggle aplikasi, internet, realtime, kalibrasi ketik & kalibrasi baterai. Test ini hanya menguji logika, tidak mengubah pengaturan asli kamu.")
        tBadge = tag; tag.text = "Belum Dites"
        val b = u.box(c, u.inC, 12, 16, 10)
        tProg = u.tv("Test 0 / 1000", 15f, u.blue, true); b.addView(tProg)
        tBar = u.bar(); b.addView(tBar)
        areasBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; c.addView(areasBox)
        paintAreas(null, null)
        tGo = u.btn("\u270E Jalankan Test 1000\u00D7") { startTest() }; c.addView(tGo)
        c.addView(u.tv("Tombol terkunci otomatis saat test berjalan \u2014 tidak bisa double-click.", 12f, u.grey))
    }

    private fun paintAreas(fails: IntArray?, done: Boolean?) {
        areasBox.removeAllViews()
        SelfTest.AREAS.forEachIndexed { i, n ->
            val st = if (fails == null) "Menunggu" else if (done == true) (if (fails[i] == 0) "\u2713 Lulus" else "\u2717 " + fails[i] + " gagal") else "Berjalan"
            val col = if (fails == null) u.grey else if (done == true && fails[i] == 0) u.green else if (done == true) u.red else u.blue
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(u.dp(12), u.dp(8), u.dp(12), u.dp(8)); background = u.rr(u.inC, 14); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = u.dp(6) } }
            r.addView(u.tv(n, 14f, Color_WHITE, true), LinearLayout.LayoutParams(0, -2, 1f)); r.addView(u.tv(st, 13f, col, true)); areasBox.addView(r)
        }
    }

    private fun startTest() {
        if (testRunning) return
        testRunning = true; tGo.isEnabled = false; tBadge.text = "Berjalan"
        val fails = IntArray(8); var n = 0
        paintAreas(fails, false)
        val step = object : Runnable {
            override fun run() {
                for (k in 0 until 25) { val r = SelfTest.iteration(n++); for (a in 0..7) if (!r[a]) fails[a]++ }
                tProg.text = "Test $n / 1000"; tBar.progress = n / 10
                if (n >= 1000) {
                    testRunning = false; tGo.isEnabled = true; paintAreas(fails, true)
                    tBadge.text = if (fails.sum() == 0) "Lulus 1000/1000" else "Ada gagal"
                } else h.postDelayed(this, 20)
            }
        }
        h.post(step)
    }

    // ---------- 11. APK Native ----------
    private fun buildApk() {
        val (c, tag) = ensure(content, "VERSI APK NATIVE \u2022 IQOO Z9", "Versi APK Native", "Aplikasi ini membaca sensor HP langsung: baterai, SOT, daya cas, dan notifikasi persisten.")
        tag.text = "APK Ready"; tag.setTextColor(u.blue)
        val items = arrayOf("PACKAGE_USAGE_STATS \u2014 SOT per aplikasi", "POST_NOTIFICATIONS \u2014 notifikasi persisten", "FOREGROUND_SERVICE \u2014 pemantau berbasis event", "WRITE_SETTINGS \u2014 batas kecerahan mode hemat", "MANAGE_EXTERNAL_STORAGE \u2014 akses storage untuk pembersih", "VIBRATE \u2014 getar kalibrasi ketikan", "ACCESS_NETWORK_STATE \u2014 info koneksi")
        c.addView(u.tv("Izin yang Dibutuhkan", 15f, Color_WHITE, true).apply { setPadding(0, u.dp(10), 0, u.dp(4)) })
        items.forEach { c.addView(u.tv("\u2022 $it", 12f, u.grey)) }
        c.addView(u.tv("Rumus Asli", 15f, Color_WHITE, true).apply { setPadding(0, u.dp(10), 0, u.dp(4)) })
        c.addView(u.tv("\u2022 SOT = jumlah waktu layar aktif dari UsageStatsManager\n\u2022 Watt = Volt \u00D7 Ampere dari BatteryManager\n\u2022 Kesehatan mAh = kapasitas desain \u00D7 kesehatan %\n\u2022 Drain/jam = (baterai awal \u2212 akhir) \u00F7 jam jendela\n\u2022 Sisa SOT = sisa baterai % \u00F7 drain per jam SOT", 12f, u.grey))
        val f = u.box(content); f.addView(u.tv("\u25CF Privasi terjaga", 15f, u.green, true))
        f.addView(u.tv("Semua data diproses di HP, tanpa internet. jholy2 v" + Cfg.VERSION + ".", 12f, u.grey))
    }

    // ---------- refresh realtime ----------
    private fun refresh() {
        try { sleepRender() } catch (_: Exception) {}
        try { screenRender() } catch (_: Exception) {}
        try { audioRender() } catch (_: Exception) {}
        val i = Tracker.onBattery(this); info = i
        val pct = i?.percent ?: 0
        val mode = P.int(this, "mode", 0); val on = P.bool(this, "modeOn", false)
        val lim = P.limited(this)
        val limShare = apps.filter { lim.contains(it.pkg) }.sumOf { share(it).toDouble() }.toFloat()
        val e = Est.calc(pct, (sotMs / 60000).toInt(), mode, on, P.int(this, "net", 2), P.bool(this, "inet", true), limShare)
        val sot = Anti.sot(this, pct, sotMs, e.rem)
        val tl = Calc.tempLevel(i?.tempC ?: 0f)
        val dtxt = Anti.drainText(this)
        val sotTxt = Calc.fmtMin(sot.remMin) + (if (sot.measured) "" else " (perkiraan awal)")
        tvPct.text = "$pct%"
        tvHot.text = "\u25CF " + Calc.tempLabel(i?.tempC ?: 0f); tvHot.setTextColor(if (tl == 2) u.red else if (tl == 1) u.orange else u.green)
        tvBoros.text = if (dtxt == "-") "Drain per jam: sedang dihitung" else if (Anti.drainIsRolling(this)) "Drain " + dtxt + " (rata-rata 24 jam terakhir; jendela baru mulai)" else "Drain " + dtxt + " (" + Calc.n1(Anti.usedPct(this)) + "% dalam " + Calc.n2(Anti.windowHours(this)) + " jam)"
        hBar.progress = pct; hBarTx.text = "Sisa $pct% \u2022 Sisa SOT " + sotTxt
        tTemp.text = if (i == null) "-" else Calc.n1(i.tempC.toDouble()) + "\u00B0C"
        tHealth.text = if (i == null || i.healthPct < 0) "-" else {
            val l2 = Calc.healthMah(ChargingHelper.DESIGN_MAH, i.healthPct).toString() + "/" + ChargingHelper.DESIGN_MAH + " mAh"
            val t = "" + i.healthPct + "%\n" + l2
            android.text.SpannableString(t).apply { setSpan(android.text.style.RelativeSizeSpan(0.72f), t.indexOf('\n') + 1, t.length, 0) }
        }
        tEst.text = Calc.fmtMin(sot.remMin)
        tDrain.text = dtxt
        tIdle.text = Anti.idle(this)?.let { "" + it.drop + "% / " + Calc.n1(it.hours) + " j" } ?: "-"
        realDrain = Anti.drainHr(this).toFloat()
        if (i != null) {
            val w = Anti.chargeW(i)
            tvChargeTitle.text = "Daya Cas \u2022 charger maks " + Calc.MAX_CHARGE_W + " W"
            tvChargeState.text = if (i.charging) "Mengisi \u2022 " + Calc.n1(w) + " W" else "Tidak mengisi \u2022 0 W"
            tvChargeSub.text = if (i.charging) Calc.n2(i.voltV.toDouble()) + " V \u00D7 " + Calc.n2(i.currentMa / 1000.0) + " A = " + Calc.n1(w) + " W (sisi baterai, dari sensor)" else "Colok charger untuk melihat daya cas realtime"
        }
        modeEst.text = "Sisa SOT " + sotTxt + " \u2022 " + Cfg.modeNames[mode] + (if (on) "" else " (mode OFF)") + " \u2022 drain " + dtxt
        modeSub.text = modeLabel()
        modeStatus.text = if (on) "ON \u2014 Hemat aktif" else "OFF \u2014 Hemat mati"
        if (modeSw.isChecked != on) { syncing = true; modeSw.isChecked = on; syncing = false }
        catTv.text = catStatus(on)
        sysInfo.text = "Penghemat Baterai sistem: " + (if (ModeManager.sysSaverOn(this)) "ON" else "OFF") +
            (if (ModeManager.hasSecure(this)) " \u2022 ikut tombol ini" else " \u2022 belum bisa diatur dari sini (butuh izin khusus, lihat README)")
        sDesc.visibility = View.VISIBLE
        sDesc.text = Anti.sotFormula(sot, pct)
        sUsed.text = Calc.fmtMin(sot.usedMin); sRem.text = Calc.fmtMin(sot.remMin); sTot.text = Calc.fmtMin(sot.totalMin)
        val up = if (sot.totalMin > 0) sot.usedMin * 100 / sot.totalMin else 0
        val chk = sotCheck()
        sTag.text = chk.first; sTag.setTextColor(if (chk.second) u.green else u.orange)
        sBar.progress = up; sMsg.text = "Layar menyala " + UsageStatsHelper.fmt(sotMs) + " \u2022 jendela: " +
            (if (Anti.window(this) == 1)
                "sejak terakhir penuh (" + SimpleDateFormat("dd/MM HH:mm", Locale.US).format(java.util.Date(P.long(this, "fullAt", 0L))) + ")"
            else "hari ini sejak 00:00") + "\n" + chk.third
        netInfo.text = netText(); netTag.text = if (P.bool(this, "inet", true)) "Internet ON" else "Internet OFF"
        // health
        if (i == null || i.healthPct < 0) {
            hvBig.text = "-"; hvCalc.text = "Belum bisa dihitung"; hvCur.text = "Perlu baterai minimal 5% dan sensor CHARGE_COUNTER aktif."; hvBar.progress = 0; hvLost.text = ""
        } else {
            val mah = Calc.healthMah(ChargingHelper.DESIGN_MAH, i.healthPct)
            hvBig.text = "" + i.healthPct + "%"
            hvCalc.text = "" + ChargingHelper.DESIGN_MAH + " mAh \u00D7 " + i.healthPct + "% = " + mah + " mAh"
            val man = P.int(this, "healthManual", 0)
            val measuredPct = Health.pct(i.fullMah, ChargingHelper.DESIGN_MAH)
            hvCur.text = "Kesehatan: " + mah + " mAh / " + ChargingHelper.DESIGN_MAH + " mAh (" + i.healthPct + "%)\nKapasitas penuh terukur: " + i.fullMah + " mAh (CHARGE_COUNTER \u00F7 level) = " + measuredPct + "%" +
                (if (man in 50..100) "\nAngka tampil disamakan dengan Pengaturan vivo (" + man + "%)." else "")
            hvBar.progress = i.healthPct
            hvLost.text = "Kapasitas hilang: " + (ChargingHelper.DESIGN_MAH - mah).coerceAtLeast(0) + " mAh dari " + ChargingHelper.DESIGN_MAH + " mAh."
        }
        tvCycle.text = if (i != null && i.cycle >= 0) "" + i.cycle + " siklus" else "tidak tersedia"
        tvVolt.text = if (i == null) "-" else String.format(Locale.US, "%.2f V", i.voltV)
        val cnt = P.int(this, "tCnt", 0)
        tvAvgT.text = if (cnt > 0) String.format(Locale.US, "%.1f\u00B0C", P.float(this, "tSum", 0f) / cnt) else "-"
        if (P.int(this, "calStep", 0) != shownStep) renderCal()
        try { renderAnti() } catch (_: Exception) {}
    }

    /** Validasi SOT dengan UsageStatsManager: event layar vs jumlah foreground app vs totalTimeInForeground. */
    private fun sotCheck(): Triple<String, Boolean, String> {
        val u0 = lastUsage ?: return Triple("Belum Dicek", true, "")
        val appSum = u0.apps.sumOf { it.ms }
        val ref = if (Anti.window(this) == 0 && u0.aggFgMs > 0L) u0.aggFgMs else appSum
        if (sotMs <= 0L || ref <= 0L) return Triple("Belum Dicek", true, "Validasi UsageStats: data belum tersedia.")
        val d = Math.abs(sotMs - ref) * 100L / sotMs
        val ok = d <= 15L
        val txt = "Validasi UsageStats: layar (event) " + UsageStatsHelper.fmt(sotMs) + " \u2022 foreground app " + UsageStatsHelper.fmt(ref) + " \u2022 selisih " + d + "%" +
            (if (ok) " \u2192 cocok." else " \u2192 selisih besar (layar di lockscreen/AOD atau app sistem tidak masuk daftar); SOT memakai event layar.")
        return Triple(if (ok) "Valid \u2713" else "Selisih " + d + "%", ok, txt)
    }

    // ---------- Anti-Boros ----------
    private fun buildAnti() {
        val (c, tag) = ensure(content, "ANTI-BOROS", "Hemat Cerdas",
            "Mode Auto memberi saran saat suhu \u2265 40\u00B0C atau drain > 10%/jam. Mode Manual: tombol hemat, panel internet, dan pengingat batas cas. Semua angka dari sensor dan rumus yang bisa dicek.")
        aTag = tag; tag.text = "Normal"; tag.setTextColor(u.green)
        aStatus = u.tv("", 13f, Color_WHITE, true); c.addView(aStatus)
        aAdvBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; c.addView(aAdvBox)
        c.addView(u.tv("IDLE DRAIN SEMALAM", 11f, u.blue, true).apply { setPadding(0, u.dp(14), 0, u.dp(2)) })
        aIdle = u.tv("", 13f, Color_WHITE); c.addView(aIdle)
        c.addView(u.tv("APP TERINDIKASI BOROS", 11f, u.blue, true).apply { setPadding(0, u.dp(14), 0, u.dp(2)) })
        aApps = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; c.addView(aApps)
        c.addView(u.tv("MANUAL", 11f, u.blue, true).apply { setPadding(0, u.dp(14), 0, 0) })
        val b1 = u.btn("Hemat ON / OFF", false) {
            try {
                val v = !P.bool(this, "modeOn", false)
                P.putBool(this, "modeOn", v); modeMsg.text = ModeManager.apply(this, v, P.int(this, "mode", 0)); renderModes(); refresh()
            } catch (e: Exception) { toast("Gagal: " + e.javaClass.simpleName) }
        }
        val b2 = u.btn("Panel Internet", false) { open(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)) }
        u.pair(c, b1, b2)
        c.addView(u.tv("PENGINGAT BATAS CAS", 11f, u.blue, true).apply { setPadding(0, u.dp(14), 0, u.dp(4)) })
        aLimRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }; c.addView(aLimRow)
        val lims = intArrayOf(0, 80, 85, 90)
        for (v in lims) {
            val b = Button(this).apply {
                text = if (v == 0) "Mati" else "" + v + "%"; isAllCaps = false; textSize = 12f; minHeight = 0; minimumHeight = 0; setPadding(0, 0, 0, 0)
                setOnClickListener { P.putInt(this@MainActivity, "chgLimit", v); P.putBool(this@MainActivity, "chgNotified", false); renderLim() }
            }
            aLimRow.addView(b, LinearLayout.LayoutParams(0, u.dp(44), 1f).apply { leftMargin = u.dp(3); rightMargin = u.dp(3) })
        }
        renderLim()
        u.fold(c, "Cara kerja Anti-Boros",
            "\u2022 Drain/jam = (baterai awal \u2212 akhir) \u00F7 jam jendela. Contoh 100% ke 75% dalam 33,55 jam = 0,74%/jam.\n" +
            "\u2022 App boros hanya jika latar \u2265 60 menit, latar \u2265 4\u00D7 layar, dan porsi baterainya \u2265 10%. Latar = waktu service foreground dari UsageStats; wakelock biasa tidak terlihat tanpa izin sistem. Porsi baterai adalah perkiraan pembagian, bukan pengukuran per app.\n" +
            "\u2022 Idle semalam = penurunan % saat layar mati jam 22:00\u201308:00. Turun > 5% ditandai dugaan wakelock.\n" +
            "\u2022 Batas cas hanya pengingat: aplikasi tidak bisa menghentikan pengisian tanpa izin sistem. Untuk membatasi app, tombolnya membuka pengaturan baterai app itu.\n" +
            "\u2022 Tidak ada pembersih kill-all berkala, karena Android menyalakan lagi app-nya dan justru lebih boros.")
    }

    private fun renderLim() {
        val cur = P.int(this, "chgLimit", 0)
        val lims = intArrayOf(0, 80, 85, 90)
        for (k in 0 until aLimRow.childCount) {
            val b = aLimRow.getChildAt(k) as Button
            val sel = lims[k] == cur
            b.background = if (sel) u.rr(u.blue, 12) else u.rr(u.inC, 12, u.line)
            b.setTextColor(if (sel) u.onAcc else Color_WHITE)
        }
    }

    private fun renderAnti() {
        val i = info
        val why = Anti.adviceReasons(i, Anti.drainHr(this))
        aTag.text = if (why.isEmpty()) "Normal" else "Perlu hemat"; aTag.setTextColor(if (why.isEmpty()) u.green else u.orange)
        aStatus.text = if (why.isEmpty()) "Kondisi normal \u2022 tidak ada saran." else "Perlu hemat: " + why.joinToString("; ")
        val sig = why.joinToString("|")
        if (sig != advSig) {
            advSig = sig
            aAdvBox.removeAllViews()
            if (why.isNotEmpty()) {
                aAdvBox.addView(u.btn("Turunkan refresh rate (Tampilan)", false) { open(Intent(Settings.ACTION_DISPLAY_SETTINGS)) })
                aAdvBox.addView(u.btn("Matikan pemindaian Wi-Fi & Bluetooth (Lokasi)", false) { open(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) })
                aAdvBox.addView(u.btn("Seluler: pindah 5G ke 4G jika sinyal lemah", false) { open(Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS)) })
            }
        }
        aIdle.text = Anti.idleText(this)
        val bad = boros.values.filter { it.flagged }.sortedByDescending { it.pct }.take(3)
        val asig = bad.joinToString("|") { it.app.pkg + ":" + (it.app.bgMs / 60000L) + ":" + (it.app.ms / 60000L) }
        if (asig != appSig) {
            appSig = asig
            aApps.removeAllViews()
            if (bad.isEmpty()) aApps.addView(u.tv("Tidak ada. Penanda butuh data penurunan baterai (minimal 2%) dan app dengan latar \u2265 60 menit.", 12f, u.grey))
            for (b in bad) {
                aApps.addView(u.tv(b.app.label, 14f, Color_WHITE, true).apply { setPadding(0, u.dp(8), 0, 0) })
                aApps.addView(u.tv("Layar " + UsageStatsHelper.fmt(b.app.ms) + " \u2022 Latar " + UsageStatsHelper.fmt(b.app.bgMs) + " \u2022 \u2248 " + Calc.n2(b.drainHr) + "%/jam", 12f, u.red))
                aApps.addView(u.btn("Buka Pengaturan Baterai " + b.app.label, false) {
                    toast("Pilih Baterai \u203A Dibatasi untuk " + b.app.label)
                    open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + b.app.pkg)))
                })
            }
        }
    }
}
