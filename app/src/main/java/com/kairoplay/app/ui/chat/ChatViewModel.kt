package com.kairoplay.app.ui.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.social.AuthRepository
import com.kairoplay.app.data.social.ChatMessage
import com.kairoplay.app.data.social.Profile
import com.kairoplay.app.data.social.SocialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatUiState(
    val title: String = "Chat Global",
    val isClanRoom: Boolean = false,
    val configured: Boolean = true,
    val loggedIn: Boolean = false,
    val me: Profile? = null,
    val loading: Boolean = true,
    val error: String? = null,
    /** Pesan terbaru lebih dulu (daftar ditampilkan dengan reverseLayout). */
    val messages: List<ChatMessage> = emptyList(),
    val draft: String = "",
    val sending: Boolean = false,
    val sendError: String? = null,
)

/** Chat sebuah ruang: "global" atau "clan-<id>" (argumen rute "room"). Pesan diambil berkala (polling). */
class ChatViewModel(
    handle: SavedStateHandle,
    private val auth: AuthRepository,
    private val social: SocialRepository,
) : ViewModel() {

    private val routeRoom: String = handle.get<String>("room") ?: "global"

    /** Nama ruang di database: "global" atau "clan:<id>". */
    private val room: String =
        if (routeRoom.startsWith("clan-")) "clan:" + routeRoom.removePrefix("clan-") else "global"

    private val _state = MutableStateFlow(ChatUiState(isClanRoom = room != "global", title = if (room == "global") "Chat Global" else "Chat Clan"))
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            auth.configFlow.collect { cfg -> _state.update { it.copy(configured = cfg.isConfigured) } }
        }
        viewModelScope.launch {
            auth.session.collect { s -> _state.update { it.copy(loggedIn = s != null) } }
        }
        viewModelScope.launch {
            auth.profile.collect { p -> _state.update { it.copy(me = p) } }
        }
        val clanId = room.removePrefix("clan:").toLongOrNull()
        if (clanId != null) {
            viewModelScope.launch {
                social.clan(clanId).getOrNull()?.let { clan ->
                    _state.update { it.copy(title = "[${clan.tag}] ${clan.name}") }
                }
            }
        }
    }

    /** Dipanggil berkala oleh layar selama terlihat. */
    suspend fun refresh() {
        if (!auth.isConfigured()) {
            _state.update { it.copy(loading = false) }
            return
        }
        social.messages(room).fold(
            onSuccess = { list ->
                _state.update { st ->
                    if (st.messages.firstOrNull()?.id == list.firstOrNull()?.id && st.messages.size == list.size) {
                        st.copy(loading = false, error = null)
                    } else {
                        st.copy(loading = false, error = null, messages = list)
                    }
                }
            },
            onFailure = { e ->
                _state.update { st ->
                    // Gangguan sesaat saat polling tidak menimpa obrolan yang sudah tampil.
                    if (st.messages.isEmpty()) st.copy(loading = false, error = e.message) else st.copy(loading = false)
                }
            },
        )
    }

    fun setDraft(value: String) = _state.update { it.copy(draft = value.take(300), sendError = null) }

    fun send() {
        val s = _state.value
        if (s.sending) return
        val text = s.draft.trim()
        if (text.isEmpty()) return
        _state.update { it.copy(sending = true, sendError = null) }
        viewModelScope.launch {
            social.sendMessage(room, text).fold(
                onSuccess = { sent ->
                    _state.update { st ->
                        val known = st.messages.any { it.id == sent.id }
                        st.copy(
                            sending = false,
                            draft = "",
                            messages = if (known) st.messages else listOf(sent) + st.messages,
                        )
                    }
                },
                onFailure = { e -> _state.update { it.copy(sending = false, sendError = e.message) } },
            )
        }
    }

    /** Blokir pengirim: pesannya disembunyikan di perangkat ini. [onResult] menerima teks untuk Toast. */
    fun blockSender(message: ChatMessage, onResult: (String) -> Unit) {
        val name = message.profiles?.username?.takeIf { it.isNotBlank() } ?: "Pengguna"
        viewModelScope.launch {
            social.blockUser(message.userId, name)
            _state.update { st -> st.copy(messages = st.messages.filter { it.userId != message.userId }) }
            onResult("$name diblokir. Kelola di Pengaturan.")
        }
    }

    fun report(message: ChatMessage, onResult: (String) -> Unit) {
        viewModelScope.launch {
            social.report("message", message.id, "").fold(
                onSuccess = { onResult("Laporan terkirim. Terima kasih.") },
                onFailure = { e -> onResult(e.message ?: "Gagal mengirim laporan.") },
            )
        }
    }

    fun delete(message: ChatMessage) {
        viewModelScope.launch {
            social.deleteMessage(message.id).fold(
                onSuccess = { _state.update { st -> st.copy(messages = st.messages.filterNot { it.id == message.id }) } },
                onFailure = { e -> _state.update { it.copy(sendError = e.message) } },
            )
        }
    }
}
