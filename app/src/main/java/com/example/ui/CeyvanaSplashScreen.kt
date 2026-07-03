package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.res.painterResource
import kotlin.random.Random

// ============================================================
// BRAND COLOR PALETTE
// ============================================================
object CeyvanaColors {
    val GoldPrimary    = Color(0xFFC9A227)
    val GoldLight      = Color(0xFFE5C158)
    val GoldDark       = Color(0xFF8B6914)
    val SpiceRed       = Color(0xFF8B2500)
    val SpiceDeep      = Color(0xFF3D1F00)
    val SpiceDeepDark  = Color(0xFF1A0F00)
    val Cream          = Color(0xFFFFF8E7)
    val WarmWhite      = Color(0xFFFFFBF0)
    val SecureGreen    = Color(0xFF10B981)
}

// ============================================================
// PARTICLE DATA CLASS
// ============================================================
data class SpiceParticle(
    val id: Int,
    val x: Float,
    val size: Float,
    val speed: Float,
    val color: Color,
    val delayMs: Long,
    val rotationSpeed: Float
)

// ============================================================
// MAIN SPLASH SCREEN
// ============================================================
@Composable
fun CeyvanaSplashScreen(
    onNavigateToLogin: () -> Unit,
    redirectDelayMs: Long = 6500L
) {
    val scope = rememberCoroutineScope()

    // Animation states
    var showContent by remember { mutableStateOf(false) }
    var showLoading by remember { mutableStateOf(false) }
    var showFooter by remember { mutableStateOf(false) }
    var showRedirect by remember { mutableStateOf(false) }

    // Particle system
    val particles = remember { generateParticles(count = 40) }

    // Animation specs
    val contentAlpha by animateFloatAsState(
        targetValue = if (showContent) 1f else 0f,
        animationSpec = tween(1200, easing = EaseOutCubic),
        label = "contentAlpha"
    )

    val contentScale by animateFloatAsState(
        targetValue = if (showContent) 1f else 0.8f,
        animationSpec = tween(1200, easing = EaseOutCubic),
        label = "contentScale"
    )

    val badgeOffset by animateFloatAsState(
        targetValue = if (showContent) 0f else -30f,
        animationSpec = tween(1000, easing = EaseOutCubic),
        label = "badgeOffset"
    )

    // Logo glow pulse
    val glowPulse by rememberInfiniteTransition(label = "glowPulse").animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        )
    )

    // Ring rotations
    val ringRotation by rememberInfiniteTransition(label = "ringRotation").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    val ringRotationReverse by rememberInfiniteTransition(label = "ringReverse").animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    // Loading bar progress
    val loadingProgress by animateFloatAsState(
        targetValue = if (showLoading) 1f else 0f,
        animationSpec = tween(4000, easing = EaseInOutCubic),
        label = "loadingProgress"
    )

    // Security badge pulse
    val badgeGlow by rememberInfiniteTransition(label = "badgeGlow").animateFloat(
        initialValue = 0.2f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        )
    )

    // Shield spin (Y-axis rotation simulation via scaleX)
    val shieldSpin by rememberInfiniteTransition(label = "shieldSpin").animateFloat(
        initialValue = 1f,
        targetValue = -1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        )
    )

    // Dot blink
    val dotAlpha by rememberInfiniteTransition(label = "dotBlink").animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        )
    )

    // Redirect overlay alpha
    val redirectAlpha by animateFloatAsState(
        targetValue = if (showRedirect) 1f else 0f,
        animationSpec = tween(1000),
        label = "redirectAlpha"
    )

    // Trigger sequenced animations
    LaunchedEffect(Unit) {
        delay(500)
        showContent = true
        delay(1500)
        showLoading = true
        delay(1000)
        showFooter = true
        delay(redirectDelayMs - 2500L)
        showRedirect = true
        delay(1500)
        onNavigateToLogin()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        CeyvanaColors.SpiceDeepDark,
                        CeyvanaColors.SpiceDeep,
                        CeyvanaColors.SpiceDeepDark
                    ),
                    start = Offset.Zero,
                    end = Offset.Infinite
                )
            )
    ) {
        // Background radial glows
        BackgroundGlows()

        // Floating particles
        ParticleCanvas(particles = particles)

        // Main content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Security Badge (Top)
            AnimatedVisibility(
                visible = showContent,
                enter = fadeIn(tween(1000)) + slideInVertically { it }
            ) {
                SecurityBadge(
                    badgeGlow = badgeGlow,
                    shieldSpin = shieldSpin,
                    dotAlpha = dotAlpha,
                    modifier = Modifier.padding(bottom = 32.dp)
                )
            }

            Spacer(modifier = Modifier.weight(0.3f))

            // Logo & Brand
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .alpha(contentAlpha)
                    .scale(contentScale)
            ) {
                // Logo with rotating rings
                Box(
                    modifier = Modifier.size(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Outer solid ring
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        rotate(ringRotation) {
                            drawCircle(
                                color = CeyvanaColors.GoldPrimary.copy(alpha = 0.6f),
                                radius = size.minDimension / 2 - 4.dp.toPx(),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                            )
                        }
                    }

                    // Inner dashed ring (simulated with multiple arcs)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        rotate(ringRotationReverse) {
                            val radius = size.minDimension / 2 - 12.dp.toPx()
                            val strokeWidth = 1.dp.toPx()
                            val dashCount = 24
                            val dashAngle = 360f / (dashCount * 2)

                            for (i in 0 until dashCount) {
                                val startAngle = i * 2 * dashAngle
                                drawArc(
                                    color = CeyvanaColors.GoldLight.copy(alpha = 0.5f),
                                    startAngle = startAngle,
                                    sweepAngle = dashAngle,
                                    useCenter = false,
                                    topLeft = Offset(
                                        size.width / 2 - radius,
                                        size.height / 2 - radius
                                    ),
                                    size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
                                )
                            }
                        }
                    }

                    // Logo image with glow
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .graphicsLayer {
                                shadowElevation = (glowPulse * 20).dp.toPx()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        // Glow layer behind logo
                        Box(
                            modifier = Modifier
                                .size((90 + glowPulse * 20).dp)
                                .background(
                                    color = CeyvanaColors.GoldPrimary.copy(alpha = 0.15f * glowPulse),
                                    shape = CircleShape
                                )
                        )

                        // Actual logo
                        Icon(
                            painter = painterResource(id = R.drawable.ceyvana_logo),
                            contentDescription = "Ceyvana Logo",
                            modifier = Modifier.size(100.dp),
                            tint = Color.Unspecified
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Brand Name
                Text(
                    text = "CEYVANA",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = CeyvanaColors.GoldPrimary,
                    letterSpacing = 4.sp,
                    textAlign = TextAlign.Center
                )

                // Brand Subtitle
                Text(
                    text = "Premium Ceylon Spices",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = CeyvanaColors.GoldLight.copy(alpha = 0.8f),
                    letterSpacing = 6.sp,
                    textAlign = TextAlign.Center
                )

                // Tagline
                Text(
                    text = "Authentic Flavors from the Pearl of the Indian Ocean",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Light,
                    color = CeyvanaColors.Cream.copy(alpha = 0.6f),
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Loading Section
            AnimatedVisibility(
                visible = showLoading,
                enter = fadeIn(tween(1000))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Loading bar
                    Box(
                        modifier = Modifier
                            .width(280.dp)
                            .height(3.dp)
                            .background(
                                color = CeyvanaColors.GoldPrimary.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(3.dp)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(loadingProgress)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            CeyvanaColors.GoldDark,
                                            CeyvanaColors.GoldPrimary,
                                            CeyvanaColors.GoldLight
                                        )
                                    ),
                                    shape = RoundedCornerShape(3.dp)
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Loading text with animated dots
                    LoadingText()
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // SSL Indicator
            AnimatedVisibility(
                visible = showLoading,
                enter = fadeIn(tween(1000, delayMillis = 500))
            ) {
                SSLIndicator()
            }

            Spacer(modifier = Modifier.weight(0.5f))
        }

        // Footer
        AnimatedVisibility(
            visible = showFooter,
            enter = fadeIn(tween(1000)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Ceylomira Global Export (PVT) Ltd",
                    fontSize = 12.sp,
                    color = CeyvanaColors.GoldPrimary.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "66, Sikaradeniya, Marapana, Ratnapura, Sri Lanka",
                    fontSize = 11.sp,
                    color = CeyvanaColors.Cream.copy(alpha = 0.3f),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "© 2026 Ceyvana Premium Ceylon Spices. All Rights Reserved.",
                    fontSize = 11.sp,
                    color = CeyvanaColors.Cream.copy(alpha = 0.3f),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Redirect Overlay
        if (showRedirect) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CeyvanaColors.SpiceDeep)
                    .alpha(redirectAlpha),
                contentAlignment = Alignment.Center
            ) {
                val redirectPulse by rememberInfiniteTransition(label = "redirectPulse").animateFloat(
                    initialValue = 0.3f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(2000, easing = EaseInOutCubic),
                        repeatMode = RepeatMode.Reverse
                    )
                )

                Text(
                    text = "SECURE CONNECTION ESTABLISHED",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = CeyvanaColors.GoldPrimary.copy(alpha = redirectPulse),
                    letterSpacing = 3.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ============================================================
// SECURITY BADGE COMPOSABLE
// ============================================================
@Composable
private fun SecurityBadge(
    badgeGlow: Float,
    shieldSpin: Float,
    dotAlpha: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = CeyvanaColors.SecureGreen.copy(alpha = 0.1f),
                shape = RoundedCornerShape(50.dp)
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        // Glow effect behind badge
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    color = CeyvanaColors.SecureGreen.copy(alpha = badgeGlow * 0.1f),
                    shape = RoundedCornerShape(50.dp)
                )
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Shield icon with spin
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = "Secure",
                tint = CeyvanaColors.SecureGreen,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        scaleX = shieldSpin.coerceIn(-1f, 1f)
                    }
            )

            Text(
                text = "Protected by Secure Cloud",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = CeyvanaColors.SecureGreen,
                letterSpacing = 0.5.sp
            )

            // Pulsing dot
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(
                        color = CeyvanaColors.SecureGreen.copy(alpha = dotAlpha),
                        shape = CircleShape
                    )
            )
        }
    }
}

