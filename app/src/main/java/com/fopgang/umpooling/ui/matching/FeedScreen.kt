package com.fopgang.umpooling.ui.matching

import com.fopgang.umpooling.ui.theme.LocalBrandPalette
import com.fopgang.umpooling.ui.theme.darkBrandBackdrop
import com.fopgang.umpooling.ui.theme.darkBrandGlass
import com.fopgang.umpooling.ui.theme.darkBrandAction

import com.fopgang.umpooling.ui.theme.brandSurface
import com.fopgang.umpooling.ui.theme.brandInk
import com.fopgang.umpooling.ui.theme.lightBrandGlow

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fopgang.umpooling.R
import com.fopgang.umpooling.booking.Glass
import com.fopgang.umpooling.booking.RideAccent
import com.fopgang.umpooling.booking.RideFont
import com.fopgang.umpooling.booking.RideInk
import com.fopgang.umpooling.booking.RideMuted
import com.fopgang.umpooling.data.PublicProfile
import com.fopgang.umpooling.data.TripOffer
import com.fopgang.umpooling.data.repository.RideRepository
import com.fopgang.umpooling.ui.components.LoadingState
import com.fopgang.umpooling.ui.theme.UMPoolingTheme
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private const val FEED_PAGE_SIZE = 15

@Composable
private fun FeedPage(content: @Composable BoxScope.() -> Unit) {
    ProvideTextStyle(TextStyle(fontFamily = RideFont, fontSize = 14.sp, lineHeight = 19.sp, color = RideInk.brandInk)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xFFFDEAE2).brandSurface).darkBrandBackdrop()
                .lightBrandGlow {
                    val glow = Brush.radialGradient(
                        listOf(Color(0xFFF9CDBF), Color.Transparent),
                        Offset(size.width, size.height * .18f),
                        size.width
                    )
                    val light = Brush.radialGradient(
                        listOf(Color.White, Color.Transparent),
                        Offset.Zero,
                        size.width
                    )
                    onDrawBehind {
                        drawRect(glow)
                        drawRect(light)
                    }
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .safeDrawingPadding(),
                content = content
            )
        }
    }
}

/**
 * Filterable Carpool Feed (FR2.3) styled to match target design spec.
 */
