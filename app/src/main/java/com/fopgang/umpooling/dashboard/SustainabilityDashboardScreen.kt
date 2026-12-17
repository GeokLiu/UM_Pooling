package com.fopgang.umpooling.dashboard

import android.util.Log
import com.fopgang.umpooling.BuildConfig

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.fopgang.umpooling.R
import com.fopgang.umpooling.ai.ImpactAnalyticsService
import com.fopgang.umpooling.ai.UserImpactStats
import com.fopgang.umpooling.booking.CAMPUS_ZONE
import com.fopgang.umpooling.data.repository.*
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.util.Locale
import com.fopgang.umpooling.ui.components.*
import com.fopgang.umpooling.ui.theme.*

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val DashboardFont = FontFamily(
    *listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold)
        .map { weight ->
            Font(R.font.plus_jakarta_sans, weight = weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
        }.toTypedArray()
)

@Composable
fun SustainabilityDashboardScreen(
    navigate: (String) -> Unit,
    owner: String? = null,
    demo: Boolean = false,
    staff: Boolean = false,
) {
    var monthly by rememberSaveable { mutableStateOf(false) }
    val impactRepo = remember { ImpactRepository() }
    val analyticsService = remember { ImpactAnalyticsService.instance }
    var today by remember { mutableStateOf(LocalDate.now(CAMPUS_ZONE)) }
    var stats by remember(owner) { mutableStateOf<PersonalImpact?>(null) }
    var personalReady by remember(owner) { mutableStateOf(false) }
    var credits by remember(owner) { mutableStateOf<List<ImpactCredit>?>(null) }
    var campus by remember(owner) { mutableStateOf<CampusImpactTotals?>(null) }
    var leaderboard by remember(owner) { mutableStateOf<List<CommunityImpactRow>?>(null) }
    var selectedStaffWeek by rememberSaveable(owner) { mutableStateOf(0) }
    var staffCells by remember(owner, staff, selectedStaffWeek) { mutableStateOf<List<StaffImpactCell>?>(null) }
    var staffFailed by remember(owner, staff, selectedStaffWeek) { mutableStateOf(false) }
    var failed by remember(owner) { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val weekStart = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val monthStart = today.withDayOfMonth(1)

    val reportWeek = weekStart.minusWeeks(selectedStaffWeek.toLong())
    LaunchedEffect(lifecycle, owner, staff, reportWeek, retry) {
        if (owner == null || !staff || demo) return@LaunchedEffect
        staffCells = null
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                impactRepo.staffCells(reportWeek)
                    .onSuccess { staffCells = it; staffFailed = false }
                    .onFailure { failure ->
                        staffFailed = true
                        logImpactFailure("staff_impact_dashboard", failure)
                    }
                delay(30_000)
            }
        }
    }

    LaunchedEffect(lifecycle, owner, demo, retry) {
        if (owner == null || demo) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val date = LocalDate.now(CAMPUS_ZONE)
                val week = date.minusDays((date.dayOfWeek.value - 1).toLong())
                if (date != today) {
                    credits = null
                    if (week != today.minusDays((today.dayOfWeek.value - 1).toLong())) {
                        leaderboard = null
                    }
                }
                today = date
                coroutineScope {
                    val personal = async { impactRepo.personal() }
                    val history = async { impactRepo.credits(owner, minOf(week, date.withDayOfMonth(1)), date) }
                    val campusTotal = async { impactRepo.campus() }
                    val cohorts = async { impactRepo.community() }
                    val results = listOf(
                        personal.await().onSuccess { stats = it; personalReady = true },
                        history.await().onSuccess { credits = it },
                        campusTotal.await().onSuccess { campus = it },
                        cohorts.await().onSuccess { leaderboard = it },
                    )
                    val sources = listOf("user_impact_stats", "trip_impact_credits",
                        "campus_impact_summary", "community_impact_leaderboards")
                    results.forEachIndexed { index, result ->
                        result.exceptionOrNull()?.let { logImpactFailure(sources[index], it) }
                    }
                    failed = results.any { it.isFailure }
                }
                delay(30_000)
            }
        }
    }

    val userStats = if (demo) analyticsService.getDemoUserImpactStats() else UserImpactStats(
        userId = owner.orEmpty(),
        totalTrips = stats?.totalTrips ?: 0,
        totalDistanceKm = stats?.distanceKm ?: 0.0,
        totalCo2SavedKg = stats?.co2Kg ?: 0.0,
    )
    val insight = remember(userStats) { analyticsService.generatePersonalInsights(userStats) }
    val datedCredits = credits.orEmpty().map { LocalDate.parse(it.day) to it.co2Kg }
    val weekly = datedCredits.filter { it.first >= weekStart }
    val monthlyCredits = datedCredits.filter { it.first >= monthStart }
    val weekDays = listOf(R.string.four_mon, R.string.four_tue, R.string.four_wed,
        R.string.four_thu, R.string.four_fri, R.string.four_sat, R.string.four_sun)
    val monthWeeks = listOf(R.string.four_week1, R.string.four_week2, R.string.four_week3,
        R.string.four_week4, R.string.impact_week5)
    val bars = if (demo) {
        analyticsService.getPersonalDailyBreakdown(monthly).zip(if (monthly) monthWeeks else weekDays) { bar, label ->
            ImpactBar(label, bar.co2Kg)
        }
    } else if (monthly) {
        monthWeeks.take((today.lengthOfMonth() + 6) / 7).mapIndexed { index, label ->
            ImpactBar(label, monthlyCredits.filter { (it.first.dayOfMonth - 1) / 7 == index }.sumOf { it.second }.toFloat())
        }
    } else {
        weekDays.mapIndexed { index, label ->
            ImpactBar(label, weekly.filter { it.first == weekStart.plusDays(index.toLong()) }.sumOf { it.second }.toFloat())
        }
    }
    val demoCampus = if (demo) analyticsService.getDemoCampusImpactSummary() else null
    val campusTotals = demoCampus?.let { CampusImpactTotals(it.totalSharedRides.toLong(), it.totalCo2SavedKg) } ?: campus
    val communityRows = if (demo) {
        (analyticsService.getFacultyLeaderboard() + analyticsService.getCollegeLeaderboard())
            .map { CommunityImpactRow(it.category, it.name, it.totalCo2SavedKg) }
    } else leaderboard
    val weekTrips = if (demo) userStats.totalTrips / 2 else credits?.let { weekly.size }
    val monthCo2 = if (demo) userStats.totalCo2SavedKg else credits?.let { monthlyCredits.sumOf { row -> row.second } }

    val dark = LocalBrandPalette.current.dark
    val base = MaterialTheme.typography
    fun androidx.compose.ui.text.TextStyle.dashboardStyle() = copy(fontFamily = DashboardFont)
    MaterialTheme(typography = base.copy(
        headlineMedium = base.headlineMedium.dashboardStyle().copy(fontSize = 24.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold),
        headlineLarge = base.headlineLarge.dashboardStyle().copy(fontWeight = FontWeight.ExtraBold),
        titleSmall = base.titleSmall.dashboardStyle().copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
        bodyMedium = base.bodyMedium.dashboardStyle(), bodySmall = base.bodySmall.dashboardStyle(),
        labelLarge = base.labelLarge.dashboardStyle().copy(fontWeight = FontWeight.Bold),
        labelMedium = base.labelMedium.dashboardStyle().copy(fontWeight = FontWeight.Bold),
        labelSmall = base.labelSmall.dashboardStyle().copy(fontWeight = FontWeight.Bold)
    )) {
    ProvideTextStyle(MaterialTheme.typography.bodyMedium.copy(fontFamily = DashboardFont)) {
    Column(Modifier.fillMaxSize().background(Color(0xFFFCEBE3).brandSurface).darkBrandBackdrop()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (demo || personalReady) {
                ImpactHero(tier = { navigate("tier") }, totalCo2 = userStats.totalCo2SavedKg, insight = insight)
            } else if (!failed) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            Column(Modifier.padding(horizontal = PoolDesign.ScreenPadding).padding(top = 12.dp, bottom = 20.dp + LocalCommuterNavigationPadding.current),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (failed || staffFailed) {
                    Text(stringResource(R.string.impact_load_error), color = MaterialTheme.colorScheme.error)
                    TextButton({ retry++ }) { Text(stringResource(R.string.impact_retry)) }
                }
                if (demo || credits != null) DashboardCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(if (monthly) R.string.four_monthly_overview else R.string.four_weekly_overview),
                                    style = MaterialTheme.typography.bodyMedium, color = PoolDesign.Secondary.brandInk)
                                Text(stringResource(R.string.four_co2_saved), style = MaterialTheme.typography.titleSmall, color = PoolDesign.Text.brandInk)
                            }
                            PeriodSelector(monthly) { monthly = it }
                        }
                        ImpactBarChart(bars, if (dark) Modifier.padding(top = 6.dp) else Modifier.heightIn(max = 120.dp))
                    }
                }
                DashboardPair(
                    first = { DashboardMetric(stringResource(R.string.four_shared_rides),
                        weekTrips?.toString() ?: "—", stringResource(R.string.four_this_week), it) },
                    second = { DashboardMetric(stringResource(R.string.four_this_month),
                        monthCo2?.let { String.format(Locale.getDefault(), "%.1f", it) } ?: "—",
                        stringResource(R.string.four_kg_co2), it, dark = true) }
                )
                campusTotals?.let { totals ->
                    DashboardCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(stringResource(R.string.four_campus_impact), style = MaterialTheme.typography.titleSmall)
                            DashboardPair(first = {
                                CampusMetric(String.format(Locale.getDefault(), "%.1f kg", totals.co2Kg),
                                    stringResource(R.string.four_saved_together), it)
                            }, second = {
                                CampusMetric(java.text.NumberFormat.getIntegerInstance().format(totals.trips),
                                    stringResource(R.string.four_shared_rides), it)
                            })
                        }
                    }
                }
                communityRows?.let { rows ->
                    DashboardCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            for ((type, heading) in listOf("faculty" to R.string.impact_faculty, "college" to R.string.impact_college)) {
                                Text(stringResource(heading), style = MaterialTheme.typography.titleSmall)
                                if (!demo) Text(stringResource(R.string.four_this_week), style = MaterialTheme.typography.labelSmall)
                                val top = rows.filter { it.groupType == type }.take(3)
                                if (top.isEmpty()) Text(stringResource(R.string.impact_no_cohorts))
                                top.forEachIndexed { index, row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("#${index + 1}", color = PoolDesign.Secondary.brandInk)
                                        Text(row.groupName, Modifier.weight(1f))
                                        Text(String.format(Locale.getDefault(), "%.2f kg", row.co2Kg),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (dark) MaterialTheme.colorScheme.primary else PoolDesign.Strong)
                                    }
                                }
                            }
                        }
                    }
                }
                if (staff) {
                    val cells = staffCells
                    DashboardCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.impact_staff), style = MaterialTheme.typography.titleSmall)
                            val dateLabel = java.time.format.DateTimeFormatter
                                .ofLocalizedDate(java.time.format.FormatStyle.MEDIUM).format(reportWeek)
                            Text(stringResource(R.string.impact_week_of, dateLabel))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton({ selectedStaffWeek++ }) { Text(stringResource(R.string.impact_previous_week)) }
                                TextButton({ selectedStaffWeek-- }, enabled = selectedStaffWeek > 0) {
                                    Text(stringResource(R.string.impact_next_week))
                                }
                            }
                            if (cells == null && !staffFailed) LinearProgressIndicator(Modifier.fillMaxWidth())
                            if (cells?.isEmpty() == true) Text(stringResource(R.string.impact_empty_staff))
                            for ((type, heading) in listOf("faculty" to R.string.impact_faculty, "college" to R.string.impact_college)) {
                                val group = cells.orEmpty().filter { it.groupType == type }
                                if (group.isNotEmpty()) Text(stringResource(heading), style = MaterialTheme.typography.labelLarge)
                                group.forEach { cell ->
                                    Text(stringResource(R.string.impact_staff_cell, cell.groupName, cell.users,
                                        cell.trips, cell.distanceKm, cell.co2Kg))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
    }
}

