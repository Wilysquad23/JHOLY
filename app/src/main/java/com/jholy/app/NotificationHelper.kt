package com.jholy.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.RemoteViews
import java.util.Locale

object NotificationHelper {
    const val CHANNEL = "jholy2_monitor_v2"
    const val ID = 1001
    private var chOk = false

    /** Merah, kuning, hijau, biru, ungu, oranye (cukup gelap supaya teks putih terbaca). */
    val BEAT_COLORS = intArrayOf(0xFFD32F2F.toInt(), 0xFFF57F17.toInt(), 0xFF2E7D32.toInt(), 0xFF1565C0.toInt(), 0xFF6A1B9A.toInt(), 0xFFE65100.toInt())
    val BEAT_EMOJI = arrayOf("🔴", "🟡", "🟢", "🔵", "🟣", "🟠")

    /** Warna tiap pita frekuensi, dari bass (kiri) ke treble (kanan). */
    val BAND_COLORS = intArrayOf(0xFFFF3B30.toInt(), 0xFFFF6A00.toInt(), 0xFFFFA800.toInt(), 0xFFFFE100.toInt(), 0xFFB5E61D.toInt(),
        0xFF2EE66B.toInt(), 0xFF19D9C9.toInt(), 0xFF2FB5FF.toInt(), 0xFF5B7CFF.toInt(), 0xFFC15BFF.toInt())
    private val EQ_IDS = intArrayOf(R.id.jE0, R.id.jE1, R.id.jE2, R.id.jE3, R.id.jE4, R.id.jE5, R.id.jE6, R.id.jE7, R.id.jE8, R.id.jE9)
    private val BLOCKS = arrayOf("\u2581", "\u2582", "\u2583", "\u2584", "\u2585", "\u2586", "\u2587", "\u2588")

    fun title(i: BatteryInfo?): String =
        if (i == null) "jholy2" else "jholy2 • " + i.percent + "%" +
            (if (i.charging) " ⚡ " + String.format(Locale.US, "%.1f W", i.watt) else "")

    fun line1(i: BatteryInfo?): String =
        if (i == null) "Memuat..." else String.format(Locale.US, "%.1f°C • %.2f V", i.tempC, i.voltV) +
            (if (i.cycle >= 0) " • " + i.cycle + " siklus" else "")

    /** Sisa waktu dibulatkan ke kelipatan 5 menit, contoh 12j30. */
    fun fmt5(h: Float): String {
        if (h < 0f) return "-"
        val m = Math.round(h * 60f / 5f) * 5
        return "" + (m / 60) + "j" + (m % 60).toString().padStart(2, '0')
    }

    fun line2(i: BatteryInfo?): String = when {
        i == null -> ""
        i.charging -> "Mengisi " + String.format(Locale.US, "%.1f W (%.2f V × %d mA)", i.watt, i.voltV, i.currentMa)
        i.remainingHours >= 0f -> "Sisa ±" + fmt5(i.remainingHours) + " (dari arus saat ini)"
        else -> "Tidak mengisi"
    }

    fun line3(c: Context, i: BatteryInfo?): String {
        val on = P.bool(c, "modeOn", false)
        val h = if (i != null && i.healthPct >= 0) i.healthPct.toString() + "%" else "-"
        return "Health " + h + " • Mode hemat: " + (if (on) Cfg.modeNames[P.int(c, "mode", 0).coerceIn(0, 2)] else "OFF")
    }

    fun signature(c: Context, i: BatteryInfo?): String = title(i) + "|" + line1(i) + "|" + line2(i) + "|" + line3(c, i)

    private fun ensureChannel(ctx: Context) {
        if (chOk) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.deleteNotificationChannel("jholy2_monitor")
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Pemantau Baterai jholy2", NotificationManager.IMPORTANCE_DEFAULT).apply {
            setShowBadge(false); lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(null, null); enableVibration(false); enableLights(false)
        })
        chOk = true
    }

    private fun builder(ctx: Context): Notification.Builder {
        ensureChannel(ctx)
        val fl = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), fl)
        fun svc(code: Int, act: String): PendingIntent =
            PendingIntent.getService(ctx, code, Intent(ctx, BatteryMonitorService::class.java).setAction(act), fl)
        val on = P.bool(ctx, "modeOn", false)
        val icon = Icon.createWithResource(ctx, R.drawable.ic_stat_battery)
        val b = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_battery)
            .setColor(0xFFCBA865.toInt())
            .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false)
            .setCategory(Notification.CATEGORY_SERVICE)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .setDeleteIntent(svc(3, BatteryMonitorService.ACT_REPOST))
            .addAction(Notification.Action.Builder(icon, if (on) "Mode Hemat: ON → OFF" else "Mode Hemat: OFF → ON", svc(1, BatteryMonitorService.ACT_TOGGLE)).build())
            .addAction(Notification.Action.Builder(icon, "Buka", open).build())
            .addAction(Notification.Action.Builder(icon, "Matikan", svc(2, BatteryMonitorService.ACT_STOP)).build())
        if (Build.VERSION.SDK_INT >= 31) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        return b
    }

    /** Notifikasi diam. Anti kelap-kelip: tanpa suara, getar, dan lampu. */
    fun build(ctx: Context, info: BatteryInfo?): Notification {
        val b = builder(ctx)
            .setContentTitle(title(info))
            .setContentText(line2(info))
            .setStyle(Notification.BigTextStyle().bigText(line1(info) + "\n" + line2(info) + "\n" + line3(ctx, info)))
            .setSound(null)
            .setVibrate(null)
            .setLights(0, 0, 0)
        return b.build()
    }

    /** Mode Jeduk: Custom View dengan 10 batang equalizer berwarna; latar berganti warna tiap dentuman bass. */
    fun buildJeduk(ctx: Context, info: BatteryInfo?, step: Int, lv: IntArray?): Notification {
        val col = BEAT_COLORS[step % BEAT_COLORS.size]
        val bg = Color.rgb((Color.red(col) * 0.38f).toInt(), (Color.green(col) * 0.38f).toInt(), (Color.blue(col) * 0.38f).toInt())
        val rv = RemoteViews(ctx.packageName, R.layout.notif_jeduk)
        rv.setInt(R.id.jRoot, "setBackgroundColor", bg)
        for (k in EQ_IDS.indices) {
            val level = if (lv != null && k < lv.size) lv[k] else (step * 3 + k * 5 + k * k) % 8
            rv.setTextViewText(EQ_IDS[k], BLOCKS[level.coerceIn(0, 7)])
            rv.setTextColor(EQ_IDS[k], BAND_COLORS[k % BAND_COLORS.size])
        }
        val word = if (step % 2 == 0) "DUG!" else "jeduk"
        val sisa = if (info != null && !info.charging && info.remainingHours >= 0f) " \u2022 \u00B1" + fmt5(info.remainingHours) else ""
        rv.setTextViewText(R.id.jTitle, BEAT_EMOJI[step % BEAT_EMOJI.size] + " " + word + " " + title(info) + sisa)
        val b = builder(ctx)
            .setContentTitle(title(info))
            .setContentText(line2(info))
            .setStyle(Notification.DecoratedCustomViewStyle())
            .setCustomContentView(rv)
            .setColor(col)
            .setSound(null)
            .setVibrate(null)
            .setLights(col, 120, 120)
        return b.build()
    }
}
