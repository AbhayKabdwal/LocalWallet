package com.localwallet.appearance

import androidx.compose.runtime.Immutable
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.Emphasis
import com.localwallet.domain.theming.Palette
import com.localwallet.domain.theming.ThemeMode
import kotlinx.collections.immutable.ImmutableList

@Immutable
data class AppearanceState(
    val theme: AppTheme,
    val presets: ImmutableList<Palette>,
    val supportsWallpaperColors: Boolean,
)

sealed interface AppearanceEvent {
    data class SetMode(val mode: ThemeMode) : AppearanceEvent
    data class SetEmphasis(val emphasis: Emphasis) : AppearanceEvent
    data class SetPreset(val palette: Palette) : AppearanceEvent
    data class SetWallpaperColors(val enabled: Boolean) : AppearanceEvent
    data object Reset : AppearanceEvent
}
