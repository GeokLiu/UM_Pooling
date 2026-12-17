package com.fopgang.umpooling.booking

import com.fopgang.umpooling.ui.theme.brandSurface
import com.fopgang.umpooling.ui.theme.brandInk
import com.fopgang.umpooling.ui.theme.PoolDesign
import com.fopgang.umpooling.ui.theme.lightBrandGlow
import com.fopgang.umpooling.ui.theme.darkBrandBackdrop
import com.fopgang.umpooling.ui.theme.darkBrandGlass
import com.fopgang.umpooling.ui.theme.darkBrandAction
import com.fopgang.umpooling.ui.theme.LocalBrandPalette

import androidx.annotation.StringRes
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fopgang.umpooling.R
import com.fopgang.umpooling.ui.components.*
import com.fopgang.umpooling.ui.theme.UMPoolingTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class MyTripStatus(@StringRes val labelRes: Int) {
    Pending(R.string.trips_pending),
    Confirmed(R.string.confirmed),
    Active(R.string.trips_active),
    Completed(R.string.trips_completed),
    Cancelled(R.string.trips_cancelled),
}
data class MyTripItem(
    val id: String,
    val status: MyTripStatus,
    val origin: String?,
    val destination: String?,
    val departure: String = "",
    val reference: String = "",
    val vehicle: String = "",
    val seats: Int? = null,
    val costPerSeat: Double? = null,
    @StringRes val statusLabelRes: Int? = null,
    val summary: String = "",
    val availableSeats: Int? = null,
    val detailRoute: String,
    val chatRoute: String? = null,
    val sosRoute: String? = null,
)

