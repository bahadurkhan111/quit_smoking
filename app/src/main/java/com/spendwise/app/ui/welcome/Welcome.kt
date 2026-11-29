package com.spendwise.app.ui.welcome

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendwise.app.auth.AuthError
import com.spendwise.app.auth.AuthManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val Night = Color(0xFF07071A)
private val Indigo = Color(0xFF6366F1)
private val Violet = Color(0xFF8B5CF6)
private val Fuchsia = Color(0xFFD946EF)
private val Teal = Color(0xFF2DD4BF)
private val Amber = Color(0xFFFBBF24)
private val Soft = Color.White.copy(alpha = 0.72f)
private val Glass = Color.White.copy(alpha = 0.08f)
private val GlassLine = Color.White.copy(alpha = 0.16f)
private val ButtonBrush = Brush.horizontalGradient(listOf(Indigo, Violet, Fuchsia))

private enum class Stage { INTRO, AUTH, SUCCESS }

/** First-run experience: animated intro, optional account, then a celebration. */
@Composable
fun WelcomeFlow(onFinished: () -> Unit) {
    var stage by remember { mutableStateOf(Stage.INTRO) }
    var welcomeName by remember { mutableStateOf<String?>(null) }

    Box(Modifier.fillMaxSize().background(Night)) {
        AuroraBackground()
        AnimatedContent(
            targetState = stage,
            transitionSpec = {
                (fadeIn(tween(600)) + slideInVertically(tween(600, easing = FastOutSlowInEasing)) { it / 6 }) togetherWith
                    fadeOut(tween(300))
            },
            label = "stage",
        ) { s ->
            when (s) {
                Stage.INTRO -> IntroPager(onContinue = { stage = Stage.AUTH })
                Stage.AUTH -> AuthPanel(
                    standalone = false,
                    onSignedIn = { name ->
                        welcomeName = name
                        stage = Stage.SUCCESS
                    },
                    onSkip = {
                        welcomeName = null
                        stage = Stage.SUCCESS
                    },
                    onBack = { stage = Stage.INTRO },
                )
                Stage.SUCCESS -> SuccessBurst(name = welcomeName, onDone = onFinished)
            }
        }
    }
}

/** Sign-in screen opened later from Settings. */
@Composable
fun AuthScreen(onDone: () -> Unit) {
    var done by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize()) {
        val name = done
        if (name == null) {
            AuthPanel(standalone = true, onSignedIn = { done = it }, onSkip = onDone, onBack = onDone)
        } else {
            SuccessBurst(name = name, onDone = onDone)
        }
    }
}

// ---------------------------------------------------------------- background

@Composable
private fun AuroraBackground() {
    val t = rememberInfiniteTransition(label = "aurora")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(0f, 1f, infiniteRepeatable(tween(13000, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(60000, easing = LinearEasing)), label = "spin")

    val stars = remember {
        val r = Random(7)
        List(46) { Triple(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 1.8f) }
    }
    val twinkle by t.animateFloat(0.25f, 1f, infiniteRepeatable(tween(2400), RepeatMode.Reverse), label = "tw")

    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        fun orb(color: Color, cx: Float, cy: Float, radius: Float) {
            drawCircle(
                brush = Brush.radialGradient(listOf(color.copy(alpha = 0.55f), Color.Transparent), center = Offset(cx, cy), radius = radius),
                radius = radius,
                center = Offset(cx, cy),
            )
        }
        orb(Indigo, w * (0.15f + 0.25f * a), h * (0.18f + 0.1f * b), w * 0.75f)
        orb(Fuchsia, w * (0.95f - 0.3f * b), h * (0.35f + 0.15f * a), w * 0.6f)
        orb(Teal, w * (0.3f + 0.4f * b), h * (0.85f - 0.1f * a), w * 0.7f)
        orb(Violet, w * 0.5f + cos(spin * PI.toFloat() / 180f) * w * 0.2f, h * 0.55f + sin(spin * PI.toFloat() / 180f) * h * 0.08f, w * 0.5f)

        stars.forEachIndexed { i, (x, y, s) ->
            val alpha = if (i % 3 == 0) twinkle else 1.15f - twinkle
            drawCircle(Color.White.copy(alpha = (alpha * 0.55f).coerceIn(0.05f, 0.7f)), radius = s, center = Offset(x * w, y * h))
        }
    }
}

