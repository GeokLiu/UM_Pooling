package com.fopgang.umpooling.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fopgang.umpooling.R
import com.fopgang.umpooling.ai.GreenCommuterTier
import com.fopgang.umpooling.data.UmAffiliation
import com.fopgang.umpooling.data.UmEmail
import com.fopgang.umpooling.ui.components.*
import com.fopgang.umpooling.ui.theme.*
import java.util.Locale

@Composable
fun ProfileScreen(
    navigate: (String) -> Unit,
    unavailable: () -> Unit,
    message: (Int) -> Unit,
    notifications: Boolean = true,
    onNotificationsChange: (Boolean) -> Unit = {},
    onLogout: () -> Unit,
    name: String? = null,
    role: String? = null,
    rides: String? = null,
    rating: String? = null,
    co2: String? = null,
    tier: String? = null,
    impact: ImpactSummary = ImpactSummary.from(null, null),
    email: String? = null,
    notificationsEditable: Boolean = true
) {
    val dark = LocalBrandPalette.current.dark
    val statsDivider = if (dark) MaterialTheme.colorScheme.primary.copy(alpha = .45f) else Color(0xFFF4CBBB)
    CompositionLocalProvider(
        LocalTextStyle provides TextStyle(
            fontFamily = FontFamily.SansSerif,
            color = Ink.brandInk
        ),
        LocalMinimumInteractiveComponentSize provides 0.dp
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xFFFCEAE2).brandSurface).darkBrandBackdrop()
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .lightBrandGlow {
                        val base = Brush.verticalGradient(
                            0f to Color(0xFFFF9E9B),
                            .28f to Color(0xFFFF8D89),
                            .43f to Color.Transparent,
                            1f to Color.Transparent
                        )
                        val glow = Brush.radialGradient(
                            listOf(Color(0xFFDA6952), Color.Transparent),
                            Offset(size.width * .87f, 0f),
                            size.width * .58f
                        )
                        val lower = Brush.radialGradient(
                            listOf(Color(0xFFCD654E), Color.Transparent),
                            Offset(0f, size.height * .27f),
                            size.width * .5f
                        )
                        onDrawBehind {
                            drawRect(base)
                            drawRect(glow)
                            drawRect(lower)
                        }
                    }
            )

            PageColumn(Modifier.padding(top = 25.dp)) {
                // Profile header
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box {
                        ProfileAvatar(name, Modifier.clearAndSetSemantics {})

                        Surface(
                            Modifier.align(Alignment.BottomEnd),
                            shape = CircleShape,
                            color = Color(0xFFF8C4B0),
                            border = BorderStroke(2.dp, Ink)
                        ) {
                            FigmaIcon(
                                R.drawable.profile_frame7,
                                Modifier
                                    .padding(6.dp)
                                    .size(14.dp)
                            )
                        }
                    }

                    Text(
                        name?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.profile_name_unset),
                        modifier = Modifier.semantics { heading() },
                        fontSize = 24.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        verifiedBadge(email)?.let { badge ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = .2f).brandSurface,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = .6f))
                            ) {
                                Text(
                                    stringResource(badge),
                                    Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            onClick = { navigate("tier") },
                            color = Color(0xFFF9CAB3),
                            shape = CircleShape
                        ) {
                            Row(
                                Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FigmaIcon(
                                    R.drawable.profile_frame8,
                                    Modifier.size(14.dp)
                                )
                                Text(
                                    tier ?: stringResource(
                                        R.string.tier_chip,
                                        stringResource(tierName(impact.tier)),
                                        impact.tier.level
                                    ),
                                    fontSize = 13.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF463027)
                                )
                            }
                        }
                    }

                    Text(
                        stringResource(roleLabel(role)),
                        Modifier
                            .fillMaxWidth(.76f)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color(0xFFFCEAE2),
                                        Color(0xFFFCEAE2),
                                        Color.Transparent
                                    )
                                ),
                                CircleShape
                            )
                            .padding(vertical = 7.dp),
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }

                // Stats & tier progress
                GlassCard(
                    Modifier.fillMaxWidth(),
                    containerColor = Color(0xFFFFF8F5),
                    opacity = .85f,
                    radius = 30.dp,
                    highlighted = true
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = if (dark) 10.dp else 0.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileStat(rides ?: impact.tripsText, R.string.rides, Modifier.weight(1f))
                        VerticalDivider(Modifier.height(34.dp), color = statsDivider)
                        ProfileStat(rating ?: impact.ratingText, R.string.rating, Modifier.weight(1f))
                        VerticalDivider(Modifier.height(34.dp), color = statsDivider)
                        ProfileStat(co2 ?: impact.co2Text, R.string.co2_saved, Modifier.weight(1f))
                    }

                    HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = statsDivider)

                    Text(
                        tierProgressText(impact),
                        Modifier
                            .fillMaxWidth()
                            .clickable { navigate("tier") }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = Muted.brandInk,
                        textAlign = TextAlign.Center
                    )
                }

                // Account & trip shortcuts
                GlassCard(
                    Modifier.fillMaxWidth(),
                    containerColor = Color(0xFFFFF8F5),
                    opacity = .85f,
                    radius = 30.dp
                ) {
                    ProfileRow(R.drawable.profile_frame, R.string.personal_details) { navigate("profile_setup") }
                    ProfileRow(R.drawable.profile_frame2, R.string.my_vehicle) { navigate("profile_setup") }
                    ProfileRow(R.drawable.profile_frame3, R.string.trusted_contacts) { navigate("emergency_contacts") }
                    ProfileRow(R.drawable.profile_frame4, R.string.ride_history) { navigate("ticket") }
                }

                // Settings and logout
                GlassCard(
                    Modifier
                        .fillMaxWidth()
                        .offset(y = (-12).dp),
                    containerColor = Color(0xFFFFF8F5),
                    opacity = .85f,
                    radius = 30.dp
                ) {
                    Row(
                        Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = Color(0xFFFFE2D4),
                            border = BorderStroke(1.dp, Color.White)
                        ) {
                            FigmaIcon(
                                R.drawable.profile_frame5,
                                Modifier
                                    .padding(10.dp)
                                    .size(18.dp)
                            )
                        }

                        Text(
                            stringResource(R.string.notifications),
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Button) { navigate("notification_settings") }
                                .padding(12.dp),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )

                        val pushNotificationsLabel = stringResource(R.string.four_push)
                        Switch(
                            checked = notifications,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .semantics { contentDescription = pushNotificationsLabel },
                            onCheckedChange = onNotificationsChange,
                            enabled = notificationsEditable,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = Color(0xFF3D302B),
                                checkedThumbColor = Color(0xFFFFF9F5),
                                checkedBorderColor = Color.Transparent
                            )
                        )
                    }

                    ProfileRow(R.drawable.profile_display, R.string.interface_and_display) {
                        navigate("interface_display")
                    }

                    ProfileRow(
                        R.drawable.profile_frame6,
                        R.string.logout,
                        showArrow = false,
                        click = onLogout
                    )
                }

                Spacer(Modifier.height(24.dp + LocalCommuterNavigationPadding.current))
            }
        }
    }
}

