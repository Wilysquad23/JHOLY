package com.jholy.jholy2
import android.content.*
import kotlinx.coroutines.*
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent?) {
        AppLogger.log(ctx, "BOOT", "HP restart / app di-update, cek saver")
        CoroutineScope(Dispatchers.IO).launch {
            if (SaverRepository.isOn(ctx).first()) {
                AppLogger.log(ctx, "BOOT", "Saver sebelumnya ON, nyalakan service lagi")
                ctx.startForegroundService(Intent(ctx, BatteryMonitorService::class.java))
            }
        }
    }
}
class SaverActionReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent?) {
        CoroutineScope(Dispatchers.IO).launch {
            val curOn = SaverRepository.isOn(ctx).first()
            val curMode = SaverRepository.mode(ctx).first()
            SaverRepository.setSaver(ctx, !curOn, curMode)
            AppLogger.log(ctx, "NOTIF", "Tombol notifikasi ditekan -> saver ${if(!curOn) "ON" else "OFF"}")
            ctx.startForegroundService(Intent(ctx, BatteryMonitorService::class.java))
        }
    }
}
