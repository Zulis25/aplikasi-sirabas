package com.stb.sirabas.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stb.sirabas.R
import com.stb.sirabas.ui.screens.AccessColors
import com.stb.sirabas.ui.screens.AuthBrandPanel
import com.stb.sirabas.ui.theme.SIRABASTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

@Composable
fun LoginScreen(
    onDaftar: () -> Unit = {},
    isSubmitting: Boolean = false,
    onMasuk: (
        username: String,
        password: String
    ) -> Unit = { _, _ -> }
) {
    var username by rememberSaveable {
        mutableStateOf("")
    }

    var password by remember {
        mutableStateOf("")
    }

    var tampilkanPassword by remember {
        mutableStateOf(false)
    }

    var sudahMencobaMasuk by remember {
        mutableStateOf(false)
    }

    val focusManager = LocalFocusManager.current
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val usernameBringIntoView = remember { BringIntoViewRequester() }
    val passwordBringIntoView = remember { BringIntoViewRequester() }
    var usernameFocused by remember { mutableStateOf(false) }
    var passwordFocused by remember { mutableStateOf(false) }

    LaunchedEffect(usernameFocused, keyboardVisible) {
        if (usernameFocused && keyboardVisible) {
            delay(300)
            usernameBringIntoView.bringIntoView()
        }
    }

    LaunchedEffect(passwordFocused, keyboardVisible) {
        if (passwordFocused && keyboardVisible) {
            delay(300)
            passwordBringIntoView.bringIntoView()
        }
    }

    val usernameKosong =
        sudahMencobaMasuk && username.isBlank()

    val passwordKosong =
        sudahMencobaMasuk && password.isEmpty()

    val prosesMasuk: () -> Unit = {
        sudahMencobaMasuk = true

        if (
            !isSubmitting &&
            username.isNotBlank() &&
            password.isNotEmpty()
        ) {
            focusManager.clearFocus()
            onMasuk(
                username.trim(),
                password
            )
        }
    }

    val warnaKolom = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AccessColors.Green,
        unfocusedBorderColor = AccessColors.Border,
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedTextColor = AccessColors.Ink,
        unfocusedTextColor = AccessColors.Ink,
        focusedLabelColor = AccessColors.Green,
        unfocusedLabelColor = AccessColors.Muted,
        cursorColor = AccessColors.Green,
        focusedPlaceholderColor = AccessColors.Muted,
        unfocusedPlaceholderColor = AccessColors.Muted
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AccessColors.Background)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    top = 22.dp,
                    end = 20.dp,
                    bottom = if (keyboardVisible) 24.dp else 72.dp
                ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            AuthBrandPanel(compact = keyboardVisible)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(usernameBringIntoView)
                    .onFocusChanged { usernameFocused = it.isFocused },
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    AccessColors.Border
                )
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Selamat datang",
                            color = AccessColors.Ink,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Masuk untuk melanjutkan aktivitas Anda.",
                            color = AccessColors.Muted,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp
                        )
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.trimStart() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(passwordBringIntoView)
                            .onFocusChanged { passwordFocused = it.isFocused },
                        enabled = !isSubmitting,
                        label = { Text("Username") },
                        placeholder = { Text("Masukkan username") },
                        singleLine = true,
                        isError = usernameKosong,
                        shape = RoundedCornerShape(14.dp),
                        colors = warnaKolom,
                        keyboardOptions = KeyboardOptions(
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Next) }
                        )
                    )

                    if (usernameKosong) {
                        Text(
                            text = "Username wajib diisi.",
                            modifier = Modifier.padding(start = 4.dp),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isSubmitting,
                        label = { Text("Kata sandi") },
                        placeholder = { Text("Masukkan kata sandi") },
                        singleLine = true,
                        isError = passwordKosong,
                        shape = RoundedCornerShape(14.dp),
                        colors = warnaKolom,
                        visualTransformation = if (tampilkanPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(
                                enabled = !isSubmitting,
                                onClick = { tampilkanPassword = !tampilkanPassword }
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (tampilkanPassword) {
                                            R.drawable.sirabas_eye
                                        } else {
                                            R.drawable.sirabas_eye_off
                                        }
                                    ),
                                    contentDescription = if (tampilkanPassword) {
                                        "Sembunyikan kata sandi"
                                    } else {
                                        "Tampilkan kata sandi"
                                    },
                                    modifier = Modifier.size(22.dp),
                                    tint = AccessColors.Green
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { prosesMasuk() })
                    )

                    if (passwordKosong) {
                        Text(
                            text = "Kata sandi wajib diisi.",
                            modifier = Modifier.padding(start = 4.dp),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Button(
                        onClick = prosesMasuk,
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
                            Spacer(Modifier.size(10.dp))
                        }
                        Text(
                            text = if (isSubmitting) "Memeriksa akun..." else "Masuk",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Belum punya akun?",
                            color = AccessColors.Muted,
                            style = MaterialTheme.typography.bodySmall
                        )
                        TextButton(
                            onClick = onDaftar,
                            enabled = !isSubmitting
                        ) {
                            Text(
                                text = "Daftar",
                                color = AccessColors.Green,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

        }

        if (!keyboardVisible) {
            Text(
                text = "Akses khusus staf · PT Sri Tani Berkah",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                color = AccessColors.Muted,
                style = MaterialTheme.typography.labelSmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Preview(
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
fun LoginScreenPreview() {
    SIRABASTheme {
        LoginScreen()
    }
}