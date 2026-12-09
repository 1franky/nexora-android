package com.nexora.android.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Formas del plan (sección 3): input y cuadro de ícono 14, tarjeta 20, botones y chips
 * en píldora. extraSmall = 14 porque es la forma que usa OutlinedTextField; los botones
 * M3 ya son píldora por defecto.
 */
val NexoraShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Nombres del plan para usarlos fuera de los componentes M3. */
object NexoraShape {
    val card = RoundedCornerShape(20.dp)
    val iconTile = RoundedCornerShape(14.dp)
    val pill = CircleShape
}
