package com.jholy.jholy2
import android.app.*
import android.content.*
import android.os.*
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import android.app.usage.UsageStatsManager
import java.util.Calendar
class BatteryMonitorService : Service() {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var lastSmooth = 0f
    private var lastNotifText: String? = null
    private var lastLevel = -1
    private var lastSaverOn = false
    private var lastSaverMode = ""
    private var lastUpdateMs = 0L
    private var channelCreated = false
    override fun onCreate() {
        super.onCreate()
        AppLogger.log(this, "SERVICE", "Service dibuat")
        createChannelOnce()
        startForeground(1001, buildNotif("Memulai...", false), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        scope.launch { SaverRepository.isOn(applicationContext).collect { updateNotif(force = true) } }
        // Loop normal: 30 detik
        scope.launch { while (isActive) { updateNotif(force = false); delay(30000) } }
        // Loop JEDUK: hanya jalan kalau musik aktif + mode jeduk ON, update tiap 280ms
        scope.launch {
            while (isActive) {
                val beatOn = SaverRepository.beatMode(applicationContext).first()
                val music = isMusicActive()
                if (beatOn && music) {
                    updateBeatNotif()
                    delay(280)
                } else {
                    delay(1000)
                }
            }
        }
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        AppLogger.log(this, "SERVICE", "onStartCommand flags=$flags")
        createChannelOnce()
        startForeground(1001, buildNotif("Aktif", false), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        return START_STICKY
    }
    override fun onTaskRemoved(rootIntent: Intent?) {
        AppLogger.log(this, "SERVICE", "App di-swipe, jadwalkan restart 5 detik", "WARN")
        val pi = PendingIntent.getService(this, 0, Intent(this, BatteryMonitorService::class.java), PendingIntent.FLAG_IMMUTABLE)
        (getSystemService(ALARM_SERVICE) as AlarmManager).setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + 5000, pi)
        super.onTaskRemoved(rootIntent)
    }
    private fun isMusicActive(): Boolean { return try { (getSystemService(AUDIO_SERVICE) as AudioManager).isMusicActive } catch (e: Exception) { false } }
    private fun createChannelOnce() {
        if (channelCreated) return
        val ch = NotificationChannel("jholy_persistent", "jholy2", NotificationManager.IMPORTANCE_LOW).apply { enableLights(true); enableVibration(false); setSound(null, null); setShowBadge(false) }
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        channelCreated = true
    }
    private fun currentMa(): Float { val bm = getSystemService(BATTERY_SERVICE) as BatteryManager; return kotlin.math.abs(bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) / 1000f) }
    private suspend fun smoothedMa(music: Boolean): Float {
        val raw = currentMa().coerceIn(80f, 1500f)
        val alpha = if (music) 0.05f else 0.15f
        lastSmooth = if (lastSmooth == 0f) raw else lastSmooth * (1 - alpha) + raw * alpha
        SaverRepository.setSmoothMa(applicationContext, lastSmooth); return lastSmooth
    }
    private fun remainingMinutes(levelPct: Int, ma: Float, saverOn: Boolean, mode: String): Long {
        val cap = 6000f * (levelPct / 100f); var drain = ma
        if (saverOn) drain *= when (mode) { "ULTRA" -> 0.55f; "EKSTRA" -> 0.72f; else -> 0.85f }
        if (drain < 80f) drain = 80f
        return (((cap / drain) * 60).toLong() / 5) * 5
    }
    private fun toggleIntent(): PendingIntent { return PendingIntent.getBroadcast(this, 0, Intent(this, SaverActionReceiver::class.java).setAction("TOGGLE_SAVER"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) }
    private fun buildNotif(text: String, beat: Boolean): Notification {
        createChannelOnce()
        return NotificationCompat.Builder(this, "jholy_persistent")
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging).setContentTitle("jholy2").setContentText(text).setOngoing(true)
            .setOnlyAlertOnce(true).setSilent(true).setVibrate(null).setShowWhen(false)
            .setLights(if (beat) BeatManager.colorFor(System.currentTimeMillis()) else 0, 100, 100)
            .addAction(0, "Mode Hemat ON/OFF", toggleIntent()).build()
    }
    // NOTIF BIASA - anti kelap-kelip (skip kalau teks sama)
    private fun updateNotif(force: Boolean = false) {
        scope.launch {
            try {
                val beatOn = SaverRepository.beatMode(applicationContext).first()
                val music = isMusicActive()
                if (beatOn && music) return@launch // biar loop jeduk yang pegang, jangan rebutan
                val now = System.currentTimeMillis()
                val on = SaverRepository.isOn(applicationContext).first()
                val mode = SaverRepository.mode(applicationContext).first()
                val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
                val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                if (music && !force) { if (level == lastLevel && on == lastSaverOn && mode == lastSaverMode && now - lastUpdateMs < 120_000) return@launch }
                val ma = smoothedMa(music); val rem = remainingMinutes(level, ma, on, mode)
                val txt = "$level% - Sisa ${rem/60} jam ${rem%60} menit - Mode hemat: ${if(on) "ON ($mode)" else "OFF"}"
                if (txt == lastNotifText && !force) return@launch
                (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(1001, buildNotif(txt, false))
                lastNotifText = txt; lastLevel = level; lastSaverOn = on; lastSaverMode = mode; lastUpdateMs = now
            } catch (e: Exception) { AppLogger.error(this@BatteryMonitorService, "NOTIF", "Gagal update notifikasi", e) }
        }
    }
    // NOTIF JEDUK - sengaja update tiap ketukan, pakai Custom View + lampu warna
    private fun updateBeatNotif() {
        scope.launch {
            try {
                val on = SaverRepository.isOn(applicationContext).first()
                val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
                val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                val now = System.currentTimeMillis()
                val ma = smoothedMa(true); val mode = SaverRepository.mode(applicationContext).first(); val rem = remainingMinutes(level, ma, on, mode)
                val views = RemoteViews(packageName, R.layout.notif_beat)
                views.setTextViewText(R.id.beat_bars, BeatManager.barFor(now))
                views.setTextViewText(R.id.beat_dots, BeatManager.dotsFor(now) + "  " + BeatManager.emojiFor(now) + " " + if (BeatManager.isKick(now)) "DUG!" else "jeduk")
                views.setTextViewText(R.id.beat_info, "$level% - Sisa ${rem/60}j ${rem%60}m - ${if (on) "Hemat ON ($mode)" else "Hemat OFF"}")
                // Warna background ikut ketukan via setInt background color di layout root
                views.setInt(R.id.beat_root, "setBackgroundColor", BeatManager.colorFor(now))
                val notif = NotificationCompat.Builder(this@BatteryMonitorService, "jholy_persistent")
                    .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
                    .setCustomContentView(views)
                    .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                    .setOngoing(true).setOnlyAlertOnce(true).setSilent(true).setVibrate(null).setShowWhen(false)
                    .setLights(BeatManager.colorFor(now), 120, 120)
                    .addAction(0, "Mode Hemat ON/OFF", toggleIntent())
                    .build()
                (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(1001, notif)
            } catch (e: Exception) { AppLogger.error(this@BatteryMonitorService, "JEDUK", "Gagal update notif jeduk", e) }
        }
    }
    override fun onBind(intent: Intent?) = null
    override fun onDestroy() { AppLogger.log(this, "SERVICE", "Service dihentikan", "WARN"); scope.cancel(); super.onDestroy() }
    fun sotToday(ctx: Context): Long { val usm = ctx.getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager; val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY,0); set(Calendar.MINUTE,0); set(Calendar.SECOND,0) }; return usm.queryAndAggregateUsageStats(cal.timeInMillis, System.currentTimeMillis()).values.sumOf { it.totalTimeInForeground } }
}
