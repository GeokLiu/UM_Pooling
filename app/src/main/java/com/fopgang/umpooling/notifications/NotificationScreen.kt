package com.fopgang.umpooling.notifications

import com.fopgang.umpooling.ui.theme.brandSurface
import com.fopgang.umpooling.ui.theme.LocalBrandPalette
import com.fopgang.umpooling.ui.theme.darkBrandBackdrop
import com.fopgang.umpooling.ui.theme.darkBrandGlass
import com.fopgang.umpooling.ui.theme.darkBrandAction
import com.fopgang.umpooling.ui.theme.brandInk
import com.fopgang.umpooling.ui.theme.lightBrandGlow

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.fopgang.umpooling.ui.components.LocalCommuterNavigationPadding
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fopgang.umpooling.booking.RideFont
import com.fopgang.umpooling.booking.BookingRoute
import com.fopgang.umpooling.booking.DemoRideIds
import com.fopgang.umpooling.R
import com.fopgang.umpooling.ui.components.FigmaIcon
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.fopgang.umpooling.ui.components.FeatureIcon
import com.fopgang.umpooling.ui.components.FeatureSymbol
import com.fopgang.umpooling.ui.theme.UMPoolingTheme

enum class NotificationCategory { Matches, Bookings, Messages }
enum class NotificationGlyph { Group, Heart, Car, Check, Star, Message }
data class NotificationItem(
    val id: String,
    val title: String,
    val detail: String,
    val category: NotificationCategory,
    val glyph: NotificationGlyph,
    val time: String = "",
    val earlier: Boolean = false,
    val unread: Boolean = false,
    val action: String? = null,
    val badge: String? = null,
)
private val Ink = Color(0xFF242020)
private val Muted = Color(0xFF705B55)
private val Coral = Color(0xFFEE604B)

