package com.fopgang.umpooling.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fopgang.umpooling.R
import com.fopgang.umpooling.ui.components.*
import com.fopgang.umpooling.ui.theme.*

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val TierFont = FontFamily(*listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold).map {
    Font(R.font.plus_jakarta_sans, weight = it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
}.toTypedArray())

@Composable
fun GreenCommuterTierScreen(demo: Boolean = false, back: () -> Unit) {
    val impactRepo = remember { com.fopgang.umpooling.data.repository.ImpactRepository() }
    var result by remember { androidx.compose.runtime.mutableStateOf<Result<com.fopgang.umpooling.data.repository.PersonalImpact?>?>(null) }
    var retry by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(demo, retry) {
        if (!demo) result = impactRepo.personal()
    }

    val effectiveImpact = if (demo) {
        com.fopgang.umpooling.ai.ImpactAnalyticsService.instance.getDemoPersonalImpact()
    } else result?.getOrNull()
    val totalTrips = effectiveImpact?.totalTrips ?: 0
    val totalCo2 = effectiveImpact?.co2Kg ?: 0.0

    val earnedTier = androidx.compose.runtime.remember(totalTrips, totalCo2) {
        com.fopgang.umpooling.ai.Co2CalculationService.instance.computeGreenCommuterTier(totalTrips, totalCo2)
    }
    // Respect server rule: user holds highest tier where both thresholds are met, and it never downgrades
    val effectiveLevel = maxOf(effectiveImpact?.tierLevel ?: 0, earnedTier.level)
    val tier = remember(effectiveLevel, earnedTier) {
        if (effectiveLevel == earnedTier.level) earnedTier
        else com.fopgang.umpooling.ai.GreenCommuterTier.fromLevel(effectiveLevel)
    }
    val progress = androidx.compose.runtime.remember(totalTrips, totalCo2) {
        com.fopgang.umpooling.ai.Co2CalculationService.instance.computeTierProgress(totalTrips, totalCo2)
    }

    ProvideTextStyle(androidx.compose.ui.text.TextStyle(fontFamily = TierFont, color = PoolDesign.Text.brandInk)) {
        val dark = LocalBrandPalette.current.dark
        val colors = MaterialTheme.colorScheme
        Column(Modifier.fillMaxSize().background(Color(0xFFFFF2EA).brandSurface).darkBrandBackdrop().lightBrandGlow {
            val top = Brush.radialGradient(listOf(Color(0xFFF5C3B0), Color.Transparent), Offset.Zero, size.width * .65f)
            val right = Brush.radialGradient(listOf(Color(0xFFF5C7B7), Color.Transparent), Offset(size.width, size.height * .55f), size.width * .65f)
            val bottom = Brush.radialGradient(listOf(Color(0xFFFBD8C8), Color.Transparent), Offset(0f, size.height), size.width * .75f)
            onDrawBehind { drawRect(top); drawRect(right); drawRect(bottom) }
        }.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 52.dp, bottom = 40.dp)) {
            Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(Modifier.darkBrandGlass(CircleShape), shape = CircleShape,
                    color = if (dark) Color.Transparent else Color.White.copy(alpha = .55f).brandSurface,
                    border = if (dark) null else BorderStroke(1.dp, Color.White),
                    shadowElevation = if (dark) 0.dp else 3.dp) {
                    IconButton(back, Modifier.size(if (dark) 48.dp else 46.dp)) {
                        FeatureIcon(FeatureSymbol.Back, Modifier.size(20.dp), description = stringResource(R.string.back))
                    }
                }
                Text(stringResource(R.string.four_tier_title), fontSize = 21.sp, lineHeight = 26.sp,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = (-.6).sp)
            }
            Spacer(Modifier.height(15.dp))
            if (!demo && result?.isSuccess != true) {
                if (result == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                else {
                    Text(stringResource(R.string.impact_load_error), color = MaterialTheme.colorScheme.error)
                    TextButton({ retry++ }) { Text(stringResource(R.string.impact_retry)) }
                }
                return@Column
            }
            val heroShape = RoundedCornerShape(30.dp)
            Surface(Modifier.fillMaxWidth().darkBrandGlass(heroShape, highlighted = true), shape = heroShape,
                color = Color.Transparent,
                border = if (dark) null else BorderStroke(1.dp, Color(0xFF9E9791)),
                shadowElevation = if (dark) 0.dp else 16.dp) {
                val fill = if (dark) Modifier else Modifier.background(
                    Brush.linearGradient(listOf(Color(0xFF62544D), Color(0xFF352F2C)))
                )
                Column(fill.padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(stringResource(R.string.four_your_tier), fontSize = 13.sp, lineHeight = 18.sp, color = Color(0xFFE8C4B5), fontWeight = FontWeight.SemiBold)
                            Text(tier.badgeName, fontSize = 28.sp, lineHeight = 34.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        }
                        SeedlingIllustration(Modifier.size(55.dp))
                        Spacer(Modifier.weight(1f))
                        Surface(shape = CircleShape, color = Color(0xFFF9C3AC)) {
                            Text(stringResource(R.string.four_tier_level_format, tier.level), Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        val nextLabel = progress.nextTier?.let {
                            stringResource(R.string.four_tier_next_format, it.badgeName)
                        } ?: stringResource(R.string.four_tier_max_achieved)
                        Text(nextLabel, fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        val pctLabel = "${(progress.progressFraction * 100).toInt()}%"
                        Text(pctLabel, fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Spacer(Modifier.height(6.dp))
                    GradientProgress(progress.progressFraction, stringResource(R.string.four_tier_progress_label), dark = true)
                }
            }
            Spacer(Modifier.height(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                val names = listOf(R.string.four_seedling, R.string.four_sprout, R.string.four_sapling, R.string.four_tree, R.string.four_forest)
                val thresholds = listOf(R.string.four_threshold1, R.string.four_threshold2, R.string.four_threshold3, R.string.four_threshold4, R.string.four_threshold5)
                val currentLevel = tier.level
                names.forEachIndexed { index, name ->
                    val isCurrent = (index + 1) == currentLevel
                    val isUnlocked = (index + 1) <= currentLevel
                    val isLocked = !isUnlocked
                    val shape = RoundedCornerShape(27.dp)
                    Surface(Modifier.fillMaxWidth().darkBrandGlass(shape, highlighted = isCurrent), shape = shape,
                        color = when {
                            dark -> Color.Transparent
                            isCurrent -> Color(0xFFFFEBE3).brandSurface
                            isUnlocked -> Color(0xFFFFF8F5).brandSurface
                            else -> Color(0xFFFDF1EB).brandSurface
                        },
                        border = if (dark) null else BorderStroke(if (isCurrent) 1.5.dp else 1.dp,
                            if (isCurrent) Color(0xFFF3AC95) else Color(0xFFF3D7CC)),
                        shadowElevation = if (dark) 0.dp else 3.dp) {
                        Row(Modifier.heightIn(min = 63.dp).padding(horizontal = 17.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(38.dp).background(
                                when {
                                    dark && isCurrent -> colors.primary
                                    dark -> colors.surfaceVariant
                                    isCurrent -> Color(0xFFF4A38A)
                                    isUnlocked -> PoolDesign.Strong
                                    else -> Color(0xFFF4E5DD)
                                }, CircleShape),
                                contentAlignment = Alignment.Center) {
                                Text((index + 1).toString(), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold,
                                    color = when {
                                        dark && isCurrent -> colors.onPrimary
                                        dark -> colors.onSurfaceVariant
                                        index == 0 -> Color.White
                                        isLocked -> Color(0xFF91817A)
                                        else -> PoolDesign.Text
                                    })
                            }
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(name), fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold,
                                    color = if (isLocked) Color(0xFF544F4C).brandInk else PoolDesign.Text.brandInk, letterSpacing = (-.4).sp)
                                Text(stringResource(thresholds[index]), fontSize = 13.sp, lineHeight = 16.sp,
                                    fontWeight = FontWeight.SemiBold, color = if (isLocked) Color(0xFF93837A).brandInk else PoolDesign.Secondary.brandInk)
                            }
                            if (isCurrent) Surface(shape = CircleShape, color = PoolDesign.Strong) {
                                Text(stringResource(R.string.four_you_here), Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            } else FeatureIcon(if (isLocked) FeatureSymbol.Lock else FeatureSymbol.Check, Modifier.size(16.dp),
                                description = stringResource(if (isLocked) R.string.four_locked else R.string.four_achieved),
                                tint = if (dark) colors.onSurfaceVariant else if (isLocked) Color(0xFF544F4C) else PoolDesign.Strong)
                        }
                    }
                }
            }
            Spacer(Modifier.height(36.dp))
            Text(stringResource(R.string.four_tier_note), Modifier.padding(horizontal = 4.dp),
                fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = PoolDesign.Secondary.brandInk)
        }
    }
}

@Preview(name = "Tier", widthDp = 390, heightDp = 844)
@Preview(name = "Tier dark", widthDp = 390, heightDp = 844, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Tier compact large text", widthDp = 320, heightDp = 720, fontScale = 1.5f)
@Preview(name = "Tier wide", widthDp = 600, heightDp = 900)
@Composable
private fun TierPreview() { UMPoolingTheme { GreenCommuterTierScreen(demo = true) {} } }
