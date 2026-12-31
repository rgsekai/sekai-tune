/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.theme.wrapper

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.AppWrapperPreset

/**
 * Retro 90s OS skin featuring crisp 2–3dp corners, beveled edges, monospace labels,
 * and classic desktop teal/amber accents.
 */
object RetroWrapperSkin {
    val tokens = AppWrapperThemeTokens(
        preset = AppWrapperPreset.RETRO,
        surfaces = AppWrapperSurfaceTokens(
            cardCornerRadius = 3.dp,
            tileCornerRadius = 2.dp,
            pillCornerRadius = 2.dp,
            borderWidth = 1.5.dp,
            borderAlpha = 0.72f,
            hardShadowOffset = 2.dp,
            cardElevation = 0.dp,
        ),
        icons = AppWrapperIconTokens(
            containerCornerRadius = 2.dp,
            containerAlpha = 0.22f,
            useBadgeContainer = true,
            useFilledIcons = false,
            accentOverride = Color(0xFF008080),
        ),
        typography = AppWrapperTypographyTokens(
            fontFamilyOverride = FontFamily.Monospace,
            headingLetterSpacing = 0.6.sp,
            uppercaseLabels = true,
        ),
        navbar = AppWrapperNavbarTokens(
            cornerRadius = 3.dp,
            indicatorCornerRadius = 2.dp,
            borderWidth = 1.5.dp,
        ),
    )

    val spec = AppWrapperSkinSpec(
        preset = AppWrapperPreset.RETRO,
        titleRes = R.string.wrapper_retro,
        descriptionRes = R.string.wrapper_retro_desc,
        tokens = tokens,
        previewSwatches = listOf(
            Color(0xFF008080),
            Color(0xFFC0C0C0),
            Color(0xFFFFCC00),
        ),
    )
}
