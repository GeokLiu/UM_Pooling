package com.fopgang.umpooling.ui.components

import com.fopgang.umpooling.ui.theme.darkBrandGlass
import androidx.compose.ui.graphics.Brush
import com.fopgang.umpooling.ui.theme.LocalBrandPalette
import com.fopgang.umpooling.ui.theme.brandInk

import androidx.annotation.DrawableRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fopgang.umpooling.R
import com.fopgang.umpooling.ui.theme.UMPoolingTheme

internal val LocalCommuterNavigationPadding = compositionLocalOf { 0.dp }

internal enum class CommuterTab(val route: String, val label: Int, @param:DrawableRes val icon: Int) {
    Home("home", R.string.home, R.drawable.nav_home_outline),
    Trips("my_trips", R.string.trips, R.drawable.home_frame12),
    Notifications("notifications", R.string.notifications, R.drawable.home_frame13),
    Profile("profile", R.string.profile, R.drawable.home_frame14),
}

@OptIn(ExperimentalTextApi::class)
private val NavigationBold = FontFamily(
    Font(R.font.plus_jakarta_sans, weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.Bold.weight)))
)

private val NavInk = Color(0xFF473544)
private val MinimumTarget = 48.dp
private val ItemGap = 2.dp
private val StackedLabelSpace = 8.dp
private val InlineLabelSpace = 38.dp

