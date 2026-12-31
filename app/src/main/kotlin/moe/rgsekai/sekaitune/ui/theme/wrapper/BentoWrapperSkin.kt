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
 * Bento (Neobrutalism) skin inspired by bold ink outlines, hard offset shadows,
 * and vibrant pop-pastel accents.
 */
object BentoWrapperSkin {
    val tokens = AppWrapperThemeTokens(
        preset = AppWrapperPreset.BENTO,
        surfaces = AppWrapperSurfaceTokens(
            cardCornerRadius = 14.dp,
            tileCornerRadius = 12.dp,
            pillCornerRadius = 999.dp,
            borderWidth = 2.dp,
            borderAlpha = 0.88f,
            hardShadowOffset = 3.5.dp,
            cardElevation = 0.dp,
        ),
        icons = AppWrapperIconTokens(
            containerCornerRadius = 10.dp,
            containerAlpha = 0.24f,
            useBadgeContainer = true,
            useFilledIcons = true,
            accentOverride = Color(0xFFFFC700),
        ),
        typography = AppWrapperTypographyTokens(
            fontFamilyOverride = null,
            headingLetterSpacing = (-0.2).sp,
            uppercaseLabels = false,
        ),
        navbar = AppWrapperNavbarTokens(
            cornerRadius = 16.dp,
            indicatorCornerRadius = 10.dp,
            borderWidth = 2.dp,
        ),
    )

    val spec = AppWrapperSkinSpec(
        preset = AppWrapperPreset.BENTO,
        titleRes = R.string.wrapper_bento,
        descriptionRes = R.string.wrapper_bento_desc,
        tokens = tokens,
        previewSwatches = listOf(
            Color(0xFFFFD447),
            Color(0xFFA7E8BD),
            Color(0xFFD8B4FE),
        ),
    )
}
