package com.vikram.expressiveisland.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Composable
fun AppTheme.isDark(): Boolean = when (this) {
    AppTheme.SYSTEM -> isSystemInDarkTheme()
    AppTheme.LIGHT -> false
    AppTheme.DARK -> true
}

/** Resolves the selected mode and either Material You or the user's saved accent palette. */
@Composable
fun ExpressiveIslandTheme(
    appTheme: AppTheme = AppTheme.SYSTEM,
    colorPreset: ThemeColorPreset = ThemeColorPreset.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = appTheme.isDark()
    val context = LocalContext.current
    val customPrimary = if (darkTheme) colorPreset.darkPrimary else colorPreset.lightPrimary
    val customSecondary = if (darkTheme) colorPreset.darkSecondary else colorPreset.lightSecondary

    val colorScheme = when {
        customPrimary != null && customSecondary != null && darkTheme -> darkColorScheme(
            primary = Color(customPrimary),
            onPrimary = Color.White,
            secondary = Color(customSecondary),
            onSecondary = Color.White,
            tertiary = Color(customSecondary),
            onTertiary = Color.White,
            background = DarkBackground,
            surface = DarkSurface,
        )
        customPrimary != null && customSecondary != null -> lightColorScheme(
            primary = Color(customPrimary),
            onPrimary = Color.White,
            secondary = Color(customSecondary),
            onSecondary = Color.White,
            tertiary = Color(customSecondary),
            onTertiary = Color.White,
            background = LightBackground,
            surface = LightSurface,
        )
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> darkColorScheme(
            primary = SeedPrimary,
            secondary = SeedSecondary,
            tertiary = SeedTertiary,
            background = DarkBackground,
            surface = DarkSurface,
        )
        else -> lightColorScheme(
            primary = SeedPrimary,
            secondary = SeedSecondary,
            tertiary = SeedTertiary,
            background = LightBackground,
            surface = LightSurface,
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}
