package com.kairoplay.app.ui.shop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.social.AuthRepository
import com.kairoplay.app.data.social.Cosmetic
import com.kairoplay.app.data.social.SocialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Tiga tab Style Shop; [column] adalah nama kolom equipped_* di tabel profiles. */
enum class CosmeticType(val apiValue: String, val label: String, val column: String) {
    Avatar("avatar", "Avatar", "equipped_avatar_id"),
    Frame("frame", "Bingkai", "equipped_frame_id"),
    Effect("effect", "Efek", "equipped_effect_id"),
}

data class EquippedIds(
    val avatarId: Long? = null,
    val frameId: Long? = null,
    val effectId: Long? = null,
)

data class StyleShopUiState(
    val type: CosmeticType = CosmeticType.Avatar,
    val loading: Boolean = true,
    val items: List<Cosmetic> = emptyList(),
    val ownedIds: Set<Long> = emptySet(),
    val equipped: EquippedIds = EquippedIds(),
    val koin: Long = 0L,
    val loggedIn: Boolean = false,
    val error: String? = null,
    val busyId: Long? = null,
    val message: String? = null,
)

/**
 * Style Shop: beli bingkai/efek/avatar pakai koin (server-atomic via RPC buy_cosmetic), lalu
 * pasang/lepas lewat equip_cosmetic. Banner TIDAK dijual di sini — hanya lewat Gacha (diamond),
 * sesuai arahan: banner cuma bisa didapat dari gacha.
 */
class StyleShopViewModel(
    private val auth: AuthRepository,
    private val social: SocialRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StyleShopUiState())
    val uiState: StateFlow<StyleShopUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            auth.profile.collect { profile ->
                _uiState.update {
                    it.copy(
                        loggedIn = profile != null,
                        koin = profile?.koin ?: 0L,
                        equipped = EquippedIds(
                            avatarId = profile?.equippedAvatarId,
                            frameId = profile?.equippedFrameId,
                            effectId = profile?.equippedEffectId,
                        ),
                    )
                }
                if (profile != null) loadOwned(profile.id) else _uiState.update { it.copy(ownedIds = emptySet()) }
            }
        }
        loadCatalog()
    }

    fun selectType(type: CosmeticType) {
        if (type == _uiState.value.type) return
        _uiState.update { it.copy(type = type) }
        loadCatalog()
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    fun retry() = loadCatalog()

    private fun loadCatalog() {
        val type = _uiState.value.type
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            social.cosmetics(type.apiValue).fold(
                onSuccess = { items -> _uiState.update { it.copy(loading = false, items = items) } },
                onFailure = { e ->
                    _uiState.update { it.copy(loading = false, error = e.message ?: "Gagal memuat Style Shop") }
                },
            )
        }
    }

    private fun loadOwned(userId: String) {
        viewModelScope.launch {
            social.myCosmetics(userId).fold(
                onSuccess = { owned -> _uiState.update { it.copy(ownedIds = owned.map { o -> o.cosmeticId }.toSet()) } },
                onFailure = { /* Koleksi tetap kosong; bukan error fatal untuk layar ini. */ },
            )
        }
    }

    fun buy(cosmetic: Cosmetic) {
        if (_uiState.value.busyId != null) return
        _uiState.update { it.copy(busyId = cosmetic.id) }
        viewModelScope.launch {
            social.buyCosmetic(cosmetic.id).fold(
                onSuccess = { result ->
                    _uiState.update {
                        it.copy(
                            busyId = null,
                            message = result.message.ifBlank { if (result.ok) "Berhasil dibeli." else "Gagal membeli." },
                        )
                    }
                    if (result.ok) {
                        val refreshed = auth.refreshProfile().getOrNull()
                        refreshed?.id?.let { loadOwned(it) }
                    }
                },
                onFailure = { e -> _uiState.update { it.copy(busyId = null, message = e.message ?: "Gagal membeli.") } },
            )
        }
    }

    fun toggleEquip(type: CosmeticType, cosmetic: Cosmetic) {
        if (_uiState.value.busyId != null) return
        val equipped = _uiState.value.equipped
        val currentlyEquipped = when (type) {
            CosmeticType.Avatar -> equipped.avatarId == cosmetic.id
            CosmeticType.Frame -> equipped.frameId == cosmetic.id
            CosmeticType.Effect -> equipped.effectId == cosmetic.id
        }
        val targetId = if (currentlyEquipped) null else cosmetic.id
        _uiState.update { it.copy(busyId = cosmetic.id) }
        viewModelScope.launch {
            social.equipCosmetic(type.column, targetId).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(busyId = null, message = if (targetId != null) "Dipakai." else "Dilepas.")
                    }
                    auth.refreshProfile()
                },
                onFailure = { e ->
                    _uiState.update { it.copy(busyId = null, message = e.message ?: "Gagal memasang item.") }
                },
            )
        }
    }
}