/** Presentation shared by the account inbox and explicitly separated demo content. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationScreen(
    entries: List<NotificationItem>,
    back: () -> Unit,
    navigate: (String) -> Unit,
    open: (NotificationItem) -> Unit,
    markAllRead: () -> Unit,
    error: String? = null,
    modifier: Modifier = Modifier,
) {
    var selected by rememberSaveable { mutableStateOf<NotificationCategory?>(null) }
    val dark = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    val settingsLabel = stringResource(R.string.four_notification_settings)
    val filtered = entries.filter { selected == null || it.category == selected }
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp, LocalTextStyle provides LocalTextStyle.current.copy(
        fontFamily = RideFont, color = Ink.brandInk, fontSize = 13.sp, lineHeight = 17.sp)) {
        Box(modifier.fillMaxSize().background(Color(0xFFFCE9E0).brandSurface).darkBrandBackdrop().lightBrandGlow {
            val top = Brush.linearGradient(listOf(Color(0xFFFFFCFA), Color(0xFFFBD4C8)),
                Offset.Zero, Offset(size.width, size.height * .22f))
            val glow = Brush.radialGradient(listOf(Color(0xFFFF9392), Color.Transparent),
                Offset(size.width * .58f, size.height * .59f), size.width * .82f)
            val bottom = Brush.radialGradient(listOf(Color(0xFFFDEDE5), Color.Transparent),
                Offset(size.width * .1f, size.height), size.width * 1.1f)
            onDrawBehind { drawRect(top); drawRect(glow); drawRect(bottom) }
        }) {
            Column(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = if (dark) 14.dp else 43.dp, bottom = 24.dp + LocalCommuterNavigationPadding.current),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Box(Modifier.fillMaxWidth().heightIn(min = 46.dp), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.notifications), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Surface(onClick = back, modifier = Modifier.align(Alignment.CenterStart).size(46.dp).darkBrandGlass(CircleShape),
                                shape = CircleShape, color = if (dark) Color.Transparent else Color.White.copy(alpha = .82f), border = if (dark) null else BorderStroke(1.dp, Color.White)) {
                                Box(contentAlignment = Alignment.Center) { FeatureIcon(FeatureSymbol.Back, tint = Ink.brandInk, description = stringResource(R.string.back)) }
                            }
                            Surface(onClick = { navigate("notification_settings") },
                                modifier = Modifier.align(Alignment.CenterEnd).size(46.dp).darkBrandGlass(CircleShape).semantics {contentDescription = settingsLabel},
                                shape = CircleShape, color = if (dark) Color.Transparent else Color.White.copy(alpha = .25f), border = if (dark) null else BorderStroke(1.dp, Color.White)) {
                                Box(contentAlignment = Alignment.Center) { SettingsGlyph() }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (listOf(null) + NotificationCategory.entries).forEach { category ->
                                val label = stringResource(when (category) {
                                    null -> R.string.ui_all
                                    NotificationCategory.Matches -> R.string.notif_matches
                                    NotificationCategory.Bookings -> R.string.notif_bookings
                                    NotificationCategory.Messages -> R.string.notif_messages
                                })
                                val active = selected == category
                                val chip = if (active) Modifier.darkBrandAction(CircleShape) else Modifier.darkBrandGlass(CircleShape)
                                Surface(onClick = { selected = category }, modifier = chip, shape = CircleShape,
                                    color = if (dark) Color.Transparent else if (active) Ink else Color.White.copy(alpha = .48f),
                                    border = if (dark || active) null else BorderStroke(1.dp, Color.White)) {
                                    Box(Modifier.heightIn(min = 36.dp).padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                            color = if (active) { if (dark) colors.onPrimary else Color.White } else Ink.brandInk)
                                    }
                                }
                            }
                        }
                    }
                    if(error != null) item { Text(error, color = MaterialTheme.colorScheme.error) }
                    if(filtered.isEmpty()) item {
                        Surface(shape = RoundedCornerShape(24.dp), color = Color.White.copy(alpha = .65f).brandSurface) {
                            Column(Modifier.fillMaxWidth().padding(24.dp)) {
                                Text(stringResource(R.string.notif_empty), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(stringResource(if (entries.isEmpty()) R.string.notif_empty_all else R.string.notif_empty_category),
                                    color = Muted.brandInk)
                            }
                        }
                    }
                    val today = filtered.filterNot { it.earlier }
                    val earlier = filtered.filter { it.earlier }
                    if(today.isNotEmpty()) {
                        item {
                            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.Center) {
                                Text(stringResource(R.string.notif_today), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 2.dp))
                                TextButton(markAllRead, modifier = Modifier.height(24.dp), enabled = entries.any { it.unread }, contentPadding = PaddingValues(0.dp)) {
                                    Text(stringResource(R.string.notif_mark_all_read), color = Color(0xFFCB492D), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        items(today, key = {it.id}) { NotificationCard(it) {open(it)} }
                    }
                    if(earlier.isNotEmpty()) {
                        item { Text(stringResource(R.string.notif_earlier), Modifier.padding(top = 14.dp), fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                        items(earlier, key = {it.id}) { NotificationCard(it) {open(it)} }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotificationCard(item: NotificationItem, open: () -> Unit) {
    val dark = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(25.dp)
    Surface(onClick = open, modifier = Modifier.fillMaxWidth().darkBrandGlass(shape, highlighted = item.unread), shape = shape,
        color = if (dark) Color.Transparent else Color.White.copy(alpha = .67f),
        border = if (dark) null else BorderStroke(1.dp, Color.White)) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NotificationIcon(item.glyph)
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Text(item.title, Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp)
                    if(item.time.isNotEmpty()) Text(item.time, Modifier.padding(start = 6.dp), color = Color(0xFF83655D).brandInk, fontSize = 12.sp)
                    if(item.unread) Box(Modifier.padding(start = 12.dp, top = 5.dp).size(8.dp).background(Coral, CircleShape))
                }
                Text(item.detail, color = Muted.brandInk, fontSize = 13.sp, lineHeight = 17.sp)
                if(item.action != null || item.badge != null) FlowRow(
                    Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    item.action?.let { label ->
                        Surface(onClick = open, modifier = Modifier.darkBrandAction(CircleShape), shape = CircleShape,
                            color = if (dark) Color.Transparent else Color.Black) {
                            Text(label, Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                color = if (dark) colors.onPrimary else Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, lineHeight = 12.sp)
                        }
                    }
                    item.badge?.let { label ->
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = .9f).brandSurface, modifier = Modifier.padding(top = 3.dp)) {
                            Text(label, Modifier.padding(horizontal = 9.dp, vertical = 2.dp), color = Muted.brandInk,
                                fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationIcon(glyph: NotificationGlyph) {
    val dark = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    val iconColor = if (dark) {
        if (glyph == NotificationGlyph.Group) colors.onPrimary else colors.primary
    } else if (glyph in listOf(NotificationGlyph.Group, NotificationGlyph.Heart)) Color.White else Color(0xFFE65239)
    val bg = if (dark) {
        if (glyph == NotificationGlyph.Group) Brush.linearGradient(listOf(colors.tertiary, colors.primary))
        else Brush.linearGradient(listOf(colors.surfaceVariant, colors.surface))
    } else when(glyph) {
        NotificationGlyph.Group -> Brush.linearGradient(listOf(Color(0xFFFF8A70), Color(0xFFF36854)))
        NotificationGlyph.Heart -> Brush.linearGradient(listOf(Ink, Ink))
        else -> Brush.linearGradient(listOf(Color(0xFFFDDCD0), Color(0xFFFDDCD0)))
    }
    Box(Modifier.size(42.dp).background(bg, CircleShape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(22.dp)) {
            val color = iconColor
            val s = size.width / 24f
            fun path(block: Path.() -> Unit) = drawPath(Path().apply(block), color, style = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            withTransform({scale(s,s,Offset.Zero)}) {
                when(glyph) {
                    NotificationGlyph.Heart -> path {moveTo(12f,20f);cubicTo(9f,18f,3f,14f,3f,8f);cubicTo(3f,2f,10f,2f,12f,7f);cubicTo(15f,1f,22f,3f,21f,9f);cubicTo(21f,14f,15f,19f,12f,20f)}
                    NotificationGlyph.Check -> path {moveTo(5f,12f);lineTo(10f,17f);lineTo(19f,7f)}
                    NotificationGlyph.Car -> path {moveTo(4f,14f);lineTo(7f,7f);lineTo(19f,7f);lineTo(21f,14f);close();moveTo(3f,14f);lineTo(22f,14f);lineTo(22f,17f);lineTo(3f,17f);close()}
                    NotificationGlyph.Group -> {
                        drawCircle(color,3f,Offset(9f,8f),style=Stroke(1.7f))
                        path {moveTo(2f,20f);cubicTo(2f,12f,16f,12f,16f,20f);moveTo(17f,5f);cubicTo(23f,4f,23f,12f,18f,12f);moveTo(19f,15f);cubicTo(22f,16f,22f,18f,22f,20f)}
                    }
                    NotificationGlyph.Message -> path {moveTo(3f,4f);lineTo(21f,4f);lineTo(21f,17f);lineTo(10f,17f);lineTo(5f,21f);lineTo(5f,17f);lineTo(3f,17f);close()}
                    NotificationGlyph.Star -> {
                        val star=Path()
                        repeat(10) {i ->
                            val a=Math.PI * i/5-Math.PI/2
                            val r=if(i%2==0)10f else 4.6f
                            val x=12f+r*kotlin.math.cos(a).toFloat();val y=12f+r*kotlin.math.sin(a).toFloat()
                            if(i==0) star.moveTo(x,y) else star.lineTo(x,y)
                        }
                        star.close();drawPath(star,color)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGlyph() {
    val ink = Ink.brandInk
    val fill = Color(0xFFFCE9E0).brandSurface
    Canvas(Modifier.size(20.dp)) {
        val stroke = 1.5.dp.toPx()
        drawLine(ink,Offset(size.width*.18f,size.height*.3f),Offset(size.width*.82f,size.height*.3f),stroke,StrokeCap.Round)
        drawLine(ink,Offset(size.width*.18f,size.height*.7f),Offset(size.width*.82f,size.height*.7f),stroke,StrokeCap.Round)
        drawCircle(fill,3.dp.toPx(),Offset(size.width*.62f,size.height*.3f))
        drawCircle(ink,2.dp.toPx(),Offset(size.width*.62f,size.height*.3f),style=Stroke(stroke))
        drawCircle(fill,3.dp.toPx(),Offset(size.width*.38f,size.height*.7f))
        drawCircle(ink,2.dp.toPx(),Offset(size.width*.38f,size.height*.7f),style=Stroke(stroke))
    }
}

@Composable
fun DemoNotificationScreen(back: () -> Unit, navigate: (String) -> Unit) {
    var read by rememberSaveable {mutableStateOf(false)}
    val items = demoNotifications().map {it.copy(unread=it.unread && !read)}
    NotificationScreen(items,back,navigate,{ item ->
        navigate(when(item.id) {
            "group" -> BookingRoute.Confirmation(DemoRideIds.HOME_OFFER).encode()
            "saved" -> BookingRoute.OfferDetails(DemoRideIds.HOME_OFFER).encode()
            "request" -> "my_trips"
            "booking" -> BookingRoute.Ticket(DemoRideIds.CONFIRMED_BOOKING).encode()
            else -> "review"
        })
    },{read=true})
}

@Composable
private fun demoNotifications() = listOf(
    NotificationItem("group",stringResource(R.string.notif_demo_group),stringResource(R.string.notif_demo_group_body),NotificationCategory.Matches,NotificationGlyph.Group,stringResource(R.string.notif_minutes, 2),unread=true,action=stringResource(R.string.booking_reserve),badge=pluralStringResource(R.plurals.live_seats_left, 2, 2)),
    NotificationItem("saved",stringResource(R.string.notif_demo_saved),stringResource(R.string.notif_demo_saved_body),NotificationCategory.Matches,NotificationGlyph.Heart,stringResource(R.string.notif_minutes, 14),unread=true,action=stringResource(R.string.notif_view_offer),badge=stringResource(R.string.notif_demo_saved_badge)),
    NotificationItem("request",stringResource(R.string.notif_demo_request),stringResource(R.string.notif_demo_request_body),NotificationCategory.Bookings,NotificationGlyph.Car,stringResource(R.string.notif_hours, 1),action=stringResource(R.string.notif_view_request),badge=stringResource(R.string.booking_seats, 1)),
    NotificationItem("booking",stringResource(R.string.notif_demo_booking),stringResource(R.string.notif_demo_booking_body),NotificationCategory.Bookings,NotificationGlyph.Check,stringResource(R.string.notif_yesterday),earlier=true),
    NotificationItem("review",stringResource(R.string.notif_demo_review),stringResource(R.string.notif_demo_review_body),NotificationCategory.Bookings,NotificationGlyph.Star,stringResource(R.string.notif_demo_monday),earlier=true),
)

@Preview(name="Notifications",widthDp=390,heightDp=844)
@Preview(name="Notifications narrow",widthDp=320,heightDp=720,fontScale=1.3f)
@Preview(name="Notifications wide",widthDp=600,heightDp=900)
@Preview(name = "Notifications dark", widthDp = 390, heightDp = 844, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NotificationPreview() { UMPoolingTheme { DemoNotificationScreen({}, {}) } }
