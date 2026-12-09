package com.nexora.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.nexora.android.R
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** Opción de [SegmentedControl]: texto y, si se quiere, un ícono a la izquierda. */
data class Segment(val label: String, val icon: ImageVector? = null)

/**
 * Control segmentado en píldora sobre pista gris (Calendario / Día, Diario / Semanal /
 * Mensual): el segmento activo es una píldora `surface` elevada con texto violeta.
 */
@Composable
fun SegmentedControl(segments: List<Segment>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(NexoraShape.pill)
            .background(NexoraExtendedTheme.colors.surfaceMuted)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        segments.forEachIndexed { index, segment ->
            val selected = index == selectedIndex
            val contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            Row(
                modifier = Modifier
                    .weight(1f)
                    .then(if (selected) Modifier.nexoraElevation(NexoraShape.pill) else Modifier)
                    .clip(NexoraShape.pill)
                    .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (segment.icon != null) {
                    Icon(segment.icon, contentDescription = null, tint = contentColor, modifier = Modifier.padding(end = 6.dp).size(18.dp))
                }
                Text(segment.label, style = MaterialTheme.typography.labelLarge, color = contentColor)
            }
        }
    }
}

/** Filtros en píldora de selección única; el activo va relleno de violeta. Hace scroll si no caben. */
@Composable
fun FilterChips(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            Text(
                option,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(NexoraShape.pill)
                    .background(if (selected) MaterialTheme.colorScheme.primary else NexoraExtendedTheme.colors.surfaceMuted)
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(index) })
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

private val MexicanSpanish = Locale.forLanguageTag("es-MX")

/**
 * Selector de mes `‹  Diciembre 2026 ⌄  ›` con botones circulares grises. El título
 * abre un selector solo si se pasa [onTitleClick] (por eso la flecha es opcional).
 */
@Composable
fun MonthSwitcher(
    month: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    onTitleClick: (() -> Unit)? = null,
) {
    val monthName = month.month.getDisplayName(TextStyle.FULL_STANDALONE, MexicanSpanish).replaceFirstChar { it.titlecase(MexicanSpanish) }
    val title = buildAnnotatedString {
        append(monthName)
        withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(" ${month.year}") }
    }
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        MutedCircleButton(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(R.string.component_previous_month), onPrevious)
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(NexoraShape.pill)
                .then(if (onTitleClick != null) Modifier.clickable(onClickLabel = stringResource(R.string.component_choose_month), onClick = onTitleClick) else Modifier)
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (onTitleClick != null) {
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        MutedCircleButton(Icons.AutoMirrored.Outlined.KeyboardArrowRight, stringResource(R.string.component_next_month), onNext)
    }
}

/** Botón circular gris (surfaceMuted) — el de las flechas del selector de mes. */
@Composable
private fun MutedCircleButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(NexoraShape.pill)
            .background(NexoraExtendedTheme.colors.surfaceMuted)
            .clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = MaterialTheme.colorScheme.onSurface)
    }
}

@NexoraPreviews
@Composable
private fun ControlsPreview() = PreviewSurface {
    SegmentedControl(
        segments = listOf(Segment("Calendario", Icons.Outlined.CalendarMonth), Segment("Día", Icons.AutoMirrored.Outlined.List)),
        selectedIndex = 0,
        onSelect = {},
    )
    FilterChips(options = listOf("Todas", "Gastos", "Ingresos", "Transferencias"), selectedIndex = 1, onSelect = {}, modifier = Modifier.padding(top = 16.dp))
    AppCard(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        MonthSwitcher(month = YearMonth.of(2026, 12), onPrevious = {}, onNext = {}, onTitleClick = {})
    }
}
