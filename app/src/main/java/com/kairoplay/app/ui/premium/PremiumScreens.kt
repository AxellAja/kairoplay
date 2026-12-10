package com.kairoplay.app.ui.premium

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.social.parseIsoMillis
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.dayMonthLabel
import com.kairoplay.app.util.epochMsToDate

/** Membuka tautan http/https di browser; tautan lain atau tanpa aplikasi penangan ditolak dengan pesan. */
internal fun openExternalUrl(context: Context, url: String) {
    val clean = url.trim()
    if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
        Toast.makeText(context, "Tautan tidak valid.", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(clean)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Tidak ada aplikasi untuk membuka tautan.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun PremiumScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
    viewModel: SocialInfoViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val me = state.me

    LaunchedEffect(state.loggedIn) {
        if (state.loggedIn) viewModel.refreshProfile()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GlassTopBar(title = "Premium", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = navInset + 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HeroCard(
                icon = KairoIcons.Premium,
                title = "KairoPlay Premium",
                subtitle = if (state.info.premiumPrice.isNotBlank()) "Mulai ${state.info.premiumPrice}" else "Dukung KairoPlay",
            )

            if (me?.premiumActive == true) {
                val until = me.premiumUntil
                val untilLabel = if (until == null) {
                    "tanpa batas waktu"
                } else {
                    val date = epochMsToDate(parseIsoMillis(until))
                    "sampai ${date.dayMonthLabel()} ${date.year}"
                }
                FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Premium Anda aktif",
                            style = MaterialTheme.typography.titleSmall,
                            color = KairoColors.Success,
                        )
                        Text(
                            text = "Berlaku $untilLabel. Terima kasih sudah mendukung!",
                            style = MaterialTheme.typography.bodySmall,
                            color = KairoColors.TextSecondary,
                        )
                    }
                }
            }

            FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Yang Anda dapat",
                        style = MaterialTheme.typography.titleSmall,
                        color = KairoColors.TextPrimary,
                    )
                    Benefit("Lencana PREMIUM di nama Anda: komentar, chat, clan, dan profil.")
                    Benefit("Ikut mendukung biaya server dan pengembangan fitur baru.")
                    if (state.info.premiumText.isNotBlank()) Benefit(state.info.premiumText)
                    Text(
                        text = "Catatan: KairoPlay tidak menampilkan iklan untuk siapa pun, jadi Premium bukan untuk menghilangkan iklan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextTertiary,
                    )
                }
            }

            FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Cara berlangganan",
                        style = MaterialTheme.typography.titleSmall,
                        color = KairoColors.TextPrimary,
                    )
                    Text(
                        text = "Aplikasi ini tidak memproses pembayaran sendiri. Hubungi admin lewat tombol di bawah, bayar sesuai petunjuk admin, lalu admin mengaktifkan Premium pada akun Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextSecondary,
                    )
                    if (me != null) {
                        Text(
                            text = "Sebutkan nomor akun Anda ke admin: #${me.idNum}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = KairoColors.IceCyanSoft,
                        )
                    }
                    when {
                        !state.loggedIn -> FlatButton(text = "Masuk dulu", onClick = onLogin, modifier = Modifier.fillMaxWidth())

                        state.info.premiumContactUrl.isBlank() -> Text(
                            text = "Admin belum mengatur kontak pembayaran.",
                            style = MaterialTheme.typography.bodySmall,
                            color = KairoColors.Danger,
                        )

                        else -> FlatButton(
                            text = "Hubungi Admin",
                            onClick = { openExternalUrl(context, state.info.premiumContactUrl) },
                            icon = KairoIcons.Chat,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DonateScreen(
    onBack: () -> Unit,
    viewModel: SocialInfoViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(modifier = Modifier.fillMaxSize()) {
        GlassTopBar(title = "Donasi", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = navInset + 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HeroCard(
                icon = KairoIcons.Donate,
                title = "Dukung KairoPlay",
                subtitle = "Donasi bersifat sukarela",
            )

            FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = state.info.donationText.ifBlank {
                            "Terima kasih sudah memakai KairoPlay. Donasi membantu biaya server dan pengembangan fitur baru."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = KairoColors.TextSecondary,
                    )
                    if (state.info.donationUrl.isBlank()) {
                        Text(
                            text = if (!state.configured) {
                                "Tautan donasi belum tersedia (server akun belum diatur)."
                            } else {
                                "Tautan donasi belum diatur oleh admin."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = KairoColors.TextTertiary,
                        )
                    } else {
                        FlatButton(
                            text = "Donasi Sekarang",
                            onClick = { openExternalUrl(context, state.info.donationUrl) },
                            icon = KairoIcons.Donate,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(icon: ImageVector, title: String, subtitle: String) {
    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = androidx.compose.ui.graphics.Color(0xFFF59E0B),
                modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = KairoColors.TextPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun Benefit(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = KairoIcons.CheckCircle,
            contentDescription = null,
            tint = KairoColors.Success,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = KairoColors.TextPrimary,
        )
    }
}
