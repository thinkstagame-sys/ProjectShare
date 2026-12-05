package com.projecthub.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.projecthub.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private class Bubble(val x: Float, val y: Float, val r: Float, val alpha: Float, val speed: Float)

private val BUBBLES = listOf(
    Bubble(0.12f, 0.18f, 0.16f, 0.07f, 1f),
    Bubble(0.85f, 0.12f, 0.22f, 0.06f, 2f),
    Bubble(0.20f, 0.78f, 0.20f, 0.06f, 1f),
    Bubble(0.90f, 0.70f, 0.14f, 0.08f, 3f),
    Bubble(0.50f, 0.50f, 0.34f, 0.035f, 1f),
    Bubble(0.65f, 0.90f, 0.10f, 0.07f, 2f),
    Bubble(0.35f, 0.08f, 0.09f, 0.08f, 3f)
)

/** Translucent circles that float slowly around. */
@Composable
fun FloatingBubbles(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "bubbles")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
        label = "t"
    )
    Canvas(modifier.fillMaxSize()) {
        val twoPi = (2 * PI).toFloat()
        BUBBLES.forEachIndexed { i, b ->
            val phase = t * twoPi * b.speed + i * 1.7f
            val cx = size.width * b.x + sin(phase) * size.width * 0.04f
            val cy = size.height * b.y + cos(phase) * size.height * 0.03f
            drawCircle(
                color = Color.White.copy(alpha = b.alpha),
                radius = size.minDimension * b.r,
                center = Offset(cx, cy)
            )
        }
    }
}

/** Opening screen: bouncing logo, glow, title and the "Made by" credit. Tap to skip. */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val s = LocalStrings.current
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        started = true
        delay(2800)
        onDone()
    }

    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.2f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessVeryLow),
        label = "logoScale"
    )
    val logoAlpha by animateFloatAsState(if (started) 1f else 0f, tween(700), label = "logoAlpha")
    val titleAlpha by animateFloatAsState(if (started) 1f else 0f, tween(700, delayMillis = 600), label = "titleAlpha")
    val titleShift by animateFloatAsState(
        targetValue = if (started) 0f else 40f,
        animationSpec = tween(700, delayMillis = 600, easing = FastOutSlowInEasing),
        label = "titleShift"
    )
    val madeAlpha by animateFloatAsState(if (started) 1f else 0f, tween(900, delayMillis = 1300), label = "madeAlpha")
    val madeShift by animateFloatAsState(
        targetValue = if (started) 0f else 40f,
        animationSpec = tween(900, delayMillis = 1300, easing = FastOutSlowInEasing),
        label = "madeShift"
    )
    val glow = rememberInfiniteTransition(label = "glow")
    val glowScale by glow.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glowScale"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF9C25FB), Color(0xFF5A07C9), Color(0xFF2E0070))))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDone() },
        contentAlignment = Alignment.Center
    ) {
        FloatingBubbles()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(
                    Modifier
                        .size(280.dp)
                        .graphicsLayer {
                            scaleX = glowScale
                            scaleY = glowScale
                            alpha = logoAlpha
                        }
                ) {
                    drawCircle(brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)))
                }
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = "ProjectHub",
                    modifier = Modifier
                        .size(180.dp)
                        .graphicsLayer {
                            scaleX = logoScale
                            scaleY = logoScale
                            alpha = logoAlpha
                        }
                )
            }
            Text(
                "ProjectHub",
                color = Color.White,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha
                    translationY = titleShift
                }
            )
            Text(
                s.tagline,
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha
                    translationY = titleShift
                }
            )
            Spacer(Modifier.height(32.dp))
            Text(
                s.madeBy,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.5.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = madeAlpha
                    translationY = madeShift
                }
            )
        }
    }
}
