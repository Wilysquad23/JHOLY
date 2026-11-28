package com.jholy.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object NotificationHelper {
    const val CHANNEL = "jholy_monitor"
    const val ID = 1001

    fun text(info: BatteryInfo?): String = when {
        info == null -> "Memuat..."
        info.charging -> "Mengisi " + info.percent + "% \u2022 " +
            String.format("%.1f W \u2022 %.1f\u00B0C", info.watt, info.tempC)
        else -> "Sisa " + info.percent + "% \u2022 " + ChargingHelper.fmtHours(info.remainingHours) +
            " \u2022 " + String.format("%.1f\u00B0C", info.tempC)
    }

    fun build(ctx: Context, info: BatteryInfo?): Notification {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Pemantau Baterai", NotificationManager.IMPORTANCE_LOW))
        val pi = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val b = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("JHOLY aktif")
            .setContentText(text(info))
            .setOngoing(true).setOnlyAlertOnce(true)
            .setContentIntent(pi)
        if (Build.VERSION.SDK_INT >= 31)
            b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        return b.build()
    }
}
