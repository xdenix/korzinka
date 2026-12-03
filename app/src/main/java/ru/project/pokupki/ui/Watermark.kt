package ru.project.pokupki.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate

@Composable
fun GroceryWatermark(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Mist)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = size.minDimension / 4.2f
            val mark = Color(0xFF102844).copy(alpha = 0.09f)
            var row = 0
            var y = step * 0.4f
            while (y < size.height + step) {
                var x = if (row % 2 == 0) step * 0.2f else step * 0.7f
                var col = 0
                while (x < size.width + step) {
                    drawFood(x, y, step * 0.28f, mark, (row + col) % 5)
                    x += step
                    col++
                }
                y += step * 0.85f
                row++
            }
        }
        content()
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFood(
    x: Float,
    y: Float,
    r: Float,
    color: Color,
    kind: Int,
) {
    when (kind) {
        0 -> drawCircle(color, r, Offset(x, y))
        1 -> drawCircle(color, r * 0.85f, Offset(x, y))
        2 -> drawRoundRect(
            color,
            topLeft = Offset(x - r * 0.45f, y - r),
            size = Size(r * 0.9f, r * 2f),
            cornerRadius = CornerRadius(r * 0.2f, r * 0.2f),
        )
        3 -> rotate(35f, Offset(x, y)) {
            drawRoundRect(
                color,
                topLeft = Offset(x - r, y - r * 0.28f),
                size = Size(r * 2f, r * 0.55f),
                cornerRadius = CornerRadius(r, r),
            )
        }
        else -> {
            val leaf = Path().apply {
                moveTo(x, y - r)
                quadraticTo(x + r * 1.2f, y, x, y + r)
                quadraticTo(x - r * 1.2f, y, x, y - r)
                close()
            }
            drawPath(leaf, color)
        }
    }
}
