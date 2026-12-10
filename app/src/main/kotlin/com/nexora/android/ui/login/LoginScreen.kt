package com.nexora.android.ui.login

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.auth.AuthRepository

@Composable
fun LoginScreen(
    authRepository: AuthRepository,
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit,
) {
    val viewModel: LoginViewModel = viewModel(
        factory = viewModelFactory { initializer { LoginViewModel(authRepository) } },
    )
    val uiState = viewModel.uiState
    val fallbackError = stringResource(R.string.login_error_generic)
    var passwordVisible by remember { mutableStateOf(false) }

    AuthScaffold(onNavigateBack = null) {
        AuthHeader(
            icon = Icons.AutoMirrored.Outlined.TrendingUp,
            title = stringResource(R.string.app_name),
            subtitle = stringResource(R.string.app_tagline),
        )

        AuthForm {
            AuthTextField(uiState.email, viewModel::onEmailChange, stringResource(R.string.login_email_label), KeyboardType.Email)
            PasswordField(
                value = uiState.password,
                onValueChange = viewModel::onPasswordChange,
                label = stringResource(R.string.login_password_label),
                visible = passwordVisible,
                onToggleVisible = { passwordVisible = !passwordVisible },
            )
            AuthError(uiState.error)
            AuthSubmitButton(
                text = stringResource(R.string.login_submit),
                onClick = { viewModel.submit(fallbackError) },
                enabled = !uiState.isLoading && uiState.email.isNotBlank() && uiState.password.isNotBlank(),
                loading = uiState.isLoading,
            )
            TextButton(onClick = onNavigateToForgotPassword, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.login_forgot_password), style = MaterialTheme.typography.labelLarge)
            }
        }

        Row(modifier = Modifier.padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.login_no_account) + " ",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onNavigateToRegister) {
                Text(stringResource(R.string.login_create_account), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
internal fun nexoraFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
)
