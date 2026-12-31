/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.theme.wrapper

import moe.rgsekai.sekaitune.constants.AppWrapperPreset

/**
 * Central registry for all wrapper skins.
 * Each skin lives in its own file and is registered here to avoid cross-skin clashes.
 */
object AppWrapperRegistry {
    val all: List<AppWrapperSkinSpec> = listOf(
        ModernWrapperSkin.spec,
        BentoWrapperSkin.spec,
        PixelWrapperSkin.spec,
        RetroWrapperSkin.spec,
        NothingWrapperSkin.spec,
    )

    fun specFor(preset: AppWrapperPreset): AppWrapperSkinSpec =
        all.firstOrNull { it.preset == preset } ?: ModernWrapperSkin.spec

    fun tokensFor(preset: AppWrapperPreset): AppWrapperThemeTokens =
        specFor(preset).tokens
}
