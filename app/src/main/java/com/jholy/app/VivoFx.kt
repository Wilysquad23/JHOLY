package com.jholy.app

import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.provider.Settings
import org.json.JSONObject
import java.io.File

/**
 * Integrasi efek suara bawaan vivo/iQOO (DeepField, Mega bas, Surround panorama, Suara jernih, Equalizer sistem).
 * Efek ini milik aplikasi sistem com.vivo.audiofx dan diproses di media server, jadi tidak bisa dikendalikan langsung.
 * Yang bisa dilakukan jholy2:
 *  1. membuka panelnya (intent panel efek audio standar),
 *  2. MEMPELAJARI: merekam pengaturan sistem sebelum/sesudah kamu mengubah efek, mengambil selisihnya,
 *  3. menyimpan selisih itu sebagai profil, lalu menerapkannya lagi otomatis saat earphone kabel / TWS tersambung.
 * Kalau vivo menyimpan statusnya di internal aplikasinya, selisih kosong dan itu dilaporkan apa adanya.
 */
object VivoFx {
    const val PKG = "com.vivo.audiofx"
    class Change(val key: String, val old: String?, val now: String?, val audio: Boolean)

    private val AUDIO = Regex("(?i)(audio|sound|sfx|effect|equalizer|\\beq\\b|deep|field|vafx|bass|surround|dolby|dts|spatial|hifi|earphone|headset|headphone|tws|panorama|clear_voice|voice_enh)")
    private val NOISE = Regex("(?i)(time|date|uptime|elapsed|stamp|count|usage|boot|battery|rssi|brightness|volume|clock|nonce|seq|random|touch|gesture|fps|refresh|rms_|swipe|screen|window|display|reason)")

    fun installed(c: Context): Boolean = try { c.packageManager.getPackageInfo(PKG, 0); true } catch (_: Exception) { false }

