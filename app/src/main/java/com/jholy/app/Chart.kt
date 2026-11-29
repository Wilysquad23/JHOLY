package com.jholy.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

/** Grafik garis persen baterai 24 jam terakhir. Biru = tidak mengisi, hijau = mengisi. */
class BatteryChart(ctx: Context) : View(ctx) {
    private var data: List<Samples.S> = emptyList()
    private val pBlue = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBA865"); strokeWidth = 5f; style = Paint.Style.STROKE }
    private val pGreen = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2FD27F"); strokeWidth = 5f; style = Paint.Style.STROKE }
    private val pGrid = Paint().apply { color = Color.parseColor("#262C3A"); strokeWidth = 2f }
    private val pTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#9AA3B2"); textSize = 26f }

    fun setData(d: List<Samples.S>) { data = d; invalidate() }

    override fun onDraw(cv: Canvas) {
        super.onDraw(cv)
        val w = width.toFloat(); val h = height.toFloat()
        val left = 80f; val right = 12f; val top = 12f; val bottom = 44f
        val ph = h - top - bottom
        for (v in intArrayOf(0, 50, 100)) {
            val yy = top + ph * (1f - v / 100f)
            cv.drawLine(left, yy, w - right, yy, pGrid)
            cv.drawText("" + v + "%", 4f, yy + 9f, pTxt)
        }
        if (data.size < 2) { cv.drawText("Mengumpulkan data...", left + 20f, h / 2f, pTxt); return }
        val t1 = data[data.size - 1].t
        val t0 = t1 - 24L * 3600_000L
        val span = (t1 - t0).toFloat()
        for (k in 1 until data.size) {
            val a = data[k - 1]; val b = data[k]
            if (b.t < t0 || b.t - a.t > 30L * 60_000L) continue
            val xa = left + (w - left - right) * (maxOf(a.t - t0, 0L).toFloat() / span)
            val xb = left + (w - left - right) * ((b.t - t0).toFloat() / span)
            val ya = top + ph * (1f - a.pct / 100f)
            val yb = top + ph * (1f - b.pct / 100f)
            cv.drawLine(xa, ya, xb, yb, if (b.chg) pGreen else pBlue)
        }
        cv.drawText("-24j", left, h - 10f, pTxt)
        cv.drawText("-12j", left + (w - left - right) / 2f - 30f, h - 10f, pTxt)
        cv.drawText("kini", w - right - 56f, h - 10f, pTxt)
    }
}

/** Batang equalizer realtime yang digambar langsung di layar (tanpa batas update notifikasi). */
class EqOverlay(ctx: Context) : View(ctx) {
    private val target = FloatArray(10)
    private val cur = FloatArray(10)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    fun setTarget(lv: IntArray) { for (i in 0 until 10) target[i] = lv[i] / 7f }

    override fun onDraw(cv: Canvas) {
        super.onDraw(cv)
        val w = width.toFloat(); val h = height.toFloat()
        val n = 10
        val gap = w * 0.012f
        val bw = (w - gap * (n + 1)) / n
        for (i in 0 until n) {
            val t = target[i]
            cur[i] = if (t >= cur[i]) t else maxOf(t, cur[i] - 0.06f)
            p.color = NotificationHelper.BAND_COLORS[i]
            val bh = maxOf(cur[i] * h, 4f)
            val x = gap + i * (bw + gap)
            cv.drawRoundRect(x, h - bh, x + bw, h, 8f, 8f, p)
        }
        postInvalidateOnAnimation()
    }
}
