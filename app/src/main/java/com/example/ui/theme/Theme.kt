package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage

private val PakistanTvColorScheme = darkColorScheme(
    primary = BroadcastBlue,
    onPrimary = Color.White,
    primaryContainer = BroadcastBlueDark,
    onPrimaryContainer = TextPrimary,
    secondary = SignalCyan,
    onSecondary = NavyVoid,
    secondaryContainer = SignalCyanContainer,
    onSecondaryContainer = SignalCyan,
    tertiary = PakistanEmerald,
    onTertiary = Color.White,
    tertiaryContainer = PakistanEmeraldContainer,
    onTertiaryContainer = Color(0xFF6EE7B7),
    background = NavyBackground,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavySurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = NavyVoid,
    surfaceContainerLow = NavyBackground,
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavySurfaceHigh,
    surfaceContainerHighest = NavySurfaceHighest,
    outline = NavyOutline,
    outlineVariant = NavyOutlineVariant,
    error = LiveRed,
    onError = Color.White,
    errorContainer = LiveRedContainer,
    onErrorContainer = Color(0xFFFCA5A5)
)

private val PakistanTvShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PakistanTvTheme(
    language: AppLanguage = AppLanguage.URDU,
    content: @Composable () -> Unit
) {
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = PakistanTvColorScheme,
            typography = broadcastTypography(isUrdu = language.isRtl),
            shapes = PakistanTvShapes,
            content = content
        )
    }
}
