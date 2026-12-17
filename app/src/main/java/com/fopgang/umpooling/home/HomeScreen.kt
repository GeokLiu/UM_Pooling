
package com.fopgang.umpooling.home

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.fopgang.umpooling.R
import com.fopgang.umpooling.booking.CAMPUS_ZONE
import com.fopgang.umpooling.booking.RideLocation
import com.fopgang.umpooling.data.CampusLocation
import com.fopgang.umpooling.ui.matching.LocationPicker
import com.fopgang.umpooling.profile.ProfileAvatar
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import com.fopgang.umpooling.ui.components.*
import com.fopgang.umpooling.ui.theme.*

data class RidePreview(
    val initials: String,
    val route: String,
    val details: String,
    val price: String,
    val offerId: String = com.fopgang.umpooling.booking.DemoRideIds.HOME_OFFER
)

@Composable
fun sampleRide() = RidePreview(
    "FH",
    stringResource(R.string.sample_route),
    stringResource(R.string.sample_ride_meta),
    stringResource(R.string.sample_price)
)

private val HomeInk = Color(0xFF212121)
private val HomeWhite = Color(0xFFFFFBF9)
private val HomeText = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontSize = 15.sp,
    lineHeight = 19.sp,
    color = HomeInk
)

@Composable
fun HomeScreen(onNavigate: (String) -> Unit, onUnavailable: () -> Unit, modifier: Modifier = Modifier,
    onSearch: (com.fopgang.umpooling.booking.FindRideCriteria) -> Unit = { onNavigate("find_ride") },
    showSampleRide: Boolean = true,
    profileName: String? = null,
) {
    var origin by rememberSaveable(stateSaver = HomeLocationSaver) { mutableStateOf<CampusLocation?>(null) }
    var destination by rememberSaveable(stateSaver = HomeLocationSaver) { mutableStateOf<CampusLocation?>(null) }
    val locationPrompt = stringResource(R.string.home_choose_location)
    var seats by rememberSaveable { mutableIntStateOf(1) }
    var selectedEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val context = LocalContext.current
    val ride = sampleRide()
    val today = rememberCampusDate()
    val locale = LocalConfiguration.current.locales[0]
    val selectedDate = selectedEpochDay?.let(LocalDate::ofEpochDay) ?: today
    val dateFormatter = remember(locale) {
        val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEMMMd")
        DateTimeFormatter.ofPattern(pattern, locale)
    }
    val headerDate = today.format(dateFormatter)
    val profileLabel = stringResource(R.string.profile)
    val dark = LocalBrandPalette.current.dark
    val searchShape = if (dark) CircleShape else RoundedCornerShape(16.dp)
    CompositionLocalProvider(LocalTextStyle provides LocalBrandPalette.current.style(HomeText), LocalMinimumInteractiveComponentSize provides 0.dp) {
        Box(modifier.fillMaxSize().background(Color(0xFFFCEAE2).brandSurface).darkBrandBackdrop().lightBrandGlow {
            val white = Brush.radialGradient(listOf(Color.White, Color.Transparent), Offset.Zero, size.width * .9f)
            val coral = Brush.radialGradient(listOf(Color(0xFFFF9290), Color.Transparent),
                Offset(size.width * .65f, size.height * .37f), size.width * .8f)
            val bottom = Brush.radialGradient(listOf(Color(0xFFFCD5C9), Color.Transparent),
                Offset(0f, size.height), size.width * .65f)
            onDrawBehind { drawRect(white); drawRect(coral); drawRect(bottom) }
        }) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 17.dp).padding(top = if (dark) 14.dp else 55.dp, bottom = 24.dp + LocalCommuterNavigationPadding.current)
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    LocationPicker(origin, { origin = it }) { chooseFromList, _ ->
                        Surface(onClick = chooseFromList, modifier = Modifier.darkBrandGlass(CircleShape),
                            shape = CircleShape, color = if (dark) Color.Transparent else HomeWhite.copy(alpha = .88f)) {
                            Row(Modifier.width(218.dp).heightIn(min = 46.dp).padding(horizontal = 17.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                FigmaIcon(R.drawable.home_frame9, Modifier.size(19.dp))
                                Text(origin?.name ?: locationPrompt, Modifier.weight(1f), fontSize = 16.sp, lineHeight = 19.sp,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                FigmaIcon(R.drawable.home_frame10, Modifier.size(13.dp))
                            }
                        }
                    }
                    ProfileAvatar(
                        name = profileName,
                        modifier = Modifier.clip(CircleShape)
                            .clickable(role = Role.Button) { onNavigate("profile") }
                            .semantics { contentDescription = profileLabel },
                        size = 48.dp,
                    )
                }

                Spacer(Modifier.height(22.dp))
                val greetingRes = remember(today) {
                    val hour = ZonedDateTime.now(CAMPUS_ZONE).hour
                    when (hour) {
                        in 5..11 -> R.string.good_morning
                        in 12..16 -> R.string.good_afternoon
                        in 17..20 -> R.string.good_evening
                        else -> R.string.good_day
                    }
                }
                val userDisplayName = remember(profileName) {
                    if (!profileName.isNullOrBlank()) {
                        val name = profileName.trim().split(" ").firstOrNull { it.isNotBlank() } ?: profileName.trim()
                        if (name.endsWith("!")) name else "$name!"
                    } else {
                        null
                    }
                }
                Text(headerDate, Modifier.padding(start = 3.dp),
                    fontSize = 15.sp, lineHeight = 19.sp, color = Color(0xFF3D3D3D).brandInk)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(greetingRes), Modifier.padding(start = 3.dp),
                    fontSize = 36.sp, lineHeight = 35.sp, letterSpacing = (-.3).sp, fontWeight = FontWeight.ExtraBold)
                Text(userDisplayName ?: stringResource(R.string.sample_name), Modifier.padding(start = 3.dp),
                    fontFamily = FontFamily.Serif, fontSize = 34.sp, lineHeight = 35.sp, fontWeight = FontWeight.Black,
                    color = if (dark) MaterialTheme.colorScheme.primary else HomeInk)
                Spacer(Modifier.height(17.dp))

                Surface(
                    Modifier.fillMaxWidth().darkBrandGlass(RoundedCornerShape(28.dp), highlighted = true),
                    shape = RoundedCornerShape(28.dp),
                    color = if (dark) Color.Transparent else Color.White.copy(alpha = .38f),
                    border = if (dark) null else BorderStroke(
                        1.dp,
                        Color.White.copy(alpha = .9f)
                    )
                ) {
                    Column(
                        Modifier
                            .padding(horizontal = 18.dp)
                            .padding(top = 21.dp, bottom = 17.dp)
                    ) {

                        Text(
                            stringResource(R.string.where_going),
                            fontSize = 23.sp,
                            lineHeight = 29.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-.8).sp
                        )

                        Spacer(Modifier.height(9.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                RouteInput(stringResource(R.string.from), origin, { origin = it },
                                    locationPrompt, R.drawable.home_frame)
                                RouteInput(stringResource(R.string.to), destination, { destination = it },
                                    locationPrompt, R.drawable.home_frame1)
                            }
                            IconButton({
                                val previousOrigin = origin
                                origin = destination
                                destination = previousOrigin
                            }, Modifier.width(44.dp), enabled = origin != null || destination != null) {
                                FigmaIcon(R.drawable.home_swap_locations, Modifier.size(22.dp), stringResource(R.string.swap_locations))
                            }
                        }

                        Spacer(Modifier.height(7.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SmallField(Modifier.weight(1.05f), R.drawable.home_frame2,
                                selectedDate.format(dateFormatter)) {
                                DatePickerDialog(
                                    context,
                                    { _, year, month, day ->
                                        selectedEpochDay = LocalDate.of(year, month + 1, day).toEpochDay()
                                    },
                                    selectedDate.year,
                                    selectedDate.monthValue - 1,
                                    selectedDate.dayOfMonth,
                                ).show()
                            }
                            SmallField(Modifier.weight(1f), R.drawable.home_frame4,
                                pluralStringResource(R.plurals.home_seats, seats, seats)) {
                                seats = seats % 4 + 1
                            }
                        }

                        Spacer(Modifier.height(9.dp))
                        val pickup = origin
                        val dropOff = destination
                        Button(
                            onClick = {
                                onSearch(com.fopgang.umpooling.booking.FindRideCriteria(
                                    origin = pickup?.let { RideLocation(it.name, it.lat, it.lng) } ?: RideLocation(""),
                                    destination = dropOff?.let { RideLocation(it.name, it.lat, it.lng) } ?: RideLocation(""),
                                    departureDate = selectedDate,
                                    seats = seats,
                                ))
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).darkBrandAction(searchShape),
                            shape = searchShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (dark) Color.Transparent else Color.Black,
                                contentColor = if (dark) MaterialTheme.colorScheme.onPrimary else Color.White,
                            )) {
                            if (dark) Icon(painterResource(R.drawable.home_frame5), null, Modifier.size(19.dp))
                            else FigmaIcon(R.drawable.home_frame5, Modifier.size(19.dp))
                            Spacer(Modifier.width(13.dp))

                            Text(
                                stringResource(R.string.find_carpool),
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = LocalContentColor.current
                            )
                        }
                    }
                }

                Spacer(Modifier.height(17.dp))
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeading(stringResource(R.string.quick_actions), Modifier.weight(1f))
                    Row(
                        Modifier.heightIn(min = 40.dp).clickable(role = Role.Button) { onNavigate("saved") },
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val linkColor = Color(0xFF624657).brandInk
                        Text(stringResource(R.string.see_all), fontSize = 13.sp,
                            fontWeight = FontWeight.Bold, color = linkColor)
                        FeatureIcon(FeatureSymbol.Chevron, Modifier.size(11.dp), tint = linkColor)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QuickAction(stringResource(R.string.offer_ride), Modifier.weight(1f), { onNavigate("offer_ride") }) {
                        QuickActionIcon(R.drawable.home_frame6)
                    }
                    QuickAction(stringResource(R.string.quick_action_schedule), Modifier.weight(1f), { onNavigate("search_rides") }) {
                        QuickActionIcon(R.drawable.home_frame7)
                    }
                    QuickAction(stringResource(R.string.carbon_footprint), Modifier.weight(1f), { onNavigate("dashboard") }) {
                        Box(Modifier.size(19.dp)) {
                            QuickActionIcon(R.drawable.home_group160)
                            Image(
                                painterResource(R.drawable.home_vector),
                                null,
                                Modifier.align(Alignment.BottomStart).padding(start = 2.dp, bottom = 2.dp).size(10.dp, 9.dp),
                                colorFilter = ColorFilter.tint(if (LocalBrandPalette.current.dark) MaterialTheme.colorScheme.primary else Color(0xFF170D20))
                            )
                        }
                    }
                    QuickAction(stringResource(R.string.saved), Modifier.weight(1f), { onNavigate("saved") }) {
                        QuickActionIcon(R.drawable.home_frame8)
                    }
                }

                Spacer(Modifier.height(22.dp))
                if (showSampleRide) {
                    SectionTitle(stringResource(R.string.available_rides), stringResource(R.string.nearby))
                    Spacer(Modifier.height(10.dp))
                    RideCard(ride) { onNavigate(com.fopgang.umpooling.booking.BookingRoute.OfferDetails(ride.offerId).encode()) }
                } else {
                    TextButton(
                        onClick = { onNavigate("find_ride") },
                        contentPadding = PaddingValues(horizontal = 3.dp),
                    ) {
                        SectionHeading(stringResource(R.string.available_rides))
                    }
                }
            }
        }
    }
}

