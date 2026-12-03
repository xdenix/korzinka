package ru.project.pokupki.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.project.pokupki.R

@Composable
fun SplashScreen() {
    val appear = Animatable(0f)
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
    }
    val float by rememberInfiniteTransition(label = "logo").animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bob",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFEFEFE)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.logo_basket),
                contentDescription = "Корзинка",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(300.dp)
                    .graphicsLayer {
                        val shown = appear.value
                        alpha = shown
                        val scale = 0.78f + 0.22f * shown
                        scaleX = scale
                        scaleY = scale
                        rotationZ = (1f - shown) * -8f
                        translationY = float
                    },
            )
            Text(
                text = "Корзинка",
                color = Navy,
                fontSize = 40.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .alpha(appear.value),
            )
            Box(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .size(width = (72 * appear.value).dp, height = 6.dp)
                    .background(Gold, RoundedCornerShape(3.dp)),
            )
        }
    }
}