@Composable
fun FeedScreen(
    repository: RideRepository = remember { RideRepository() },
    allowDemoFallback: Boolean = false,
    onOfferClicked: ((TripOffer) -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onNeedRide: (() -> Unit)? = null,
    onOfferRide: (() -> Unit)? = null,
    offerFilter: (TripOffer) -> Boolean = { true },
) {
    val coroutineScope = rememberCoroutineScope()
    val dark = LocalBrandPalette.current.dark
    val snackbarHostState = remember { SnackbarHostState() }
    val loadErrorMessage = stringResource(R.string.live_offer_load_failed)

    var rawOffers by remember {
        mutableStateOf<List<TripOffer>>(if (allowDemoFallback) demoSampleOffers() else emptyList())
    }
    var driverProfiles by remember { mutableStateOf<Map<String, PublicProfile>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(false) }
    var loadFailed by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var hasMorePages by remember { mutableStateOf(!allowDemoFallback) }
    var currentOffset by remember { mutableIntStateOf(0) }

    var showFilterPanel by remember { mutableStateOf(true) }
    var filterCriteria by remember { mutableStateOf(FeedFilterCriteria()) }

    val eligibleOffers = rawOffers.filter(offerFilter)
    val filteredOffers = remember(eligibleOffers, filterCriteria) {
        FeedFilterEngine.filterAndSort(eligibleOffers, filterCriteria)
    }

    val activeFilterCount = remember(filterCriteria) {
        var count = 0
        if (filterCriteria.referenceOrigin != null) count++
        if (filterCriteria.destinationLocation != null) count++
        if (filterCriteria.timeWindow != FeedTimeWindow.ALL) count++
        count
    }

    fun loadFirstPage() {
        if (isLoading || isLoadingMore) return
        isLoading = true
        loadFailed = false
        coroutineScope.launch {
            repository.getOpenTripOffersPaged(limit = FEED_PAGE_SIZE, offset = 0).fold(
                onSuccess = { page ->
                    val activeOffers = RouteOverlapEngine.filterActiveOffers(page)
                    driverProfiles = repository.getPublicProfiles(activeOffers.map { it.driverId }.toSet())
                        .getOrDefault(emptyMap())
                    rawOffers = activeOffers
                    hasMorePages = page.size >= FEED_PAGE_SIZE
                    currentOffset = page.size
                },
                onFailure = { loadFailed = true }
            )
            isLoading = false
        }
    }

    fun loadNextPage() {
        if (isLoading || isLoadingMore || !hasMorePages) return
        isLoadingMore = true
        coroutineScope.launch {
            repository.getOpenTripOffersPaged(limit = FEED_PAGE_SIZE, offset = currentOffset).fold(
                onSuccess = { nextPage ->
                    val existingIds = rawOffers.mapNotNull { it.tripOfferId }.toSet()
                    val uniqueNext = nextPage.filter {
                        it.tripOfferId == null || it.tripOfferId !in existingIds
                    }
                    val activeOffers = RouteOverlapEngine.filterActiveOffers(uniqueNext)
                    val newDriverIds = activeOffers.map { it.driverId }.toSet() - driverProfiles.keys
                    driverProfiles = driverProfiles + repository.getPublicProfiles(newDriverIds)
                        .getOrDefault(emptyMap())
                    rawOffers = rawOffers + activeOffers
                    hasMorePages = nextPage.size >= FEED_PAGE_SIZE
                    currentOffset += nextPage.size
                    isLoadingMore = false
                },
                onFailure = {
                    isLoadingMore = false
                    snackbarHostState.showSnackbar(loadErrorMessage)
                }
            )
        }
    }

    LaunchedEffect(Unit) {
        if (!allowDemoFallback) {
            loadFirstPage()
        }
    }

    FeedPage {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = { onBack?.invoke() },
                    modifier = Modifier.darkBrandGlass(CircleShape),
                    shape = CircleShape,
                    color = if (dark) Color.Transparent else Color.White.copy(alpha = .85f).brandSurface,
                    border = if (dark) null else BorderStroke(1.dp, Color(0xFFF5D7CA))
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = RideInk.brandInk)
                    }
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(R.string.available_rides),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RideInk.brandInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.rides_match_count, filteredOffers.size),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = RideMuted.brandInk,
                        textAlign = TextAlign.Center
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        modifier = Modifier.darkBrandGlass(CircleShape, highlighted = showFilterPanel || activeFilterCount > 0),
                        color = if (dark) Color.Transparent else if (showFilterPanel || activeFilterCount > 0) Color(0xFFFDE0D2).brandSurface else Color.White.copy(alpha = .85f).brandSurface,
                        border = if (dark) null else BorderStroke(1.dp, Color(0xFFF5D7CA))
                    ) {
                        IconButton(
                            onClick = { showFilterPanel = !showFilterPanel },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = stringResource(R.string.feed_toggle_filters),
                                tint = RideInk.brandInk
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        modifier = Modifier.darkBrandGlass(CircleShape),
                        color = if (dark) Color.Transparent else Color.White.copy(alpha = .85f).brandSurface,
                        border = if (dark) null else BorderStroke(1.dp, Color(0xFFF5D7CA))
                    ) {
                        IconButton(
                            onClick = ::loadFirstPage,
                            enabled = !isLoading && !isLoadingMore,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.live_offer_refresh),
                                tint = RideInk.brandInk
                            )
                        }
                    }
                }
            }

            // Mode Selector Pill (Available Rides / Need a ride / Offer a ride)
            Surface(
                shape = CircleShape,
                color = if (dark) Color.Transparent else Color.White.copy(alpha = .65f),
                border = if (dark) null else BorderStroke(1.dp, Color.White),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp).darkBrandGlass(CircleShape)
            ) {
                Row(Modifier.fillMaxWidth().padding(5.dp)) {
                    listOf(stringResource(R.string.available_rides), stringResource(R.string.need_a_ride), stringResource(R.string.offer_a_ride)).forEachIndexed { index, title ->
                        val selected = index == 0
                        Surface(
                            onClick = {
                                if (!selected) {
                                    when (index) {
                                        1 -> onNeedRide?.invoke() ?: onBack?.invoke()
                                        2 -> onOfferRide?.invoke() ?: onBack?.invoke()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).then(if (selected) Modifier.darkBrandAction(CircleShape) else Modifier),
                            shape = CircleShape,
                            color = if (selected && !dark) RideInk else Color.Transparent,
                            shadowElevation = if (selected && !dark) 6.dp else 0.dp
                        ) {
                            Box(
                                Modifier.heightIn(min = 38.dp)
                                    .background(
                                        if (selected && !dark) Brush.verticalGradient(
                                            listOf(
                                                Color(0xFF5A514C),
                                                RideInk
                                            )
                                        ) else Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Transparent)
                                        )
                                    )
                                    .padding(vertical = 5.dp, horizontal = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    title,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) { if (dark) MaterialTheme.colorScheme.onPrimary else Color.White } else RideInk.brandInk,
                                    textAlign = TextAlign.Center,
                                    maxLines = if (dark) 2 else 1,
                                    softWrap = dark,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Filter Panel
            AnimatedVisibility(visible = showFilterPanel) {
                FeedFilterPanel(
                    criteria = filterCriteria,
                    onCriteriaChange = { filterCriteria = it }
                )
            }

            // Main Content Area
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    isLoading -> {
                        LoadingState(Modifier.align(Alignment.Center))
                    }
                    loadFailed -> {
                        FeedEmptyState(
                            title = loadErrorMessage,
                            subtitle = null,
                            actionLabel = stringResource(R.string.live_offer_refresh),
                            onAction = ::loadFirstPage,
                        )
                    }
                    eligibleOffers.isEmpty() && !hasMorePages -> {
                        FeedEmptyState(
                            title = stringResource(R.string.live_offer_empty),
                            subtitle = stringResource(R.string.live_offer_empty_hint),
                            actionLabel = if (allowDemoFallback) stringResource(R.string.feed_load_demo) else null,
                            onAction = if (allowDemoFallback) {
                                {
                                    rawOffers = demoSampleOffers()
                                    hasMorePages = false
                                }
                            } else null
                        )
                    }
                    filteredOffers.isEmpty() && !hasMorePages -> {
                        FeedEmptyState(
                            title = stringResource(R.string.no_matching_rides_title),
                            subtitle = stringResource(R.string.no_matching_rides_subtitle, eligibleOffers.size),
                            actionLabel = stringResource(R.string.clear_filters),
                            onAction = {
                                filterCriteria = FeedFilterCriteria(sortBy = FeedSortOption.DEPARTURE_TIME)
                            }
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(
                                items = filteredOffers,
                                key = { it.offer.tripOfferId ?: it.offer.hashCode().toString() }
                            ) { enriched ->
                                FeedOfferCard(
                                    item = enriched,
                                    driverProfile = driverProfiles[enriched.offer.driverId]
                                        ?: if (allowDemoFallback) demoDriverProfiles[enriched.offer.driverId] else null,
                                    onClick = { onOfferClicked?.invoke(enriched.offer) }
                                )
                            }

                            if (hasMorePages) {
                                item(key = "load_more_footer") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp, bottom = 20.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isLoadingMore) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(28.dp),
                                                color = RideInk.brandInk
                                            )
                                        } else {
                                            Button(
                                                onClick = { loadNextPage() },
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(containerColor = RideInk),
                                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text(
                                                    stringResource(R.string.load_more_rides),
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@Composable
private fun FeedFilterPanel(
    criteria: FeedFilterCriteria,
    onCriteriaChange: (FeedFilterCriteria) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LocationSelectorField(
            label = stringResource(
                R.string.feed_from_label,
                stringResource(R.string.from),
                stringResource(R.string.near_pickup_proximity)
            ),
            selectedLocation = criteria.referenceOrigin,
            onLocationSelected = { loc ->
                onCriteriaChange(
                    criteria.copy(
                        referenceOrigin = loc,
                        sortBy = FeedSortOption.PROXIMITY
                    )
                )
            }
        )

        LocationSelectorField(
            label = stringResource(R.string.to),
            selectedLocation = criteria.destinationLocation,
            onLocationSelected = { loc ->
                onCriteriaChange(criteria.copy(destinationLocation = loc))
            }
        )

        val dark = LocalBrandPalette.current.dark
        // Time window chips
        FeedChipRow(spacing = 8.dp) {
            FeedTimeWindow.entries.forEach { window ->
                val selected = criteria.timeWindow == window
                Surface(
                    onClick = { onCriteriaChange(criteria.copy(timeWindow = window)) },
                    shape = CircleShape,
                    modifier = if (selected) Modifier.darkBrandAction(CircleShape) else Modifier.darkBrandGlass(CircleShape),
                    color = if (dark) Color.Transparent else if (selected) RideInk else Color.White.copy(alpha = 0.85f),
                    border = if (dark) null else BorderStroke(1.dp, if (selected) RideInk else Color.White),
                    shadowElevation = if (selected && !dark) 4.dp else 0.dp
                ) {
                    Text(
                        text = stringResource(window.labelRes),
                        maxLines = 1,
                        softWrap = false,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) { if (dark) MaterialTheme.colorScheme.onPrimary else Color.White } else RideInk.brandInk,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Sort option pill bar
        Surface(
            shape = CircleShape,
            color = if (dark) Color.Transparent else Color.White.copy(alpha = 0.65f),
            border = if (dark) null else BorderStroke(1.dp, Color.White),
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth().darkBrandGlass(CircleShape)
        ) {
            FeedChipRow(spacing = 4.dp, modifier = Modifier.padding(4.dp)) {
                FeedSortOption.entries.forEach { option ->
                    val enabled = option != FeedSortOption.PROXIMITY || criteria.referenceOrigin != null
                    val selected = criteria.sortBy == option
                    Surface(
                        onClick = { if (enabled) onCriteriaChange(criteria.copy(sortBy = option)) },
                        enabled = enabled,
                        shape = CircleShape,
                        modifier = if (selected) Modifier.darkBrandAction(CircleShape) else Modifier,
                        color = if (selected && !dark) Color.White else Color.Transparent,
                        shadowElevation = if (selected && !dark) 2.dp else 0.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .padding(vertical = 4.dp, horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(option.labelRes),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (selected && dark) MaterialTheme.colorScheme.onPrimary else if (enabled) RideInk.brandInk else RideMuted.copy(alpha = 0.5f).brandInk,
                                textAlign = TextAlign.Center,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedChipRow(
    spacing: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scrollState = rememberScrollState()
    val thumbColor = if (LocalBrandPalette.current.dark) MaterialTheme.colorScheme.primary else RideMuted
    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                val scrollRange = scrollState.maxValue
                if (scrollRange > 0 && scrollRange != Int.MAX_VALUE && size.width > 0f) {
                    val thumbWidth = size.width * (size.width / (size.width + scrollRange))
                    val travel = size.width - thumbWidth
                    val position = travel * scrollState.value / scrollRange
                    val start = if (layoutDirection == LayoutDirection.Ltr) position else travel - position
                    val y = size.height - 1.dp.toPx()
                    drawLine(thumbColor.copy(alpha = 0.2f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                    drawLine(thumbColor, Offset(start, y), Offset(start + thumbWidth, y), 2.dp.toPx())
                }
            }
            .padding(bottom = 4.dp)
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}

@Composable
private fun FeedOfferCard(
    item: EnrichedTripOffer,
    driverProfile: PublicProfile?,
    onClick: () -> Unit
) {
    val offer = item.offer
    val co2Formatted = String.format(Locale.US, "%.1f", item.co2Estimate.totalTripCo2Kg)
    val distanceFormatted = String.format(Locale.US, "%.1f", item.estimatedDistanceKm)
    val driverName = driverProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.feed_driver)
    val initials = driverInitials(driverName)
    val rating = driverProfile?.let { profile ->
        profile.trustRating?.let { "★ %.2f".format(Locale.getDefault(), it) }
            ?: stringResource(R.string.feed_driver_new)
    }
    val originShort = formatShortLocation(
        offer.originZone,
        if (offer.originZone == null) stringResource(R.string.live_pickup) else item.originName
    )
    val destShort = formatShortLocation(
        offer.destinationZone,
        if (offer.destinationZone == null) stringResource(R.string.live_destination) else item.destinationName
    )
    val costInt = offer.costPerSeat.roundToInt()
    val dark = LocalBrandPalette.current.dark
    val shape = RoundedCornerShape(26.dp)

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().darkBrandGlass(shape, highlighted = true),
        shape = shape,
        color = if (dark) Color.Transparent else Color.White.copy(alpha = 0.85f).brandSurface,
        border = if (dark) null else BorderStroke(1.dp, Color.White),
        shadowElevation = if (dark) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Driver Avatar
            Surface(
                shape = CircleShape,
                color = Color(0xFFFDE8E0).brandSurface,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = initials,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RideInk.brandInk
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Main Details
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "$originShort → $destShort",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RideInk.brandInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.feed_driver_seats,
                        offer.availableSeats,
                        driverName,
                        offer.availableSeats
                    ),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = RideMuted.brandInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.formattedDeparture,
                    softWrap = false,
                    fontSize = 13.sp,
                    color = RideMuted.brandInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.impact_estimate, co2Formatted, distanceFormatted),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (dark) MaterialTheme.colorScheme.tertiary else Color(0xFF1B5E20),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Rating & Price
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.height(58.dp)
            ) {
                if (rating != null) {
                    Text(
                        text = rating,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RideInk.brandInk
                    )
                } else {
                    Spacer(Modifier)
                }
                Text(
                    text = stringResource(R.string.feed_ride_price, costInt),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RideInk.brandInk
                )
            }
        }
    }
}

private fun formatShortLocation(zoneId: String?, name: String): String = when (zoneId) {
    "kk1", "kk2", "kk3", "kk4", "kk5", "kk6", "kk7", "kk8", "kk9",
    "kk10", "kk11", "kk12", "kk13" -> "Kolej ${zoneId.removePrefix("kk")}"
    "fsktm" -> "FSKTM"
    "main_library" -> "Main Library"
    "main_gate" -> "UM Main Gate"
    "engineering" -> "Engineering"
    "vista_angkasa" -> "Vista Angkasa"
    else -> name.substringBefore('(').trim()
}

private fun driverInitials(name: String): String {
    val parts = name.trim().split(Regex("""\s+"""))
    return if (parts.size >= 2) {
        "${parts[0].take(1)}${parts[1].take(1)}".uppercase(Locale.US)
    } else if (name.length >= 2) {
        name.take(2).uppercase(Locale.US)
    } else "UM"
}

private val demoDriverProfiles = listOf(
    PublicProfile("demo-driver-1", "Hafiz R.", 4.9),
    PublicProfile("demo-driver-2", "Nurul A.", 4.8),
    PublicProfile("demo-driver-3", "Farid H.", 4.7),
    PublicProfile("demo-driver-4", "Aisyah R.", 4.6)
).associateBy { it.userId }

@Composable
private fun FeedEmptyState(
    title: String,
    subtitle: String?,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    Glass(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.Place,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = if (LocalBrandPalette.current.dark) MaterialTheme.colorScheme.primary else RideAccent
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = RideInk.brandInk,
                textAlign = TextAlign.Center
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = RideMuted.brandInk,
                    textAlign = TextAlign.Center
                )
            }
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onAction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = RideInk),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
                ) {
                    Text(actionLabel, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

private fun demoSampleOffers(): List<TripOffer> = listOf(
    TripOffer(
        tripOfferId = "demo-1",
        driverId = "demo-driver-1",
        costPerSeat = 4.00,
        availableSeats = 2,
        departureTime = "2026-11-25T08:15:00+08:00",
        originZone = "kk11",
        destinationZone = "fsktm",
        distanceKm = 0.3
    ),
    TripOffer(
        tripOfferId = "demo-2",
        driverId = "demo-driver-2",
        costPerSeat = 3.00,
        availableSeats = 1,
        departureTime = "2026-11-25T08:40:00+08:00",
        originZone = "kk11",
        destinationZone = "main_library",
        distanceKm = 0.3
    ),
    TripOffer(
        tripOfferId = "demo-4",
        driverId = "demo-driver-4",
        costPerSeat = 2.00,
        availableSeats = 2,
        departureTime = "2026-11-25T12:20:00+08:00",
        originZone = "kk11",
        destinationZone = "main_gate",
        distanceKm = 0.3
    ),
    TripOffer(
        tripOfferId = "demo-3",
        driverId = "demo-driver-3",
        costPerSeat = 2.00,
        availableSeats = 2,
        departureTime = "2026-11-25T09:00:00+08:00",
        originZone = "kk3",
        destinationZone = "main_library",
        distanceKm = 0.9
    )
)

@Preview(name = "Feed Screen", widthDp = 390, heightDp = 844)
@Preview(name = "Dark", widthDp = 390, heightDp = 844, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FeedScreenPreview() {
    UMPoolingTheme {
        FeedScreen(allowDemoFallback = true)
    }
}

@Preview(name = "Dark empty results", widthDp = 390, heightDp = 844, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FeedEmptyPreview() {
    UMPoolingTheme {
        FeedScreen(allowDemoFallback = true, offerFilter = { false })
    }
}
