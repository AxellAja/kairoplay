package com.kairoplay.app.ui.leaderboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.social.LeaderboardRow
import com.kairoplay.app.data.social.MyRank
import com.kairoplay.app.data.social.SocialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Kategori peringkat yang didukung RPC get_leaderboard / get_my_rank di Supabase. */
enum class LeaderboardKind(val apiValue: String, val label: String) {
    Xp("xp", "EXP"),
    WatchMinutes("watch_minutes", "Waktu Nonton"),
    Streak("streak", "Streak"),
    Donatur("donatur", "Donatur"),
    Kolektor("kolektor", "Kolektor"),
    Kontributor("kontributor", "Kontributor"),
}

/** Rentang waktu peringkat. */
enum class LeaderboardWindow(val apiValue: String, val label: String) {
    Today("today", "Hari Ini"),
    Week("week", "Minggu"),
    Month("month", "Bulan"),
    All("all", "Semua"),
}

data class LeaderboardUiState(
    val kind: LeaderboardKind = LeaderboardKind.Xp,
    val window: LeaderboardWindow = LeaderboardWindow.All,
    val loading: Boolean = true,
    val rows: List<LeaderboardRow> = emptyList(),
    val myRank: MyRank? = null,
    val error: String? = null,
)

/**
 * Peringkat global KairoPlay: EXP, Waktu Nonton, Streak, Donatur, Kolektor, Kontributor,
 * masing-masing dengan rentang waktu Hari Ini/Minggu/Bulan/Semua. Data server-side via RPC,
 * jadi tidak bisa dipalsukan dari klien (berbeda dari dompet diamond/key yang client-trusted).
 */
class LeaderboardViewModel(
    private val social: SocialRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LeaderboardUiState())
    val uiState: StateFlow<LeaderboardUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun selectKind(kind: LeaderboardKind) {
        if (kind == _uiState.value.kind) return
        _uiState.update { it.copy(kind = kind, myRank = null) }
        load()
    }

    fun selectWindow(window: LeaderboardWindow) {
        if (window == _uiState.value.window) return
        _uiState.update { it.copy(window = window, myRank = null) }
        load()
    }

    fun retry() = load()

    private fun load() {
        val kind = _uiState.value.kind
        val window = _uiState.value.window
        _uiState.update { it.copy(loading = true, error = null) }

        viewModelScope.launch {
            social.leaderboard(kind.apiValue, window.apiValue, 50).fold(
                onSuccess = { rows ->
                    _uiState.update { it.copy(loading = false, rows = rows) }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(loading = false, error = e.message ?: "Gagal memuat leaderboard")
                    }
                },
            )
        }
        // Peringkat pribadi bersifat sekunder (mis. belum login/belum masuk peringkat):
        // kegagalannya tidak dianggap error layar, cukup disembunyikan.
        viewModelScope.launch {
            social.myRank(kind.apiValue, window.apiValue).fold(
                onSuccess = { rank -> _uiState.update { it.copy(myRank = rank) } },
                onFailure = { _uiState.update { it.copy(myRank = null) } },
            )
        }
    }
}