// ---------------------------------------------------------------- intro

private data class Slide(val title: String, val body: String, val accent: Color)

private val slides = listOf(
    Slide("Every rupee,\nin its place", "Log a spend in three taps. Spendwise sorts it, totals it and shows you where it all goes.", Amber),
    Slide("Budgets that\nkeep you calm", "Set limits, watch them fill, and get a heads-up before you overspend. Not after.", Teal),
    Slide("Private by\ndesign", "Your money data stays on your phone. No ads, no selling data, ever. Lock it with your fingerprint.", Fuchsia),
)

@Composable
private fun IntroPager(onContinue: () -> Unit) {
    val pager = rememberPagerState { slides.size }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            LogoMark(size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Text("Spendwise", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onContinue) { Text("Skip", color = Soft) }
        }

        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
            val slide = slides[page]
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp)
                    .graphicsLayer {
                        alpha = 1f - abs(offset).coerceIn(0f, 1f) * 0.6f
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationX = offset * size.width * 0.45f
                            val s = 1f - abs(offset).coerceIn(0f, 1f) * 0.2f
                            scaleX = s
                            scaleY = s
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    when (page) {
                        0 -> OrbitVisual(active = pager.currentPage == 0)
                        1 -> BudgetVisual(active = pager.currentPage == 1)
                        else -> ShieldVisual(active = pager.currentPage == 2)
                    }
                }
                Text(
                    slide.title,
                    color = Color.White,
                    fontSize = 38.sp,
                    lineHeight = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer { translationX = offset * size.width * -0.15f },
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    slide.body,
                    color = Soft,
                    fontSize = 16.sp,
                    lineHeight = 23.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer { translationX = offset * size.width * -0.08f },
                )
                Spacer(Modifier.height(24.dp))
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                slides.forEachIndexed { i, s ->
                    val selected = pager.currentPage == i
                    val width by animateDpAsState(if (selected) 30.dp else 8.dp, spring(dampingRatio = 0.6f), label = "dot")
                    Box(
                        Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) s.accent else Color.White.copy(alpha = 0.25f)),
                    )
                }
            }
            val last = pager.currentPage == slides.lastIndex
            GlowButton(
                text = if (last) "Get started" else "Next",
                icon = Icons.Rounded.ArrowForward,
                modifier = Modifier.widthIn(min = 150.dp),
                onClick = {
                    if (last) onContinue() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                },
            )
        }
    }
}

@Composable
private fun LogoMark(size: Dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(ButtonBrush),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.AccountBalanceWallet, null, tint = Color.White, modifier = Modifier.size(size * 0.58f))
    }
}

/** Category icons orbiting a glowing wallet. */
@Composable
private fun OrbitVisual(active: Boolean) {
    val t = rememberInfiniteTransition(label = "orbit")
    val angle by t.animateFloat(0f, 360f, infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "angle")
    val pulse by t.animateFloat(0.92f, 1.06f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    val enter by animateFloatAsState(if (active) 1f else 0.4f, spring(dampingRatio = 0.55f, stiffness = 120f), label = "enter")

    val icons = listOf(
        Icons.Rounded.Restaurant to Color(0xFFF97316),
        Icons.Rounded.ShoppingBag to Color(0xFFEC4899),
        Icons.Rounded.DirectionsCar to Color(0xFF3B82F6),
        Icons.Rounded.Home to Color(0xFF8B5CF6),
        Icons.Rounded.Bolt to Color(0xFFEAB308),
        Icons.Rounded.Flight to Color(0xFF0EA5E9),
        Icons.Rounded.Payments to Color(0xFF22C55E),
    )

    BoxWithConstraints(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
        val radius = maxWidth / 2 - 30.dp
        Canvas(Modifier.fillMaxSize()) {
            listOf(0.55f, 0.78f, 1f).forEachIndexed { i, f ->
                drawCircle(
                    Color.White.copy(alpha = 0.07f + i * 0.02f),
                    radius = radius.toPx() * f * enter,
                    style = Stroke(width = 1.2.dp.toPx()),
                )
            }
        }
        icons.forEachIndexed { i, (icon, color) ->
            val a = Math.toRadians((angle + i * 360f / icons.size).toDouble())
            val r = radius * enter
            Box(
                Modifier
                    .offset(x = r * cos(a).toFloat(), y = r * sin(a).toFloat())
                    .size(48.dp)
                    .scale(enter)
                    .clip(RoundedCornerShape(15.dp))
                    .background(color.copy(alpha = 0.22f))
                    .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = color, modifier = Modifier.size(24.dp)) }
        }
        Box(
            Modifier
                .size(96.dp)
                .scale(pulse * enter)
                .clip(RoundedCornerShape(30.dp))
                .background(ButtonBrush),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.AccountBalanceWallet, null, tint = Color.White, modifier = Modifier.size(50.dp))
        }
    }
}

