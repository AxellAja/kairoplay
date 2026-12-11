package com.kairoplay.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.kairoDataStore: DataStore<Preferences> by preferencesDataStore(name = "kairoplay_settings")

/** Pengaturan ringan pengguna (DataStore): template sumber stream, URL manual terakhir, kecepatan putar. */
class SettingsStore(context: Context) {

    private val store = context.applicationContext.kairoDataStore

    private val prefs: Flow<Preferences> = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    /** Template URL stream milik pengguna, mis. https://server-saya.example/{slug}/ep{episode2}/index.m3u8 */
    val streamTemplate: Flow<String> = prefs.map { it[KEY_TEMPLATE].orEmpty() }.distinctUntilChanged()

    val lastManualUrl: Flow<String> = prefs.map { it[KEY_MANUAL_URL].orEmpty() }.distinctUntilChanged()

    val playbackSpeed: Flow<Float> = prefs.map { it[KEY_SPEED] ?: 1f }.distinctUntilChanged()

    /** Putar otomatis episode berikutnya setelah episode selesai (default aktif). */
    val autoPlayNext: Flow<Boolean> = prefs.map { it[KEY_AUTO_NEXT] ?: true }.distinctUntilChanged()

    /** Tinggi video maksimum pilihan pengguna dalam piksel (0 = otomatis). */
    val maxVideoHeight: Flow<Int> = prefs.map { it[KEY_MAX_HEIGHT] ?: 0 }.distinctUntilChanged()

    /** Animasi gerak (efek tekan, transisi layar). Default aktif. */
    val animationsEnabled: Flow<Boolean> = prefs.map { it[KEY_ANIM] ?: true }.distinctUntilChanged()

    suspend fun setAnimationsEnabled(value: Boolean) {
        store.edit { it[KEY_ANIM] = value }
    }

    /** Alamat proyek Supabase dan kunci anon yang diisi pengguna (kosong = pakai bawaan aplikasi). */
    val supabaseUrl: Flow<String> = prefs.map { it[KEY_SB_URL].orEmpty() }.distinctUntilChanged()

    val supabaseKey: Flow<String> = prefs.map { it[KEY_SB_KEY].orEmpty() }.distinctUntilChanged()

    /** Sesi masuk (JSON) — null jika belum masuk. */
    val session: Flow<String?> = prefs.map { it[KEY_SESSION] }.distinctUntilChanged()

    suspend fun setSupabase(url: String, key: String) {
        store.edit {
            it[KEY_SB_URL] = url.trim().trimEnd('/')
            it[KEY_SB_KEY] = key.trim()
        }
    }

    suspend fun setSession(json: String?) {
        store.edit {
            if (json == null) it.remove(KEY_SESSION) else it[KEY_SESSION] = json
        }
    }

    suspend fun setAutoPlayNext(value: Boolean) {
        store.edit { it[KEY_AUTO_NEXT] = value }
    }

    suspend fun setMaxVideoHeight(value: Int) {
        store.edit { it[KEY_MAX_HEIGHT] = value }
    }

    suspend fun setStreamTemplate(value: String) {
        store.edit { it[KEY_TEMPLATE] = value.trim() }
    }

    suspend fun setLastManualUrl(value: String) {
        store.edit { it[KEY_MANUAL_URL] = value.trim() }
    }

    suspend fun setPlaybackSpeed(value: Float) {
        store.edit { it[KEY_SPEED] = value }
    }

    private companion object {
        val KEY_TEMPLATE = stringPreferencesKey("stream_template")
        val KEY_MANUAL_URL = stringPreferencesKey("last_manual_url")
        val KEY_SPEED = floatPreferencesKey("playback_speed")
        val KEY_AUTO_NEXT = booleanPreferencesKey("auto_play_next")
        val KEY_ANIM = booleanPreferencesKey("animations_enabled")
        val KEY_MAX_HEIGHT = intPreferencesKey("max_video_height")
        val KEY_SB_URL = stringPreferencesKey("supabase_url")
        val KEY_SB_KEY = stringPreferencesKey("supabase_key")
        val KEY_SESSION = stringPreferencesKey("session")
    }
}
