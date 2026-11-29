package com.jholy.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

/** Jembatan data equalizer dari service (Visualizer) ke tampilan di aplikasi. */
object VizBus {
    @JvmField val f = FloatArray(10)
    @Volatile var step = 0
}

/** Equalizer langsung di dalam aplikasi: 10 batang berwarna, digambar tiap frame saat terlihat. */
class EqView(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hs = FloatArray(10)

    override fun onAttachedToWindow() { super.onAttachedToWindow(); postInvalidateOnAnimation() }
    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility == VISIBLE) postInvalidateOnAnimation()
    }
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) postInvalidateOnAnimation()
    }

    override fun onDraw(cv: Canvas) {
        super.onDraw(cv)
        val w = width.toFloat(); val h = height.toFloat()
        val gap = w / 10f
        for (k in 0 until 10) {
            val target = VizBus.f[k]
            hs[k] = if (target >= hs[k]) target else maxOf(target, hs[k] - 0.07f)
            p.color = NotificationHelper.BAND_COLORS[k]
            val bh = maxOf(h * hs[k], 8f)
            cv.drawRoundRect(k * gap + 6f, h - bh, (k + 1) * gap - 6f, h, 10f, 10f, p)
        }
        if (isShown) postInvalidateOnAnimation()
    }
}