/** A donut that sweeps in and bars that fill, replaying whenever the slide opens. */
@Composable
private fun BudgetVisual(active: Boolean) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (active) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1600, easing = FastOutSlowInEasing))
        }
    }
    val p = progress.value
    val segments = listOf(0.34f to Color(0xFFF97316), 0.22f to Teal, 0.18f to Indigo, 0.14f to Fuchsia, 0.12f to Amber)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(190.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().rotate(-90f + 40f * (1 - p))) {
                val stroke = 22.dp.toPx()
                val d = size.minDimension - stroke
                val tl = Offset((size.width - d) / 2, (size.height - d) / 2)
                drawArc(Color.White.copy(alpha = 0.08f), 0f, 360f, false, tl, Size(d, d), style = Stroke(stroke))
                var start = 0f
                segments.forEach { (share, color) ->
                    val sweep = share * 360f * p
                    if (sweep > 3f) {
                        drawArc(color, start + 1.5f, sweep - 3f, false, tl, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                    start += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${(68 * p).toInt()}%", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                Text("of budget", color = Soft, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(22.dp))
        listOf(Triple("Food", 0.82f, Color(0xFFF97316)), Triple("Transport", 0.46f, Teal), Triple("Shopping", 0.97f, Fuchsia))
            .forEachIndexed { i, (label, fill, color) ->
                val local = ((p - i * 0.15f) / 0.7f).coerceIn(0f, 1f)
                Row(Modifier.width(240.dp).padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, color = Soft, fontSize = 13.sp, modifier = Modifier.width(78.dp))
                    Box(Modifier.weight(1f).height(9.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.1f))) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fill * local)
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.6f), color))),
                        )
                    }
                }
            }
    }
}

/** A shield with sonar rings and a lock that pops in. */
@Composable
private fun ShieldVisual(active: Boolean) {
    val t = rememberInfiniteTransition(label = "shield")
    val ring by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "ring")
    val float by t.animateFloat(-6f, 6f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "float")
    val pop by animateFloatAsState(if (active) 1f else 0f, spring(dampingRatio = 0.45f, stiffness = 140f), label = "pop")

    Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            for (k in 0..2) {
                val f = (ring + k / 3f) % 1f
                drawCircle(
                    Fuchsia.copy(alpha = (1f - f) * 0.45f),
                    radius = size.minDimension / 2 * (0.35f + 0.65f * f),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
        Box(
            Modifier
                .offset(y = float.dp)
                .size(130.dp)
                .clip(RoundedCornerShape(40.dp))
                .background(Brush.linearGradient(listOf(Violet, Fuchsia))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Shield, null, tint = Color.White.copy(alpha = 0.25f), modifier = Modifier.size(96.dp))
            Icon(Icons.Rounded.Lock, null, tint = Color.White, modifier = Modifier.size(52.dp).scale(pop))
        }
    }
}

@Composable
private fun GlowButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    loading: Boolean = false,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, spring(dampingRatio = 0.5f, stiffness = 600f), label = "press")
    val t = rememberInfiniteTransition(label = "sheen")
    val sheen by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "sheenX")

    Box(
        modifier
            .scale(scale)
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ButtonBrush)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val x = size.width * sheen
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent),
                    start = Offset(x - 120f, 0f),
                    end = Offset(x + 120f, size.height),
                ),
            )
        }
        AnimatedContent(targetState = loading, label = "loading") { isLoading ->
            if (isLoading) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 22.dp)) {
                    Text(text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    if (icon != null) {
                        Spacer(Modifier.width(8.dp))
                        Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