private val HomeLocationSaver = listSaver<CampusLocation?, String>(
    save = { location ->
        location?.run {
            listOf(id, name, category, lat?.toString().orEmpty(), lng?.toString().orEmpty(),
                pickupName, pickupLat?.toString().orEmpty(), pickupLng?.toString().orEmpty())
        }.orEmpty()
    },
    restore = { values ->
        CampusLocation(values[0], values[1], values[2], values[3].toDoubleOrNull(), values[4].toDoubleOrNull(),
            values[5], values[6].toDoubleOrNull(), values[7].toDoubleOrNull())
    },
)

@Composable
private fun RouteInput(
    label: String,
    location: CampusLocation?,
    onLocationSelected: (CampusLocation) -> Unit,
    hint: String,
    icon: Int,
) {
    LocationPicker(location, onLocationSelected, Modifier.fillMaxWidth()) { chooseFromList, _ ->
        val shape = RoundedCornerShape(16.dp)
        Surface(onClick = chooseFromList, modifier = Modifier.fillMaxWidth().darkBrandGlass(shape),
            shape = shape, color = if (LocalBrandPalette.current.dark) Color.Transparent else HomeWhite.copy(alpha = .88f)) {
            Row(Modifier.heightIn(min = 44.dp).padding(horizontal = 15.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                FigmaIcon(icon, Modifier.size(14.dp))
                Text(label, fontSize = 14.sp, color = Color(0xFF606060).brandInk)
                Text(location?.name ?: hint, Modifier.weight(1f),
                    color = if (location == null) PoolDesign.Placeholder.brandInk else HomeInk.brandInk,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SmallField(
    modifier: Modifier,
    icon: Int,
    label: String,
    action: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        onClick = action,
        modifier.heightIn(min = 42.dp).darkBrandGlass(shape),
        shape = shape,
        color = if (LocalBrandPalette.current.dark) Color.Transparent else HomeWhite.copy(alpha = .88f)
    ) {
        Row(
            Modifier.padding(horizontal = 13.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FigmaIcon(icon, Modifier.size(18.dp))

            Text(
                label,
                Modifier.weight(1f),
                fontSize = 15.sp,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )

            FigmaIcon(
                R.drawable.home_frame3,
                Modifier.size(11.dp)
            )
        }
    }
}

@Composable
private fun rememberCampusDate(): LocalDate {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val date by produceState(LocalDate.now(CAMPUS_ZONE), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = ZonedDateTime.now(CAMPUS_ZONE)
                value = now.toLocalDate()
                val midnight = value.plusDays(1).atStartOfDay(CAMPUS_ZONE)
                delay(Duration.between(now, midnight).toMillis().coerceAtLeast(1L))
            }
        }
    }
    return date
}

@Composable
private fun SectionHeading(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier, fontSize = 21.sp, lineHeight = 25.sp,
        fontWeight = FontWeight.Bold, letterSpacing = (-.5).sp)
}

@Composable
private fun SectionTitle(title: String, more: String, action: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 3.dp).heightIn(min = 25.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionHeading(title, Modifier.weight(1f))
        Text(more, if (action != null) Modifier.clickable(onClick = action) else Modifier,
            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PoolDesign.Placeholder)
    }
}

@Composable
private fun QuickAction(
    label: String,
    modifier: Modifier,
    onClick: () -> Unit,
    icon: @Composable BoxScope.() -> Unit
) {
    val dark = LocalBrandPalette.current.dark
    val shape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxHeight().darkBrandGlass(shape),
        shape = shape,
        color = if (dark) Color.Transparent else Color(0xFFFCF5F1),
        border = if (dark) null else BorderStroke(0.5.dp, Color(0xFFF0C6BB))
    ) {
        Column(
            Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                Modifier.size(34.dp).background(if (dark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFFBE5DF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center, content = icon)
            }
            Box(Modifier.fillMaxWidth().weight(1f).heightIn(min = 28.dp), contentAlignment = Alignment.Center) {
                Text(
                    label,
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF170D20).brandInk,
                    textAlign = TextAlign.Center,
                    letterSpacing = (-.3).sp
                )
            }
        }
    }
}

