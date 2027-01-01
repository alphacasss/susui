package id.zoldy.susui.ui.home

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.zoldy.susui.R
import id.zoldy.susui.ui.theme.colors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Storybook hero for the home dashboard: the existing [R.drawable.ill_menyusui] illustration
 * breathes slowly while warm bokeh, tiny hearts, and light glints drift over it.
 *
 * Ambient only: the loop pauses when the screen is not RESUMED (or the system animator scale is
 * 0) and falls back to the same static picture, so it costs nothing in the background.
 */
private const val HERO_LOOP_MS = 30_000
private const val BREATHS_PER_LOOP = 4 // one slow breath every 7.5 s
private const val HERO_DESCRIPTION = "Ilustrasi ibu sedang menyusui bayinya"

private val TAU = (2.0 * PI).toFloat()

private val WARM_WHITE = Color(0xFFFFF4E6)
private val WARM_GOLD = Color(0xFFFFE3B0)
private val SOFT_ROSE = Color(0xFFFFD3C6)
private val HEART_ROSE = Color(0xFFE58F7E)
private val HEART_CLAY = Color(0xFFD97866)
private val WINDOW_GLOW = Color(0xFFFFF1D6)

private class Mote(
    val x: Float,
    val y: Float,
    val radius: Float,
    val rise: Float,
    val alpha: Float,
    val drift: Float,
    val color: Color
)

private class FloatingHeart(
    val x: Float,
    val y: Float,
    val size: Float,
    val rise: Float,
    val offset: Float,
    val alpha: Float,
    val sway: Float,
    val color: Color
)

private class Sparkle(
    val x: Float,
    val y: Float,
    val radius: Float,
    val twinkles: Float,
    val offset: Float,
    val alpha: Float,
    val color: Color
)

private val MOTES = listOf(
    Mote(0.12f, 0.88f, 0.060f, 1f, 0.22f, 0.020f, WARM_WHITE),
    Mote(0.30f, 0.55f, 0.036f, 1f, 0.20f, 0.024f, SOFT_ROSE),
    Mote(0.78f, 0.92f, 0.070f, 1f, 0.20f, 0.018f, WARM_GOLD),
    Mote(0.90f, 0.45f, 0.040f, 2f, 0.16f, 0.022f, WARM_WHITE),
    Mote(0.58f, 0.70f, 0.030f, 2f, 0.18f, 0.028f, WARM_WHITE),
    Mote(0.42f, 0.20f, 0.026f, 1f, 0.16f, 0.020f, WARM_GOLD),
    Mote(0.68f, 0.30f, 0.050f, 1f, 0.15f, 0.016f, SOFT_ROSE),
    Mote(0.20f, 0.42f, 0.030f, 2f, 0.17f, 0.022f, WARM_WHITE)
)

private val HEARTS = listOf(
    FloatingHeart(0.84f, 0.94f, 0.030f, 0.55f, 0.00f, 0.62f, 0.022f, HEART_ROSE),
    FloatingHeart(0.10f, 0.90f, 0.024f, 0.50f, 0.37f, 0.55f, 0.026f, HEART_CLAY),
    FloatingHeart(0.68f, 0.96f, 0.020f, 0.48f, 0.68f, 0.52f, 0.018f, WARM_WHITE),
    FloatingHeart(0.38f, 0.98f, 0.022f, 0.52f, 0.52f, 0.50f, 0.020f, HEART_ROSE)
)

private val SPARKLES = listOf(
    Sparkle(0.32f, 0.26f, 0.016f, 5f, 0.10f, 0.62f, WARM_WHITE),
    Sparkle(0.55f, 0.12f, 0.011f, 7f, 0.45f, 0.55f, WARM_GOLD),
    Sparkle(0.88f, 0.26f, 0.014f, 6f, 0.72f, 0.58f, WARM_WHITE),
    Sparkle(0.14f, 0.64f, 0.010f, 8f, 0.30f, 0.50f, WARM_GOLD)
)