private fun logImpactFailure(source: String, failure: Throwable) {
    if (BuildConfig.DEBUG) {
        val code = Regex("\\bPGRST[0-9]{3}\\b|\\b(?:42P01|42703|42501|42883)\\b")
            .find(failure.message.orEmpty())?.value
        Log.w("ImpactDashboard", "$source: ${failure.javaClass.simpleName} ${code.orEmpty()}")
    }
}

@Composable
private fun ImpactHero(
    tier: () -> Unit,
    totalCo2: Double,
    insight: com.fopgang.umpooling.ai.PersonalInsight
) {
    val dark = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    val heroFill = if (dark) Modifier.drawWithCache {
        val glow = Brush.radialGradient(
            listOf(colors.primary.copy(alpha = .22f), Color.Transparent),
            center = Offset(0f, 0f),
            radius = (size.width * .9f).coerceAtLeast(1f)
        )
        val fade = Brush.verticalGradient(listOf(colors.surface, colors.background.copy(alpha = .12f)))
        onDrawBehind {
            drawRect(fade)
            drawRect(glow)
        }
    } else Modifier.background(Color(0xFFFF9E9C)).drawWithCache {
        val topCoral = Brush.radialGradient(
            listOf(Color(0xFFDD6952), Color.Transparent),
            center = Offset(size.width * .91f, size.height * .12f),
            radius = size.width * .63f
        )
        val lowerGlow = Brush.radialGradient(
            listOf(Color(0xFFB66D5B).copy(alpha = .8f), Color.Transparent),
            center = Offset(size.width * .15f, size.height * .94f),
            radius = size.width * .47f
        )
        val bottomPink = Brush.radialGradient(
            listOf(Color(0xFFFF8D8D), Color.Transparent),
            center = Offset(size.width * .91f, size.height),
            radius = size.width * .65f
        )
        onDrawBehind { drawRect(topCoral); drawRect(lowerGlow); drawRect(bottomPink) }
    }
    val foreground = if (dark) colors.onSurface else Color.White
    var showTip by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().then(heroFill).padding(horizontal = 24.dp).padding(top = 52.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.four_your_impact), Modifier.weight(1f), fontSize = 25.sp, fontFamily = DashboardFont, fontWeight = FontWeight.Bold, color = foreground)
        }
        HeroPair(first = { modifier ->
            val badge = if (dark) modifier.darkBrandGlass(CircleShape, highlighted = true)
            else modifier.sizeIn(maxWidth = 134.dp).aspectRatio(1f)
            Surface(badge, shape = CircleShape, color = if (dark) Color.Transparent else Color.White.copy(alpha = .18f),
                border = BorderStroke(1.dp, if (dark) colors.primary.copy(alpha = .65f) else Color.White.copy(alpha = .8f))) {
                Column(
                    Modifier.heightIn(min = if (dark) 134.dp else 0.dp).padding(horizontal = 14.dp, vertical = if (dark) 16.dp else 14.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.four_you_saved), color = foreground, style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center)
                    val co2Label = String.format(Locale.getDefault(), "%.1f", totalCo2)
                    Text(co2Label, fontFamily = DashboardFont, fontWeight = FontWeight.ExtraBold,
                        fontSize = 36.sp, lineHeight = 39.sp, color = if (dark) colors.primary else foreground, textAlign = TextAlign.Center)
                    Text(stringResource(R.string.impact_co2_total), color = foreground, style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center)
                }
            }
        }, second = { modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(if (dark) 8.dp else 0.dp)) {
                val shape = MaterialTheme.shapes.large
                Surface(Modifier.darkBrandGlass(shape), shape = shape,
                    color = if (dark) Color.Transparent else Color.White.copy(alpha = .18f),
                    border = if (dark) null else BorderStroke(1.dp, Color.White.copy(alpha = .6f))) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(insight.body, color = foreground, fontSize = 13.sp, lineHeight = 17.sp)
                        Text(insight.headline, color = if (dark) colors.primary else foreground, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                val actionInk = if (dark) colors.onPrimary else PoolDesign.Text.brandInk
                Surface(onClick = { if (dark) showTip = true else tier() }, shape = CircleShape,
                    modifier = Modifier.darkBrandAction(CircleShape),
                    color = if (dark) Color.Transparent else PoolDesign.Coral) {
                    Row(Modifier.fillMaxWidth().heightIn(min = if (dark) 48.dp else 36.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FeatureIcon(FeatureSymbol.Leaf, tint = actionInk)
                        Text(if (dark) stringResource(R.string.impact_explore_tips) else insight.lowCarbonTip,
                            Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                            color = actionInk, maxLines = if (dark) Int.MAX_VALUE else 1)
                        FeatureIcon(FeatureSymbol.Chevron, Modifier.size(16.dp), tint = actionInk)
                    }
                }
            }
        })
    }
    if (dark && showTip) {
        AlertDialog(
            onDismissRequest = { showTip = false },
            title = { Text(stringResource(R.string.impact_explore_tips)) },
            text = { Text(insight.lowCarbonTip) },
            confirmButton = {
                TextButton({ showTip = false; tier() }) { Text(stringResource(R.string.four_tier_title)) }
            },
            dismissButton = { TextButton({ showTip = false }) { Text(stringResource(R.string.close)) } },
            containerColor = colors.surface
        )
    }
}

