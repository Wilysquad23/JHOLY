package com.jholy.app

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.*

class Ui(val c: Context) {
    val bg = Color.parseColor("#0A0A0D"); val card = Color.parseColor("#131317"); val inC = Color.parseColor("#1C1C22")
    val line = Color.parseColor("#2A2A33"); val blue = Color.parseColor("#CBA865"); val grey = Color.parseColor("#A09FAB")
    val onAcc = Color.parseColor("#17130B"); val heroBg = Color.parseColor("#251E12")
    val green = Color.parseColor("#5FD3A0"); val red = Color.parseColor("#E8645A"); val orange = Color.parseColor("#E3B25C")

    fun dp(v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun rr(color: Int, r: Int = 16, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(r).toFloat(); if (stroke != 0) setStroke(dp(1), stroke)
    }

    fun tv(t: String, size: Float = 14f, color: Int = Color.WHITE, bold: Boolean = false) = TextView(c).apply {
        text = t; textSize = size; setTextColor(color); if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    fun box(parent: LinearLayout?, color: Int = card, pad: Int = 18, r: Int = 22, top: Int = 12, stroke: Int = line): LinearLayout =
        LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(pad), dp(pad), dp(pad), dp(pad))
            background = rr(color, r, stroke)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }
            parent?.addView(this)
        }

    /** Kartu lipat: kepala (label emas + judul + tanda + panah) bisa diketuk untuk membuka/menutup isi. Mengembalikan wadah isi. */
    fun section(parent: LinearLayout, label: String, title: String, key: String, tag: TextView? = null, desc: String = "", defOpen: Boolean = true): LinearLayout {
        val outer = box(parent, card, 0, 22, 14)
        val head = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }
        val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        col.addView(tv(label, 10f, blue, true).apply { letterSpacing = 0.14f })
        col.addView(tv(title, 17f, Color.WHITE, true).apply { setPadding(0, dp(2), 0, 0) })
        head.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        if (tag != null) { tag.setPadding(dp(10), dp(4), dp(10), dp(4)); tag.background = rr(inC, 14); head.addView(tag) }
        val longDesc = desc.length > 60
        val info = tv("\u24D8", 18f, grey, true).apply { setPadding(dp(12), dp(4), dp(4), dp(4)) }
        if (longDesc) head.addView(info)
        val arrow = tv("\u25BE", 16f, grey, true).apply { setPadding(dp(12), 0, 0, 0) }
        head.addView(arrow)
        val body = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), 0, dp(18), dp(18)) }
        val descTv = tv(desc, 12f, grey).apply { setPadding(0, 0, 0, dp(4)); if (desc.isEmpty() || longDesc) visibility = android.view.View.GONE }
        body.addView(descTv)
        if (longDesc) info.setOnClickListener {
            descTv.visibility = if (descTv.visibility == android.view.View.GONE) android.view.View.VISIBLE else android.view.View.GONE
            info.setTextColor(if (descTv.visibility == android.view.View.VISIBLE) blue else grey)
        }
        var open = P.bool(c, "sec_" + key, defOpen)
        fun render() { body.visibility = if (open) android.view.View.VISIBLE else android.view.View.GONE; arrow.text = if (open) "\u25BE" else "\u25B8" }
        render()
        head.setOnClickListener { open = !open; P.putBool(c, "sec_" + key, open); render() }
        outer.addView(head); outer.addView(body)
        return body
    }

    /** Judul halaman: nama tab + satu baris ringkas, supaya orientasi jelas. */
    fun pageHead(parent: LinearLayout, title: String, sub: String) {
        val h = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(6), dp(10), dp(6), dp(2)) }
        h.addView(tv(title, 28f, Color.WHITE, false).apply { typeface = Typeface.create("serif", Typeface.NORMAL) })
        h.addView(tv(sub, 12f, grey).apply { setPadding(0, dp(2), 0, 0) })
        parent.addView(h)
    }

    /** Keterangan lipat: judul kecil yang bisa diketuk untuk membuka/menutup teks bantuan. */
    fun fold(parent: LinearLayout, title: String, text: String) {
        val t = tv(text, 11f, grey).apply { visibility = android.view.View.GONE; setPadding(0, dp(4), 0, dp(2)) }
        val h = tv("\u24D8  " + title, 12f, grey, true).apply {
            setPadding(0, dp(10), 0, dp(4))
            setOnClickListener {
                val show = t.visibility == android.view.View.GONE
                t.visibility = if (show) android.view.View.VISIBLE else android.view.View.GONE
                setTextColor(if (show) blue else grey)
            }
        }
        parent.addView(h); parent.addView(t)
    }

    fun btn(t: String, filled: Boolean = true, onClick: () -> Unit) = Button(c).apply {
        text = t; isAllCaps = false; setTextColor(if (filled) onAcc else Color.WHITE); setTypeface(typeface, Typeface.BOLD); minHeight = 0; minimumHeight = 0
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
