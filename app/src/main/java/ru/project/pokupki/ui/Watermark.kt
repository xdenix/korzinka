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
    return List(36) {
        Flake(
            x = random.nextFloat(),
            y = 0f,
            radius = if (random.nextFloat() < 0.55f) 2.5f + random.nextFloat() * 3f else 8f + random.nextFloat() * 10f,
            speed = 0.65f + random.nextFloat() * 1.15f,
            phase = random.nextFloat(),
            drift = 10f + random.nextFloat() * 26f,
            spin = 0.35f + random.nextFloat() * 1.1f,
            alpha = 0.45f + random.nextFloat() * 0.5f,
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
    if (radius < 7f) {
        drawCircle(color, radius, center)
        return
    }
    rotate(degrees, center) {
        val stroke = Stroke(width = (radius * 0.08f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
        repeat(6) { arm ->
            rotate(arm * 60f, center) {
                drawLine(color, center, Offset(center.x, center.y - radius), stroke.width, cap = StrokeCap.Round)
                val branch = Offset(center.x, center.y - radius * 0.58f)
                drawLine(
                    color,
                    branch,
                    Offset(branch.x + radius * 0.26f, branch.y + radius * 0.16f),
                    stroke.width * 0.7f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color,
                    branch,
                    Offset(branch.x - radius * 0.26f, branch.y + radius * 0.16f),
                    stroke.width * 0.7f,
                    cap = StrokeCap.Round,
                )
            }
        }
        drawCircle(color, radius * 0.12f, center)
        drawCircle(color = color, radius = radius, center = center, style = Stroke(width = stroke.width * 0.45f))
    }
}
