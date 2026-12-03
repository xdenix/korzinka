package ru.project.pokupki.ui

import android.app.Activity
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val Navy = Color(0xFF102844)
val NavyDeep = Color(0xFF0B1C33)
val Mist = Color(0xFFE7EEF6)
val Card = Color(0xFFF7F9FC)
val Gold = Color(0xFFF5B942)
val Ink = Color(0xFF1A2332)
val CheckedGreen = Color(0xFF2EAF6A)

private val colors = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    secondary = Gold,
    onSecondary = NavyDeep,
    background = Mist,
    surface = Card,
    onBackground = Ink,
    onSurface = Ink,
)

@Composable
fun PokupkiTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Navy.toArgb()
            window.navigationBarColor = Mist.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = true
        }
    }
    MaterialTheme(colorScheme = colors, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun pokupkiBarColors() = TopAppBarDefaults.topAppBarColors(
    containerColor = Navy,
    titleContentColor = Color.White,
    navigationIconContentColor = Color.White,
    actionIconContentColor = Color.White,
)
