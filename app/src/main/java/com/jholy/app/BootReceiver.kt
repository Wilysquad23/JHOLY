package com.jholy.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val a = i.action
        if (a != Intent.ACTION_BOOT_COMPLETED && a != Intent.ACTION_MY_PACKAGE_REPLACED && a != BatteryMonitorService.ACT_RESTART) return
        Dbg.add(c, "BootReceiver " + a)
        if (!P.bool(c, "notifOn", true)) return
        try { c.startForegroundService(Intent(c, BatteryMonitorService::class.java)) }
        catch (e: Exception) { Crash.record(c, e); Dbg.add(c, "restart gagal: " + e.message) }
    }
}
