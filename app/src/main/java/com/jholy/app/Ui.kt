package com.jholy.app

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.*

class Ui(val c: Context) {
    val bg = Color.parseColor("#0B0D12"); val card = Color.parseColor("#12151C"); val inC = Color.parseColor("#1D222D")
    val line = Color.parseColor("#262C3A"); val blue = Color.parseColor("#2F7BFF"); val grey = Color.parseColor("#9AA3B2")
    val green = Color.parseColor("#2FD27F"); val red = Color.parseColor("#FF5A5A"); val orange = Color.parseColor("#F5B042")

    fun dp(v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun rr(color: Int, r: Int = 16, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(r).toFloat(); if (stroke != 0) setStroke(dp(1), stroke)
    }

    fun tv(t: String, size: Float = 14f, color: Int = Color.WHITE, bold: Boolean = false) = TextView(c).apply {
        text = t; textSize = size; setTextColor(color); if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    fun box(parent: LinearLayout?, color: Int = card, pad: Int = 16, r: Int = 24, top: Int = 12, stroke: Int = line): LinearLayout =
        LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(pad), dp(pad), dp(pad), dp(pad))
            background = rr(color, r, stroke)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }
            parent?.addView(this)
        }

    fun btn(t: String, filled: Boolean = true, onClick: () -> Unit) = Button(c).apply {
        text = t; isAllCaps = false; setTextColor(Color.WHITE); minHeight = 0; minimumHeight = 0
        background = if (filled) rr(blue, 14) else rr(card, 14, line)
        layoutParams = LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(10) }
        setOnClickListener { onClick() }
    }

    fun pill(t: String, color: Int = grey) = tv(t, 11f, color, true).apply {
        setPadding(dp(10), dp(4), dp(10), dp(4)); background = rr(inC, 14)
    }

    fun pair(parent: LinearLayout, a: View, b: View) {
        val r = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        a.layoutParams = LinearLayout.LayoutParams(0, dp(50), 1f).apply { rightMargin = dp(4) }
        b.layoutParams = LinearLayout.LayoutParams(0, dp(50), 1f).apply { leftMargin = dp(4) }
        r.addView(a); r.addView(b)
        parent.addView(r, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
    }

    fun opt(title: String, sub: String, sel: Boolean, onClick: () -> Unit): LinearLayout = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12))
        background = rr(inC, 16, if (sel) blue else line)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        addView(tv(title, 15f, Color.WHITE, true))
        if (sub.isNotEmpty()) addView(tv(sub, 12f, grey))
        isClickable = true; setOnClickListener { onClick() }
    }

    /** Baris saklar. Mengembalikan (baris, teks sub, saklar). */
    fun sw(title: String, sub: String, checked: Boolean, onCh: (Boolean) -> Unit): Triple<LinearLayout, TextView, Switch> {
        val row = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10)); background = rr(inC, 16)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        col.addView(tv(title, 15f, Color.WHITE, true))
        val s = tv(sub, 12f, grey); col.addView(s)
        row.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        val sw = Switch(c).apply { isChecked = checked; setOnCheckedChangeListener { _, v -> onCh(v) } }
        row.addView(sw)
        return Triple(row, s, sw)
    }

    fun seek(min: Int, max: Int, v: Int, onCh: (Int) -> Unit, onDone: () -> Unit = {}) = SeekBar(c).apply {
        this.max = max; this.min = min; progress = v
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) { if (fromUser) onCh(p) }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) { onDone() }
        })
    }

    fun bar(color: Int = blue) = ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal).apply {
        max = 100; progressTintList = ColorStateList.valueOf(color)
        layoutParams = LinearLayout.LayoutParams(-1, dp(8)).apply { topMargin = dp(6) }
    }
}