@Composable
internal fun ProfileAvatar(name: String?, modifier: Modifier = Modifier, size: Dp = 94.dp) {
    val scale = size.value / 94f
    val fontSize = (34 * scale).sp
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = Apricot,
        border = BorderStroke(3.dp * scale, Color.White.copy(alpha = .8f)),
        shadowElevation = 10.dp * scale,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                initials(name),
                fontSize = fontSize,
                lineHeight = fontSize,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF321C13)
            )
        }
    }
}

internal fun initials(name: String?): String =
    name.orEmpty().trim().split(' ').filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifEmpty { "UM" }

internal fun verifiedBadge(email: String?): Int? = when (UmEmail.affiliation(email)) {
    UmAffiliation.STUDENT -> R.string.verified_student
    UmAffiliation.STAFF -> R.string.verified_staff
    null -> null
}

internal fun tierName(tier: GreenCommuterTier): Int = when (tier) {
    GreenCommuterTier.NO_BADGE -> R.string.tier_name_none
    GreenCommuterTier.SEEDLING -> R.string.tier_name_seedling
    GreenCommuterTier.SPROUT -> R.string.tier_name_sprout
    GreenCommuterTier.SAPLING -> R.string.tier_name_sapling
    GreenCommuterTier.TREE -> R.string.tier_name_tree
    GreenCommuterTier.FOREST_GUARDIAN -> R.string.tier_name_forest
}

@Composable
private fun tierProgressText(impact: ImpactSummary): String {
    val next = impact.next ?: return stringResource(R.string.tier_progress_top)
    val nextName = stringResource(tierName(next))
    return when {
        impact.tripsToNext > 0 && impact.co2KgToNext > 0.0 -> pluralStringResource(
            R.plurals.tier_progress_both,
            impact.tripsToNext,
            impact.tripsToNext,
            String.format(Locale.US, "%.1f", impact.co2KgToNext),
            nextName
        )
        impact.tripsToNext > 0 -> pluralStringResource(
            R.plurals.tier_progress_trips,
            impact.tripsToNext,
            impact.tripsToNext,
            nextName
        )
        else -> stringResource(
            R.string.tier_progress_co2,
            String.format(Locale.US, "%.1f", impact.co2KgToNext),
            nextName
        )
    }
}

internal fun roleLabel(role: String?): Int = when (role) {
    "drivers" -> R.string.role_drivers
    "both" -> R.string.role_both
    "staffAnalyst" -> R.string.role_staff
    else -> R.string.role_passengers
}

@Composable
private fun ProfileStat(value: String, label: Int, modifier: Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 22.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            stringResource(label),
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Bold,
            color = Muted.brandInk
        )
    }
}

@Composable
private fun ProfileRow(
    icon: Int,
    label: Int,
    showArrow: Boolean = true,
    click: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = click)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(13.dp),
            color = Color(0xFFFFE0D2),
            border = if (label == R.string.trusted_contacts || label == R.string.logout) {
                null
            } else {
                BorderStroke(1.dp, Color.White)
            }
        ) {
            FigmaIcon(
                icon,
                Modifier
                    .padding(10.dp)
                    .size(18.dp)
            )
        }

        Text(
            stringResource(label),
            Modifier.weight(1f),
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            color = if (label == R.string.logout) Color(0xFFA83E2A).brandInk else Ink.brandInk
        )

        if (showArrow) {
            FigmaIcon(
                R.drawable.profile_frame1,
                Modifier.size(18.dp)
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Preview(name = "Profile dark", widthDp = 390, heightDp = 844, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ProfilePreview() {
    UMPoolingTheme {
        PeachBackground {
            ProfileScreen({}, {}, {}, onLogout = {})
        }
    }
}