    /** Intent untuk membuka panel efek suara vivo; null kalau tidak ditemukan. Kedua: nama paket / keterangan. */
    fun panelIntent(c: Context): Pair<Intent, String>? {
        val pm = c.packageManager
        val i = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
            putExtra(AudioEffect.EXTRA_PACKAGE_NAME, c.packageName)
            putExtra(AudioEffect.EXTRA_AUDIO_SESSION, AudioBrain.anySession())
            putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val cands = pm.queryIntentActivities(i, 0).filter { it.activityInfo.packageName != c.packageName }
        val pick = cands.firstOrNull { it.activityInfo.packageName == PKG } ?: cands.firstOrNull()
        if (pick != null) {
            i.setClassName(pick.activityInfo.packageName, pick.activityInfo.name)
            return Pair(i, "Membuka panel efek suara (" + pick.activityInfo.packageName + ")")
        }
        pm.getLaunchIntentForPackage(PKG)?.let { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); return Pair(it, "Membuka aplikasi efek audio vivo") }
        return null
    }

    fun open(c: Context): String {
        try {
            val p = panelIntent(c)
            if (p != null) { c.startActivity(p.first); return p.second }
            c.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return "Panel langsung tidak ditemukan. Dibuka Pengaturan Suara \u2014 cari \u201CEfek suara DeepField\u201D (hanya aktif saat earphone tersambung)."
        } catch (e: Exception) { return "Gagal membuka: " + e.javaClass.simpleName }
    }

    fun effectsDump(): String {
        return try {
            val d = AudioEffect.queryEffects() ?: return "Tidak ada data efek."
            val sb = StringBuilder("Efek audio terpasang di sistem (" + d.size + "):\n")
            for (x in d) sb.append("\u2022 ").append(x.name).append(" \u2014 ").append(x.implementor).append("\n")
            sb.toString()
        } catch (e: Exception) { "Gagal membaca efek: " + e.javaClass.simpleName }
    }

    // ---------- rekam & bandingkan ----------
    private fun readTable(c: Context, uri: Uri, tag: String, out: MutableMap<String, String>): Int {
        var n = 0
        try {
            c.contentResolver.query(uri, arrayOf("name", "value"), null, null, null)?.use { cur ->
                while (cur.moveToNext()) { out[tag + ":" + cur.getString(0)] = cur.getString(1) ?: ""; n++ }
            }
        } catch (_: Exception) {}
        return n
    }

    fun snapshot(c: Context): Pair<Map<String, String>, String> {
        val m = HashMap<String, String>()
        val a = readTable(c, Settings.System.CONTENT_URI, "sys", m)
        val b = readTable(c, Settings.Secure.CONTENT_URI, "sec", m)
        val g = readTable(c, Settings.Global.CONTENT_URI, "glb", m)
        return Pair(m, "terbaca: system=" + a + ", secure=" + b + ", global=" + g)
    }

    private fun snapFile(c: Context) = File(c.filesDir, "fxsnap.json")

    fun saveSnap(c: Context, m: Map<String, String>) {
        try { snapFile(c).writeText(JSONObject(m).toString()) } catch (_: Exception) {}
    }

    fun loadSnap(c: Context): Map<String, String>? {
        return try {
            val f = snapFile(c); if (!f.exists()) return null
            val j = JSONObject(f.readText()); val m = HashMap<String, String>()
            for (k in j.keys()) m[k] = j.getString(k)
            m
        } catch (_: Exception) { null }
    }

    fun diff(a: Map<String, String>, b: Map<String, String>): List<Change> {
        val out = ArrayList<Change>()
        for (k in (a.keys + b.keys)) {
            val o = a[k]; val n = b[k]
            if (o == n) continue
            val name = k.substringAfter(":")
            if (NOISE.containsMatchIn(name) && !AUDIO.containsMatchIn(name)) continue
            out.add(Change(k, o, n, AUDIO.containsMatchIn(name)))
        }
        return out.sortedWith(compareByDescending<Change> { it.audio }.thenBy { it.key })
    }

    // ---------- profil ----------
    private const val NULLV = "\u0001null"

    private fun profiles(c: Context): JSONObject = try { JSONObject(P.str(c, "fxProfiles", "{}")) } catch (_: Exception) { JSONObject() }
    fun names(c: Context): List<String> { val j = profiles(c); return j.keys().asSequence().toList().sorted() }

    /** Simpan hanya perubahan berbau audio (★). Nilai lama disimpan untuk tombol Kembalikan. */
    fun saveProfile(c: Context, name: String, ch: List<Change>): Int {
        val use = ch.filter { it.audio }
        if (use.isEmpty()) return 0
        val set = JSONObject(); val undo = JSONObject()
        for (x in use) { set.put(x.key, x.now ?: NULLV); undo.put(x.key, x.old ?: NULLV) }
        val all = profiles(c)
        all.put(name, JSONObject().put("set", set).put("undo", undo))
        P.putStr(c, "fxProfiles", all.toString())
        return use.size
    }

    fun delete(c: Context, name: String) {
        val all = profiles(c); all.remove(name); P.putStr(c, "fxProfiles", all.toString())
        for (d in 0..1) if (P.str(c, "fxAuto_" + d, "") == name) P.putStr(c, "fxAuto_" + d, "")
    }

    private fun put(c: Context, k: String, v: String): Boolean {
        val t = k.substringBefore(":"); val n = k.substringAfter(":")
        val value: String? = if (v == NULLV) null else v
        return try {
            when (t) {
                "sys" -> Settings.System.putString(c.contentResolver, n, value)
                "sec" -> Settings.Secure.putString(c.contentResolver, n, value)
                "glb" -> Settings.Global.putString(c.contentResolver, n, value)
                else -> false
            }
        } catch (_: Exception) { false }
    }

    private fun run(c: Context, name: String, which: String): String {
        val p = profiles(c).optJSONObject(name) ?: return "Profil tidak ditemukan."
        val m = p.getJSONObject(which)
        var ok = 0; var bad = 0
        for (k in m.keys()) { if (put(c, k, m.getString(k))) ok++ else bad++ }
        Dbg.add(c, "efek vivo: " + (if (which == "set") "terapkan " else "kembalikan ") + name + " ok=" + ok + " gagal=" + bad)
        return (if (which == "set") "Diterapkan: " else "Dikembalikan: ") + ok + " pengaturan" + (if (bad > 0) ", " + bad + " ditolak (perlu izin WRITE_SECURE_SETTINGS via adb)" else "")
    }

    fun apply(c: Context, name: String) = run(c, name, "set")
    fun revert(c: Context, name: String) = run(c, name, "undo")

    fun setAuto(c: Context, dev: Int, name: String) { P.putStr(c, "fxAuto_" + dev, name) }
    fun auto(c: Context, dev: Int): String = P.str(c, "fxAuto_" + dev, "")
    fun hasAuto(c: Context) = auto(c, 0).isNotEmpty() || auto(c, 1).isNotEmpty()

    /** Dipanggil saat jenis keluaran berubah: terapkan profil otomatis untuk kabel / TWS. */
    fun autoApply(c: Context, dev: Int) {
        try {
            val n = auto(c, dev)
            if (n.isNotEmpty()) apply(c, n)
        } catch (_: Exception) {}
    }
}
