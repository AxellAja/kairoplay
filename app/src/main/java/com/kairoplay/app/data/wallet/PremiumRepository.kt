package com.kairoplay.app.data.wallet

import com.kairoplay.app.data.social.AuthRepository
import com.kairoplay.app.data.social.parseIsoMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Status Premium gabungan: Premium dari akun (diatur server) ATAU pembelian lokal dari Google Play.
 * Status akun disimpan sebagai cache di perangkat agar langsung tersedia saat aplikasi dibuka (juga offline).
 */
class PremiumRepository(
    private val wallet: WalletRepository,
    auth: AuthRepository,
    scope: CoroutineScope,
) {
    init {
        // Profil dimuat -> simpan masa berlaku Premium akun. Keluar akun -> hapus cache.
        scope.launch {
            auth.profile.collect { profile ->
                if (profile != null) {
                    val until = when {
                        !profile.isPremium -> 0L
                        profile.premiumUntil == null -> Long.MAX_VALUE
                        else -> parseIsoMillis(profile.premiumUntil)
                    }
                    wallet.setServerPremiumUntil(until)
                }
            }
        }
        scope.launch {
            auth.session.map { it?.userId }.distinctUntilChanged().collect { userId ->
                if (userId == null) wallet.setServerPremiumUntil(0L)
            }
        }
    }

    /** Waktu berakhir Premium (ms), 0 jika bukan Premium. */
    val premiumUntilMs: Flow<Long> = wallet.premiumUntilMs

    val isPremium: Flow<Boolean> = wallet.premiumUntilMs
        .map { it > System.currentTimeMillis() }
        .distinctUntilChanged()

    suspend fun isPremiumNow(): Boolean = isPremium.first()
}
