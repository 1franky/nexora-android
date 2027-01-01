package com.nexora.android.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexora.android.data.common.ApiException
import com.nexora.android.data.notification.NotificationPreference
import com.nexora.android.data.notification.NotificationRepository
import com.nexora.android.data.notification.replacing
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class NotificationSettingsViewModel(private val notificationRepository: NotificationRepository) : ViewModel() {

    /** null mientras carga o si no se pudo cargar (ver [error]). */
    var preferences by mutableStateOf<List<NotificationPreference>?>(null)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    /** Un cambio a la vez: cada petición manda los dos canales de la categoría y el orden importa. */
    private val saving = Mutex()

    fun load(fallbackError: String) {
        viewModelScope.launch {
            error = null
            try {
                preferences = notificationRepository.preferences(fallbackError)
            } catch (e: ApiException) {
                error = e.message
            }
        }
    }

    /** Optimista: el interruptor cambia al tocarlo y, si no se pudo guardar, vuelve a lo que tiene el backend. */
    fun change(changed: NotificationPreference, fallbackError: String) {
        preferences = preferences?.replacing(changed)
        viewModelScope.launch {
            saving.withLock {
                error = null
                try {
                    notificationRepository.updatePreference(changed, fallbackError)
                } catch (e: ApiException) {
                    error = e.message
                    runCatching { notificationRepository.preferences(fallbackError) }.onSuccess { preferences = it }
                }
            }
        }
    }
}
