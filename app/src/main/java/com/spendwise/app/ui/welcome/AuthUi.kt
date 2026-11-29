package com.spendwise.app.ui.welcome

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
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
import com.spendwise.app.R
import com.spendwise.app.auth.AuthError
import com.spendwise.app.auth.AuthManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PRIVACY_URL = "https://github.com/bahadurkhan111/quit_smoking/blob/main/PRIVACY.md"

private enum class Mode { SIGN_IN, SIGN_UP, RESET }

/** Colours for the auth screens, following the app's light or dark theme. */
private data class AuthPalette(
    val bg: Color,
    val text: Color,
    val muted: Color,
    val hairline: Color,
    val field: Color,
    val focus: Color,
    val primaryBg: Color,
    val primaryText: Color,
    val error: Color,
    val success: Color,
)

@Composable
private fun palette(): AuthPalette {
    val dark = MaterialTheme.colorScheme.background.let { (it.red + it.green + it.blue) / 3f < 0.5f }
    return if (dark) {
        AuthPalette(
            bg = Color(0xFF0B0C10), text = Color(0xFFF4F4F5), muted = Color(0xFF8B8D98),
            hairline = Color(0xFF26272E), field = Color(0xFF131419), focus = Color(0xFFA5B4FC),
            primaryBg = Color(0xFFF4F4F5), primaryText = Color(0xFF0B0C10),
            error = Color(0xFFF87171), success = Color(0xFF4ADE80),
        )
    } else {
        AuthPalette(
            bg = Color(0xFFFAFAFA), text = Color(0xFF0A0A0B), muted = Color(0xFF6B6F7B),
            hairline = Color(0xFFE4E4E7), field = Color.White, focus = Color(0xFF4F46E5),
            primaryBg = Color(0xFF0A0A0B), primaryText = Color.White,
            error = Color(0xFFDC2626), success = Color(0xFF16A34A),
        )
    }
}

