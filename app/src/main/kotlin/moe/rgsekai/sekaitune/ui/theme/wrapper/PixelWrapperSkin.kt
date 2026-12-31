/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.theme.wrapper

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.AppWrapperPreset

/**
 * Pixel skin inspired by Material You expressive tonal pill badges and soft rounded geometry.
 */
object PixelWrapperSkin {
    val tokens = AppWrapperThemeTokens(
        preset = AppWrapperPreset.PIXEL,
        surfaces = AppWrapperSurfaceTokens(
            cardCornerRadius = 24.dp,
            tileCornerRadius = 20.dp,
            pillCornerRadius = 999.dp,
            borderWidth = 0.5.dp,
            borderAlpha = 0.18f,
            hardShadowOffset = 0.dp,
            cardElevation = 1.dp,
        ),
        icons = AppWrapperIconTokens(
            containerCornerRadius = 16.dp,
            containerAlpha = 0.18f,
            useBadgeContainer = true,
            useFilledIcons = true,
            accentOverride = Color(0xFF4285F4),
        ),
        typography = AppWrapperTypographyTokens(
            fontFamilyOverride = null,
            headingLetterSpacing = 0.sp,
            uppercaseLabels = false,
        ),
        navbar = AppWrapperNavbarTokens(
            cornerRadius = 32.dp,
            indicatorCornerRadius = 999.dp,
            borderWidth = 0.5.dp,
        ),
    )

    val spec = AppWrapperSkinSpec(
        preset = AppWrapperPreset.PIXEL,
        titleRes = R.string.wrapper_pixel,
        descriptionRes = R.string.wrapper_pixel_desc,
        tokens = tokens,
        previewSwatches = listOf(
            Color(0xFF4285F4),
            Color(0xFFD3E3FD),
            Color(0xFFC4EED0),
        ),
    )
}
