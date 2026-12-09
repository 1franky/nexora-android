package com.nexora.android.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Tokens del rediseño visual (plan-rediseno-visual.md, sección 3) — única fuente de
 * color de la app. Mismos nombres que `src/theme/tokens.ts` en nexora-web; el oscuro
 * se deriva del claro con el mismo acento violeta. Ajustes de contraste aprobados
 * sobre la tabla del plan (ver ContrastTest): hero claro, degradado violeta y
 * primary/onPrimary oscuro (violeta claro con texto oscuro).
 */

// --- Claro ---
val LightBackground = Color(0xFFF3F4F8)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceRaised = Color(0xFFFFFFFF)
val LightSurfaceMuted = Color(0xFFECEEF3)
val LightOutline = Color(0xFFE6E8EF)
val LightPrimary = Color(0xFF6C4BF4)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimarySoft = Color(0xFFEDE9FE)
val LightOnPrimarySoft = Color(0xFF5B3BE0)
val LightTextPrimary = Color(0xFF14151A)
val LightTextSecondary = Color(0xFF6B7080)
val LightTextTertiary = Color(0xFF9AA0AE)
/** Borde de campos de formulario (M3 `outline`): ≥ 3:1 contra surface, a diferencia de `outline` del plan. */
val LightFieldOutline = Color(0xFF8A90A0)
val LightIncome = Color(0xFF16A34A)
val LightExpense = Color(0xFFDC2626)
val LightWarning = Color(0xFFF59E0B)
val LightHeroGradientStart = Color(0xFF7857FA)
val LightHeroGradientEnd = Color(0xFF5B3FD9)

// --- Oscuro ---
val DarkBackground = Color(0xFF0E0F14)
val DarkSurface = Color(0xFF181A22)
val DarkSurfaceRaised = Color(0xFF20232D)
val DarkSurfaceMuted = Color(0xFF262A36)
val DarkOutline = Color(0xFF2C303C)
val DarkPrimary = Color(0xFFA48BFF)
val DarkOnPrimary = Color(0xFF14151A)
val DarkPrimarySoft = Color(0xFF2A2350)
val DarkOnPrimarySoft = Color(0xFFC9BBFF)
val DarkTextPrimary = Color(0xFFF2F3F7)
val DarkTextSecondary = Color(0xFFA0A5B4)
val DarkTextTertiary = Color(0xFF6E7383)
val DarkFieldOutline = Color(0xFF6E7383)
val DarkIncome = Color(0xFF34D399)
val DarkExpense = Color(0xFFF87171)
val DarkWarning = Color(0xFFFBBF24)
val DarkHeroGradientStart = Color(0xFF6A4FE0)
val DarkHeroGradientEnd = Color(0xFF3F2BA8)

/**
 * Color de ícono de cada tono de categoría; el fondo tenue se compone encima de
 * `surface` con [NexoraExtendedColors.categorySoftAlpha] (≈18 % en oscuro, como
 * pide el plan). En oscuro se usan las variantes claras (400) para que el ícono
 * se lea sobre el fondo oscuro.
 */
internal fun categoryIconColor(hue: CategoryHue, dark: Boolean): Color = when (hue) {
    CategoryHue.GREEN -> if (dark) Color(0xFF34D399) else Color(0xFF16A34A)
    CategoryHue.RED -> if (dark) Color(0xFFF87171) else Color(0xFFDC2626)
    CategoryHue.PINK -> if (dark) Color(0xFFF472B6) else Color(0xFFDB2777)
    CategoryHue.BLUE -> if (dark) Color(0xFF60A5FA) else Color(0xFF2563EB)
    CategoryHue.ORANGE -> if (dark) Color(0xFFFB923C) else Color(0xFFEA580C)
    CategoryHue.VIOLET -> if (dark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
    CategoryHue.TEAL -> if (dark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
    CategoryHue.AMBER -> if (dark) Color(0xFFFBBF24) else Color(0xFFD97706)
}

/**
 * Degradado (inicio → fin) de cada tarjeta. Igual en ambos modos: es una tarjeta
 * "física" con texto blanco encima. Azul es el del plan y violeta su inicio ajustado a 4.5:1; el resto se
 * eligió con el tono claro ≥ 4.5:1 contra blanco.
 */
internal fun cardGradientColors(gradient: CardGradient): Pair<Color, Color> = when (gradient) {
    CardGradient.BLUE -> Color(0xFF3B6FE0) to Color(0xFF1E3FA8)
    CardGradient.VIOLET -> Color(0xFF8452F5) to Color(0xFF6D28D9)
    CardGradient.GREEN -> Color(0xFF047857) to Color(0xFF064E3B)
    CardGradient.PINK -> Color(0xFFDB2777) to Color(0xFF9D174D)
    CardGradient.ORANGE -> Color(0xFFC2410C) to Color(0xFF7C2D12)
    CardGradient.GRAPHITE -> Color(0xFF4B5563) to Color(0xFF1F2937)
}