@Composable
internal fun AuthPanel(
    standalone: Boolean,
    onSignedIn: (String) -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    val p = palette()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val available = AuthManager.available

    var mode by remember { mutableStateOf(Mode.SIGN_IN) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf<String?>(null) } // "email" or "google"
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }

    // Staggered entrance: each block rises 12dp and fades in, 50ms apart.
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    fun Modifier.stagger(i: Int) = graphicsLayer {
        val t = ((enter.value * 700f - i * 50f) / 450f).coerceIn(0f, 1f)
        alpha = t
        translationY = (1f - t) * 12.dp.toPx()
    }

    fun submit() {
        error = null
        info = null
        focus.clearFocus()
        val problem = when {
            mode == Mode.SIGN_UP && name.isBlank() -> "Enter your name."
            !email.contains('@') || !email.substringAfter('@').contains('.') -> "Enter a valid email address."
            mode != Mode.RESET && password.length < 6 -> "Password must be at least 6 characters."
            else -> null
        }
        if (problem != null) {
            error = problem
            return
        }
        busy = "email"
        scope.launch {
            try {
                when (mode) {
                    Mode.SIGN_UP -> {
                        AuthManager.signUp(name, email, password)
                        onSignedIn(name.trim().substringBefore(' '))
                    }
                    Mode.SIGN_IN -> {
                        AuthManager.signIn(email, password)
                        onSignedIn(AuthManager.user.value?.name?.substringBefore(' ').orEmpty())
                    }
                    Mode.RESET -> {
                        AuthManager.sendReset(email)
                        info = "If an account exists for $email, a reset link is on its way."
                        mode = Mode.SIGN_IN
                    }
                }
            } catch (e: AuthError) {
                if (!e.message.isNullOrBlank()) error = e.message
            } finally {
                busy = null
            }
        }
    }

    fun google() {
        val activity = context as? Activity ?: return
        error = null
        info = null
        busy = "google"
        scope.launch {
            try {
                AuthManager.signInWithGoogle(activity)
                onSignedIn(AuthManager.user.value?.name?.substringBefore(' ').orEmpty())
            } catch (e: AuthError) {
                if (!e.message.isNullOrBlank()) error = e.message
            } finally {
                busy = null
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(p.bg)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        // Top bar
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp).stagger(0),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(p.text),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.AccountBalanceWallet, null, tint = p.bg, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text("Spendwise", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp)
            Spacer(Modifier.weight(1f))
            if (standalone) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.Close, "Close", tint = p.muted) }
            } else {
                QuietLink("Skip", p.muted, onClick = onSkip)
            }
        }

        Spacer(Modifier.height(40.dp))

        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(120)) using SizeTransform(clip = false) },
            label = "heading",
            modifier = Modifier.stagger(1),
        ) { m ->
            Column {
                Text(
                    when (m) {
                        Mode.SIGN_IN -> "Sign in"
                        Mode.SIGN_UP -> "Create your account"
                        Mode.RESET -> "Reset password"
                    },
                    color = p.text, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.8).sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    when (m) {
                        Mode.SIGN_IN -> "Welcome back. Pick up where you left off."
                        Mode.SIGN_UP -> "An account is optional. Your budget data always stays on this phone."
                        Mode.RESET -> "Enter the email you signed up with and we'll send a reset link."
                    },
                    color = p.muted, fontSize = 15.sp, lineHeight = 22.sp,
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        if (!available) {
            Text(
                "Accounts aren't switched on in this build yet. You can use every feature without one.",
                color = p.muted, fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.stagger(2),
            )
            Spacer(Modifier.height(24.dp))
            PrimaryButton("Continue", p, loading = false, modifier = Modifier.stagger(3), onClick = onSkip)
            return@Column
        }

        if (mode != Mode.RESET) {
            Box(Modifier.stagger(2)) {
                ModeTabs(signUp = mode == Mode.SIGN_UP, p = p) { toSignUp ->
                    error = null
                    info = null
                    mode = if (toSignUp) Mode.SIGN_UP else Mode.SIGN_IN
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        Column(Modifier.stagger(3)) {
            AnimatedVisibility(
                visible = mode == Mode.SIGN_UP,
                enter = expandVertically(tween(260)) + fadeIn(tween(260, delayMillis = 80)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(220)),
            ) {
                Column {
                    LineField(
                        label = "Full name", value = name, onChange = { name = it.take(40) }, p = p,
                        placeholder = "Bahadur Khan",
                        keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }

            LineField(
                label = "Email", value = email, onChange = { email = it.trim().take(80) }, p = p,
                placeholder = "you@example.com",
                keyboard = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = if (mode == Mode.RESET) ImeAction.Done else ImeAction.Next,
                ),
                actions = KeyboardActions(onDone = { submit() }),
            )

            AnimatedVisibility(
                visible = mode != Mode.RESET,
                enter = expandVertically(tween(260)) + fadeIn(tween(260, delayMillis = 80)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(220)),
            ) {
                Column {
                    Spacer(Modifier.height(16.dp))
                    LineField(
                        label = "Password", value = password, onChange = { password = it.take(64) }, p = p,
                        placeholder = if (mode == Mode.SIGN_UP) "At least 6 characters" else "",
                        keyboard = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        actions = KeyboardActions(onDone = { submit() }),
                        transformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailing = {
                            QuietLink(if (showPassword) "Hide" else "Show", p.muted) { showPassword = !showPassword }
                        },
                        labelTrailing = {
                            if (mode == Mode.SIGN_IN) {
                                QuietLink("Forgot password?", p.muted) { error = null; mode = Mode.RESET }
                            }
                        },
                    )
                    if (mode == Mode.SIGN_UP) {
                        Spacer(Modifier.height(10.dp))
                        StrengthMeter(password, p)
                    }
                }
            }

            AnimatedVisibility(
                visible = error != null || info != null,
                enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(150)),
            ) {
                Text(
                    error ?: info.orEmpty(),
                    color = if (error != null) p.error else p.success,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(top = 14.dp),
                )
            }

            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                text = when (mode) {
                    Mode.SIGN_IN -> "Sign in"
                    Mode.SIGN_UP -> "Create account"
                    Mode.RESET -> "Send reset link"
                },
                p = p,
                loading = busy == "email",
                onClick = { if (busy == null) submit() },
            )

            if (mode == Mode.RESET) {
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    QuietLink("Back to sign in", p.text) { error = null; info = null; mode = Mode.SIGN_IN }
                }
            } else {
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).height(1.dp).background(p.hairline))
                    Text("OR", color = p.muted, fontSize = 11.sp, letterSpacing = 1.2.sp, modifier = Modifier.padding(horizontal = 14.dp))
                    Box(Modifier.weight(1f).height(1.dp).background(p.hairline))
                }
                Spacer(Modifier.height(20.dp))
                GoogleButton(p, loading = busy == "google", onClick = { if (busy == null) google() })
            }
        }

        Spacer(Modifier.height(44.dp))

        Column(Modifier.fillMaxWidth().stagger(5), horizontalAlignment = Alignment.CenterHorizontally) {
            if (!standalone) {
                QuietLink("Continue without an account", p.text, onClick = onSkip)
                Spacer(Modifier.height(14.dp))
            }
            Text(
                "By continuing you agree to our Privacy Policy.",
                color = p.muted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))) } }
                    .padding(6.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ---------------------------------------------------------------- pieces

/** Two-option switch with a sliding pill. */
@Composable
private fun ModeTabs(signUp: Boolean, p: AuthPalette, onChange: (Boolean) -> Unit) {
    var width by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val half = with(density) { (width / 2).toDp() }
    val x by animateDpAsState(if (signUp) half else 0.dp, spring(dampingRatio = 0.85f, stiffness = 500f), label = "tab")

    Box(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(p.hairline.copy(alpha = 0.55f))
            .padding(4.dp)
            .onGloballyPositioned { width = it.size.width },
    ) {
        Box(
            Modifier
                .offset(x = x)
                .width(half)
                .fillMaxHeight()
                .clip(RoundedCornerShape(9.dp))
                .background(p.field)
                .border(1.dp, p.hairline, RoundedCornerShape(9.dp)),
        )
        Row(Modifier.fillMaxSize()) {
            listOf(false to "Sign in", true to "Create account").forEach { (value, label) ->
                val selected = value == signUp
                val color by animateColorAsState(if (selected) p.text else p.muted, tween(200), label = "tabText")
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onChange(value) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun LineField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    p: AuthPalette,
    placeholder: String,
    keyboard: KeyboardOptions,
    actions: KeyboardActions = KeyboardActions.Default,
    transformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
    labelTrailing: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val border by animateColorAsState(if (focused) p.focus else p.hairline, tween(160), label = "border")
    val borderWidth by animateDpAsState(if (focused) 1.5.dp else 1.dp, tween(160), label = "bw")

    Column {
        Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = p.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            labelTrailing?.invoke()
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(p.field)
                .border(borderWidth, border, RoundedCornerShape(12.dp))
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(placeholder, color = p.muted.copy(alpha = 0.7f), fontSize = 16.sp)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    singleLine = true,
                    textStyle = TextStyle(color = p.text, fontSize = 16.sp),
                    cursorBrush = SolidColor(p.focus),
                    keyboardOptions = keyboard,
                    keyboardActions = actions,
                    visualTransformation = transformation,
                    interactionSource = interaction,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            trailing?.invoke()
        }
    }
}

@Composable
private fun StrengthMeter(password: String, p: AuthPalette) {
    val score = listOf(
        password.length >= 6,
        password.length >= 10,
        password.any { it.isDigit() } && password.any { it.isLetter() },
        password.any { !it.isLetterOrDigit() } || (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }),
    ).count { it }
    val label = listOf("", "Weak", "Fair", "Good", "Strong")[score]
    val tone = listOf(p.hairline, p.error, Color(0xFFD97706), p.focus, p.success)[score]
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(4) { i ->
                val c by animateColorAsState(if (i < score) tone else p.hairline, tween(220), label = "s$i")
                Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(50)).background(c))
            }
        }
        Text(
            if (password.isEmpty()) "" else label,
            color = p.muted, fontSize = 12.sp, textAlign = TextAlign.End,
            modifier = Modifier.width(56.dp),
        )
    }
}

