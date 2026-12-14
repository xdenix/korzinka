package ru.project.pokupki.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.sin
import kotlin.random.Random

private data class Flake(
    val x: Float,
    val y: Float,
    val radius: Float,
    val speed: Float,
    val phase: Float,
    val drift: Float,
    val spin: Float,
    val alpha: Float,
)

private val sky = listOf(
    Color(0xFF08356F),
    Color(0xFF0C5EA8),
    Color(0xFF1A8ED4),
    Color(0xFF4EC8F5),
)

@Composable
fun WinterScene(content: @Composable () -> Unit) {
    val falling = remember { fallingFlakes() }
    val ornaments = remember { ornamentFlakes() }
    val fall by rememberInfiniteTransition(label = "snow").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 16000, easing = LinearEasing)),
        label = "fall",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()
                falling.forEach { flake ->
                    val travel = (flake.phase + fall * flake.speed) % 1f
                    val y = travel * size.height
                    val sway = sin((travel + flake.phase) * 6.2831855f) * flake.drift
                    drawSnowflake(
                        Offset(flake.x * size.width + sway, y),
                        flake.radius,
                        Color.White.copy(alpha = flake.alpha),
                        (fall * flake.spin + flake.phase) * 360f,
                    )
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(brush = Brush.verticalGradient(sky))
            ornaments.forEach { flake ->
                drawSnowflake(
                    Offset(flake.x * size.width, flake.y * size.height),
                    flake.radius,
                    Color.White.copy(alpha = flake.alpha),
                    flake.phase * 360f,
                )
            }
        }
        content()
    }
}

private fun fallingFlakes(): List<Flake> {
    val random = Random(12)
    return List(28) {
        val roll = random.nextFloat()
        Flake(
            x = random.nextFloat(),
            y = 0f,
            radius = when {
                roll < 0.35f -> 2.4f + random.nextFloat() * 2f
                roll < 0.7f -> 11f + random.nextFloat() * 6f
                else -> 18f + random.nextFloat() * 8f
            },
            speed = 0.55f + random.nextFloat() * 0.9f,
            phase = random.nextFloat(),
            drift = 10f + random.nextFloat() * 26f,
            spin = 0.25f + random.nextFloat() * 0.7f,
            alpha = 0.55f + random.nextFloat() * 0.4f,
        )
    }
}

private fun ornamentFlakes(): List<Flake> {
    val spots = listOf(0.12f to 0.16f, 0.84f to 0.22f, 0.08f to 0.62f, 0.9f to 0.7f, 0.48f to 0.9f, 0.7f to 0.46f)
    return spots.mapIndexed { index, (x, y) ->
        Flake(
            x = x,
            y = y,
            radius = 42f + index * 8f,
            speed = 0f,
            phase = index * 0.17f,
            drift = 0f,
            spin = 0f,
            alpha = 0.14f,
        )
    }
}

private fun DrawScope.drawSnowflake(center: Offset, radius: Float, color: Color, degrees: Float) {
    val glow = color.copy(alpha = color.alpha * 0.22f)
    val shine = Color.White.copy(alpha = color.alpha * 0.75f)
    if (radius < 7f) {
        drawCircle(glow, radius * 2.4f, center)
        drawCircle(color, radius, center)
        drawCircle(shine, radius * 0.4f, center)
        return
    }
    drawCircle(glow, radius * 1.45f, center)
    rotate(degrees, center) {
        val thick = (radius * 0.11f).coerceAtLeast(2f)
        val thin = thick * 0.45f
        drawCircle(color.copy(alpha = color.alpha * 0.45f), radius * 0.2f, center)
        repeat(6) { arm ->
            rotate(arm * 60f, center) {
                val tip = Offset(center.x, center.y - radius)
                drawLine(color.copy(alpha = color.alpha * 0.35f), Offset(center.x + thick * 0.35f, center.y), Offset(tip.x + thick * 0.35f, tip.y), thick, cap = StrokeCap.Round)
                drawLine(color, center, tip, thick, cap = StrokeCap.Round)
                drawBranch(center, radius * 0.38f, radius * 0.28f, thin, color)
                drawBranch(center, radius * 0.62f, radius * 0.2f, thin * 0.8f, color)
                drawCircle(color, radius * 0.07f, tip)
                drawCircle(shine, radius * 0.035f, Offset(tip.x, tip.y + radius * 0.02f))
            }
        }
        drawCircle(color = color.copy(alpha = color.alpha * 0.8f), radius = radius * 0.36f, center = center, style = Stroke(width = thin))
        drawCircle(color, radius * 0.16f, center)
        drawCircle(shine, radius * 0.07f, center)
    }
}

private fun DrawScope.drawBranch(center: Offset, along: Float, spread: Float, width: Float, color: Color) {
    val origin = Offset(center.x, center.y - along)
    val left = Offset(center.x - spread, origin.y + spread * 0.45f)
    val right = Offset(center.x + spread, origin.y + spread * 0.45f)
    drawLine(color, origin, left, width, cap = StrokeCap.Round)
    drawLine(color, origin, right, width, cap = StrokeCap.Round)
    drawLine(color, left, Offset(left.x - spread * 0.28f, left.y - spread * 0.18f), width * 0.7f, cap = StrokeCap.Round)
    drawLine(color, right, Offset(right.x + spread * 0.28f, right.y - spread * 0.18f), width * 0.7f, cap = StrokeCap.Round)
    drawCircle(color, width * 0.9f, left)
    drawCircle(color, width * 0.9f, right)
}
