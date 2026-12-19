package com.kairoplay.app.ui.settings

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kairoplay.app.ui.theme.KairoColors

/** Ringkasan kebijakan privasi dan aturan komunitas (versi lengkap ada di docs/privacy-policy.md). */
private const val LEGAL_TEXT = """DATA DI PERANGKAT
Riwayat tontonan, watchlist, langganan, pengaturan, dan dompet (diamond, key, episode terbuka) disimpan di perangkat ini saja.

DATA AKUN
Jika membuat akun, server menyimpan email, nama pengguna, foto profil (bila diisi), XP, status Premium, keanggotaan clan, serta komentar dan chat. Komentar dan chat terlihat oleh pengguna lain.

LAYANAN PIHAK KETIGA
AniList dan MyAnimeList (data anime), Supabase (akun dan komunitas), Google AdMob (iklan reward opsional; pengguna Premium bebas iklan), dan Google Play Billing (pembelian Premium). Data tidak dijual.

ATURAN KOMUNITAS
Dilarang melecehkan, ujaran kebencian, konten dewasa, spam, atau melanggar hukum. Gunakan menu pada komentar/pesan untuk melaporkan atau memblokir pengguna. Pelanggar dapat dihapus kontennya atau dinonaktifkan.

HAPUS AKUN
Buka Profil atau Pengaturan > Hapus Akun. Akun dan kontennya dihapus permanen dari server.

ANAK-ANAK
Aplikasi tidak ditujukan untuk anak di bawah 13 tahun."""

@Composable
fun LegalDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KairoColors.Surface,
        title = { Text("Privasi & aturan komunitas", color = KairoColors.TextPrimary) },
        text = {
            Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text(
                    text = LEGAL_TEXT,
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextSecondary,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup", color = KairoColors.IceCyanSoft) }
        },
    )
}
