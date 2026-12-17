package com.fopgang.umpooling.booking

import com.fopgang.umpooling.ui.theme.LocalBrandPalette
import com.fopgang.umpooling.ui.theme.darkBrandBackdrop
import com.fopgang.umpooling.ui.theme.darkBrandGlass
import com.fopgang.umpooling.ui.theme.darkBrandAction

import com.fopgang.umpooling.ui.theme.brandSurface
import com.fopgang.umpooling.ui.theme.brandInk
import com.fopgang.umpooling.ui.theme.lightBrandGlow

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import com.fopgang.umpooling.R

internal val RideInk = Color(0xFF282320)
internal val RideMuted = Color(0xFF75665F)
internal val RideAccent = Color(0xFFF38D74)
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
internal val RideFont = FontFamily(*listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold).map {
    Font(R.font.plus_jakarta_sans, weight = it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
}.toTypedArray())

@Composable
internal fun RidePage(content: @Composable ColumnScope.() -> Unit) {
    ProvideTextStyle(TextStyle(fontFamily = RideFont, fontSize = 14.sp, lineHeight = 19.sp, color = RideInk.brandInk)) {
        Box(Modifier.fillMaxSize().background(Color(0xFFFDEAE2).brandSurface).darkBrandBackdrop().lightBrandGlow {
            val glow = Brush.radialGradient(listOf(Color(0xFFF9CDBF), Color.Transparent), Offset(size.width, size.height * .18f), size.width)
            val light = Brush.radialGradient(listOf(Color.White, Color.Transparent), Offset.Zero, size.width)
            onDrawBehind { drawRect(glow); drawRect(light) }
        }, contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .safeDrawingPadding().imePadding(), content = content)
        }
    }
}
@Composable
internal fun Glass(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(30.dp)
    val dark = LocalBrandPalette.current.dark
    Surface(modifier.fillMaxWidth().darkBrandGlass(shape, highlighted = true), shape = shape,
        color = if (dark) Color.Transparent else Color.White.copy(alpha = .48f),
        border = if (dark) null else BorderStroke(1.dp, Color.White),
        shadowElevation = 0.dp) { Column(Modifier.padding(16.dp), content = content) }
}
@Composable
internal fun RideHeader(title: String, back: () -> Unit, centered: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(top = 38.dp, bottom = 0.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(modifier = Modifier.darkBrandGlass(CircleShape), shape = CircleShape, color = if (LocalBrandPalette.current.dark) Color.Transparent else Color.White.copy(alpha = .85f), border = if (LocalBrandPalette.current.dark) null else BorderStroke(1.dp, Color(0xFFF5D7CA))) {
            IconButton(back, Modifier.size(48.dp)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = RideInk.brandInk) }
        }
        Text(title, Modifier.weight(1f).semantics { heading() }, textAlign = if (centered) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Start, fontSize = if (centered) 20.sp else 23.sp, fontWeight = FontWeight.ExtraBold)
        if (centered) Surface(shape = CircleShape, color = Color.White.copy(alpha = .85f)) { IconButton({}) { Text("•••", fontSize = 20.sp) } }
    }
}
@Composable
internal fun RideAction(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, action: () -> Unit) {
    val dark = LocalBrandPalette.current.dark
    val buttonSize = modifier.fillMaxWidth().heightIn(min = 56.dp)
    if (dark && enabled) {
        Surface(
            onClick = action,
            modifier = buttonSize.darkBrandAction(CircleShape).semantics { role = Role.Button },
            shape = CircleShape,
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Box(Modifier.padding(horizontal = 24.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                Text(label, color = LocalContentColor.current, fontSize = 16.sp,
                    fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    } else {
        Button(
            action, buttonSize, enabled = enabled, shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = Color.Black, contentColor = Color.White),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 12.dp)
        ) {
            Text(label, color = LocalContentColor.current, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

