package id.l7systems.pushget

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object C {
    val Bg0 = Color(0xFF02060F)
    val Bg = Color(0xFF07122A)
    val Card = Color(0xFF0C1A38)
    val Field = Color(0xFF081330)
    val Line = Color(0xFF1B3A6B)
    val Blue = Color(0xFF1E8FFF)
    val Cyan = Color(0xFF38D2FF)
    val Silver = Color(0xFFC5D3E6)
    val Text = Color(0xFFEAF2FF)
    val Muted = Color(0xFF8CA3C4)
    val Green = Color(0xFF2EE66B)
    val Yellow = Color(0xFFFFC83D)
    val Red = Color(0xFFFF4D4D)
    val Orange = Color(0xFFFF8A3D)
}

@Composable
fun PushGetTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = C.Blue,
            onPrimary = Color.White,
            secondary = C.Cyan,
            background = C.Bg,
            surface = C.Card,
            onSurface = C.Text,
            onBackground = C.Text
        ),
        content = content
    )
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = C.Text,
    unfocusedTextColor = C.Text,
    focusedBorderColor = C.Cyan,
    unfocusedBorderColor = C.Line,
    focusedLabelColor = C.Cyan,
    unfocusedLabelColor = C.Muted,
    cursorColor = C.Cyan,
    focusedContainerColor = C.Field,
    unfocusedContainerColor = C.Field
)
