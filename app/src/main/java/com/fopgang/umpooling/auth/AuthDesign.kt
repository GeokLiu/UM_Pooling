package com.fopgang.umpooling.auth

import com.fopgang.umpooling.ui.theme.brandSurface
import com.fopgang.umpooling.ui.theme.brandInk
import com.fopgang.umpooling.ui.theme.lightBrandGlow
import com.fopgang.umpooling.ui.theme.LocalBrandPalette
import com.fopgang.umpooling.ui.theme.darkBrandBackdrop
import com.fopgang.umpooling.ui.theme.darkBrandGlass
import com.fopgang.umpooling.ui.theme.darkBrandAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fopgang.umpooling.ui.theme.PoolDesign
import com.fopgang.umpooling.R
import com.fopgang.umpooling.ui.components.FigmaIcon

internal val AuthInk = Color(0xFF27211E)
internal val AuthMuted = Color(0xFF7D6B63)
internal val AuthAccent = Color(0xFFBD482B)
internal val AuthText = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp, lineHeight = 20.sp, color = AuthInk)

@Composable
internal fun AuthDesignPage(content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalTextStyle provides LocalBrandPalette.current.style(AuthText), LocalMinimumInteractiveComponentSize provides 0.dp) {
        Column(Modifier.fillMaxSize().background(Color(0xFFFCEBE3).brandSurface).darkBrandBackdrop().lightBrandGlow {
            val light = Brush.radialGradient(listOf(Color.White, Color.Transparent), Offset.Zero, size.width * .8f)
            val peach = Brush.radialGradient(listOf(Color(0xFFF8C9BB), Color.Transparent),
                Offset(size.width, size.height * .25f), size.width * .85f)
            val bottom = Brush.radialGradient(listOf(Color(0xFFFBD0C0), Color.Transparent),
                Offset(0f, size.height), size.width * .65f)
            onDrawBehind { drawRect(light); drawRect(peach); drawRect(bottom) }
        }.imePadding().verticalScroll(rememberScrollState()), content = content)
    }
}

@Composable
internal fun AuthBack(back: () -> Unit) {
    val dark = LocalBrandPalette.current.dark
    Surface(Modifier.darkBrandGlass(CircleShape), shape = CircleShape,
        color = if (dark) Color.Transparent else Color(0xFFFFF9F6).brandSurface,
        border = if (dark) null else BorderStroke(1.dp, Color(0xFFF6D7CA)),
        shadowElevation = if (dark) 0.dp else 3.dp) {
        IconButton(back, Modifier.size(if (dark) 48.dp else 46.dp)) {
            if (dark) Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = AuthInk.brandInk)
            else FigmaIcon(R.drawable.login_frame, Modifier.size(20.dp), stringResource(R.string.back))
        }
    }
}

@Composable
internal fun AuthChoice(label: String, selected: Boolean, modifier: Modifier = Modifier, action: () -> Unit) {
    val dark = LocalBrandPalette.current.dark
    val treatment = if (selected) modifier.darkBrandAction(CircleShape) else modifier
    Surface(selected = selected, onClick = action, modifier = treatment, shape = CircleShape,
        color = if (selected && !dark) Color(0xFF352D29) else Color.Transparent,
        shadowElevation = if (selected && !dark) 7.dp else 0.dp) {
        Box(Modifier.heightIn(min = 38.dp).then(if (selected && !dark) Modifier.background(
            Brush.verticalGradient(listOf(Color(0xFF5C5049), Color(0xFF292321)))) else Modifier),
            contentAlignment = Alignment.Center) {
            Text(label, Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = if (selected && dark) MaterialTheme.colorScheme.onPrimary else if (selected) Color.White else AuthInk.brandInk,
                fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun AuthTabs(register: Boolean, navigate: (String) -> Unit) {
    val dark = LocalBrandPalette.current.dark
    Surface(Modifier.width(232.dp).darkBrandGlass(CircleShape), shape = CircleShape,
        color = if (dark) Color.Transparent else Color(0xFFFFF4EE).brandSurface,
        border = if (dark) null else BorderStroke(1.dp, Color.White),
        shadowElevation = if (dark) 0.dp else 6.dp) {
        Row(Modifier.padding(5.dp)) {
            AuthChoice(stringResource(R.string.login), !register, Modifier.weight(1f)) { navigate("login") }
            AuthChoice(stringResource(R.string.register), register, Modifier.weight(1f)) { navigate("register") }
        }
    }
}

@Composable
internal fun AuthAction(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, secondary: Boolean = false, action: () -> Unit) {
    val dark = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    val treatment = when {
        !enabled -> Modifier
        secondary -> Modifier.darkBrandGlass(CircleShape)
        else -> Modifier.darkBrandAction(CircleShape)
    }
    Button(action, modifier.fillMaxWidth().heightIn(min = 56.dp).then(treatment), enabled = enabled, shape = CircleShape,
        border = if (secondary && !dark) BorderStroke(1.dp, Color(0xFFF2CABB)) else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (dark) Color.Transparent else if (secondary) Color(0xFFFFF7F3).brandSurface else Color.Black,
            contentColor = if (secondary) AuthInk.brandInk else if (dark) colors.onPrimary else Color.White,
            disabledContainerColor = if (dark) colors.surfaceVariant else Color(0xFF655952),
            disabledContentColor = Color.White.copy(alpha = .7f)
        ),
        elevation = if (dark) null else ButtonDefaults.buttonElevation(defaultElevation = if (secondary) 2.dp else 12.dp)) {
        Text(label, fontFamily = FontFamily.SansSerif, fontSize = 17.sp, fontWeight = FontWeight.Bold,
            color = LocalContentColor.current)
    }
}

@Composable
internal fun AuthInput(label: String, value: String, onChange: (String) -> Unit, hint: String,
    password: Boolean = false, showEye: Boolean = true, tall: Boolean = false, keyboardType: KeyboardType = KeyboardType.Text, enabled: Boolean = true) {
    val dark = LocalBrandPalette.current.dark
    var visible by rememberSaveable { mutableStateOf(false) }
    Column {
        Text(label, Modifier.padding(start = 6.dp).clearAndSetSemantics {},
            fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Surface(Modifier.fillMaxWidth().darkBrandGlass(CircleShape), shape = CircleShape,
            color = if (dark) Color.Transparent else Color(0xFFFFF7F3).brandSurface,
            border = if (dark) null else BorderStroke(1.dp, Color(0xFFF7CDBB)),
            shadowElevation = if (dark) 0.dp else 3.dp) {
            Row(Modifier.height(if (tall) 57.dp else 53.dp).padding(start = 50.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(value, onChange, Modifier.weight(1f).semantics { contentDescription = label },
                    textStyle = LocalBrandPalette.current.style(AuthText).copy(fontSize = 16.sp), singleLine = true, enabled = enabled,
                    keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboardType),
                    visualTransformation = if (password && !visible) PasswordVisualTransformation() else VisualTransformation.None,
                    cursorBrush = SolidColor(AuthInk.brandInk), decorationBox = { inner ->
                        if (value.isEmpty()) Text(hint, fontSize = 16.sp, color = PoolDesign.Placeholder.brandInk)
                        inner()
                    })
                if (password && showEye) IconButton({ visible = !visible }, Modifier.size(48.dp)) {
                    val actionLabel = if (visible) R.string.hide_password else R.string.show_password
                    FigmaIcon(R.drawable.login_frame3, Modifier.size(19.dp), stringResource(actionLabel))
                }
            }
        }
    }
}