// ============================================================
// LOADING TEXT WITH ANIMATED DOTS
// ============================================================
@Composable
private fun LoadingText() {
    var dotCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            dotCount = (dotCount + 1) % 4
        }
    }

    val dots = ".".repeat(dotCount)

    Text(
        text = "INITIALIZING SECURE PORTAL$dots",
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = CeyvanaColors.Cream.copy(alpha = 0.5f),
        letterSpacing = 3.sp
    )
}

// ============================================================
// SSL INDICATOR
// ============================================================
@Composable
private fun SSLIndicator() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "SSL Secure",
            tint = CeyvanaColors.SecureGreen.copy(alpha = 0.8f),
            modifier = Modifier.size(14.dp)
        )

        Text(
            text = "256-BIT SSL ENCRYPTION ACTIVE",
            fontSize = 11.sp,
            color = CeyvanaColors.SecureGreen.copy(alpha = 0.8f),
            letterSpacing = 1.sp
        )
    }
}

// ============================================================
// BACKGROUND GLOWS
// ============================================================
@Composable
private fun BackgroundGlows() {
    Box(modifier = Modifier.fillMaxSize()) {
        // Top-right red glow
        Box(
            modifier = Modifier
                .size(300.dp)
                .offset(x = 100.dp, y = (-50).dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CeyvanaColors.SpiceRed.copy(alpha = 0.2f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Bottom-left gold glow
        Box(
            modifier = Modifier
                .size(350.dp)
                .offset(x = (-80).dp, y = 500.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CeyvanaColors.GoldPrimary.copy(alpha = 0.15f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Center subtle glow
        Box(
            modifier = Modifier
                .size(400.dp)
                .align(Alignment.Center)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CeyvanaColors.GoldPrimary.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )
    }
}

// ============================================================
// PARTICLE CANVAS
// ============================================================
@Composable
private fun ParticleCanvas(particles: List<SpiceParticle>) {
    val density = LocalDensity.current
    val particleStates = remember { mutableStateListOf<ParticleState>() }

    LaunchedEffect(particles) {
        particles.forEach { particle ->
            launch {
                delay(particle.delayMs)
                val state = ParticleState(
                    y = 1f,
                    alpha = 0f,
                    rotation = 0f,
                    scale = 0f
                )
                particleStates.add(state)

                // Animate particle upward
                animate(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = tween((8000 / particle.speed).toInt(), easing = LinearEasing)
                ) { value, _ ->
                    state.y = 1f - value
                    state.alpha = when {
                        value < 0.1f -> value * 10f
                        value > 0.9f -> (1f - value) * 10f
                        else -> 0.8f
                    }
                    state.rotation = value * 720f
                    state.scale = value.coerceIn(0f, 1f)
                }

                particleStates.remove(state)
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val height = size.height
        val width = size.width

        particleStates.forEachIndexed { index, state ->
            val particle = particles.getOrNull(index) ?: return@forEachIndexed

            rotate(state.rotation, pivot = Offset(
                particle.x * width,
                state.y * height
            )) {
                drawCircle(
                    color = particle.color.copy(alpha = state.alpha.coerceIn(0f, 1f)),
                    radius = particle.size * state.scale,
                    center = Offset(particle.x * width, state.y * height)
                )
            }
        }
    }
}

// ============================================================
// PARTICLE STATE (mutable holder for animation)
// ============================================================
class ParticleState(
    var y: Float = 1f,
    var alpha: Float = 0f,
    var rotation: Float = 0f,
    var scale: Float = 0f
)

// ============================================================
// PARTICLE GENERATOR
// ============================================================
private fun generateParticles(count: Int): List<SpiceParticle> {
    val colors = listOf(
        CeyvanaColors.GoldLight,
        CeyvanaColors.GoldPrimary,
        CeyvanaColors.SpiceRed,
        CeyvanaColors.Cream
    )

    return List(count) { index ->
        SpiceParticle(
            id = index,
            x = Random.nextFloat(),
            size = Random.nextFloat() * 6f + 2f,
            speed = Random.nextFloat() * 0.5f + 0.5f,
            color = colors.random(),
            delayMs = (index * 150).toLong(),
            rotationSpeed = Random.nextFloat() * 360f
        )
    }
}

// ============================================================
// EASING CURVES
// ============================================================
private val EaseOutCubic = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)
private val EaseInOutCubic = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
