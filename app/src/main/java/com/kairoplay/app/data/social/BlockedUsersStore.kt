package com.kairoplay.app.data.social

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.blockedDataStore: DataStore<Preferences> by preferencesDataStore(name = "kairoplay_blocked")

/** Pengguna yang diblokir. */
data class BlockedUser(val id: String, val name: String)

/**
 * Daftar pengguna yang diblokir di perangkat ini. Komentar, balasan, Timeline, dan chat dari
 * mereka disembunyikan (syarat konten buatan pengguna di Google Play). Disimpan lokal.
 */
class BlockedUsersStore(context: Context) {
    private val store = context.applicationContext.blockedDataStore
    private val key = stringSetPreferencesKey("blocked")

    val users: Flow<List<BlockedUser>> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs -> prefs[key].orEmpty().mapNotNull(::decode).sortedBy { it.name.lowercase() } }
        .distinctUntilChanged()

    val ids: Flow<Set<String>> = users.map { list -> list.map { it.id }.toSet() }.distinctUntilChanged()

    suspend fun block(id: String, name: String) {
        if (id.isBlank() || '\t' in id) return
        store.edit { prefs ->
            val current = prefs[key].orEmpty().filterNot { decode(it)?.id == id }.toSet()
            prefs[key] = current + "$id\t${name.replace('\t', ' ').take(40)}"
        }
    }

    suspend fun unblock(id: String) {
        store.edit { prefs ->
            prefs[key] = prefs[key].orEmpty().filterNot { decode(it)?.id == id }.toSet()
        }
    }

    private fun decode(raw: String): BlockedUser? {
        val i = raw.indexOf('\t')
        if (i <= 0) return null
        return BlockedUser(id = raw.substring(0, i), name = raw.substring(i + 1))
    }
}
