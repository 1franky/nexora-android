package com.nexora.android.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.notification.NotificationPreference
import com.nexora.android.data.notification.NotificationRepository
import com.nexora.android.data.push.canPostNotifications
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PageHeader
import com.nexora.android.ui.components.PreviewSurface
import com.nexora.android.ui.dashboard.BackButton

private val CHANNEL_WIDTH = 72.dp

/** Ajustes › Avisos (A18): push y email por categoría. */
@Composable
fun NotificationSettingsScreen(
    notificationRepository: NotificationRepository,
    pushAvailable: Boolean,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val viewModel: NotificationSettingsViewModel = viewModel(
        factory = viewModelFactory { initializer { NotificationSettingsViewModel(notificationRepository) } },
    )
    val loadError = stringResource(R.string.notification_settings_load_error)
    val saveError = stringResource(R.string.notification_settings_save_error)
    LaunchedEffect(Unit) { viewModel.load(loadError) }

    // Se revisa al volver de los ajustes del sistema, que es donde el usuario lo cambia.
    var allowedBySystem by remember { mutableStateOf(canPostNotifications(context)) }
    LifecycleResumeEffect(Unit) {
        allowedBySystem = canPostNotifications(context)
        onPauseOrDispose {}
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        PageHeader(title = stringResource(R.string.notification_settings_title), navigation = { BackButton(onClick = onNavigateBack) })

        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.notification_settings_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (pushAvailable && !allowedBySystem) {
                AppCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.notification_settings_blocked), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    }) { Text(stringResource(R.string.notification_settings_open_system)) }
                }
            }
            viewModel.error?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }

            val preferences = viewModel.preferences
            when {
                preferences != null -> PreferencesCard(preferences, pushAvailable) { viewModel.change(it, saveError) }
                viewModel.error == null -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                else -> TextButton(onClick = { viewModel.load(loadError) }) {
                    Text(stringResource(R.string.notification_settings_retry))
                }
            }
        }
    }
}

@Composable
private fun PreferencesCard(
    preferences: List<NotificationPreference>,
    pushAvailable: Boolean,
    onChange: (NotificationPreference) -> Unit,
) {
    val push = stringResource(R.string.notification_settings_push)
    val email = stringResource(R.string.notification_settings_email)
    AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("", Modifier.weight(1f))
            if (pushAvailable) ChannelHeader(push)
            ChannelHeader(email)
        }
        // Una categoría que esta versión no conoce no tiene nombre que mostrar: se omite.
        for (preference in preferences) {
            val label = stringResource(categoryLabel(preference.category) ?: continue)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                if (pushAvailable) {
                    ChannelSwitch("$label: $push", preference.pushEnabled) { onChange(preference.copy(pushEnabled = it)) }
                }
                ChannelSwitch("$label: $email", preference.emailEnabled) { onChange(preference.copy(emailEnabled = it)) }
            }
        }
    }
}

@Composable
private fun ChannelHeader(text: String) = Text(
    text,
    Modifier.width(CHANNEL_WIDTH),
    textAlign = TextAlign.Center,
    style = MaterialTheme.typography.labelMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun ChannelSwitch(description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) =
    Box(Modifier.width(CHANNEL_WIDTH), contentAlignment = Alignment.Center) {
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.semantics { contentDescription = description })
    }

@StringRes
internal fun categoryLabel(category: String): Int? = when (category) {
    "CARDS" -> R.string.notification_category_cards
    "BUDGETS" -> R.string.notification_category_budgets
    "SAVINGS_GOALS" -> R.string.notification_category_savings_goals
    "SCHEDULED_CHARGES" -> R.string.notification_category_scheduled_charges
    "SAT" -> R.string.notification_category_sat
    else -> null
}

@NexoraPreviews
@Composable
private fun PreferencesCardPreview() = PreviewSurface {
    PreferencesCard(
        listOf(NotificationPreference("CARDS", true, false), NotificationPreference("SAVINGS_GOALS", true, true)),
        pushAvailable = true,
        onChange = {},
    )
}
