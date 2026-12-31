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
 * Default "Modern" Sekai Tune skin.
 * Holds the baseline geometry, icon badge, typography, and navbar tokens so
 * additional skins can be layered cleanly without modifying existing assets.
 */
object ModernWrapperSkin {
    val tokens = AppWrapperThemeTokens(
        preset = AppWrapperPreset.MODERN,
        surfaces = AppWrapperSurfaceTokens(
            cardCornerRadius = 20.dp,
            tileCornerRadius = 16.dp,
            pillCornerRadius = 999.dp,
            borderWidth = 1.dp,
            borderAlpha = 0.28f,
            hardShadowOffset = 0.dp,
            cardElevation = 0.dp,
        ),
        icons = AppWrapperIconTokens(
            containerCornerRadius = 12.dp,
            containerAlpha = 0.14f,
            useBadgeContainer = true,
            useFilledIcons = false,
            accentOverride = null,
        ),
        typography = AppWrapperTypographyTokens(
            fontFamilyOverride = null,
            headingLetterSpacing = 0.sp,
            uppercaseLabels = false,
        ),
        navbar = AppWrapperNavbarTokens(
            cornerRadius = 28.dp,
            indicatorCornerRadius = 999.dp,
            borderWidth = 1.dp,
        ),
    )

    val spec = AppWrapperSkinSpec(
        preset = AppWrapperPreset.MODERN,
        titleRes = R.string.wrapper_modern,
        descriptionRes = R.string.wrapper_modern_desc,
        tokens = tokens,
        previewSwatches = listOf(
            Color(0xFF4285F4),
            Color(0xFF1F2430),
            Color(0xFFF7F7FA),
        ),
    )
}
