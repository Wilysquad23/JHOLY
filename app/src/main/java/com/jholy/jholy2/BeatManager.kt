package com.jholy.jholy2
import kotlin.math.sin
object BeatManager {
    // Pola jeduk-jeduk: 8 ketukan per loop, BPM ~ 128 (khas jeduk)
    // Bar visualizer palsu yang sinkron ke ketukan, bukan arus baterai acak
    val BARS = listOf(
        "▁▃▅▇▅▃▁",
        "▂▅▇▃▁▂▅",
        "▁▂▅▇▂▁▃",
        "▃▇▅▂▅▇▃",
        "▁▃▅▇▅▃▁",
        "▅▇▃▁▂▅▇",
        "▂▃▅▇▅▃▂",
        "▇▅▃▁▃▅▇"
    )
    val DOTS = listOf("●○○○", "○●○○", "○○●○", "○○○●", "○○○●", "○○●○", "○●○○", "●○○○")
    // Warna lampu jeduk, ganti tiap ketukan
    val COLORS = listOf(0xFFFF0000.toInt(), 0xFFFFD600.toInt(), 0xFF00E676.toInt(), 0xFF00B0FF.toInt(), 0xFFD500F9.toInt(), 0xFFFF6D00.toInt(), 0xFF00E676.toInt(), 0xFF00B0FF.toInt())
    val EMOJIS = listOf("🔴", "🟡", "🟢", "🔵", "🟣", "🟠", "🟢", "🔵")
    fun beatIndex(nowMs: Long): Int = ((nowMs / 280) % 8).toInt() // 280ms per ketuk ~ jeduk
    fun barFor(nowMs: Long): String = BARS[beatIndex(nowMs)]
    fun dotsFor(nowMs: Long): String = DOTS[beatIndex(nowMs)]
    fun colorFor(nowMs: Long): Int = COLORS[beatIndex(nowMs)]
    fun emojiFor(nowMs: Long): String = EMOJIS[beatIndex(nowMs)]
    fun isKick(nowMs: Long): Boolean = beatIndex(nowMs) % 2 == 0 // DUG - jeduk - DUG - jeduk
    fun text(nowMs: Long, level: Int, saverOn: Boolean): String {
        val kick = if (isKick(nowMs)) "DUG!" else "jeduk"
        return "${emojiFor(nowMs)} ${barFor(nowMs)} $kick ${dotsFor(nowMs)} | $level% ${if (saverOn) "Hemat ON" else ""}"
    }
}
