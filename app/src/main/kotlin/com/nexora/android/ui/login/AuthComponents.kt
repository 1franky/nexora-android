package com.nexora.android.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nexora.android.R
import com.nexora.android.ui.components.IconTile
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PreviewSurface
import com.nexora.android.ui.dashboard.BackButton
import com.nexora.android.ui.theme.NexoraExtendedTheme

/**
 * Esqueleto de las pantallas de acceso (login, registro, recuperar y restablecer):
 * botón circular de atrás arriba a la izquierda (si hay a dónde volver) y el contenido
 * centrado, con scroll y respetando el teclado. Las barras del sistema ya las aplica
 * NexoraNavHost.
 */
@Composable
internal fun AuthScaffold(onNavigateBack: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().imePadding()) {
        if (onNavigateBack != null) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) { BackButton(onClick = onNavigateBack) }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            content = content,
        )
    }
}

/** Ícono en cuadro violeta tenue, título y explicación centrados: la cabecera de cada pantalla de acceso. */
@Composable
internal fun AuthHeader(icon: ImageVector, title: String, subtitle: String?) {
    IconTile(icon = icon, background = NexoraExtendedTheme.colors.primarySoft, tint = NexoraExtendedTheme.colors.onPrimarySoft, size = 64.dp)
    Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 18.dp))
    if (subtitle != null) {
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** Campos del formulario a todo el ancho, separados 14 dp, debajo de la cabecera. */
@Composable
internal fun AuthForm(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

/**
 * Contraseña con el ojo para mostrarla. [onToggleVisible] null quita el ojo: lo usa
 * "confirmar contraseña", que se muestra u oculta junto con la nueva.
 */
@Composable
internal fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: (() -> Unit)?,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = onToggleVisible?.let { toggle ->
            {
                IconButton(onClick = toggle) {
                    Icon(
                        imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = stringResource(if (visible) R.string.password_toggle_hide else R.string.password_toggle_show),
                    )
                }
            }
        },
        colors = nexoraFieldColors(),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Campo de texto del formulario de acceso (correo, nombre, código) con el estilo común. */
@Composable
internal fun AuthTextField(value: String, onValueChange: (String) -> Unit, label: String, keyboardType: KeyboardType = KeyboardType.Text) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = nexoraFieldColors(),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun AuthError(error: String?) {
    if (error != null) Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

/** Botón principal en píldora de 52 dp; mientras [loading] muestra un spinner en lugar del texto. */
@Composable
internal fun AuthSubmitButton(text: String, onClick: () -> Unit, enabled: Boolean, loading: Boolean = false) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
        } else {
            Text(text, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@NexoraPreviews
@Composable
private fun AuthComponentsPreview() = PreviewSurface {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AuthHeader(Icons.Outlined.Visibility, "Recupera tu cuenta", "Te mandamos un código a tu correo.")
        AuthForm {
            AuthTextField("demo@nexora.local", {}, "Email", KeyboardType.Email)
            PasswordField("secreto123", {}, "Contraseña", visible = false, onToggleVisible = {})
            AuthError("Correo o contraseña incorrectos.")
            AuthSubmitButton("Entrar", onClick = {}, enabled = true)
        }
    }
}
