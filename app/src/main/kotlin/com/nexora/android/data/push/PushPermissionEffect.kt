package com.nexora.android.data.push

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit

/**
 * Pide el permiso de notificaciones una sola vez, ya con sesión y la app desbloqueada. Si el
 * usuario dice que no, puede cambiarlo desde Ajustes › Avisos.
 */
@Composable
fun PushPermissionEffect(pushManager: PushManager) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@LaunchedEffect
        if (!pushManager.isAvailable || canPostNotifications(context)) return@LaunchedEffect
        val prefs = context.getSharedPreferences("nexora_push", Context.MODE_PRIVATE)
        if (prefs.getBoolean("permission_asked", false)) return@LaunchedEffect
        prefs.edit { putBoolean("permission_asked", true) }
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