/** Responsive trip list. Resource IDs/routes remain separate from display text. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyTripsScreen(
    trips: List<MyTripItem>,
    navigate: (String) -> Unit,
    onSos: (MyTripItem) -> Unit = {it.sosRoute?.let {route->navigate(route+"?prepared=true")}},
    loading: Boolean = false,
    error: String? = null,
    refresh: (() -> Unit)? = null,
) {
    val dark = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    var filter by rememberSaveable { mutableStateOf<MyTripStatus?>(null) }
    val visible=trips.filter {filter == null || it.status == filter}
        .sortedBy {when(it.status) {MyTripStatus.Active->0;MyTripStatus.Confirmed->1;MyTripStatus.Pending->2;else->3}}
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp,
        LocalTextStyle provides LocalTextStyle.current.copy(fontFamily=RideFont,fontSize=13.sp,lineHeight=18.sp,color=TripsInk.brandInk)) {
        Box(Modifier.fillMaxSize().background(Color(0xFFFCE9E0).brandSurface).darkBrandBackdrop().lightBrandGlow {
            val top=Brush.linearGradient(listOf(Color(0xFFFFFCF9),Color(0xFFFBD5CA)),Offset.Zero,Offset(size.width,size.height*.24f))
            val light=Brush.radialGradient(listOf(Color(0xFFFDECE3),Color.Transparent),Offset(0f,size.height*.68f),size.width*1.5f)
            onDrawBehind {drawRect(top);drawRect(light)}
        }) {
            Column(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(),
                    contentPadding=PaddingValues(start=20.dp,end=20.dp,top=38.dp,bottom=24.dp + LocalCommuterNavigationPadding.current),
                    verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    item {
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                            Text(stringResource(R.string.my_trips),Modifier.weight(1f),fontSize=29.sp,lineHeight=36.sp,fontWeight=FontWeight.ExtraBold)
                            Surface(onClick={navigate("notifications")},modifier=Modifier.size(if (dark) 48.dp else 46.dp).darkBrandGlass(CircleShape),
                                shape=CircleShape,color=if (dark) Color.Transparent else Color.White.copy(alpha=.25f).brandSurface,
                                border=if (dark) null else BorderStroke(1.dp,Color.White)) {
                                Box(contentAlignment=Alignment.Center) {
                                    FeatureIcon(FeatureSymbol.Bell, tint=if (dark) Color.White else PoolDesign.Strong,
                                        description=stringResource(R.string.notifications))
                                    Box(Modifier.align(Alignment.TopEnd).padding(top=11.dp,end=12.dp)
                                        .size(9.dp).background(Color(0xFFF36955),RoundedCornerShape(3.dp))
                                        .border(1.dp,Color.White,RoundedCornerShape(3.dp)))
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            (listOf(null) + MyTripStatus.entries.filter { status ->
                                status in listOf(MyTripStatus.Pending, MyTripStatus.Confirmed, MyTripStatus.Active) || trips.any { it.status == status }
                            }).forEach { status ->
                                val count=trips.count {it.status == status}
                                val selected = filter == status
                                val treatment = if (selected) Modifier.darkBrandAction(CircleShape) else Modifier.darkBrandGlass(CircleShape)
                                val labelColor = if (selected) {
                                    if (dark) colors.onPrimary else Color.White
                                } else TripsInk.brandInk
                                Surface(selected=selected,onClick={filter = status},shape=CircleShape,modifier=treatment,
                                    color=if (dark) Color.Transparent else if (selected) TripsInk else Color.White.copy(alpha=.5f).brandSurface,
                                    border=if (dark || selected) null else BorderStroke(1.dp,Color.White)) {
                                    Row(Modifier.heightIn(min=34.dp).padding(horizontal=16.dp,vertical=8.dp),
                                        verticalAlignment=Alignment.CenterVertically) {
                                        Text(stringResource(status?.labelRes ?: R.string.ui_all),fontSize=13.sp,fontWeight=FontWeight.SemiBold,color=labelColor)
                                        if(status != null) Text(" $count",color=if (selected) labelColor else if (dark) colors.primary else Color(0xFFCF4F35),fontSize=13.sp,fontWeight=FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    if(loading) item {LinearProgressIndicator(Modifier.fillMaxWidth())}
                    if(error!=null) item {
                        Text(error,color=MaterialTheme.colorScheme.error)
                        refresh?.let {TextButton(it) {Text(stringResource(R.string.booking_retry))}}
                    }
                    if(visible.isEmpty() && !loading) item {
                        val shape = RoundedCornerShape(25.dp)
                        Surface(Modifier.darkBrandGlass(shape, highlighted = true), shape=shape,
                            color=if (dark) Color.Transparent else Color.White.copy(alpha=.7f).brandSurface) {
                            Column(Modifier.fillMaxWidth().padding(24.dp)) {
                                Text(stringResource(R.string.trips_empty),fontWeight=FontWeight.Bold,fontSize=17.sp)
                                Text(stringResource(if (filter == null) R.string.trips_empty_all else R.string.trips_empty_filter))
                                Surface(
                                    onClick = { navigate("find_ride") },
                                    modifier = Modifier.padding(top = 8.dp).darkBrandAction(CircleShape),
                                    shape = CircleShape,
                                    color = if (dark) Color.Transparent else Color.Black,
                                ) {
                                    Text(
                                        stringResource(R.string.find_ride),
                                        Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        color = if (dark) colors.onPrimary else Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        lineHeight = 12.sp,
                                    )
                                }
                            }
                        }
                    }
                    items(visible,key={it.id}) {trip->
                        when(trip.status) {
                            MyTripStatus.Active -> ActiveTripCard(trip,navigate) {onSos(trip)}
                            MyTripStatus.Pending -> PendingTripCard(trip,navigate)
                            else -> BookingTripCard(trip,navigate)
                        }
                    }
                }
            }
        }
    }
}

private val TripsInk=Color(0xFF272322)
private val TripsMuted=Color(0xFF805F55)

@Composable
private fun TripPill(label:String, dark:Boolean=false, active:Boolean=false) {
    val night = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    val tone = when {
        night && active -> colors.primary
        night -> colors.primaryContainer
        active -> Color(0xFFF8755E)
        dark -> Color(0xFF322B28)
        else -> Color.White
    }
    val ink = when {
        night && active -> colors.onPrimary
        night -> colors.onPrimaryContainer
        dark || active -> Color.White
        else -> TripsMuted
    }
    Surface(shape=CircleShape,color=tone) {
        Row(Modifier.padding(horizontal=10.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically) {
            if(active) {Box(Modifier.size(6.dp).background(ink,CircleShape));Spacer(Modifier.width(6.dp))}
            Text(label,fontWeight=FontWeight.Bold,fontSize=11.sp,lineHeight=14.sp,
                color=ink)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveTripCard(trip:MyTripItem,navigate:(String)->Unit,sos:()->Unit) {
    val dark = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(26.dp)
    Surface(onClick={navigate(trip.detailRoute)},shape=shape,
        modifier=Modifier.darkBrandGlass(shape, highlighted = true),
        color=if (dark) Color.Transparent else Color.White.copy(alpha=.75f).brandSurface,
        border=if (dark) null else BorderStroke(1.dp,Color.White)) {
        Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
                verticalArrangement=Arrangement.spacedBy(6.dp)) {
                TripPill(stringResource(R.string.trips_active_label),active=true)
                Text(trip.departure,color=TripsMuted.brandInk,fontSize=11.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=4.dp))
            }
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    Text("${trip.originLabel()} → ${trip.destinationLabel()}",fontSize=14.sp,lineHeight=19.sp,fontWeight=FontWeight.Bold)
                    Text(listOf(trip.vehicle,trip.seats?.let { pluralStringResource(R.plurals.home_seats, it, it) }.orEmpty()).filter {it.isNotBlank()}.joinToString(" · "),
                        color=TripsMuted.brandInk,fontSize=11.sp)
                }
                trip.chatRoute?.let {route->
                    Surface(onClick={navigate(route)},modifier=Modifier.padding(start=8.dp).size(38.dp).darkBrandGlass(CircleShape, highlighted = true),
                        shape=CircleShape,color=if (dark) Color.Transparent else Color(0xFFFDDACD)) {
                        Box(contentAlignment=Alignment.Center) {MessageOutline()}
                    }
                }
            }
            if(trip.sosRoute!=null) HoldSosControl(trip.id,sos)
            else TextButton({navigate(trip.detailRoute)}) {Text(stringResource(R.string.ui_view_trip))}
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookingTripCard(trip:MyTripItem,navigate:(String)->Unit) {
    val dark = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(26.dp)
    Surface(onClick={navigate(trip.detailRoute)},shape=shape,
        modifier=Modifier.darkBrandGlass(shape, highlighted = true),
        color=if (dark) Color.Transparent else Color.White.copy(alpha=.78f).brandSurface,
        border=if (dark) null else BorderStroke(1.dp,Color.White)) {
        Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
            FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalArrangement=Arrangement.spacedBy(6.dp)) {
                TripPill(stringResource(trip.statusLabelRes ?: when (trip.status) {
                    MyTripStatus.Confirmed -> R.string.trips_confirmed_label
                    MyTripStatus.Completed -> R.string.trips_completed_label
                    else -> R.string.trips_cancelled_label
                }),dark=true)
                Text(trip.reference,Modifier.padding(top=3.dp),color=TripsMuted.brandInk,fontSize=11.sp,fontWeight=FontWeight.Bold)
            }
            Box(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(start=26.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Text(trip.originLabel(),fontSize=14.sp,fontWeight=FontWeight.Bold)
                        Text(trip.departure,color=TripsMuted.brandInk,fontSize=11.sp,fontWeight=FontWeight.SemiBold)
                    }
                    Text(trip.destinationLabel(),fontSize=14.sp,fontWeight=FontWeight.Bold)
                }
                RouteDots(Modifier.matchParentSize())
            }
            HorizontalDivider(color=if (dark) colors.outline else Color(0xFFEED4C8))
            FlowRow(Modifier.fillMaxWidth().padding(top=5.dp),horizontalArrangement=Arrangement.SpaceBetween,
                verticalArrangement=Arrangement.spacedBy(8.dp)) {
                val cost=trip.costPerSeat
                val summary = trip.summaryLabel()
                val breakdown = if (trip.seats != null && cost != null) {
                    stringResource(R.string.trips_price_breakdown,
                        pluralStringResource(R.plurals.home_seats, trip.seats, trip.seats), money(cost), trip.seats)
                } else null
                Text(buildAnnotatedString {
                    if (breakdown != null && trip.seats != null && cost != null) {
                        append(breakdown)
                        append(" ")
                        withStyle(SpanStyle(fontWeight=FontWeight.Bold,color=TripsInk.brandInk)) {append("RM${money(cost*trip.seats)}")}
                    } else append(summary)
                },
                    Modifier.padding(top=8.dp),fontSize=12.sp,color=Color(0xFF6F5A52).brandInk)
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    trip.chatRoute?.let {route->Surface(onClick={navigate(route)},shape=CircleShape,
                        modifier=Modifier.darkBrandGlass(CircleShape),color=if (dark) Color.Transparent else Color.White) {
                        Text(stringResource(R.string.trips_message_driver),Modifier.padding(horizontal=12.dp,vertical=9.dp),fontWeight=FontWeight.Bold,color=TripsInk.brandInk,fontSize=11.sp)
                    }}
                    Surface(onClick={navigate(trip.detailRoute)},shape=CircleShape,
                        modifier=Modifier.darkBrandAction(CircleShape),color=if (dark) Color.Transparent else TripsInk) {
                        Text(stringResource(if (trip.status == MyTripStatus.Confirmed && trip.statusLabelRes == null) R.string.trips_ticket else R.string.ui_details),
                            Modifier.padding(horizontal=12.dp,vertical=9.dp),color=if (dark) colors.onPrimary else Color.White,fontSize=11.sp,fontWeight=FontWeight.SemiBold)
                    }
                }
            }
            Text(stringResource(R.string.trips_contribution_note),color=TripsMuted.brandInk,fontSize=10.sp,lineHeight=14.sp)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PendingTripCard(trip:MyTripItem,navigate:(String)->Unit) {
    val shape=RoundedCornerShape(26.dp)
    val dark = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    val dashColor = if (dark) colors.primary.copy(alpha = .8f) else Color(0xFFE8A38F)
    Surface(onClick={navigate(trip.detailRoute)},shape=shape,color=if (dark) Color.Transparent else Color.White.copy(alpha=.65f).brandSurface,
        modifier=Modifier.darkBrandGlass(shape, outlined = false).drawWithCache {
            val outline=shape.createOutline(size,layoutDirection,this)
            onDrawWithContent {
                drawContent()
                drawOutline(outline,dashColor,style=Stroke(1.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(),3.dp.toPx()))))
            }
        }) {
        Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalArrangement=Arrangement.spacedBy(6.dp)) {
                TripPill(stringResource(trip.statusLabelRes ?: R.string.trips_pending_group))
                Text(trip.departure,color=TripsMuted.brandInk,fontSize=11.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=4.dp))
            }
            Text(stringResource(R.string.trips_pickup_route, trip.originLabel(), trip.destinationLabel()),fontSize=14.sp,lineHeight=19.sp,fontWeight=FontWeight.Bold)
            FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                Text(trip.summaryLabel(),color=Color(0xFF6F5A52).brandInk,fontSize=12.sp)
                TextButton({navigate(trip.detailRoute)},contentPadding=PaddingValues(0.dp),modifier=Modifier.heightIn(min=24.dp)) {
                    Text(stringResource(if (trip.statusLabelRes == null) R.string.trips_review_offer else R.string.ui_view_details),color=if (dark) colors.primary else Color(0xFFA9442F),fontWeight=FontWeight.Bold,fontSize=11.sp)
                }
            }
            Text(stringResource(if (trip.statusLabelRes == R.string.trips_your_offer) R.string.trips_manage_offer else R.string.trips_no_seat_reserved),color=TripsMuted.brandInk,fontSize=10.sp,lineHeight=14.sp)
        }
    }
}

@Composable
private fun HoldSosControl(id:String,activate:()->Unit) {
    val holdLabel = stringResource(R.string.trips_hold_sos)
    val openLabel = stringResource(R.string.trips_open_sos)
    val scope=rememberCoroutineScope()
    val action by rememberUpdatedState(activate)
    var holding by remember {mutableStateOf(false)}
    Box(Modifier.fillMaxWidth().heightIn(min=44.dp).background(
        Brush.horizontalGradient(listOf(Color(0xFF934A3D),Color(0xFF2B1713))),CircleShape)
        .semantics {
            contentDescription=holdLabel
            customActions=listOf(CustomAccessibilityAction(openLabel){action();true})
        }
        .pointerInput(id) {
            detectTapGestures(onPress={
                holding=true
                val job=scope.launch {delay(3000);action()}
                try {tryAwaitRelease()} finally {job.cancel();holding=false}
            })
        }.padding(horizontal=16.dp,vertical=11.dp),contentAlignment=Alignment.Center) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
            Text("⚠",color=Color.White,fontSize=16.sp)
            Text(if(holding) stringResource(R.string.trips_keep_holding) else holdLabel,fontSize=14.sp,fontWeight=FontWeight.Bold,color=Color.White)
        }
    }
}

@Composable
private fun MessageOutline() {
    val tint = if (LocalBrandPalette.current.dark) MaterialTheme.colorScheme.primary else Color(0xFFBC442D)
    Canvas(Modifier.size(19.dp)) {
        val p=Path().apply {
            moveTo(size.width*.18f,size.height*.75f);cubicTo(0f,size.height*.1f,size.width,size.height*.05f,size.width*.8f,size.height*.65f)
            quadraticTo(size.width*.65f,size.height*.95f,size.width*.33f,size.height*.8f)
            lineTo(size.width*.15f,size.height*.85f);close()
        }
        drawPath(p,tint,style=Stroke(1.5.dp.toPx(),cap=StrokeCap.Round))
    }
}
@Composable
private fun RouteDots(modifier:Modifier) {
    val dark = LocalBrandPalette.current.dark
    val pin = TripsInk.brandInk
    val pinCenter = if (dark) MaterialTheme.colorScheme.surface else Color.White
    Canvas(modifier) {
        val x=7.5.dp.toPx()
        drawCircle(Color(0xFFF36D57),5.dp.toPx(),Offset(x,7.dp.toPx()),style=Stroke(3.dp.toPx()))
        val pinY=size.height-7.dp.toPx()
        drawLine(Color(0xFFE5B2A1),Offset(x,15.dp.toPx()),Offset(x,pinY-8.dp.toPx()),1.5.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(),3.dp.toPx())))
        val p=Path().apply {moveTo(x,pinY+5.dp.toPx());cubicTo(x-7.dp.toPx(),pinY-3.dp.toPx(),x-5.dp.toPx(),pinY-6.dp.toPx(),x,pinY-6.dp.toPx());cubicTo(x+5.dp.toPx(),pinY-6.dp.toPx(),x+7.dp.toPx(),pinY-3.dp.toPx(),x,pinY+5.dp.toPx())}
        drawPath(p,pin)
        drawCircle(pinCenter,1.dp.toPx(),Offset(x,pinY-3.dp.toPx()))
    }
}
@Composable
private fun MyTripItem.originLabel() = origin ?: stringResource(R.string.trips_pickup_missing)

@Composable
private fun MyTripItem.destinationLabel() = destination ?: stringResource(R.string.trips_destination_missing)

@Composable
private fun MyTripItem.summaryLabel(): String {
    val count = availableSeats
    val cost = costPerSeat
    return when {
        count != null && cost != null -> stringResource(
            R.string.trips_offer_summary,
            pluralStringResource(R.plurals.trips_seats_available, count, count),
            money(cost),
        )
        statusLabelRes == R.string.trips_pending_booking -> stringResource(R.string.trips_awaiting_booking)
        else -> summary
    }
}

internal fun money(value:Double)=java.text.DecimalFormat("0.##").format(value)

@Composable
internal fun demoTripItems()=listOf(
    MyTripItem("demo-active",MyTripStatus.Active,"Kolej Kediaman 10","FSKTM",stringResource(R.string.trips_demo_started),
        vehicle="Toyota Vios · WXY 1234",seats=1,detailRoute="active_trip/demo-active",chatRoute="chat/booking/demo-active",sosRoute="sos/demo-active"),
    MyTripItem("demo-confirmed",MyTripStatus.Confirmed,"Kolej Kediaman 10",stringResource(R.string.trips_demo_faculty),stringResource(R.string.trips_demo_wed),"UMP–2841",
        seats=2,costPerSeat=4.0,detailRoute=BookingRoute.Ticket(DemoRideIds.CONFIRMED_BOOKING).encode(),
        chatRoute="chat/booking/"+DemoRideIds.CONFIRMED_BOOKING),
    MyTripItem("demo-pending",MyTripStatus.Pending,"Kolej Kediaman 10","FSKTM",stringResource(R.string.trips_demo_thu),
        summary=stringResource(R.string.trips_demo_summary),detailRoute=BookingRoute.OfferDetails(DemoRideIds.HOME_OFFER).encode()),
)

@Preview(name="My Trips",widthDp=390,heightDp=844)
@Preview(name="My Trips dark",widthDp=390,heightDp=844,uiMode=android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Preview(name="My Trips narrow",widthDp=320,heightDp=720,fontScale=1.3f)
@Preview(name="My Trips wide",widthDp=600,heightDp=900)
@Composable
private fun MyTripsPreview() { UMPoolingTheme {MyTripsScreen(demoTripItems(),{})} }
