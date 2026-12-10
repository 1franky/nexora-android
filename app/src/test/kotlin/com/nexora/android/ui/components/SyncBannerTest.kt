package com.nexora.android.ui.components

import com.nexora.android.data.offline.PendingOperationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SyncBannerTest {

    private val failed = PendingOperationStatus.FAILED.name
    private val pending = PendingOperationStatus.PENDING.name

    @Test
    fun `sin conexion manda sobre todo lo demas`() {
        assertEquals(SyncBanner.Offline, syncBanner(isOnline = false, statuses = listOf(failed, pending)))
        assertEquals(SyncBanner.Offline, syncBanner(isOnline = false, statuses = emptyList()))
    }

    @Test
    fun `con conexion, las fallidas van antes que las pendientes`() {
        assertEquals(SyncBanner.Failed(2), syncBanner(true, listOf(failed, pending, failed)))
        assertEquals(SyncBanner.Failed(1), syncBanner(true, listOf(failed)))
    }

    @Test
    fun `pendientes son las que no fallaron`() {
        assertEquals(SyncBanner.Pending(2), syncBanner(true, listOf(pending, pending)))
        assertEquals(SyncBanner.Pending(1), syncBanner(true, listOf(pending)))
    }

    @Test
    fun `con conexion y nada en cola no hay banner`() {
        assertNull(syncBanner(true, emptyList()))
    }
}
