package com.jholy.jholy2
import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.*
val Context.dataStore by preferencesDataStore("jholy_saver")
object SaverRepository {
    private val KEY_ON = booleanPreferencesKey("saver_on")
    private val KEY_MODE = stringPreferencesKey("saver_mode")
    private val KEY_SMOOTH_MA = floatPreferencesKey("smooth_ma")
    private val KEY_BEAT = booleanPreferencesKey("beat_mode")
    fun isOn(ctx: Context): Flow<Boolean> = ctx.dataStore.data.map { it[KEY_ON] ?: false }
    fun mode(ctx: Context): Flow<String> = ctx.dataStore.data.map { it[KEY_MODE] ?: "EKSTRA" }
    fun beatMode(ctx: Context): Flow<Boolean> = ctx.dataStore.data.map { it[KEY_BEAT] ?: true }
    suspend fun setSaver(ctx: Context, on: Boolean, mode: String) {
        ctx.dataStore.edit { it[KEY_ON] = on; it[KEY_MODE] = mode }
        AppLogger.log(ctx, "SAVER", "Toggle diubah -> ${if(on) "ON" else "OFF"} mode=$mode")
    }
    suspend fun setBeatMode(ctx: Context, on: Boolean) {
        ctx.dataStore.edit { it[KEY_BEAT] = on }
        AppLogger.log(ctx, "JEDUK", "Mode Jeduk ${if(on) "ON - notifikasi ikut ketukan" else "OFF - notifikasi diam"}")
    }
    suspend fun setSmoothMa(ctx: Context, ma: Float) { ctx.dataStore.edit { it[KEY_SMOOTH_MA] = ma } }
}
