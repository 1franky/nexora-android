package com.nexora.android.ui.resetpassword

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Password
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

/**
 * Segundo paso de A11: código de 6 dígitos + contraseña nueva + confirmar.
 * Éxito -> [onNavigateToLogin], que en NexoraNavHost limpia el back stack
 * (mismo patrón que el logout: `popUpTo(0) { inclusive = true }`) — el
 * usuario vuelve a loguearse con la contraseña nueva, ya que el backend
 * revocó todas sus sesiones activas.
 */
@Composable
fun ResetPasswordScreen(
    authRepository: AuthRepository,
    initialEmail: String,
    onNavigateBack: () -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    val viewModel: ResetPasswordViewModel = viewModel(
        factory = viewModelFactory { initializer { ResetPasswordViewModel(authRepository, initialEmail) } },
    )
    val uiState = viewModel.uiState
    val fallbackError = stringResource(R.string.login_error_generic)
    val passwordMismatchError = stringResource(R.string.reset_password_mismatch)
    var passwordVisible by remember { mutableStateOf(false) }

    AuthScaffold(onNavigateBack = onNavigateBack) {
        AuthHeader(
            icon = Icons.Outlined.Password,
            title = stringResource(R.string.reset_password_title),
            subtitle = stringResource(R.string.reset_password_subtitle),
        )

        AuthForm {
            AuthTextField(uiState.email, viewModel::onEmailChange, stringResource(R.string.login_email_label), KeyboardType.Email)
            AuthTextField(uiState.code, viewModel::onCodeChange, stringResource(R.string.reset_password_code_label), KeyboardType.NumberPassword)
            PasswordField(
                value = uiState.newPassword,
                onValueChange = viewModel::onNewPasswordChange,
                label = stringResource(R.string.reset_password_new_password_label),
                visible = passwordVisible,
                onToggleVisible = { passwordVisible = !passwordVisible },
            )
            // Sin ojo propio: se muestra u oculta junto con la contraseña nueva, como antes.
            PasswordField(
                value = uiState.confirmPassword,
                onValueChange = viewModel::onConfirmPasswordChange,
                label = stringResource(R.string.reset_password_confirm_password_label),
                visible = passwordVisible,
                onToggleVisible = null,
            )
            AuthError(uiState.error)
            AuthSubmitButton(
                text = stringResource(R.string.reset_password_submit),
                onClick = { viewModel.submit(fallbackError, passwordMismatchError, onSuccess = onNavigateToLogin) },
                enabled = uiState.isSubmittable,
                loading = uiState.isLoading,
            )
        }
    }
}
