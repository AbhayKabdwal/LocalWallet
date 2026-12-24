package com.localwallet.appearance

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewModelScope
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.PalettePresets
import com.localwallet.domain.theming.ThemeRepository
import com.localwallet.ui.ComposeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import javax.inject.Inject

@Stable
@HiltViewModel
class AppearanceViewModel @Inject constructor(
    private val themeRepository: ThemeRepository,
) : ComposeViewModel<AppearanceState, AppearanceEvent>() {

    @Composable
    override fun uiState(): AppearanceState {
        val theme by themeRepository.theme.collectAsState(AppTheme.Default)
        return AppearanceState(
            theme = theme,
            // A theme that has since been retired still shows while it is in use.
            presets = PalettePresets.all
                .let { all -> if (all.any { it.id == theme.palette.id }) all else all + theme.palette }
                .toImmutableList(),
            supportsWallpaperColors = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        )
    }

    override fun onEvent(event: AppearanceEvent) {
        when (event) {
            is AppearanceEvent.SetMode -> update { it.copy(mode = event.mode) }
            is AppearanceEvent.SetEmphasis -> update { it.copy(emphasis = event.emphasis) }
            is AppearanceEvent.SetPreset -> update { it.copy(palette = event.palette) }
            is AppearanceEvent.SetWallpaperColors ->
                update { it.copy(useWallpaperColors = event.enabled) }

            AppearanceEvent.Reset -> viewModelScope.launch {
                themeRepository.set(AppTheme.Default)
            }
        }
    }

    private fun update(transform: (AppTheme) -> AppTheme) {
        viewModelScope.launch { themeRepository.update(transform) }
    }
}
