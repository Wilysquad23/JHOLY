package com.jholy.app

import android.app.Application

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { Crash.recordNow(this, e) } catch (_: Throwable) {}
            old?.uncaughtException(t, e)
        }
    }
}
