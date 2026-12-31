/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.theme.wrapper

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.rgsekai.sekaitune.constants.AppWrapperPreset

/**
 * Surface geometry and border styling for a wrapper skin.
 * Future skins override only these tokens instead of branching UI components.
 */
@Immutable
data class AppWrapperSurfaceTokens(
    val cardCornerRadius: Dp = 20.dp,
    val tileCornerRadius: Dp = 16.dp,
    val pillCornerRadius: Dp = 999.dp,
    val borderWidth: Dp = 1.dp,
    val borderAlpha: Float = 0.28f,
    val hardShadowOffset: Dp = 0.dp,
    val cardElevation: Dp = 0.dp,
)

/**
 * Icon container and glyph styling for a wrapper skin.
 */
@Immutable
data class AppWrapperIconTokens(
    val containerCornerRadius: Dp = 12.dp,
    val containerAlpha: Float = 0.14f,
    val useBadgeContainer: Boolean = true,
    val useFilledIcons: Boolean = false,
    val accentOverride: Color? = null,
)

/**
 * Typography overrides for a wrapper skin.
 */
@Immutable
data class AppWrapperTypographyTokens(
    val fontFamilyOverride: FontFamily? = null,
    val headingLetterSpacing: TextUnit = 0.sp,
    val uppercaseLabels: Boolean = false,
)

/**
 * Bottom navigation bar and floating chrome styling for a wrapper skin.
 */
@Immutable
data class AppWrapperNavbarTokens(
    val cornerRadius: Dp = 28.dp,
    val indicatorCornerRadius: Dp = 999.dp,
    val borderWidth: Dp = 1.dp,
)

/**
 * Complete visual asset & token bundle for an [AppWrapperPreset].
 */
@Immutable
data class AppWrapperThemeTokens(
    val preset: AppWrapperPreset,
    val surfaces: AppWrapperSurfaceTokens = AppWrapperSurfaceTokens(),
    val icons: AppWrapperIconTokens = AppWrapperIconTokens(),
    val typography: AppWrapperTypographyTokens = AppWrapperTypographyTokens(),
    val navbar: AppWrapperNavbarTokens = AppWrapperNavbarTokens(),
)

/**
 * Self-contained skin definition: metadata + visual tokens.
 * Adding a new skin only requires creating a new `*WrapperSkin.kt` and registering it in [AppWrapperRegistry].
 */
@Immutable
data class AppWrapperSkinSpec(
    val preset: AppWrapperPreset,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val tokens: AppWrapperThemeTokens,
    val previewSwatches: List<Color>,
)

val LocalAppWrapperTokens = staticCompositionLocalOf {
    ModernWrapperSkin.tokens
}

/**
 * Draws a crisp Neobrutalist / Retro hard offset shadow behind any card or group
 * when the active wrapper defines a non-zero [AppWrapperSurfaceTokens.hardShadowOffset].
 */
fun Modifier.wrapperHardShadow(
    tokens: AppWrapperThemeTokens,
    cornerRadius: Dp = tokens.surfaces.cardCornerRadius,
    shadowColor: Color = Color.Black,
): Modifier {
    val offsetDp = tokens.surfaces.hardShadowOffset
    if (offsetDp <= 0.dp) return this
    return this.drawBehind {
        val px = offsetDp.toPx()
        val rPx = cornerRadius.toPx()
        drawRoundRect(
            color = shadowColor,
            topLeft = Offset(px, px),
            size = size,
            cornerRadius = CornerRadius(rPx, rPx),
        )
    }
}

@Composable
fun wrapperBorderColor(tokens: AppWrapperThemeTokens): Color {
    val base = MaterialTheme.colorScheme.onSurface
    return if (tokens.surfaces.hardShadowOffset > 0.dp) {
        base.copy(alpha = tokens.surfaces.borderAlpha)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = tokens.surfaces.borderAlpha)
    }
}
