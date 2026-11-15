package pt.isec.a2024152576.cityfix.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.ProfileType
import pt.isec.a2024152576.cityfix.ui.components.AppTextField
import pt.isec.a2024152576.cityfix.ui.theme.CityFixTheme
import pt.isec.a2024152576.cityfix.viewmodel.RegisterUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    state: RegisterUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onNifChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onImpactDetectionChange: (Boolean) -> Unit,
    onSelectLocationClick: () -> Unit,
    onSubmitClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val titleRes = if (state.profileType == ProfileType.CITIZEN) {
        R.string.auth_citizen_registration
    } else {
        R.string.auth_operator_registration
    }

    Scaffold(
        modifier = modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(titleRes)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = R.string.auth_name,
                error = state.nameError,
                enabled = !state.isLoading
            )

            Spacer(modifier = Modifier.height(12.dp))

            AppTextField(
                value = state.email,
                onValueChange = onEmailChange,
                label = R.string.auth_email,
                error = state.emailError,
                keyboardType = KeyboardType.Email,
                enabled = !state.isLoading
            )

            Spacer(modifier = Modifier.height(12.dp))

            AppTextField(
                value = state.phone,
                onValueChange = onPhoneChange,
                label = R.string.auth_phone,
                error = state.phoneError,
                keyboardType = KeyboardType.Phone,
                enabled = !state.isLoading
            )

            Spacer(modifier = Modifier.height(12.dp))

            AppTextField(
                value = state.nif,
                onValueChange = onNifChange,
                label = R.string.auth_nif,
                error = state.nifError,
                keyboardType = KeyboardType.Number,
                enabled = !state.isLoading
            )

            Spacer(modifier = Modifier.height(12.dp))

            AppTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = R.string.auth_password,
                error = state.passwordError,
                keyboardType = KeyboardType.Password,
                isPassword = true,
                enabled = !state.isLoading
            )

            Spacer(modifier = Modifier.height(12.dp))

            AppTextField(
                value = state.confirmPassword,
                onValueChange = onConfirmPasswordChange,
                label = R.string.register_confirm_password,
                error = state.confirmPasswordError,
                keyboardType = KeyboardType.Password,
                isPassword = true,
                enabled = !state.isLoading
            )

            if (state.profileType == ProfileType.CITIZEN) {
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = onSelectLocationClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null)
                    Text(
                        text = if (state.latitude != null && state.longitude != null) {
                            "%.4f, %.4f".format(state.latitude, state.longitude)
                        } else {
                            stringResource(R.string.register_location_label)
                        }
                    )
                }

                state.locationError?.let {
                    Text(
                        text = stringResource(it),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.auth_impact_detection))
                    Switch(
                        checked = state.impactDetection,
                        onCheckedChange = onImpactDetectionChange,
                        enabled = !state.isLoading
                    )
                }
            }

            state.formError?.let {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(it),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onSubmitClick,
                enabled = state.isValid && !state.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(stringResource(R.string.auth_sign_up))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterScreenPreview() {
    CityFixTheme {
        RegisterScreen(
            state = RegisterUiState(),
            onNameChange = {},
            onEmailChange = {},
            onPhoneChange = {},
            onNifChange = {},
            onPasswordChange = {},
            onConfirmPasswordChange = {},
            onImpactDetectionChange = {},
            onSelectLocationClick = {},
            onSubmitClick = {},
            onBackClick = {}
        )
    }
}