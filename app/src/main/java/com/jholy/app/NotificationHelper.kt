package com.jholy.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import java.util.Locale

object NotificationHelper {
    const val CHANNEL = "jholy2_monitor_v2"
    const val ID = 1001

    fun title(i: BatteryInfo?): String =
        if (i == null) "jholy2" else "jholy2 \u2022 " + i.percent + "%" +
            (if (i.charging) " \u26A1 " + String.format(Locale.US, "%.1f W", i.watt) else "")

    fun line1(i: BatteryInfo?): String =
        if (i == null) "Memuat..." else String.format(Locale.US, "%.1f\u00B0C \u2022 %.2f V", i.tempC, i.voltV) +
            (if (i.cycle >= 0) " \u2022 " + i.cycle + " siklus" else "")

    fun line2(i: BatteryInfo?): String = when {
        i == null -> ""
        i.charging -> "Mengisi " + String.format(Locale.US, "%.1f W (%.2f V \u00D7 %d mA)", i.watt, i.voltV, i.currentMa)
        i.remainingHours >= 0 -> "Sisa \u00B1" + ChargingHelper.fmtHours(i.remainingHours) + " (dari arus saat ini)"
        else -> "Tidak mengisi"
    }

    fun line3(c: Context, i: BatteryInfo?): String {
        val on = P.bool(c, "modeOn", false)
        val h = if (i != null && i.healthPct >= 0) i.healthPct.toString() + "%" else "-"
        return "Health " + h + " \u2022 Mode hemat: " + (if (on) Cfg.modeNames[P.int(c, "mode", 0).coerceIn(0, 2)] else "OFF")
    }

    fun signature(c: Context, i: BatteryInfo?): String = title(i) + "|" + line1(i) + "|" + line2(i) + "|" + line3(c, i)

    fun build(ctx: Context, info: BatteryInfo?): Notification {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.deleteNotificationChannel("jholy2_monitor")
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Pemantau Baterai jholy2", NotificationManager.IMPORTANCE_DEFAULT).apply {
            setShowBadge(false); lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(null, null); enableVibration(false); enableLights(false)
        })
        val fl = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), fl)
        fun svc(code: Int, act: String): PendingIntent =
            PendingIntent.getService(ctx, code, Intent(ctx, BatteryMonitorService::class.java).setAction(act), fl)
        val on = P.bool(ctx, "modeOn", false)
        val icon = Icon.createWithResource(ctx, R.drawable.ic_stat_battery)
        val b = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_battery)
            .setColor(0xFF2F7BFF.toInt())
            .setContentTitle(title(info))
            .setContentText(line2(info))
            .setStyle(Notification.BigTextStyle().bigText(line1(info) + "\n" + line2(info) + "\n" + line3(ctx, info)))
            .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false)
            .setCategory(Notification.CATEGORY_SERVICE)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .setDeleteIntent(svc(3, BatteryMonitorService.ACT_REPOST))
            .addAction(Notification.Action.Builder(icon, if (on) "Mode Hemat: ON \u2192 OFF" else "Mode Hemat: OFF \u2192 ON", svc(1, BatteryMonitorService.ACT_TOGGLE)).build())
            .addAction(Notification.Action.Builder(icon, "Buka", open).build())
            .addAction(Notification.Action.Builder(icon, "Matikan", svc(2, BatteryMonitorService.ACT_STOP)).build())
        if (Build.VERSION.SDK_INT >= 31) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        return b.build()
    }
}
