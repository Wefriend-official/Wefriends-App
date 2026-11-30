package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeMode

private val WeFriendDarkScheme = darkColorScheme(
    primary = WeFriendDarkPalette.mint,
    onPrimary = WeFriendDarkPalette.buttonTextOnMint,
    primaryContainer = WeFriendDarkPalette.surface3,
    onPrimaryContainer = WeFriendDarkPalette.mint2,
    secondary = WeFriendDarkPalette.violet,
    onSecondary = WeFriendDarkPalette.text,
    background = WeFriendDarkPalette.background,
    onBackground = WeFriendDarkPalette.text,
    surface = WeFriendDarkPalette.surface,
    onSurface = WeFriendDarkPalette.text,
    surfaceVariant = WeFriendDarkPalette.surface2,
    onSurfaceVariant = WeFriendDarkPalette.muted,
    outline = WeFriendDarkPalette.line
)

private val WeFriendLightScheme = lightColorScheme(
    primary = WeFriendLightPalette.mint,
    onPrimary = WeFriendLightPalette.buttonTextOnMint,
    primaryContainer = WeFriendLightPalette.mint2,
    onPrimaryContainer = WeFriendLightPalette.mint,
    secondary = WeFriendLightPalette.violet,
    onSecondary = WeFriendLightPalette.text,
    background = WeFriendLightPalette.background,
    onBackground = WeFriendLightPalette.text,
    surface = WeFriendLightPalette.surface,
    onSurface = WeFriendLightPalette.text,
    surfaceVariant = WeFriendLightPalette.surface2,
    onSurfaceVariant = WeFriendLightPalette.muted,
    outline = WeFriendLightPalette.line
)

val WeFriendShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun WeFriendTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val palette = if (themeMode == AppThemeMode.LIGHT) WeFriendLightPalette else WeFriendDarkPalette
    val colorScheme = if (themeMode == AppThemeMode.LIGHT) WeFriendLightScheme else WeFriendDarkScheme

    CompositionLocalProvider(LocalWeFriendColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WeFriendTypography,
            shapes = WeFriendShapes,
            content = content
        )
    }
}
