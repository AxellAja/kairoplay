package com.kairoplay.app.ui.auth

import androidx.compose.foundation.Image
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.R
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.FlatTextField
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons

/** Layar masuk / daftar / lupa kata sandi. [onDone] dipanggil setelah berhasil masuk. */
@Composable
fun AuthScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: AuthViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val configured by viewModel.configured.collectAsStateWithLifecycle()

    LaunchedEffect(state.finished) {
        if (state.finished) onDone()
    }

    val title = when (state.mode) {
        AuthMode.LOGIN -> "Masuk"
        AuthMode.REGISTER -> "Buat Akun"
        AuthMode.FORGOT -> "Lupa Kata Sandi"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = title, onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Spacer(Modifier.height(8.dp))
                Image(
                    painter = painterResource(R.drawable.kairo_logo),
                    contentDescription = "Logo KairoPlay",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape),
                )
                Text(
                    text = when (state.mode) {
                        AuthMode.LOGIN -> "Masuk untuk berkomentar, chat, dan bergabung dengan clan."
                        AuthMode.REGISTER -> "Daftar gratis. Cukup email, nama pengguna, dan kata sandi."
                        AuthMode.FORGOT -> "Masukkan email akun Anda. Kami kirim tautan untuk mengatur ulang kata sandi."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextSecondary,
                    textAlign = TextAlign.Center,
                )

                if (!configured) {
                    FlatCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Server akun belum diatur",
                                style = MaterialTheme.typography.titleSmall,
                                color = KairoColors.TextPrimary,
                            )
                            Text(
                                text = "Fitur akun memakai server Supabase milik Anda. Isi alamat server dan kunci anon di Pengaturan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = KairoColors.TextSecondary,
                            )
                            FlatButton(text = "Buka Pengaturan", onClick = onOpenSettings, primary = false)
                        }
                    }
                }

                if (state.mode == AuthMode.REGISTER) {
                    FlatTextField(
                        value = state.username,
                        onValueChange = viewModel::setUsername,
                        placeholder = "Nama pengguna",
                        leadingIcon = KairoIcons.Person,
                        maxLength = 24,
                    )
                }

                FlatTextField(
                    value = state.email,
                    onValueChange = viewModel::setEmail,
                    placeholder = "Email",
                    leadingIcon = KairoIcons.Email,
                    keyboardType = KeyboardType.Email,
                    imeAction = if (state.mode == AuthMode.FORGOT) ImeAction.Done else ImeAction.Next,
                    onImeAction = viewModel::submit,
                )

                if (state.mode != AuthMode.FORGOT) {
                    FlatTextField(
                        value = state.password,
                        onValueChange = viewModel::setPassword,
                        placeholder = "Kata sandi (min. 6 karakter)",
                        leadingIcon = KairoIcons.Lock,
                        password = true,
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        onImeAction = viewModel::submit,
                    )
                }

                state.error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.Danger,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                state.info?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.Success,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                FlatButton(
                    text = if (state.busy) "Memproses…" else when (state.mode) {
                        AuthMode.LOGIN -> "Masuk"
                        AuthMode.REGISTER -> "Daftar"
                        AuthMode.FORGOT -> "Kirim Tautan Reset"
                    },
                    onClick = viewModel::submit,
                    enabled = !state.busy && configured,
                    modifier = Modifier.fillMaxWidth(),
                )

                when (state.mode) {
                    AuthMode.LOGIN -> {
                        LinkText("Lupa kata sandi?") { viewModel.setMode(AuthMode.FORGOT) }
                        LinkText("Belum punya akun? Daftar") { viewModel.setMode(AuthMode.REGISTER) }
                    }

                    AuthMode.REGISTER -> LinkText("Sudah punya akun? Masuk") { viewModel.setMode(AuthMode.LOGIN) }

                    AuthMode.FORGOT -> LinkText("Kembali ke Masuk") { viewModel.setMode(AuthMode.LOGIN) }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun LinkText(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = KairoColors.IceCyanSoft,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .kairoClickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    )
}