@Composable
internal fun CommuterNavigation(
    selected: CommuterTab?,
    navigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val normalStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = if (selected == null) 11.sp else 12.sp, lineHeight = 15.sp,
        fontWeight = FontWeight.Medium, letterSpacing = 0.sp)
    val selectedStyle = normalStyle.copy(fontFamily = NavigationBold, fontSize = 13.sp,
        lineHeight = 16.sp, fontWeight = FontWeight.Bold)
    val tabs = CommuterTab.entries
    val labels = tabs.map { stringResource(it.label) }
    val alerts = stringResource(R.string.nav_alerts)
    val textWidths = tabs.mapIndexed { index, tab ->
        with(density) { measurer.measure(labels[index], if (tab == selected) selectedStyle else normalStyle).size.width.toDp() }
    }

    val shape = RoundedCornerShape(26.dp)
    Surface(modifier.fillMaxWidth().darkBrandGlass(shape), shape = shape,
        color = if (LocalBrandPalette.current.dark) Color.Transparent else Color.White) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp)) {
            val availableWidth = this.maxWidth
            val micSize = 52.dp
            val minimumWidth = MinimumTarget * tabs.size + micSize + ItemGap * tabs.size
            val rowWidth = availableWidth.coerceAtLeast(minimumWidth)
            val tabSpace = rowWidth - micSize - ItemGap * tabs.size
            val inlineWidths = tabs.mapIndexed { index, tab ->
                (textWidths[index] + if (tab == selected) InlineLabelSpace else StackedLabelSpace)
                    .coerceAtLeast(MinimumTarget)
            }
            val stackedWidths = textWidths.map { (it + StackedLabelSpace).coerceAtLeast(MinimumTarget) }
            val inline = inlineWidths.sumOf { it.value.toDouble() } <= tabSpace.value
            val stacked = stackedWidths.sumOf { it.value.toDouble() } <= tabSpace.value
            val slotWidth = (rowWidth - ItemGap * tabs.size) / (tabs.size + 1)
            val evenSpacing = selected == null && slotWidth >= micSize &&
                textWidths.all { it + 4.dp <= slotWidth }

            Box(Modifier.then(if (rowWidth > availableWidth) Modifier.horizontalScroll(rememberScrollState()) else Modifier)) {
                Row(Modifier.width(rowWidth).heightIn(min = micSize).selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(ItemGap), verticalAlignment = Alignment.CenterVertically) {
                    if (evenSpacing) {
                        tabs.forEachIndexed { index, tab ->
                            if (tab == CommuterTab.Notifications) {
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    VoiceNavigationButton(micSize, navigate)
                                }
                            }
                            val label = labels[index]
                            CommuterNavigationItem(tab, label, label, selected = false, horizontal = false,
                                style = normalStyle, onClick = { navigate(tab.route) },
                                modifier = Modifier.weight(1f), horizontalPadding = 2.dp)
                        }
                    } else if (inline || stacked) {
                        val preferred = if (inline) inlineWidths else stackedWidths
                        val sideWidths = preferred.chunked(2).map { side -> side.sumOf { it.value.toDouble() }.toFloat() }
                        val balanceSides = selected == null && sideWidths.all { it <= tabSpace.value / 2 }
                        val spare = (tabSpace.value - sideWidths.sum()) / tabs.size
                        tabs.forEachIndexed { index, tab ->
                            if (tab == CommuterTab.Notifications) VoiceNavigationButton(micSize, navigate)
                            CommuterNavigationItem(tab, labels[index], labels[index], tab == selected,
                                horizontal = inline && tab == selected,
                                style = if (tab == selected) selectedStyle else normalStyle,
                                onClick = { navigate(tab.route) },
                                modifier = Modifier.weight(preferred[index].value + if (balanceSides) {
                                    (tabSpace.value / 2 - sideWidths[index / 2]) / 2
                                } else spare))
                        }
                    } else {
                        // Give large text a wider column on each side of the voice action.
                        val columnWidth = (rowWidth - micSize - ItemGap * 2) / 2
                        tabs.chunked(2).forEachIndexed { groupIndex, group ->
                            if (groupIndex > 0) VoiceNavigationButton(micSize, navigate)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ItemGap)) {
                                group.forEach { tab ->
                                    val index = tab.ordinal
                                    val active = tab == selected
                                    val style = if (active) selectedStyle.copy(fontSize = 11.sp, lineHeight = 14.sp)
                                        else normalStyle.copy(fontSize = 11.sp, lineHeight = 14.sp)
                                    val label = labels[index]
                                    val fullWidth = with(density) { measurer.measure(label, style).size.width.toDp() }
                                    val useShortLabel = selected != null && tab == CommuterTab.Notifications &&
                                        fullWidth + StackedLabelSpace > columnWidth
                                    val display = if (useShortLabel) alerts else label
                                    val textWidth = if (useShortLabel) {
                                        with(density) { measurer.measure(display, style).size.width.toDp() }
                                    } else fullWidth
                                    CommuterNavigationItem(tab, label, display, active,
                                        horizontal = textWidth + InlineLabelSpace <= columnWidth,
                                        style = style, onClick = { navigate(tab.route) },
                                        modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceNavigationButton(size: Dp, navigate: (String) -> Unit) {
    val dark = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    val halo = if (dark) Modifier.drawWithCache {
        val fill = Brush.radialGradient(
            .15f to colors.surface,
            .67f to colors.surfaceVariant,
            1f to colors.primary,
            radius = (this.size.minDimension / 2).coerceAtLeast(1f),
        )
        onDrawBehind { drawCircle(fill) }
    } else Modifier
    FilledIconButton(onClick = { navigate("voice") },
        modifier = Modifier.size(size).then(halo),
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = if (dark) Color.Transparent else Color.Black,
            contentColor = Color.White),
        shape = CircleShape) {
        Icon(painterResource(R.drawable.home_group), stringResource(R.string.voice_request),
            Modifier.size(24.dp, 30.dp))
    }
}

@Composable
private fun CommuterNavigationItem(
    tab: CommuterTab,
    label: String,
    displayLabel: String,
    selected: Boolean,
    horizontal: Boolean,
    style: TextStyle,
    onClick: () -> Unit,
    modifier: Modifier,
    horizontalPadding: Dp = 4.dp,
) {
    val dark = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    val blush = if (dark) Brush.linearGradient(listOf(
        androidx.compose.ui.graphics.lerp(colors.surfaceVariant, colors.primary, .32f),
        colors.surfaceVariant,
    )) else androidx.compose.ui.graphics.SolidColor(Color(0xFFFAD9D3))
    val itemModifier = modifier.heightIn(min = MinimumTarget)
        .then(if (selected) Modifier.clip(CircleShape).drawBehind {
            val inset = if (horizontal) 5.dp.toPx() else 2.dp.toPx()
            val pillHeight = (size.height - 2 * inset).coerceAtLeast(0f)
            drawRoundRect(
                brush = blush,
                topLeft = Offset(0f, inset),
                size = Size(size.width, pillHeight),
                cornerRadius = CornerRadius(pillHeight / 2),
            )
        } else Modifier)
        .selectable(selected = selected, role = Role.Tab, onClick = onClick)
        .semantics { contentDescription = label }
        .padding(horizontal = horizontalPadding, vertical = 3.dp)

    val icon: @Composable () -> Unit = {
        Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
            // The legacy PNGs have transparent margins. The Home vector fills its viewport.
            Icon(painterResource(tab.icon), contentDescription = null,
                Modifier.size(if (tab == CommuterTab.Home) 16.dp else 22.dp), tint = NavInk.brandInk)
        }
    }
    val text: @Composable () -> Unit = {
        Text(displayLabel, Modifier.clearAndSetSemantics {}, color = NavInk.brandInk, style = style,
            textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

    if (horizontal) {
        Row(itemModifier, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically) {
            icon()
            text()
        }
    } else {
        Column(itemModifier, horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
            icon()
            text()
        }
    }
}

@Preview(name = "Notifications · English", widthDp = 390)
@Preview(name = "Notifications · English · 200% text", widthDp = 320, fontScale = 2f)
@Preview(name = "Notifications · Malay · 200% text", widthDp = 320, fontScale = 2f, locale = "ms")
@Preview(name = "Notifications dark", widthDp = 390, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NotificationsNavigationPreview() {
    UMPoolingTheme { CommuterNavigation(CommuterTab.Notifications, {}, Modifier.padding(8.dp)) }
}

@Preview(name = "Dashboard · no selected tab", widthDp = 390)
@Composable
private fun DashboardNavigationPreview() {
    UMPoolingTheme { CommuterNavigation(null, {}, Modifier.padding(8.dp)) }
}
