package com.stb.sirabas.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stb.sirabas.R
import com.stb.sirabas.ui.screens.AccessColors
import com.stb.sirabas.ui.screens.AccessPage
import com.stb.sirabas.ui.screens.AccessCard
import com.stb.sirabas.ui.screens.AccessNotice
import com.stb.sirabas.ui.screens.AuthBrandPanel
import com.stb.sirabas.ui.theme.SIRABASTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

@Composable
fun RegisterScreen(
    onMasuk: () -> Unit = {},
    isSubmitting: Boolean = false,
    onPendaftaranDiajukan: (
        nama: String,
        username: String,
        whatsapp: String,
        password: String
    ) -> Unit = { _, _, _, _ -> }
) {
    var nama by rememberSaveable {
        mutableStateOf("")
    }

    var username by rememberSaveable {
        mutableStateOf("")
    }

    var whatsapp by rememberSaveable {
        mutableStateOf("")
    }

    // Kata sandi tidak disimpan dalam saved state.
    var password by remember {
        mutableStateOf("")
    }

    var konfirmasi by remember {
        mutableStateOf("")
    }

    var lihatPassword by remember {
        mutableStateOf(false)
    }

    var lihatKonfirmasi by remember {
        mutableStateOf(false)
    }

    var pernahDikirim by remember {
        mutableStateOf(false)
    }

    val focusManager = LocalFocusManager.current
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    // VALIDASI NAMA
    val namaError = when {
        nama.isBlank() ->
            "Nama lengkap wajib diisi."

        nama.trim().length > 160 ->
            "Nama maksimal 160 karakter."

        !nama.trim().first().isLetter() ->
            "Nama harus diawali huruf."

        else -> null
    }

    // VALIDASI USERNAME
    val usernameError = when {
        username.isBlank() ->
            "Username wajib diisi."

        username.trim().length < 3 ->
            "Username minimal 3 karakter."

        username.trim().length > 80 ->
            "Username maksimal 80 karakter."

        !username.first().isLetter() ->
            "Username harus diawali huruf."

        username.any {
            !it.isLetterOrDigit() && it != '_'
        } ->
            "Gunakan huruf, angka, atau garis bawah; tanpa spasi."

        else -> null
    }

    // VALIDASI WHATSAPP
    val whatsappNormal = normalisasiWhatsApp(whatsapp)

    val whatsappError = if (whatsappNormal == null) {
        "Masukkan nomor Indonesia: 08…, 628…, atau +628…."
    } else {
        null
    }

    // VALIDASI KATA SANDI
    val passwordError = when {
        password.length < 8 ||
                password.none { it.isLetter() } ||
                password.none { it in '0'..'9' } ->
            "Minimal 8 karakter, mengandung huruf dan angka."

        password.toByteArray(Charsets.UTF_8).size > 72 ->
            "Kata sandi maksimal 72 byte."

        else -> null
    }
    val passwordValid = passwordError == null

    val konfirmasiError = when {
        konfirmasi.isEmpty() ->
            "Ulangi kata sandi."

        konfirmasi != password ->
            "Konfirmasi kata sandi belum sama."

        else -> null
    }

    val formValid =
        namaError == null &&
                usernameError == null &&
                whatsappNormal != null &&
                passwordValid &&
                konfirmasiError == null

    // AKSI TOMBOL PENDAFTARAN
    val ajukan: () -> Unit = {
        pernahDikirim = true

        whatsappNormal
            ?.takeIf { !isSubmitting && formValid }
            ?.let { nomorNormal ->
                val typedPassword = password
                focusManager.clearFocus()

                onPendaftaranDiajukan(
                    kapitalAwal(nama.trim()),
                    username.trim(),
                    nomorNormal,
                    typedPassword
                )
            }
    }

    AccessPage(
        title = "Buat akun",
        onBack = onMasuk,
        showBrandHeader = false,
        authHeader = true
    ) {
        AuthBrandPanel(compact = keyboardVisible)

        if (!keyboardVisible) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Bergabung dengan tim",
                    color = AccessColors.Ink,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Lengkapi data di bawah untuk mengajukan akses SIRABAS.",
                    color = AccessColors.Muted,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp
                )
            }

            AccessNotice(
                title = "Aktivasi oleh Admin",
                message = "Akun akan bisa digunakan setelah disetujui. Pastikan nomor WhatsApp Anda aktif."
            )
        }

        AccessCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "01  /  DATA STAF",
                        color = AccessColors.Green,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = "Identitas pendaftar",
                        color = AccessColors.Ink,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                RegistrationField(
                    label = "Nama lengkap",
                    value = nama,
                    onValueChange = { nama = kapitalAwal(it.trimStart()) },
                    enabled = !isSubmitting,
                    placeholder = "Contoh: Budi Santoso",
                    error = namaError.takeIf { pernahDikirim || nama.isNotEmpty() },
                    helper = "Huruf pertama otomatis kapital.",
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Next) }
                    )
                )

                RegistrationField(
                    label = "Username",
                    value = username,
                    onValueChange = { username = it.trimStart() },
                    enabled = !isSubmitting,
                    placeholder = "Contoh: Budi_01",
                    error = usernameError.takeIf { pernahDikirim || username.isNotEmpty() },
                    helper = "Gunakan huruf, angka, atau garis bawah; tanpa spasi.",
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Next) }
                    )
                )

                RegistrationField(
                    label = "Nomor WhatsApp",
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    enabled = !isSubmitting,
                    placeholder = "Contoh: 081234567890",
                    error = whatsappError.takeIf { pernahDikirim },
                    helper = "Gunakan nomor aktif untuk pemberitahuan aktivasi.",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Next) }
                    )
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Perusahaan",
                        fontWeight = FontWeight.SemiBold,
                        color = AccessColors.Ink,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = AccessColors.SoftGreen,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "PERUSAHAAN TERDAFTAR",
                                color = AccessColors.Muted,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = "PT Sri Tani Berkah",
                                color = AccessColors.Ink,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                HorizontalDivider(color = AccessColors.Border)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "02  /  KEAMANAN AKUN",
                        color = AccessColors.Green,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = "Buat kata sandi untuk masuk ke aplikasi.",
                        color = AccessColors.Muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                RegistrationField(
                    label = "Kata sandi",
                    value = password,
                    onValueChange = { password = it },
                    enabled = !isSubmitting,
                    placeholder = "Masukkan kata sandi",
                    error = passwordError.takeIf { pernahDikirim },
                    helper = if (passwordValid) {
                        "Syarat huruf, angka, dan panjang sudah terpenuhi."
                    } else {
                        passwordError ?: "Minimal 8 karakter dengan huruf dan angka."
                    },
                    visualTransformation = if (lihatPassword) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Next) }
                    ),
                    trailingIcon = {
                        PasswordEye(
                            visible = lihatPassword,
                            fieldName = "kata sandi",
                            enabled = !isSubmitting,
                            onClick = { lihatPassword = !lihatPassword }
                        )
                    }
                )

                RegistrationField(
                    label = "Konfirmasi kata sandi",
                    value = konfirmasi,
                    onValueChange = { konfirmasi = it },
                    enabled = !isSubmitting,
                    placeholder = "Ulangi kata sandi",
                    error = konfirmasiError.takeIf {
                        pernahDikirim || konfirmasi.isNotEmpty()
                    },
                    visualTransformation = if (lihatKonfirmasi) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { ajukan() }),
                    trailingIcon = {
                        PasswordEye(
                            visible = lihatKonfirmasi,
                            fieldName = "konfirmasi kata sandi",
                            enabled = !isSubmitting,
                            onClick = { lihatKonfirmasi = !lihatKonfirmasi }
                        )
                    }
                )

                Button(
                    onClick = ajukan,
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccessColors.Green,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        androidx.compose.foundation.layout.Spacer(Modifier.size(10.dp))
                    }
                    Text(
                        text = if (isSubmitting) {
                            "Mengirim pendaftaran..."
                        } else {
                            "Kirim pengajuan"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }

                TextButton(
                    onClick = onMasuk,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Sudah punya akun? Masuk",
                        color = AccessColors.Green
                    )
                }
            }
        }
    }
}