@Composable
private fun QuickActionIcon(icon: Int) {
    Image(
        painterResource(icon),
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        colorFilter = ColorFilter.tint(if (LocalBrandPalette.current.dark) MaterialTheme.colorScheme.primary else Color(0xFF170D20))
    )
}

@Composable
fun RideCard(ride: RidePreview, onClick: () -> Unit) {
    CompositionLocalProvider(LocalTextStyle provides LocalBrandPalette.current.style(HomeText), LocalMinimumInteractiveComponentSize provides 0.dp) {
        Surface(onClick, Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp),
            color = HomeWhite.copy(alpha = .8f).brandSurface, border = BorderStroke(1.dp, Color.White),
            shadowElevation = 2.dp) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(46.dp).background(Color(0xFFFDE1D4), CircleShape), contentAlignment = Alignment.Center) {
                    Text(ride.initials, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF40312B))
                }

                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        ride.route,
                        fontSize = 15.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-.5).sp
                    )

                    Text(
                        ride.details,
                        fontSize = 13.sp,
                        lineHeight = 15.sp,
                        color = Color(0xFF74635C).brandInk
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        ride.price,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFFE2D3).brandSurface
                    ) {
                        Text(
                            stringResource(R.string.available),
                            Modifier.padding(
                                horizontal = 10.dp,
                                vertical = 4.dp
                            ),
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF85412B).brandInk
                        )
                    }
                }
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Preview(name = "Compact", widthDp = 320, heightDp = 720)
@Preview(name = "Dark", widthDp = 390, heightDp = 844, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomePreview() {
    UMPoolingTheme {
        PeachBackground {
            HomeScreen(
                onNavigate = {},
                onUnavailable = {}
            )
        }
    }
}
