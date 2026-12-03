package ru.project.pokupki.ui

import android.app.Activity
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val Navy = Color(0xFF0B4E92)
val NavyDeep = Color(0xFF08356F)
val Mist = Color(0xFF4EC8F5)
val Card = Color(0xFFF7FBFF)
val Gold = Color(0xFFFFFFFF)
val Ink = Color(0xFF102844)
val CheckedGreen = Color(0xFF2EAF6A)

private val colors = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    secondary = Gold,
    onSecondary = NavyDeep,
    background = NavyDeep,
    surface = Card,
    onBackground = Color.White,
    onSurface = Ink,
)

@Composable
fun PokupkiTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = NavyDeep.toArgb()
            window.navigationBarColor = Mist.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }
    MaterialTheme(colorScheme = colors, content = content)
}

@Composable
fun winterLinkColors() = ButtonDefaults.textButtonColors(contentColor = Color.White)

@Composable
fun winterFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = Color.White,
    unfocusedBorderColor = Color.White.copy(alpha = 0.7f),
    focusedLabelColor = Color.White,
    unfocusedLabelColor = Color.White.copy(alpha = 0.85f),
    cursorColor = Color.White,
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun pokupkiBarColors() = TopAppBarDefaults.topAppBarColors(
    containerColor = Navy,
    titleContentColor = Color.White,
    navigationIconContentColor = Color.White,
    actionIconContentColor = Color.White,
)