@Composable
private fun CampusMetric(value: String, label: String, modifier: Modifier) {
    val dark = LocalBrandPalette.current.dark
    val shape = RoundedCornerShape(22.dp)
    Surface(modifier.darkBrandGlass(shape), shape = shape,
        color = if (dark) Color.Transparent else PoolDesign.BackgroundAlt.copy(alpha = .55f).brandSurface,
        border = if (dark) null else BorderStroke(1.dp, Color.White)) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = PoolDesign.Text.brandInk)
            Text(label, style = MaterialTheme.typography.bodySmall, color = PoolDesign.Secondary.brandInk)
        }
    }
}

@Composable
private fun PeriodSelector(monthly: Boolean, select: (Boolean) -> Unit) {
    val dark = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.darkBrandGlass(CircleShape), shape = CircleShape,
        color = if (dark) Color.Transparent else PoolDesign.Track.brandSurface) {
        Row(Modifier.selectableGroup().padding(4.dp)) {
            listOf(false to R.string.four_week_short, true to R.string.four_month_short).forEach { (value, label) ->
                val title = stringResource(if (value) R.string.four_month else R.string.four_week)
                val selected = monthly == value
                val treatment = if (selected) Modifier.darkBrandAction(CircleShape) else Modifier
                Surface(treatment, shape = CircleShape,
                    color = if (selected && !dark) PoolDesign.Strong else Color.Transparent) {
                    Box(Modifier.size(if (dark) 48.dp else 36.dp, if (dark) 48.dp else 28.dp)
                        .selectable(monthly == value, role = Role.RadioButton, onClick = { select(value) })
                        .semantics { contentDescription = title }, contentAlignment = Alignment.Center) {
                        Text(stringResource(label), color = if (selected && dark) colors.onPrimary else if (selected) Color.White else PoolDesign.Strong.brandInk, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Preview(name = "Impact", widthDp = 390, heightDp = 844)
@Preview(name = "Impact dark", widthDp = 390, heightDp = 844, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Impact dark compact Malay", widthDp = 320, heightDp = 844, fontScale = 1.4f, locale = "ms", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Impact compact large text", widthDp = 320, heightDp = 720, fontScale = 1.5f)
@Preview(name = "Impact wide", widthDp = 600, heightDp = 900)
@Composable
private fun ImpactPreview() { UMPoolingTheme { PeachBackground { SustainabilityDashboardScreen({}, demo = true) } } }

@Composable
private fun DashboardPair(modifier: Modifier = Modifier, first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        first(Modifier.weight(1f))
        second(Modifier.weight(1f))
    }
}

@Composable
private fun DashboardCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(30.dp)
    val dark = LocalBrandPalette.current.dark
    Surface(
        modifier.darkBrandGlass(shape, highlighted = true),
        shape = shape,
        color = if (dark) Color.Transparent else Color(0xFFFFFAF7).copy(alpha = .9f).brandSurface,
        border = if (dark) null else BorderStroke(1.dp, Color.White),
        shadowElevation = if (dark) 0.dp else 3.dp
    ) { Column(content = content) }
}

@Composable
private fun HeroPair(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    val dark = LocalBrandPalette.current.dark
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (dark && (this.maxWidth < 275.dp || fontScale > 1.25f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                first(Modifier.width(if (fontScale > 1.25f) 176.dp else 134.dp))
                second(Modifier.fillMaxWidth())
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                first(Modifier.width(134.dp))
                second(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DashboardMetric(label: String, value: String, unit: String, modifier: Modifier, dark: Boolean = false) {
    val night = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)
    val size = if (night) modifier.heightIn(min = 90.dp) else modifier.height(90.dp)
    Surface(size.darkBrandGlass(shape, highlighted = dark), shape = shape,
        color = if (night) Color.Transparent else if (dark) PoolDesign.Strong else Color(0xFFFFDFCF).brandSurface,
        border = if (night) null else BorderStroke(1.dp, Color.White.copy(alpha = .8f))) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (night) colors.onSurfaceVariant else if (dark) PoolDesign.BackgroundAlt else PoolDesign.Text.brandInk)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(value, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold, color = if (night) colors.primary else if (dark) Color.White else PoolDesign.Text.brandInk)
                Text(unit, Modifier.padding(bottom = 3.dp), fontSize = 13.sp, color = if (night) colors.onSurfaceVariant else if (dark) PoolDesign.BackgroundAlt else PoolDesign.Text.brandInk)
            }
        }
    }
}