// KOMPONEN KOLOM INPUT
@Composable
private fun RegistrationField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean = true,
    error: String? = null,
    helper: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation =
        VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var fieldFocused by remember { mutableStateOf(false) }
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    LaunchedEffect(fieldFocused, keyboardVisible) {
        if (fieldFocused && keyboardVisible) {
            delay(300)
            bringIntoViewRequester.bringIntoView()
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.SemiBold,
            color = AccessColors.Ink,
            fontSize = 14.sp
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(bringIntoViewRequester)
                .onFocusChanged { fieldFocused = it.isFocused }
                .semantics {
                    contentDescription = label
                },
            placeholder = {
                Text(placeholder)
            },
            singleLine = true,
            isError = error != null,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            trailingIcon = trailingIcon,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccessColors.Green,
                unfocusedBorderColor = AccessColors.Border,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedTextColor = AccessColors.Ink,
                unfocusedTextColor = AccessColors.Ink,
                cursorColor = AccessColors.Green,
                focusedLabelColor = AccessColors.Green,
                unfocusedLabelColor = AccessColors.Muted,
                focusedPlaceholderColor = AccessColors.Muted,
                unfocusedPlaceholderColor = AccessColors.Muted
            )
        )

        val explanation = error ?: helper

        if (explanation != null) {
            Text(
                text = explanation,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = if (error != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    AccessColors.Muted
                }
            )
        }
    }
}

// TOMBOL MATA
@Composable
private fun PasswordEye(
    visible: Boolean,
    fieldName: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled
    ) {
        Icon(
            painter = painterResource(
                if (visible) {
                    R.drawable.sirabas_eye
                } else {
                    R.drawable.sirabas_eye_off
                }
            ),
            contentDescription = if (visible) {
                "Sembunyikan $fieldName"
            } else {
                "Tampilkan $fieldName"
            },
            modifier = Modifier.size(22.dp),
            tint = AccessColors.Green
        )
    }
}

// MENGUBAH HURUF PERTAMA MENJADI KAPITAL
private fun kapitalAwal(value: String): String {
    return value.replaceFirstChar {
        it.uppercaseChar()
    }
}

// MEMERIKSA FORMAT NOMOR, BUKAN STATUS WHATSAPP-NYA
private fun normalisasiWhatsApp(value: String): String? {
    val compact = value.filterNot {
        it.isWhitespace() ||
                it == '-' ||
                it == '(' ||
                it == ')'
    }

    val digits = when {
        compact.startsWith("+62") -> compact.drop(1)
        compact.startsWith("62") -> compact
        compact.startsWith("08") -> "62" + compact.drop(1)
        else -> return null
    }

    return if (
        Regex("628[0-9]{8,11}").matches(digits)
    ) {
        "+$digits"
    } else {
        null
    }
}

@Preview(
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
fun RegisterScreenPreview() {
    SIRABASTheme {
        RegisterScreen()
    }
}