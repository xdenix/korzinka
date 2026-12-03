package ru.project.pokupki.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NavyDeep, Navy, Color(0xFF1A4A78)))),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasketLogo(modifier = Modifier.size(220.dp))
            Text(
                text = "Корзинка",
                color = Color.White,
                fontSize = 40.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 12.dp),
            )
            Box(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .size(width = 72.dp, height = 6.dp)
                    .background(Gold, shape = androidx.compose.foundation.shape.RoundedCornerShape(3.dp)),
            )
        }
    }
}

@Composable
private fun BasketLogo(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = Color(0x33000000),
            radius = w * 0.34f,
            center = Offset(w * 0.50f, h * 0.78f),
        )
        rotate(-32f, Offset(w * 0.62f, h * 0.30f)) {
            drawRoundRect(
                color = Color(0xFFE8C48A),
                topLeft = Offset(w * 0.46f, h * 0.24f),
                size = Size(w * 0.34f, h * 0.09f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
            )
        }
        drawRoundRect(
            color = Color(0xFFF7F7F4),
            topLeft = Offset(w * 0.30f, h * 0.16f),
            size = Size(w * 0.16f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
        )
        drawRect(
            color = Color(0xFF3D7EAE),
            topLeft = Offset(w * 0.30f, h * 0.16f),
            size = Size(w * 0.16f, h * 0.06f),
        )
        drawCircle(Color(0xFFE24B4B), w * 0.075f, Offset(w * 0.40f, h * 0.30f))
        drawCircle(Color(0xFF3E9A4A), w * 0.028f, Offset(w * 0.44f, h * 0.24f))
        drawCircle(Color(0xFFF5C542), w * 0.07f, Offset(w * 0.55f, h * 0.28f))
        drawCircle(Color(0xFF2F8F45), w * 0.055f, Offset(w * 0.68f, h * 0.34f))
        val basket = Path().apply {
            moveTo(w * 0.18f, h * 0.42f)
            lineTo(w * 0.82f, h * 0.42f)
            lineTo(w * 0.72f, h * 0.78f)
            quadraticBezierTo(w * 0.50f, h * 0.84f, w * 0.28f, h * 0.78f)
            close()
        }
        drawPath(basket, Color(0xFFF6E7C8))
        drawPath(basket, Color(0xFFC47A3A), style = Stroke(width = w * 0.018f))
        listOf(0.50f, 0.60f, 0.70f).forEach { y ->
            drawLine(
                color = Color(0xFFC47A3A),
                start = Offset(w * 0.24f, h * y),
                end = Offset(w * 0.76f, h * y),
                strokeWidth = w * 0.012f,
                cap = StrokeCap.Round,
            )
        }
        drawLine(
            color = Color(0xFF8C5A2B),
            start = Offset(w * 0.22f, h * 0.40f),
            end = Offset(w * 0.78f, h * 0.40f),
            strokeWidth = w * 0.035f,
            cap = StrokeCap.Round,
        )
        drawArc(
            color = Color(0xFF8C5A2B),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.28f, h * 0.02f),
            size = Size(w * 0.44f, h * 0.36f),
            style = Stroke(width = w * 0.028f, cap = StrokeCap.Round),
        )
    }
}
