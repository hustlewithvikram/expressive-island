package com.vikram.expressiveisland.ui.theme

import androidx.annotation.StringRes
import com.vikram.expressiveisland.R
import com.vikram.expressiveisland.ui.theme.AppTheme.SYSTEM

/** The user's chosen colour scheme. [SYSTEM] follows the device's light/dark setting. */
enum class AppTheme(@param:StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark),
}

/**
 * Coordinated primary/secondary accent pairs. SYSTEM keeps Material You wallpaper colours.
 * Dark variants intentionally use deeper tones while light variants stay brighter.
 */
enum class ThemeColorPreset(
    val label: String,
    val lightPrimary: Long?,
    val lightSecondary: Long?,
    val darkPrimary: Long?,
    val darkSecondary: Long?,
) {
    SYSTEM("System", null, null, null, null),
    OCEAN("Ocean", 0xFF4776D0, 0xFF7860B5, 0xFF244B91, 0xFF513C83),
    VIOLET("Violet", 0xFF7954C8, 0xFFB05A9B, 0xFF4D2E88, 0xFF783B69),
    ROSE("Rose", 0xFFD45F83, 0xFFB66A9B, 0xFF8C3153, 0xFF713D70),
    FOREST("Forest", 0xFF39856A, 0xFF718B45, 0xFF205B46, 0xFF4B612B),
    SUNSET("Sunset", 0xFFD56B45, 0xFFB84F70, 0xFF8D3D27, 0xFF762D49),
    AMBER("Amber", 0xFFB77A20, 0xFF8D6A3F, 0xFF785016, 0xFF60451F),
    CYAN("Cyan", 0xFF25859A, 0xFF4D78B8, 0xFF145969, 0xFF304F82),
}
