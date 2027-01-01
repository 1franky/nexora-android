package com.nexora.android.data.notification

import com.nexora.android.data.push.PushContent
import com.nexora.android.ui.settings.categoryLabel
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Compatibilidad con el contrato B17 (nexora-api) y lectura de los push. */
class NotificationPreferencesTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `una categoria nueva del backend se lee pero no tiene nombre`() {
        val raw = """{"preferences":[{"category":"CARDS","pushEnabled":true,"emailEnabled":false},
            {"category":"FUTURA","pushEnabled":true,"emailEnabled":true}],"pushDeviceCount":1}"""
        val parsed = json.decodeFromString<NotificationPreferences>(raw).preferences
        assertEquals(NotificationPreference("CARDS", pushEnabled = true, emailEnabled = false), parsed[0])
        assertNotNull(categoryLabel(parsed[0].category))
        assertNull(categoryLabel(parsed[1].category))
    }

    @Test
    fun `cambiar una categoria no toca las demas`() {
        val cards = NotificationPreference("CARDS", pushEnabled = true, emailEnabled = false)
        val sat = NotificationPreference("SAT", pushEnabled = true, emailEnabled = false)
        val changed = sat.copy(emailEnabled = true)
        assertEquals(listOf(cards, changed), listOf(cards, sat).replacing(changed))
    }

    @Test
    fun `un push incompleto se ignora`() {
        val data = mapOf("notificationId" to "n1", "type" to "SAVINGS_CONTRIBUTION_DUE", "title" to "Aportación", "message" to "Es hoy.")
        assertEquals(PushContent("n1", "Aportación", "Es hoy."), PushContent.from(data))
        assertNull(PushContent.from(data - "message"))
    }
}
