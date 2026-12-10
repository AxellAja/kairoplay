package com.kairoplay.app.ui.clan

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.social.AuthRepository
import com.kairoplay.app.data.social.Clan
import com.kairoplay.app.data.social.ClanMember
import com.kairoplay.app.data.social.SocialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClanHubState(
    val configured: Boolean = true,
    val loggedIn: Boolean = false,
    val loading: Boolean = true,
    val error: String? = null,
    val clans: List<Clan> = emptyList(),
    val query: String = "",
    val membership: ClanMember? = null,
    val creating: Boolean = false,
    val createError: String? = null,
    val createdOk: Boolean = false,
)

/** Daftar clan, pencarian, clan milik sendiri, dan pembuatan clan. */
class ClanHubViewModel(
    private val auth: AuthRepository,
    private val social: SocialRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ClanHubState())
    val state: StateFlow<ClanHubState> = _state.asStateFlow()

    private var userId: String? = null

    init {
        viewModelScope.launch {
            auth.configFlow.collect { cfg -> _state.update { it.copy(configured = cfg.isConfigured) } }
        }
        viewModelScope.launch {
            auth.session.map { it?.userId }.distinctUntilChanged().collect { id ->
                userId = id
                _state.update { it.copy(loggedIn = id != null) }
                load()
            }
        }
    }

    fun setQuery(value: String) = _state.update { it.copy(query = value.take(40)) }

    fun load() {
        viewModelScope.launch {
            if (!auth.isConfigured()) {
                _state.update { it.copy(loading = false, error = null) }
                return@launch
            }
            _state.update { it.copy(loading = true, error = null) }
            val membership = userId?.let { social.myMembership(it).getOrNull() }
            social.clans(_state.value.query).fold(
                onSuccess = { list -> _state.update { it.copy(loading = false, clans = list, membership = membership) } },
                onFailure = { e ->
                    _state.update { it.copy(loading = false, error = e.message ?: "Gagal memuat clan.", membership = membership) }
                },
            )
        }
    }

    fun create(name: String, tag: String, description: String) {
        val cleanName = name.trim()
        val cleanTag = tag.trim()
        if (cleanName.length !in 3..24) return fail("Nama clan 3–24 karakter.")
        if (cleanTag.length !in 2..5) return fail("Tag clan 2–5 karakter.")
        _state.update { it.copy(creating = true, createError = null) }
        viewModelScope.launch {
            social.createClan(cleanName, cleanTag, description).fold(
                onSuccess = {
                    _state.update { it.copy(creating = false, createdOk = true) }
                    load()
                },
                onFailure = { e -> fail(e.message ?: "Gagal membuat clan.") },
            )
        }
    }

    fun consumeCreated() = _state.update { it.copy(createdOk = false, createError = null) }

    private fun fail(message: String) = _state.update { it.copy(creating = false, createError = message) }
}

data class ClanDetailState(
    val configured: Boolean = true,
    val loggedIn: Boolean = false,
    val loading: Boolean = true,
    val error: String? = null,
    val clan: Clan? = null,
    val members: List<ClanMember> = emptyList(),
    val isMember: Boolean = false,
    val inOtherClan: Boolean = false,
    val busy: Boolean = false,
    val notice: String? = null,
    val left: Boolean = false,
)

/** Detail satu clan (argumen rute "id"): anggota, gabung, keluar. */
class ClanDetailViewModel(
    handle: SavedStateHandle,
    private val auth: AuthRepository,
    private val social: SocialRepository,
) : ViewModel() {

    private val clanId: Long = handle.get<Long>("id") ?: 0L

    private val _state = MutableStateFlow(ClanDetailState())
    val state: StateFlow<ClanDetailState> = _state.asStateFlow()

    private var userId: String? = null

    init {
        viewModelScope.launch {
            auth.session.map { it?.userId }.distinctUntilChanged().collect { id ->
                userId = id
                _state.update { it.copy(loggedIn = id != null) }
                load()
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            if (!auth.isConfigured()) {
                _state.update { it.copy(configured = false, loading = false) }
                return@launch
            }
            _state.update { it.copy(configured = true, loading = true, error = null) }
            val clan = social.clan(clanId)
            val members = social.clanMembers(clanId)
            val mine = userId?.let { social.myMembership(it).getOrNull() }
            if (clan.isFailure) {
                _state.update { it.copy(loading = false, error = clan.exceptionOrNull()?.message ?: "Gagal memuat clan.") }
                return@launch
            }
            _state.update {
                it.copy(
                    loading = false,
                    clan = clan.getOrNull(),
                    members = members.getOrNull().orEmpty(),
                    isMember = mine?.clanId == clanId,
                    inOtherClan = mine != null && mine.clanId != clanId,
                )
            }
        }
    }

    fun join() {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, notice = null) }
        viewModelScope.launch {
            social.joinClan(clanId).fold(
                onSuccess = {
                    _state.update { it.copy(busy = false, notice = "Berhasil bergabung.") }
                    load()
                },
                onFailure = { e -> _state.update { it.copy(busy = false, notice = e.message) } },
            )
        }
    }

    fun leave() {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, notice = null) }
        viewModelScope.launch {
            social.leaveClan().fold(
                onSuccess = { _state.update { it.copy(busy = false, left = true) } },
                onFailure = { e -> _state.update { it.copy(busy = false, notice = e.message) } },
            )
        }
    }
}
