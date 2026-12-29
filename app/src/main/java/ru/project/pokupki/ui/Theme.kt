package ru.project.pokupki.ui

import android.app.Activity
import androidx.compose.foundation.basicMarquee
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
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

fun Modifier.scrollingName(): Modifier = basicMarquee(
    iterations = Int.MAX_VALUE,
    initialDelayMillis = 3_000,
    repeatDelayMillis = 3_000,
)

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

private val sectionSwatches = listOf(
    Color(0xFF7DDE7A),
    Color(0xFFE7B15A),
    Color(0xFFF2E27A),
    Color(0xFFF08A78),
    Color(0xFFD7A35A),
    Color(0xFF7EC8F0),
    Color(0xFF5ED0C8),
    Color(0xFFF2A3C7),
    Color(0xFFB9A0F0),
    Color(0xFF8ED9C4),
    Color(0xFFF5B483),
    Color(0xFF9BB6F0),
    Color(0xFFD5DCE8),
)

private val sectionColors = mapOf(
    "Овощи, фрукты, зелень" to sectionSwatches[0],
    "Хлеб и выпечка" to sectionSwatches[1],
    "Молочное и яйца" to sectionSwatches[2],
    "Мясо, птица, рыба" to sectionSwatches[3],
    "Бакалея и консервы" to sectionSwatches[4],
    "Заморозка" to sectionSwatches[5],
    "Напитки" to sectionSwatches[6],
    "Чай, кофе, сладкое" to sectionSwatches[7],
    "Бытовая химия" to sectionSwatches[8],
    "Гигиена" to sectionSwatches[9],
    "Детское" to sectionSwatches[10],
    "Для дома" to sectionSwatches[11],
    "Прочее" to sectionSwatches[12],
)

fun sectionColor(name: String): Color {
    sectionColors[name]?.let { return it }
    val index = (name.lowercase().hashCode() and Int.MAX_VALUE) % sectionSwatches.size
    return sectionSwatches[index]
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    dismiss: String = "Отмена",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirm) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismiss) }
        },
    )
}
