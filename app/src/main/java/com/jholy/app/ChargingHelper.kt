package com.jholy.app

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlin.math.abs

data class BatteryInfo(
    val percent: Int, val tempC: Float, val voltV: Float, val currentMa: Int,
    val watt: Float, val charging: Boolean, val fullMah: Int, val healthPct: Int,
    val cycle: Int, val remainingHours: Float
)

object ChargingHelper {
    const val DESIGN_MAH = 6000

    fun read(ctx: Context): BatteryInfo? {
        val i: Intent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val percent = if (level < 0) 0 else (level * 100 / scale).coerceIn(0, 100)
        val temp = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
        val mv = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val volt = if (mv > 100) mv / 1000f else mv.toFloat()
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val charging = plugged && status != BatteryManager.BATTERY_STATUS_DISCHARGING &&
            status != BatteryManager.BATTERY_STATUS_NOT_CHARGING

        val raw = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val currentMa = if (raw == Int.MIN_VALUE || raw == 0) 0
            else if (abs(raw) > 20000) abs(raw) / 1000 else abs(raw)
        val watt = volt * currentMa / 1000f

        val cc = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        val counterMah = if (cc <= 0 || cc == Int.MIN_VALUE) 0 else if (cc > 20000) cc / 1000 else cc
        val full = Health.full(counterMah, percent)
        val measured = Health.pct(full, DESIGN_MAH)
        // Pengguna boleh menyamakan dengan angka resmi di Pengaturan (fuel gauge vivo), yang bisa beda dari hitungan CHARGE_COUNTER.
        val man = P.int(ctx, "healthManual", 0)
        val health = if (man in 50..100) man else measured
        val cycle = i.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)
        val remain = if (!charging && currentMa > 50 && counterMah > 0) counterMah.toFloat() / currentMa else -1f
        return BatteryInfo(percent, temp, volt, currentMa, watt, charging, full, health, cycle, remain)
    }

    fun fmtHours(h: Float): String {
        if (h < 0) return "-"
        val m = (h * 60).toInt()
        return "${m / 60} jam ${m % 60} menit"
    }
}
