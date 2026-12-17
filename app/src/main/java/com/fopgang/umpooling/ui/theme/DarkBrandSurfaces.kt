package com.fopgang.umpooling.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

@Composable
internal fun Modifier.darkBrandBackdrop(): Modifier {
    if (!LocalBrandPalette.current.dark) return this
    val colors = MaterialTheme.colorScheme
    return drawWithCache {
        val span = size.maxDimension.coerceAtLeast(1f)
        val upper = Brush.radialGradient(
            listOf(colors.secondary.copy(alpha = .23f), Color.Transparent),
            Offset(size.width * .27f, size.height * .12f), radius = span * .39f,
        )
        val side = Brush.radialGradient(
            listOf(colors.primary.copy(alpha = .39f), Color.Transparent),
            Offset(size.width * 1.03f, size.height * .41f), radius = span * .40f,
        )
        val lower = Brush.radialGradient(
            listOf(colors.tertiary.copy(alpha = .20f), Color.Transparent),
            Offset(size.width * .15f, size.height * .85f), radius = span * .37f,
        )
        val shade = Brush.verticalGradient(
            0f to colors.background.copy(alpha = .55f),
            .25f to Color.Transparent,
            .75f to Color.Transparent,
            1f to colors.background.copy(alpha = .45f),
        )
        onDrawBehind {
            drawRect(colors.background)
            drawRect(upper)
            drawRect(side)
            drawRect(lower)
            drawRect(shade)
        }
    }
}

@Composable
internal fun Modifier.darkBrandGlass(shape: Shape, highlighted: Boolean = false, outlined: Boolean = true): Modifier {
    if (!LocalBrandPalette.current.dark) return this
    val colors = MaterialTheme.colorScheme
    val warmth = if (highlighted) .23f else .14f
    val fill = background(
        Brush.linearGradient(listOf(
            lerp(colors.surfaceVariant, colors.onSurface, warmth).copy(alpha = .84f),
            colors.surface.copy(alpha = .86f),
            lerp(colors.surfaceVariant, colors.primary, warmth).copy(alpha = .82f),
        )),
        shape,
    )
    if (!outlined) return fill
    return fill.border(
        if (highlighted) 1.25.dp else 1.dp,
        Brush.linearGradient(listOf(
            colors.onSurface.copy(alpha = if (highlighted) .82f else .42f),
            colors.outline.copy(alpha = if (highlighted) .48f else .32f),
            colors.primary.copy(alpha = if (highlighted) .82f else .46f),
        )),
        shape,
    )
}

@Composable
internal fun Modifier.darkBrandAction(shape: Shape): Modifier {
    if (!LocalBrandPalette.current.dark) return this
    val colors = MaterialTheme.colorScheme
    return background(
        Brush.linearGradient(listOf(colors.tertiary, colors.primary, colors.secondary)),
        shape,
    ).border(
        1.dp,
        Brush.linearGradient(listOf(colors.onSurface.copy(alpha = .84f), colors.primary, colors.tertiary)),
        shape,
    )
}
