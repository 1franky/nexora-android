package com.nexora.android.ui.register

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.auth.AuthRepository
import com.nexora.android.ui.login.AuthError
import com.nexora.android.ui.login.AuthForm
import com.nexora.android.ui.login.AuthHeader
import com.nexora.android.ui.login.AuthScaffold
import com.nexora.android.ui.login.AuthSubmitButton
import com.nexora.android.ui.login.AuthTextField
import com.nexora.android.ui.login.PasswordField

@Composable
fun RegisterScreen(
    authRepository: AuthRepository,
    onNavigateBack: () -> Unit,
) {
    val viewModel: RegisterViewModel = viewModel(
        factory = viewModelFactory { initializer { RegisterViewModel(authRepository) } },
    )
    val uiState = viewModel.uiState
    val fallbackError = stringResource(R.string.login_error_generic)
    var passwordVisible by remember { mutableStateOf(false) }

    AuthScaffold(onNavigateBack = onNavigateBack) {
        AuthHeader(icon = Icons.Outlined.PersonAdd, title = stringResource(R.string.register_title), subtitle = null)

        AuthForm {
            AuthTextField(uiState.displayName, viewModel::onDisplayNameChange, stringResource(R.string.register_name_label))
            AuthTextField(uiState.email, viewModel::onEmailChange, stringResource(R.string.register_email_label), KeyboardType.Email)
            PasswordField(
                value = uiState.password,
                onValueChange = viewModel::onPasswordChange,
                label = stringResource(R.string.register_password_label),
                visible = passwordVisible,
                onToggleVisible = { passwordVisible = !passwordVisible },
            )
            AuthError(uiState.error)
            AuthSubmitButton(
                text = stringResource(R.string.register_submit),
                onClick = { viewModel.submit(fallbackError) },
                enabled = !uiState.isLoading &&
                    uiState.displayName.isNotBlank() &&
                    uiState.email.isNotBlank() &&
                    uiState.password.length >= 8,
                loading = uiState.isLoading,
            )
        }
    }
}
