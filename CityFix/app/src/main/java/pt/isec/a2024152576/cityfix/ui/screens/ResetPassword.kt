package pt.isec.a2024152576.cityfix.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.ui.components.AppTextField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResetPasswordScreen(
    initialEmail: String,
    isLoading: Boolean,
    codeSent: Boolean,
    @StringRes errorMessage: Int?,
    isSuccess: Boolean,
    onSendReset: (String) -> Unit,
    onCompleteReset: (String, String, String) -> Unit,
    onBackClick: () -> Unit
) {
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var code by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.reset_password_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.LockReset,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(
                        if (codeSent) R.string.reset_password_step2_instruction
                        else R.string.reset_password_instruction
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AppTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = R.string.auth_email,
                    leadingIcon = Icons.Default.Email,
                    keyboardType = KeyboardType.Email,
                    enabled = !isLoading && !codeSent && !isSuccess
                )

                if (codeSent && !isSuccess) {
                    AppTextField(
                        value = code,
                        onValueChange = { if (it.length <= 8 && it.all { c -> c.isDigit() }) code = it },
                        label = R.string.reset_password_code_label,
                        keyboardType = KeyboardType.Number,
                        enabled = !isLoading
                    )

                    AppTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = R.string.reset_password_new_label,
                        keyboardType = KeyboardType.Password,
                        isPassword = true,
                        error = if (newPassword.isNotEmpty() && newPassword.length < 8) R.string.error_password_too_short else null,
                        enabled = !isLoading
                    )

                    AppTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = R.string.auth_confirm_password,
                        keyboardType = KeyboardType.Password,
                        isPassword = true,
                        error = if (confirmPassword.isNotEmpty() && confirmPassword != newPassword) R.string.error_passwords_do_not_match else null,
                        enabled = !isLoading
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = stringResource(errorMessage),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (isSuccess) {
                    Text(
                        text = stringResource(R.string.reset_password_completed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(Modifier.height(8.dp))

                if (!isSuccess) {
                    Button(
                        onClick = {
                            if (codeSent) {
                                onCompleteReset(email, code, newPassword)
                            } else {
                                onSendReset(email)
                            }
                        },
                        enabled = if (codeSent) {
                            code.length >= 6 && newPassword.length >= 8 && confirmPassword == newPassword && !isLoading
                        } else {
                            email.isNotBlank() && !isLoading
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                stringResource(
                                    if (codeSent) R.string.reset_password_confirm_btn
                                    else R.string.reset_password_send
                                )
                            )
                        }
                    }
                }

                if (isSuccess) {
                    TextButton(onClick = onBackClick) {
                        Text(stringResource(R.string.back_to_login))
                    }
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
private fun ResetPasswordPreview() {
    pt.isec.a2024152576.cityfix.ui.theme.CityFixTheme {
        ResetPasswordScreen(
            initialEmail = "rafael@gmail.com",
            isLoading = false,
            codeSent = false,
            errorMessage = null,
            isSuccess = false,
            onSendReset = {},
            onCompleteReset = { _, _, _ -> },
            onBackClick = {}
        )
    }
}