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
 * Nothing-inspired skin featuring stark monochrome surfaces, hairline borders,
 * monospace/dot-matrix typography, and signature Nothing Red (#D71921) accents.
 */
object NothingWrapperSkin {
    val tokens = AppWrapperThemeTokens(
        preset = AppWrapperPreset.NOTHING,
        surfaces = AppWrapperSurfaceTokens(
            cardCornerRadius = 18.dp,
            tileCornerRadius = 14.dp,
            pillCornerRadius = 999.dp,
            borderWidth = 1.dp,
            borderAlpha = 0.22f,
            hardShadowOffset = 0.dp,
            cardElevation = 0.dp,
        ),
        icons = AppWrapperIconTokens(
            containerCornerRadius = 999.dp,
            containerAlpha = 0.16f,
            useBadgeContainer = true,
            useFilledIcons = false,
            accentOverride = Color(0xFFD71921),
        ),
        typography = AppWrapperTypographyTokens(
            fontFamilyOverride = FontFamily.Monospace,
            headingLetterSpacing = 1.2.sp,
            uppercaseLabels = true,
        ),
        navbar = AppWrapperNavbarTokens(
            cornerRadius = 28.dp,
            indicatorCornerRadius = 999.dp,
            borderWidth = 1.dp,
        ),
    )

    val spec = AppWrapperSkinSpec(
        preset = AppWrapperPreset.NOTHING,
        titleRes = R.string.wrapper_nothing,
        descriptionRes = R.string.wrapper_nothing_desc,
        tokens = tokens,
        previewSwatches = listOf(
            Color(0xFFD71921),
            Color(0xFF111114),
            Color(0xFFF5F5F7),
        ),
    )
}
