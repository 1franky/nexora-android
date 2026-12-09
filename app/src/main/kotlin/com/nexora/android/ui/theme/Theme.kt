package com.nexora.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/**
 * Tokens del plan que no tienen un rol equivalente en Material 3, o que conviene
 * nombrar igual que en nexora-web (surfaceMuted, primarySoft…). Los que sí tienen
 * rol M3 se mapean además en el colorScheme de abajo, para que los componentes M3
 * sin estilo propio (diálogos, hojas, chips, pistas) ya salgan con el sistema nuevo.
 * `colorScheme.error` sigue reservado para errores de verdad; "es un gasto" es [expense].
 */
@Immutable
data class NexoraExtendedColors(
    val isDark: Boolean,
    val surfaceRaised: Color,
    val surfaceMuted: Color,
    val primarySoft: Color,
    val onPrimarySoft: Color,
    val textTertiary: Color,
    val income: Color,
    val expense: Color,
    val warning: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    /** Opacidad del color de la categoría sobre `surface` para el fondo tenue del cuadro de ícono. */
    val categorySoftAlpha: Float,
) {
    val heroGradient: Brush get() = Brush.linearGradient(listOf(heroGradientStart, heroGradientEnd))
}

private val LightExtended = NexoraExtendedColors(
    isDark = false,
    surfaceRaised = LightSurfaceRaised,
    surfaceMuted = LightSurfaceMuted,
    primarySoft = LightPrimarySoft,
    onPrimarySoft = LightOnPrimarySoft,
    textTertiary = LightTextTertiary,
    income = LightIncome,
    expense = LightExpense,
    warning = LightWarning,
    heroGradientStart = LightHeroGradientStart,
    heroGradientEnd = LightHeroGradientEnd,
    categorySoftAlpha = 0.12f,
)

private val DarkExtended = NexoraExtendedColors(
    isDark = true,
    surfaceRaised = DarkSurfaceRaised,
    surfaceMuted = DarkSurfaceMuted,
    primarySoft = DarkPrimarySoft,
    onPrimarySoft = DarkOnPrimarySoft,
    textTertiary = DarkTextTertiary,
    income = DarkIncome,
    expense = DarkExpense,
    warning = DarkWarning,
    heroGradientStart = DarkHeroGradientStart,
    heroGradientEnd = DarkHeroGradientEnd,
    categorySoftAlpha = 0.18f,
)

private val LocalNexoraExtendedColors = staticCompositionLocalOf { LightExtended }

/*
 * outline (M3) = borde de controles (OutlinedTextField) → textTertiary, que sí se ve
 * sobre blanco; outlineVariant (M3) = divisores y bordes decorativos → el token
 * `outline` del plan. surfaceContainer* se fijan todos: sin ellos M3 usa su paleta
 * base (tintes lilas) en hojas, diálogos, menús y date pickers.
 */
private val LightScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimarySoft,
    onPrimaryContainer = LightOnPrimarySoft,
    secondary = LightOnPrimarySoft,
    onSecondary = LightOnPrimary,
    secondaryContainer = LightPrimarySoft,
    onSecondaryContainer = LightOnPrimarySoft,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceMuted,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceRaised,
    surfaceContainerHighest = LightSurfaceMuted,
    outline = LightTextTertiary,
    outlineVariant = LightOutline,
    error = LightExpense,
    onError = LightOnPrimary,
)

private val DarkScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimarySoft,
    onPrimaryContainer = DarkOnPrimarySoft,
    secondary = DarkOnPrimarySoft,
    onSecondary = DarkBackground,
    secondaryContainer = DarkPrimarySoft,
    onSecondaryContainer = DarkOnPrimarySoft,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceMuted,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceRaised,
    surfaceContainerHighest = DarkSurfaceMuted,
    outline = DarkTextTertiary,
    outlineVariant = DarkOutline,
    error = DarkExpense,
    onError = DarkBackground,
)

/** Preferencia de tema del usuario (plan.md: claro/oscuro/sistema, persistida — ver ThemePreference.kt). */
enum class ThemeMode { LIGHT, DARK, SYSTEM }

@Composable
fun NexoraTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    CompositionLocalProvider(LocalNexoraExtendedColors provides if (useDark) DarkExtended else LightExtended) {
        MaterialTheme(
            colorScheme = if (useDark) DarkScheme else LightScheme,
            typography = NexoraTypography,
            shapes = NexoraShapes,
            content = content,
        )
    }
}

/** Acceso a los colores extendidos, al estilo de MaterialTheme.colorScheme: `NexoraExtendedTheme.colors.income`. */
object NexoraExtendedTheme {
    val colors: NexoraExtendedColors
        @Composable
        get() = LocalNexoraExtendedColors.current
}

/** Ícono y fondo tenue de una categoría en el modo actual. */
data class CategoryColors(val icon: Color, val soft: Color)

@Composable
fun categoryColors(hue: CategoryHue): CategoryColors {
    val extended = NexoraExtendedTheme.colors
    val icon = categoryIconColor(hue, extended.isDark)
    return CategoryColors(icon = icon, soft = icon.copy(alpha = extended.categorySoftAlpha).compositeOver(MaterialTheme.colorScheme.surface))
}

/** Degradado diagonal de una tarjeta de crédito. */
fun cardGradientBrush(gradient: CardGradient): Brush {
    val (start, end) = cardGradientColors(gradient)
    return Brush.linearGradient(listOf(start, end))
}
