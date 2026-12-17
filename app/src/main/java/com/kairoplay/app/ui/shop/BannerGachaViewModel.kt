package com.kairoplay.app.ui.shop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.social.AuthRepository
import com.kairoplay.app.data.social.Cosmetic
import com.kairoplay.app.data.social.SocialRepository
import com.kairoplay.app.data.wallet.WalletRepository
import com.kairoplay.app.data.wallet.WalletRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class BannerGachaUiState(
    val loading: Boolean = true,
    val pool: List<Cosmetic> = emptyList(),
    val diamonds: Int = 0,
    val equippedBannerId: Long? = null,
    val pulling: Boolean = false,
    val result: Cosmetic? = null,
    val error: String? = null,
    val message: String? = null,
) {
    val price: Int get() = WalletRules.BANNER_GACHA_PRICE
    val canPull: Boolean get() = !pulling && pool.isNotEmpty() && diamonds >= price
}

/**
 * Gacha banner: SATU-SATUNYA cara mendapatkan banner (tidak dijual di Style Shop). Pengundian
 * acak berbobot (gacha_weight) dilakukan di klien seperti ekonomi diamond lain yang client-
 * trusted, lalu kepemilikan dicatat di server lewat grantGachaCosmetic agar sinkron lintas
 * perangkat. Jika pencatatan server gagal, diamond yang sudah terpotong lokal dikembalikan.
 */
class BannerGachaViewModel(
    private val auth: AuthRepository,
    private val social: SocialRepository,
    private val wallet: WalletRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BannerGachaUiState())
    val uiState: StateFlow<BannerGachaUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            wallet.state.collect { s -> _uiState.update { it.copy(diamonds = s.diamonds) } }
        }
        viewModelScope.launch {
            auth.profile.collect { p -> _uiState.update { it.copy(equippedBannerId = p?.equippedBannerId) } }
        }
        loadPool()
    }

    fun retry() = loadPool()

    fun consumeResult() = _uiState.update { it.copy(result = null) }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    private fun loadPool() {
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            social.cosmetics("banner").fold(
                onSuccess = { items -> _uiState.update { it.copy(loading = false, pool = items) } },
                onFailure = { e -> _uiState.update { it.copy(loading = false, error = e.message ?: "Gagal memuat gacha") } },
            )
        }
    }

    fun pull() {
        val snapshot = _uiState.value
        if (!snapshot.canPull) {
            if (snapshot.diamonds < snapshot.price) {
                _uiState.update { it.copy(message = "Diamond tidak cukup.") }
            }
            return
        }
        _uiState.update { it.copy(pulling = true) }
        viewModelScope.launch {
            val spent = wallet.spendDiamonds(snapshot.price)
            if (!spent) {
                _uiState.update { it.copy(pulling = false, message = "Diamond tidak cukup.") }
                return@launch
            }
            val picked = weightedPick(snapshot.pool)
            social.grantGachaCosmetic(picked.id).fold(
                onSuccess = {
                    _uiState.update { it.copy(pulling = false, result = picked) }
                    auth.refreshProfile()
                },
                onFailure = { e ->
                    wallet.addDiamonds(snapshot.price)
                    _uiState.update {
                        it.copy(
                            pulling = false,
                            message = e.message ?: "Gagal menyimpan hasil gacha, diamond dikembalikan.",
                        )
                    }
                },
            )
        }
    }

    fun equipResult() {
        val cosmetic = _uiState.value.result ?: return
        viewModelScope.launch {
            social.equipCosmetic("equipped_banner_id", cosmetic.id).fold(
                onSuccess = {
                    auth.refreshProfile()
                    _uiState.update { it.copy(message = "Banner dipasang di profil.") }
                },
                onFailure = { e -> _uiState.update { it.copy(message = e.message ?: "Gagal memasang banner.") } },
            )
        }
    }

    private fun weightedPick(pool: List<Cosmetic>): Cosmetic {
        val weights = pool.map { it.gachaWeight.coerceAtLeast(1) }
        val total = weights.sum().coerceAtLeast(1)
        var roll = Random.nextInt(total)
        pool.forEachIndexed { index, item ->
            val w = weights[index]
            if (roll < w) return item
            roll -= w
        }
        return pool.last()
    }
}
