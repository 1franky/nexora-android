package com.nexora.android.ui.theme

/**
 * Tonos de la paleta de categorías (plan-rediseno-visual.md, sección 3). Los colores
 * concretos de cada modo viven en Color.kt; aquí solo se decide *cuál* le toca a quién.
 */
enum class CategoryHue { GREEN, RED, PINK, BLUE, ORANGE, VIOLET, TEAL, AMBER }

/** Degradados de tarjeta de crédito (misma sección del plan). */
enum class CardGradient { BLUE, VIOLET, GREEN, PINK, ORANGE, GRAPHITE }

/**
 * Tono de una categoría: el guardado si existe y se reconoce (nombre del tono, sin
 * importar mayúsculas), si no uno determinista por id. Hoy el API no guarda color de
 * categoría, así que en la práctica siempre decide el hash; el parámetro queda listo
 * para cuando lo haga, sin tocar las pantallas.
 */
fun categoryHueFor(id: String, saved: String? = null): CategoryHue = pickFor(id, saved, CategoryHue.entries)

/** Degradado de una tarjeta, con la misma regla que [categoryHueFor]. */
fun cardGradientFor(id: String, saved: String? = null): CardGradient = pickFor(id, saved, CardGradient.entries)

/**
 * Hash de String de Java (h = 31*h + charCode, entero de 32 bits) módulo el tamaño de
 * la paleta con floorMod — elegido por ser trivial de reproducir en nexora-web
 * (`(h * 31 + c) | 0`) y así darle el mismo color a la misma categoría en ambas apps.
 */
private fun <T : Enum<T>> pickFor(id: String, saved: String?, palette: List<T>): T =
    palette.firstOrNull { it.name.equals(saved?.trim(), ignoreCase = true) }
        ?: palette[Math.floorMod(id.hashCode(), palette.size)]
