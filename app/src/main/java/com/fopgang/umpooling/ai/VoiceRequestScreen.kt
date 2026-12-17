package com.fopgang.umpooling.ai

import com.fopgang.umpooling.ui.theme.LocalBrandPalette
import com.fopgang.umpooling.ui.theme.darkBrandBackdrop
import com.fopgang.umpooling.ui.theme.darkBrandGlass
import com.fopgang.umpooling.ui.theme.brandInk
import com.fopgang.umpooling.ui.theme.lightBrandGlow

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fopgang.umpooling.R
import com.fopgang.umpooling.booking.CAMPUS_ZONE
import com.fopgang.umpooling.booking.FindRideCriteria
import com.fopgang.umpooling.booking.RideLocation
import com.fopgang.umpooling.ui.components.FigmaIcon
import com.fopgang.umpooling.ui.theme.UMPoolingTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun VoiceRequestScreen(
    back: () -> Unit,
    unavailable: () -> Unit,
    onManual: (String) -> Unit = { unavailable() },
    onConfirmCriteria: ((FindRideCriteria, String, Boolean, Boolean) -> Unit)? = null
) {
    var request by rememberSaveable { mutableStateOf("") }
    var isParsing by remember { mutableStateOf(false) }
    var holding by remember { mutableStateOf(false) }
    var awaitingSpeech by remember { mutableStateOf(false) }
    var finalSpeech by remember { mutableStateOf<String?>(null) }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var error by remember { mutableStateOf<Int?>(null) }
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0].toLanguageTag()
    val scope = rememberCoroutineScope()
    val parserRepository = remember { RideParserRepository() }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        error = if (granted) R.string.voice_hold_again else R.string.voice_permission_required
    }

    fun submit(text: String) {
        if (isParsing || text.isBlank()) return
        isParsing = true
        error = null
        scope.launch {
            try {
                val parsed = parserRepository.parseRideRequest(text).getOrNull()
                    ?: parserRepository.fallbackHeuristicParse(text)
                val date = parsed.departureDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                val time = parsed.departureTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
                val criteria = FindRideCriteria(
                    origin = RideLocation(parsed.origin.orEmpty()),
                    destination = RideLocation(parsed.destination.orEmpty()),
                    departureDate = date ?: LocalDate.now(CAMPUS_ZONE),
                    departureTime = time ?: LocalTime.now(CAMPUS_ZONE),
                    seats = parsed.seats.coerceIn(1, 4),
                )
                if (onConfirmCriteria == null) onManual(text)
                else onConfirmCriteria(criteria, text, date != null, time != null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = R.string.voice_parse_failed
            } finally {
                isParsing = false
            }
        }
    }

    fun endRecognition() {
        val current = recognizer
        recognizer = null
        current?.destroy()
        holding = false
        awaitingSpeech = false
    }

    fun finishSpeech(text: String?) {
        endRecognition()
        if (text.isNullOrBlank()) error = R.string.voice_no_speech
        else {
            request = text
            submit(text)
        }
    }

    fun startSpeech(): Boolean {
        if (isParsing || recognizer != null) return false
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            error = R.string.voice_unavailable
            return false
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.RECORD_AUDIO)
            return false
        }
        error = null
        finalSpeech = null
        return try {
            val session = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = session
            session.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit

                override fun onPartialResults(partialResults: Bundle?) {
                    if (recognizer === session) {
                        partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()?.takeIf { it.isNotBlank() }?.let { request = it }
                    }
                }

                override fun onResults(results: Bundle?) {
                    if (recognizer !== session) return
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) request = text
                    if (holding) finalSpeech = text else finishSpeech(text)
                }

                override fun onError(errorCode: Int) {
                    if (recognizer === session) finishSpeech(null)
                }
            })
            holding = true
            request = ""
            session.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            })
            true
        } catch (_: RuntimeException) {
            endRecognition()
            error = R.string.voice_unavailable
            false
        }
    }

    fun releaseSpeech() {
        if (!holding) return
        holding = false
        val completed = finalSpeech
        if (completed != null) {
            finishSpeech(completed)
        } else {
            awaitingSpeech = true
            try {
                recognizer?.stopListening()
            } catch (_: RuntimeException) {
                finishSpeech(null)
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { endRecognition() }
    DisposableEffect(Unit) { onDispose { endRecognition() } }
    LaunchedEffect(awaitingSpeech) {
        if (awaitingSpeech) {
            delay(5_000)
            finishSpeech(null)
        }
    }
    val dark = LocalBrandPalette.current.dark
    val colors = MaterialTheme.colorScheme
    val foreground = if (dark) colors.onBackground else Color.White
    val inputShape = RoundedCornerShape(24.dp)
    val inputSkin = if (dark) Modifier.darkBrandGlass(inputShape, highlighted = true) else {
        Modifier.clip(inputShape)
            .background(Brush.linearGradient(listOf(Color(0x77FFF5E7), Color(0x55FFC1B5))))
            .drawWithCache {
                val edge = Brush.radialGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = .35f)),
                    center = Offset(size.width * .5f, size.height * .5f), radius = (size.width * .55f).coerceAtLeast(1f)
                )
                onDrawBehind { drawRect(edge) }
            }
    }
    ProvideTextStyle(TextStyle(fontFamily = FontFamily.SansSerif, color = foreground, fontSize = 15.sp)) {
        Box(Modifier.fillMaxSize().imePadding()) {
            VoiceBackdrop()
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 8.dp)) {
                        Surface(
                            modifier = Modifier.darkBrandGlass(CircleShape),
                            shape = CircleShape,
                            color = if (dark) Color.Transparent else Color.White.copy(alpha = .12f),
                            border = if (dark) null else BorderStroke(.6.dp, Color.White.copy(alpha = .8f))
                        ) {
                            IconButton(back, Modifier.size(48.dp)) {
                                Image(painterResource(R.drawable.login_frame), stringResource(R.string.back),
                                    Modifier.size(24.dp), colorFilter = ColorFilter.tint(foreground))
                            }
                        }
                        Text(stringResource(R.string.book_ride),
                            Modifier.align(Alignment.Center).padding(horizontal = 52.dp).semantics { heading() },
                            fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Image(painterResource(R.drawable.voice_frame1), null, Modifier.size(84.dp),
                            contentScale = ContentScale.Fit)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.voice_request), fontSize = if (dark) 23.sp else 21.sp,
                                lineHeight = 24.sp, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.ai_body), fontSize = 14.sp, lineHeight = 18.sp)
                        }
                    }
                    Box(
                        Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 4.dp)
                            .then(inputSkin)
                    ) {
                        if (!dark) {
                            Surface(
                                Modifier.matchParentSize(), shape = inputShape,
                                color = Color.Transparent, border = BorderStroke(1.dp, Color.White.copy(alpha = .6f))
                            ) {}
                        }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val requestLabel = stringResource(R.string.voice_request)
                            BasicTextField(
                                request, { request = it },
                                Modifier.weight(1f)
                                    .semantics { contentDescription = requestLabel },
                                textStyle = TextStyle(fontFamily = FontFamily.SansSerif,
                                    fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold,
                                    letterSpacing = (-.65).sp, color = foreground),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(foreground),
                                maxLines = 3,
                                minLines = 2,
                                readOnly = holding || awaitingSpeech || isParsing
                            )
                            Surface(shape = CircleShape,
                                color = if (dark) colors.primary else Color(0xFFCAC5C1).copy(alpha = .92f)) {
                                IconButton(
                                    onClick = { submit(request) },
                                    modifier = Modifier.size(48.dp),
                                    enabled = request.isNotBlank() && !isParsing && !holding && !awaitingSpeech
                                ) {
                                    if (isParsing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    } else if (dark) {
                                        Icon(
                                            painterResource(R.drawable.voice_frame3),
                                            stringResource(R.string.send_request),
                                            Modifier.size(22.dp),
                                            tint = colors.onPrimary
                                        )
                                    } else {
                                        FigmaIcon(
                                            R.drawable.voice_frame3, Modifier.size(22.dp),
                                            description = stringResource(R.string.send_request)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.try_example),
                        Modifier.padding(start = 35.dp), fontSize = 16.sp,
                        lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = if (dark) foreground else Color(0xFFFFF1E9))
                    Spacer(Modifier.height(8.dp))
                    Column(Modifier.padding(horizontal = 19.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            R.string.example1 to R.drawable.voice_frame4,
                            R.string.example2 to R.drawable.voice_frame5,
                            R.string.example3 to R.drawable.voice_frame6
                        ).forEach { (text, icon) ->
                            val value = stringResource(text)
                            Surface(
                                onClick = { if (!holding && !awaitingSpeech && !isParsing) request = value.trim('“', '”') },
                                modifier = Modifier.darkBrandGlass(CircleShape),
                                shape = CircleShape,
                                color = if (dark) Color.Transparent else Color.White.copy(alpha = .65f)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 50.dp)
                                        .padding(horizontal = 18.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    if (dark) {
                                        Icon(painterResource(icon), null, Modifier.size(28.dp), tint = colors.primary)
                                    } else {
                                        FigmaIcon(icon, Modifier.size(28.dp))
                                    }
                                    Text(value, Modifier.weight(1f), fontSize = 14.sp, lineHeight = 17.sp,
                                        letterSpacing = (-.25).sp, color = Color(0xFF292929).brandInk)
                                }
                            }
                        }
                    }
                }
                VoiceWaveform(
                    Modifier.align(Alignment.CenterHorizontally).width(142.dp).height(18.dp),
                    color = if (dark) colors.primary else Color(0xFFFFEADB)
                )
                Spacer(Modifier.height(4.dp))
                val canTalk = !isParsing && !awaitingSpeech
                val start by rememberUpdatedState(::startSpeech)
                val release by rememberUpdatedState(::releaseSpeech)
                val cancel by rememberUpdatedState(::endRecognition)
                val talkLabel = stringResource(R.string.hold_talk)
                Surface(
                    Modifier.align(Alignment.CenterHorizontally)
                        .widthIn(max = if (dark) 320.dp else 224.dp)
                        .fillMaxWidth(if (dark) .8f else 1f)
                        .heightIn(min = if (dark) 56.dp else 48.dp)
                        .darkBrandGlass(CircleShape, highlighted = true)
                        .clip(CircleShape)
                        .pointerInput(canTalk) {
                            if (canTalk) detectTapGestures(onPress = {
                                if (start()) {
                                    if (tryAwaitRelease()) release() else cancel()
                                }
                            })
                        }
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            if (!canTalk) disabled()
                            else onClick(label = talkLabel) {
                                if (holding) release() else start()
                                true
                            }
                        },
                    shape = CircleShape, color = if (dark) Color.Transparent else Color(0xFF2C2C2C),
                    contentColor = foreground,
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        VoiceSparkles(Modifier.size(23.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(when {
                            holding -> R.string.voice_listening
                            awaitingSpeech || isParsing -> R.string.voice_processing
                            else -> R.string.hold_talk
                        }), fontSize = 17.sp, fontWeight = FontWeight.Medium)
                    }
                }
                error?.let { Text(stringResource(it), Modifier.align(Alignment.CenterHorizontally).padding(12.dp)) }
                TextButton({onManual(request)}, Modifier.align(Alignment.CenterHorizontally).height(30.dp),
                    contentPadding = PaddingValues(0.dp)) {
                    Text(stringResource(R.string.fill_manually), fontSize = 12.sp,
                        fontWeight = FontWeight.Bold, color = if (dark) colors.onSurfaceVariant else Color(0xFF6F6D66))
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun VoiceBackdrop() {
    if (LocalBrandPalette.current.dark) {
        val colors = MaterialTheme.colorScheme
        Box(Modifier.fillMaxSize().darkBrandBackdrop().drawWithCache {
            val glow = Brush.radialGradient(
                listOf(colors.tertiary.copy(alpha = .44f), colors.primary.copy(alpha = .16f), Color.Transparent),
                Offset(size.width * .42f, size.height * .83f),
                radius = (size.width * .57f).coerceAtLeast(1f),
            )
            onDrawBehind { drawRect(glow) }
        })
        return
    }
    Box(Modifier.fillMaxSize().background(Color(0xFFC7B0AC)).lightBrandGlow {
        val rose = Brush.radialGradient(listOf(Color(0xFF8B4056), Color.Transparent),
            Offset(size.width * .72f, size.height * .26f), size.width * .8f)
        val peach = Brush.radialGradient(listOf(Color(0xFFFFA77D), Color.Transparent),
            Offset(size.width, size.height * .43f), size.width * .65f)
        val bottom = Brush.verticalGradient(
            0f to Color.Transparent, .78f to Color.Transparent, 1f to Color(0xFFFFD8D0))
        onDrawBehind { drawRect(rose); drawRect(peach); drawRect(bottom) }
    }) {
        Image(painterResource(R.drawable.voice_rectangle58), null,
            Modifier.offset(x = 110.dp, y = (-40).dp).size(145.dp, 190.dp)
                .rotate(-28f).blur(24.dp, BlurredEdgeTreatment.Unbounded), contentScale = ContentScale.Crop, alpha = .6f)
        Image(painterResource(R.drawable.voice_rectangle56), null,
            Modifier.align(Alignment.BottomStart).offset(x = 94.dp, y = (-80).dp)
                .size(110.dp, 140.dp).rotate(28f).blur(14.dp, BlurredEdgeTreatment.Unbounded),
            contentScale = ContentScale.Crop, alpha = .9f)
        Column(Modifier.offset(x = (-38).dp, y = 91.dp).rotate(-35f).blur(2.dp)
            .clip(RoundedCornerShape(24.dp)).background(Color(0x66FFE3D4)).padding(22.dp)) {
            Text("Soft", Modifier.clearAndSetSemantics {}, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Sounds", Modifier.clearAndSetSemantics {}, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.align(Alignment.BottomStart).offset(x = (-42).dp, y = (-127).dp)
            .rotate(34f).blur(2.dp).clip(RoundedCornerShape(24.dp))
            .background(Color(0x77FFEBDD)).padding(22.dp)) {
            Text("Mellow", Modifier.clearAndSetSemantics {}, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Waves", Modifier.clearAndSetSemantics {}, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun VoiceWaveform(modifier: Modifier, color: Color) {
    Canvas(modifier) {
        val heights = listOf(6, 6, 6, 6, 6, 8, 10, 15, 10, 8, 6, 5, 5, 5, 5)
        heights.forEachIndexed { index, height ->
            val x = index * size.width / (heights.size - 1)
            drawLine(color, Offset(x, size.height),
                Offset(x, size.height - height.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
private fun VoiceSparkles(modifier: Modifier) {
    Canvas(modifier) {
        fun star(x: Float, y: Float, radius: Float) {
            val path = Path().apply {
                moveTo(x, y - radius); lineTo(x + radius * .3f, y - radius * .3f)
                lineTo(x + radius, y); lineTo(x + radius * .3f, y + radius * .3f)
                lineTo(x, y + radius); lineTo(x - radius * .3f, y + radius * .3f)
                lineTo(x - radius, y); lineTo(x - radius * .3f, y - radius * .3f); close()
            }
            drawPath(path, Color.White)
        }
        star(size.width * .35f, size.height * .6f, size.width * .32f)
        star(size.width * .76f, size.height * .25f, size.width * .16f)
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Preview(name = "AI Smart Request dark", widthDp = 390, heightDp = 844,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoicePreview() { UMPoolingTheme { VoiceRequestScreen({}, {}) } }
