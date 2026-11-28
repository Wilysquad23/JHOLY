package com.jholy.jholy2
import android.content.*
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
class MainActivity : ComponentActivity() {
    private var pendingSaveText: String = ""
    private val saveDocLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri: Uri? ->
        if (uri != null) { val ok = AppLogger.writeToUri(this, uri, pendingSaveText); Toast.makeText(this, if (ok) "Tersimpan di lokasi pilihan kamu" else "Gagal simpan", Toast.LENGTH_SHORT).show() }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startForegroundService(Intent(this, BatteryMonitorService::class.java))
        AppLogger.log(this, "APP", "App dibuka")
        setContent {
            val saverOn by SaverRepository.isOn(this).collectAsState(initial = false)
            val saverMode by SaverRepository.mode(this).collectAsState(initial = "EKSTRA")
            val beatOn by SaverRepository.beatMode(this).collectAsState(initial = true)
            val logs by AppLogger.logs(this).collectAsState(initial = emptyList())
            val scope = rememberCoroutineScope()
            var catatan by remember { mutableStateOf("") }
            var checked by remember { mutableStateOf(setOf<String>()) }
            var showLogs by remember { mutableStateOf(false) }
            var statusSave by remember { mutableStateOf("") }
            Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                Text("Mode Hemat: ${if (saverOn) "ON - $saverMode" else "OFF"}", style = MaterialTheme.typography.headlineSmall)
                Switch(checked = saverOn, onCheckedChange = { v -> scope.launch { SaverRepository.setSaver(this@MainActivity, v, saverMode); startForegroundService(Intent(this@MainActivity, BatteryMonitorService::class.java)) } })
                Row {
                    Button(onClick = { scope.launch { SaverRepository.setSaver(this@MainActivity, saverOn, "NORMAL") } }) { Text("Normal") }
                    Button(onClick = { scope.launch { SaverRepository.setSaver(this@MainActivity, saverOn, "EKSTRA") } }) { Text("Ekstra") }
                    Button(onClick = { scope.launch { SaverRepository.setSaver(this@MainActivity, saverOn, "ULTRA") } }) { Text("Ultra") }
                }
                Spacer(Modifier.height(12.dp))
                Card { Column(Modifier.padding(12.dp)) {
                    Text("🎵 Lampu Jeduk-Jeduk di Notifikasi", style = MaterialTheme.typography.titleMedium)
                    Text("Kalau musik jalan, notifikasi ikut jeduk: bar naik-turun, warna ganti merah-kuning-hijau-biru, tulisan DUG! / jeduk. Kalau musik mati, notifikasi balik diam lagi.", style = MaterialTheme.typography.bodySmall)
                    Row { Text("Mode Jeduk: ${if (beatOn) "ON" else "OFF"}"); Spacer(Modifier.width(8.dp)); Switch(checked = beatOn, onCheckedChange = { v -> scope.launch { SaverRepository.setBeatMode(this@MainActivity, v) } }) }
                } }
                Spacer(Modifier.height(12.dp))
                Text("Pembersih Storage", style = MaterialTheme.typography.titleMedium)
                Text(if (StorageCleaner.hasAllFilesAccess()) "Akses Semua File: AKTIF" else "Akses Semua File: BELUM - klik Izinkan")
                Button(onClick = { StorageCleaner.requestAllFilesAccess(this@MainActivity) }) { Text("Izinkan Akses Storage") }
                Button(onClick = { StorageCleaner.openSystemStorage(this@MainActivity) }) { Text("Buka Penyimpanan Sistem") }
                var cleaned by remember { mutableStateOf(0L) }
                Button(onClick = { cleaned = StorageCleaner.cleanOwnCache(this@MainActivity) }) { Text("Bersihkan Cache JHOLY") }
                Text("Dibersihkan: ${cleaned/1024} KB")
                Button(onClick = { startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))) }) { Text("Izinkan Jalan di Latar Belakang") }
                Spacer(Modifier.height(20.dp)); Divider()
                Text("LOG & LAPORKAN BUG", style = MaterialTheme.typography.titleLarge)
                if (statusSave.isNotEmpty()) Text(statusSave, color = MaterialTheme.colorScheme.primary)
                Button(onClick = { showLogs = !showLogs }) { Text(if (showLogs) "Sembunyikan Log" else "Lihat Log (${logs.size})") }
                if (showLogs) { Card(Modifier.fillMaxWidth().heightIn(max = 220.dp)) { Column(Modifier.padding(8.dp).verticalScroll(rememberScrollState())) { if (logs.isEmpty()) Text("(log kosong)") else logs.takeLast(50).forEach { Text(it, style = MaterialTheme.typography.bodySmall) } } } }
                Button(onClick = { pendingSaveText = "=== ${AppLogger.deviceInfo(this@MainActivity)} ===\n\n" + AppLogger.logText(this@MainActivity); saveDocLauncher.launch(AppLogger.fileNameNow("jholy_log")) }) { Text("Simpan Log Dimana Saja...") }
                Button(onClick = { val f = AppLogger.saveToDownloads(this@MainActivity); statusSave = if (f != null) "Tersimpan di: Download/JHOLY_LOGS/${f.name}" else "Gagal simpan" }) { Text("Simpan Log ke Download") }
                Button(onClick = { val txt = "=== ${AppLogger.deviceInfo(this@MainActivity)} ===\n\n" + AppLogger.logText(this@MainActivity); AppLogger.shareLog(this@MainActivity, txt) }) { Text("Bagikan / Upload Log") }
                Spacer(Modifier.height(12.dp))
                Text("Laporkan Yang Tidak Berfungsi:", style = MaterialTheme.typography.titleMedium)
                BugReport.CHECKLIST.forEach { item -> Row { Checkbox(checked = item in checked, onCheckedChange = { c -> checked = if (c) checked + item else checked - item }); Text(item) } }
                OutlinedTextField(value = catatan, onValueChange = { catatan = it }, label = { Text("Catatan tambahan") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { val report = BugReport.buildReport(this@MainActivity, checked.toList(), catatan); pendingSaveText = report; saveDocLauncher.launch(AppLogger.fileNameNow("laporan_jholy2")) }) { Text("Simpan Laporan Dimana Saja...") }
                Button(onClick = { val report = BugReport.buildReport(this@MainActivity, checked.toList(), catatan); val f = BugReport.saveReportToDownloads(this@MainActivity, report); statusSave = if (f != null) "Laporan tersimpan: Download/JHOLY_LOGS/${f.name}" else "Gagal simpan" }) { Text("Simpan Laporan ke Download") }
                Button(onClick = { val report = BugReport.buildReport(this@MainActivity, checked.toList(), catatan); BugReport.shareReport(this@MainActivity, report) }) { Text("Kirim / Upload Laporan") }
            }
        }
    }
}
