package com.nexora.android.ui.theme

/**
 * Tonos de la paleta de categorías (plan-rediseno-visual.md, sección 3). Los colores
 * concretos de cada modo viven en Color.kt; aquí solo se decide *cuál* le toca a quién.
 */
enum class CategoryHue { GREEN, RED, PINK, BLUE, ORANGE, VIOLET, TEAL, AMBER }

/** Degradados de tarjeta de crédito (misma sección del plan). */
enum class CardGradient { BLUE, VIOLET, GREEN, PINK, ORANGE, GRAPHITE }

/**
 * Tono de una categoría: el guardado si es una clave conocida de la paleta (nombre en
 * minúsculas, exacto, como en web), si no uno determinista por id. Hoy el API no
 * guarda color de categoría, así que en la práctica siempre decide el hash; el
 * parámetro queda listo para cuando lo haga, sin tocar las pantallas.
 */
fun categoryHueFor(id: String, saved: String? = null): CategoryHue = pickFor(id, saved, CategoryHue.entries)

/** Degradado de una tarjeta, con la misma regla que [categoryHueFor]. */
fun cardGradientFor(id: String, saved: String? = null): CardGradient = pickFor(id, saved, CardGradient.entries)

private const val FNV_OFFSET_BASIS = 0x811c9dc5.toInt()
private const val FNV_PRIME = 0x01000193
private const val UINT_MASK = 0xFFFFFFFFL

/**
 * FNV-1a de 32 bits sobre las unidades UTF-16 del texto, sin signo. Es el mismo
 * `stableHash` de nexora-web (src/theme/pickColor.ts): con él, la misma categoría o
 * tarjeta tiene el mismo color en ambas apps.
 */
fun stableHash(text: String): Long {
    var hash = FNV_OFFSET_BASIS
    for (unit in text) {
        hash = (hash xor unit.code) * FNV_PRIME
    }
    return hash.toLong() and UINT_MASK
}

private fun <T : Enum<T>> pickFor(id: String, saved: String?, palette: List<T>): T =
    palette.firstOrNull { it.name.lowercase() == saved }
        ?: palette[(stableHash(id) % palette.size).toInt()]