@Composable
fun AnimatedHeroIllustration(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var animationsOn by remember { mutableStateOf(animationsEnabled(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    resumed = true
                    animationsOn = animationsEnabled(context)
                }
                Lifecycle.Event.ON_PAUSE -> resumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = modifier
            .height(192.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(colors.surfaceVariant)
    ) {
        if (resumed && animationsOn) {
            AnimatedHeroImage()
        } else {
            StaticHeroImage()
        }
    }
}

@Composable
private fun StaticHeroImage() {
    Image(
        painter = painterResource(R.drawable.ill_menyusui),
        contentDescription = HERO_DESCRIPTION,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun AnimatedHeroImage() {
    val transition = rememberInfiniteTransition(label = "hero-illustration")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = HERO_LOOP_MS, easing = LinearEasing)
        ),
        label = "hero-phase"
    )
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.ill_menyusui),
            contentDescription = HERO_DESCRIPTION,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Deferred state read: the picture breathes on the layer, not by recomposing.
                    val breath = sin(phase.value * TAU * BREATHS_PER_LOOP)
                    val scale = 1.035f + 0.02f * breath
                    scaleX = scale
                    scaleY = scale
                    translationY = -breath * 2.dp.toPx()
                }
        )
        Canvas(Modifier.fillMaxSize()) {
            drawHeroAtmosphere(phase.value)
        }
    }
}

private fun frac(value: Float): Float = value - kotlin.math.floor(value)

private fun DrawScope.drawHeroAtmosphere(phase: Float) {
    // Warm window light on the upper left breathes once per loop.
    val glowPulse = 0.5f + 0.5f * sin(phase * TAU)
    val glowCenter = Offset(size.width * 0.20f, size.height * 0.22f)
    val glowRadius = size.width * 0.58f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                WINDOW_GLOW.copy(alpha = 0.10f + 0.06f * glowPulse),
                Color.Transparent
            ),
            center = glowCenter,
            radius = glowRadius
        ),
        radius = glowRadius,
        center = glowCenter
    )

    MOTES.forEach { mote ->
        val t = frac(mote.y - phase * mote.rise)
        val envelope = sin(t * PI).toFloat()
        val alpha = mote.alpha * envelope
        if (alpha > 0.003f) {
            val center = Offset(
                x = (mote.x + sin(phase * TAU * 2f + mote.x * 10f) * mote.drift) * size.width,
                y = t * size.height
            )
            val radius = mote.radius * size.width
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        mote.color.copy(alpha = alpha),
                        mote.color.copy(alpha = alpha * 0.45f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
        }
    }

    SPARKLES.forEach { sparkle ->
        val twinkle = 0.5f + 0.5f * sin(phase * TAU * sparkle.twinkles + sparkle.offset * TAU)
        val alpha = sparkle.alpha * twinkle
        if (alpha > 0.01f) {
            drawSparkle(
                center = Offset(sparkle.x * size.width, sparkle.y * size.height),
                radius = sparkle.radius * size.width * (0.7f + 0.3f * twinkle),
                color = sparkle.color,
                alpha = alpha
            )
        }
    }

    HEARTS.forEach { heart ->
        val t = frac(phase + heart.offset)
        val envelope = sin(t * PI).toFloat()
        val alpha = heart.alpha * envelope
        if (alpha > 0.01f) {
            val center = Offset(
                x = (heart.x + sin((phase + heart.offset) * TAU * 2f) * heart.sway) * size.width,
                y = (heart.y - t * heart.rise) * size.height
            )
            drawHeart(
                center = center,
                radius = heart.size * size.width * (0.85f + 0.15f * envelope),
                color = heart.color,
                alpha = alpha
            )
        }
    }
}

private fun DrawScope.drawHeart(center: Offset, radius: Float, color: Color, alpha: Float) {
    val s = radius
    val path = Path().apply {
        moveTo(center.x, center.y + s)
        cubicTo(
            center.x - s * 1.25f, center.y + s * 0.15f,
            center.x - s * 0.95f, center.y - s * 0.95f,
            center.x, center.y - s * 0.34f
        )
        cubicTo(
            center.x + s * 0.95f, center.y - s * 0.95f,
            center.x + s * 1.25f, center.y + s * 0.15f,
            center.x, center.y + s
        )
        close()
    }
    drawPath(path = path, color = color, alpha = alpha)
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color, alpha: Float) {
    val r = radius
    val waist = r * 0.16f
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticBezierTo(center.x + waist, center.y - waist, center.x + r, center.y)
        quadraticBezierTo(center.x + waist, center.y + waist, center.x, center.y + r)
        quadraticBezierTo(center.x - waist, center.y + waist, center.x - r, center.y)
        quadraticBezierTo(center.x - waist, center.y - waist, center.x, center.y - r)
        close()
    }
    drawPath(path = path, color = color, alpha = alpha)
}

/** Respects the system animator duration scale: 0 means animations are turned off. */
private fun animationsEnabled(context: Context): Boolean =
    runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }.getOrDefault(true)