@Composable
private fun PrimaryButton(text: String, p: AuthPalette, loading: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.985f else 1f, tween(90), label = "press")
    Box(
        modifier
            .fillMaxWidth()
            .scale(scale)
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(p.primaryBg.copy(alpha = if (pressed) 0.88f else 1f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(targetState = loading, transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) }, label = "btn") { l ->
            if (l) {
                CircularProgressIndicator(color = p.primaryText, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Text(text, color = p.primaryText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp)
            }
        }
    }
}

@Composable
private fun GoogleButton(p: AuthPalette, loading: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.985f else 1f, tween(90), label = "gpress")
    val bg by animateColorAsState(if (pressed) p.hairline.copy(alpha = 0.5f) else p.field, tween(90), label = "gbg")
    Row(
        Modifier
            .fillMaxWidth()
            .scale(scale)
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, p.hairline, RoundedCornerShape(12.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(color = p.text, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            Image(painterResource(R.drawable.ic_google), contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(12.dp))
            Text("Continue with Google", color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun QuietLink(text: String, color: Color, onClick: () -> Unit) {
    Text(
        text,
        color = color,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    )
}

// ---------------------------------------------------------------- success

/** A calm confirmation: a ring and check draw themselves, then the greeting fades in. */
@Composable
internal fun SuccessBurst(name: String?, onDone: () -> Unit) {
    val p = palette()
    val ring = remember { Animatable(0f) }
    val tick = remember { Animatable(0f) }
    val text = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        ring.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        launch { tick.animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }
        delay(160)
        text.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        delay(1100)
        onDone()
    }

    Box(Modifier.fillMaxSize().background(p.bg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Canvas(Modifier.size(76.dp)) {
                val stroke = 2.5.dp.toPx()
                drawArc(
                    color = p.text,
                    startAngle = -90f,
                    sweepAngle = 360f * ring.value,
                    useCenter = false,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                val path = Path().apply {
                    moveTo(size.width * 0.30f, size.height * 0.52f)
                    lineTo(size.width * 0.44f, size.height * 0.65f)
                    lineTo(size.width * 0.71f, size.height * 0.37f)
                }
                val m = PathMeasure().apply { setPath(path, false) }
                val seg = Path()
                m.getSegment(0f, m.length * tick.value, seg, true)
                drawPath(seg, p.text, style = Stroke(stroke * 1.2f, cap = StrokeCap.Round))
            }
            Spacer(Modifier.height(28.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = text.value
                    translationY = (1f - text.value) * 10.dp.toPx()
                },
            ) {
                Text(
                    if (name.isNullOrBlank()) "You're all set" else "Welcome, $name",
                    color = p.text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.6).sp,
                )
                Spacer(Modifier.height(8.dp))
                Text("Your budget is ready.", color = p.muted, fontSize = 15.sp)
            }
        }
    }
}
