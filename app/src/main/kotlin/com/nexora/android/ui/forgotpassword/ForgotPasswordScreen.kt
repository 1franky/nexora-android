package com.nexora.android.ui.forgotpassword

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.runtime.Composable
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

/**
 * Primer paso de A11 (plan-recuperacion-password.md sección 9.1: dos
 * pantallas, no un solo formulario): solo pide el email. Tras un submit
 * exitoso muestra un mensaje genérico fijo — nunca lo que devolvió el
 * backend, que responde 200 vacío exista o no la cuenta a propósito, para no
 * revelar si un email está registrado.
 */
@Composable
fun ForgotPasswordScreen(
    authRepository: AuthRepository,
    onNavigateBack: () -> Unit,
    onNavigateToResetPassword: (email: String) -> Unit,
) {
    val viewModel: ForgotPasswordViewModel = viewModel(
        factory = viewModelFactory { initializer { ForgotPasswordViewModel(authRepository) } },
    )
    val uiState = viewModel.uiState
    val fallbackError = stringResource(R.string.login_error_generic)

    AuthScaffold(onNavigateBack = onNavigateBack) {
        if (uiState.submitted) {
            AuthHeader(
                icon = Icons.Outlined.MarkEmailRead,
                title = stringResource(R.string.forgot_password_sent_title),
                subtitle = stringResource(R.string.forgot_password_sent_message),
            )
            AuthForm {
                AuthSubmitButton(
                    text = stringResource(R.string.forgot_password_continue),
                    onClick = { onNavigateToResetPassword(uiState.email.trim()) },
                    enabled = true,
                )
            }
        } else {
            AuthHeader(
                icon = Icons.Outlined.LockReset,
                title = stringResource(R.string.forgot_password_title),
                subtitle = stringResource(R.string.forgot_password_subtitle),
            )
            AuthForm {
                AuthTextField(uiState.email, viewModel::onEmailChange, stringResource(R.string.login_email_label), KeyboardType.Email)
                AuthError(uiState.error)
                AuthSubmitButton(
                    text = stringResource(R.string.forgot_password_submit),
                    onClick = { viewModel.submit(fallbackError) },
                    enabled = !uiState.isLoading && uiState.email.isNotBlank(),
                    loading = uiState.isLoading,
                )
            }
        }
    }
}
