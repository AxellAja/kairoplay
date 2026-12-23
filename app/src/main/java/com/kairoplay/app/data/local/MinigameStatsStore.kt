package com.kairoplay.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.minigameStatsDataStore: DataStore<Preferences> by preferencesDataStore(name = "kairoplay_minigame_stats")

/** Rekor skor lokal tiap minigame (Susun Balok, dan game lain menyusul). Disimpan di perangkat saja. */
class MinigameStatsStore(context: Context) {

    private val store = context.applicationContext.minigameStatsDataStore

    private val prefs: Flow<Preferences> = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val susunBalokBestScore: Flow<Int> = prefs.map { it[SUSUN_BALOK_BEST] ?: 0 }.distinctUntilChanged()

    /** Simpan skor Susun Balok bila lebih tinggi dari rekor sebelumnya. Mengembalikan true bila rekor baru. */
    suspend fun reportSusunBalokScore(score: Int): Boolean {
        var isNewBest = false
        store.edit { p ->
            val best = p[SUSUN_BALOK_BEST] ?: 0
            if (score > best) {
                p[SUSUN_BALOK_BEST] = score
                isNewBest = true
            }
        }
        return isNewBest
    }

    val tebakAnimeBestScore: Flow<Int> = prefs.map { it[TEBAK_ANIME_BEST] ?: 0 }.distinctUntilChanged()

    /** Simpan skor Tebak Anime bila lebih tinggi dari rekor sebelumnya. Mengembalikan true bila rekor baru. */
    suspend fun reportTebakAnimeScore(score: Int): Boolean {
        var isNewBest = false
        store.edit { p ->
            val best = p[TEBAK_ANIME_BEST] ?: 0
            if (score > best) {
                p[TEBAK_ANIME_BEST] = score
                isNewBest = true
            }
        }
        return isNewBest
    }

    val ludoWinCount: Flow<Int> = prefs.map { it[LUDO_WINS] ?: 0 }.distinctUntilChanged()

    /** Catat satu kemenangan Ludo. Mengembalikan total kemenangan terbaru. */
    suspend fun recordLudoWin(): Int {
        var total = 0
        store.edit { p ->
            total = (p[LUDO_WINS] ?: 0) + 1
            p[LUDO_WINS] = total
        }
        return total
    }

    val chessWinCount: Flow<Int> = prefs.map { it[CHESS_WINS] ?: 0 }.distinctUntilChanged()

    /** Catat satu kemenangan Catur. Mengembalikan total kemenangan terbaru. */
    suspend fun recordChessWin(): Int {
        var total = 0
        store.edit { p ->
            total = (p[CHESS_WINS] ?: 0) + 1
            p[CHESS_WINS] = total
        }
        return total
    }

    private companion object {
        val SUSUN_BALOK_BEST = intPreferencesKey("susun_balok_best_score")
        val TEBAK_ANIME_BEST = intPreferencesKey("tebak_anime_best_score")
        val LUDO_WINS = intPreferencesKey("ludo_win_count")
        val CHESS_WINS = intPreferencesKey("chess_win_count")
    }
}
