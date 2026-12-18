package com.kairoplay.app.ui.profile

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.social.Cosmetic
import com.kairoplay.app.data.social.UserCosmetic
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.FlatTextField
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons

/**
 * Edit Profil: nama pengguna dan bio (keduanya benar-benar tersimpan ke server), email (hanya
 * dilihat, disamarkan secara default), serta ringkasan kosmetik yang sedang dipakai dengan pintasan
 * ke Style Shop / Gacha Banner untuk menggantinya. Foto profil, badge, dan privasi status online
 * sengaja belum ditampilkan di sini karena belum ada fitur nyata di baliknya.
 */
@Composable
fun EditProfileScreen(
    onBack: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenGacha: () -> Unit,
    viewModel: AccountViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val me = state.me

    var username by remember(me?.id) { mutableStateOf(me?.username.orEmpty()) }
    var bio by remember(me?.id) { mutableStateOf(me?.bio.orEmpty()) }
    var showEmail by remember { mutableStateOf(false) }

    LaunchedEffect(state.renamed) {
        if (state.renamed) viewModel.consumeRenamed()
    }
    LaunchedEffect(state.bioSaved) {
        if (state.bioSaved) viewModel.consumeBioSaved()
    }

    val usernameChanged = username.trim().isNotEmpty() && username.trim() != me?.username.orEmpty()
    val bioChanged = bio.trim() != me?.bio.orEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground(modifier = Modifier.fillMaxSize())
        val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = "Edit Profil", onBack = onBack)

            if (!state.loggedIn) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Masuk dulu untuk mengedit profil.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KairoColors.TextSecondary,
                    )
                }
                return@Column
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = navInset + 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Spacer(Modifier.height(4.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    UserAvatar(
                        name = me?.username.orEmpty(),
                        avatarUrl = me?.avatarUrl,
                        size = 88.dp,
                        premium = me?.premiumActive == true,
                    )
                }

                FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Identitas",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = KairoColors.TextPrimary,
                        )

                        FieldLabel("Nama pengguna")
                        FlatTextField(
                            value = username,
                            onValueChange = { username = it },
                            placeholder = "2–24 karakter",
                            maxLength = 24,
                            imeAction = ImeAction.Done,
                            onImeAction = { if (usernameChanged) viewModel.rename(username.trim()) },
                        )
                        state.renameError?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = KairoColors.Danger)
                        }
                        FlatButton(
                            text = if (state.renaming) "Menyimpan…" else "Simpan Nama",
                            onClick = { viewModel.rename(username.trim()) },
                            enabled = usernameChanged && !state.renaming,
                            primary = false,
                            icon = KairoIcons.Edit,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(Modifier.height(2.dp))

                        FieldLabel("Bio")
                        FlatTextField(
                            value = bio,
                            onValueChange = { if (it.length <= 160) bio = it },
                            placeholder = "Ceritakan sedikit tentang kamu",
                            singleLine = false,
                            maxLength = 160,
                        )
                        state.bioError?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = KairoColors.Danger)
                        }
                        FlatButton(
                            text = if (state.bioSaving) "Menyimpan…" else "Simpan Bio",
                            onClick = { viewModel.updateBio(bio) },
                            enabled = bioChanged && !state.bioSaving,
                            primary = false,
                            icon = KairoIcons.Edit,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(Modifier.height(2.dp))

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(
                                imageVector = KairoIcons.Email,
                                contentDescription = null,
                                tint = KairoColors.TextTertiary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Email akun", style = MaterialTheme.typography.bodySmall, color = KairoColors.TextTertiary)
                                Text(
                                    text = if (showEmail) state.email.ifBlank { "-" } else maskEmail(state.email),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KairoColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { showEmail = !showEmail }) {
                                Icon(
                                    imageVector = if (showEmail) KairoIcons.EyeOff else KairoIcons.Eye,
                                    contentDescription = if (showEmail) "Sembunyikan email" else "Lihat email",
                                    tint = KairoColors.TextTertiary,
                                )
                            }
                        }
                    }
                }

                FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Tampilan",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = KairoColors.TextPrimary,
                        )
                        EquippedRow("Avatar", resolveCosmetic(state.ownedCosmetics, me?.equippedAvatarId))
                        EquippedRow("Bingkai", resolveCosmetic(state.ownedCosmetics, me?.equippedFrameId))
                        EquippedRow("Efek", resolveCosmetic(state.ownedCosmetics, me?.equippedEffectId))
                        EquippedRow("Banner", resolveCosmetic(state.ownedCosmetics, me?.equippedBannerId))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FlatButton(
                                text = "Style Shop",
                                onClick = onOpenShop,
                                primary = false,
                                icon = KairoIcons.Shop,
                                modifier = Modifier.weight(1f),
                            )
                            FlatButton(
                                text = "Gacha Banner",
                                onClick = onOpenGacha,
                                primary = false,
                                icon = KairoIcons.Gift,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = KairoColors.TextTertiary,
    )
}

@Composable
private fun EquippedRow(label: String, cosmetic: Cosmetic?) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val swatch = if (cosmetic != null) {
            Brush.linearGradient(
                listOf(
                    hexColor(cosmetic.accentFrom, KairoColors.IceCyan),
                    hexColor(cosmetic.accentTo, KairoColors.Blue),
                ),
            )
        } else {
            Brush.linearGradient(listOf(KairoColors.SurfaceHigh, KairoColors.SurfaceHigh))
        }
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(brush = swatch, shape = CircleShape),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = KairoColors.TextSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = cosmetic?.title ?: "Tidak dipakai",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (cosmetic != null) KairoColors.TextPrimary else KairoColors.TextTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun resolveCosmetic(owned: List<UserCosmetic>, id: Long?): Cosmetic? =
    if (id == null) null else owned.find { it.cosmeticId == id }?.cosmetics

private fun hexColor(hex: String, fallback: Color): Color = try {
    Color(AndroidColor.parseColor(hex))
} catch (e: IllegalArgumentException) {
    fallback
}

/** "budi123@gmail.com" -> "bu•••@gmail.com" (disamarkan secara default di layar Edit Profil). */
private fun maskEmail(email: String): String {
    if (email.isBlank()) return "-"
    val at = email.indexOf('@')
    if (at <= 1) return email
    val name = email.substring(0, at)
    val domain = email.substring(at)
    val visible = name.take(2)
    val dots = "•".repeat((name.length - visible.length).coerceIn(1, 6))
    return "$visible$dots$domain"
}
