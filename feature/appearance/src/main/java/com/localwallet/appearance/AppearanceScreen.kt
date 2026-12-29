@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package com.localwallet.appearance

import com.localwallet.ui.R
import androidx.compose.ui.res.stringResource
import com.localwallet.domain.theming.alwaysDark
import com.localwallet.design.system.themeArtwork
import com.localwallet.design.system.ThemeArtworkImage
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import com.localwallet.design.system.colors.TintedFill
import com.localwallet.design.system.colors.expenseFill
import com.localwallet.design.system.colors.incomeFill
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.localwallet.design.system.LocalEmphasis
import com.localwallet.design.system.LocalResolvedColors
import com.localwallet.design.system.gradientBrush
import com.localwallet.design.system.themedPreviewBackground
import com.localwallet.domain.theming.Emphasis
import com.localwallet.domain.theming.Palette
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.domain.theming.tones
import com.localwallet.navigation.navigation
import com.localwallet.navigation.screenScopedViewModel

@Composable
fun AppearanceScreenImpl(
    viewModel: AppearanceViewModel = screenScopedViewModel(),
) {
    val nav = navigation()
    AppearanceUi(
        state = viewModel.uiState(),
        onEvent = viewModel::onEvent,
        onBack = { nav.onBackPressed() },
    )
}

@Composable
internal fun AppearanceUi(
    state: AppearanceState,
    onEvent: (AppearanceEvent) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.appearance), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = 40.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            item { PreviewCard() }
            item {
                Section(stringResource(R.string.appearance_mode)) {
                    ModeSelector(state.theme.mode, onEvent)
                    if (state.theme.palette.alwaysDark && !state.theme.useWallpaperColors) {
                        Text(
                            text = stringResource(R.string.stays_dark_in_every_mode, state.theme.palette.name),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                Section(stringResource(R.string.appearance_theme)) {
                    ThemeGrid(state.presets.filter { themeArtwork(it.id) == null }, state, onEvent)
                }
            }
            item {
                Section(stringResource(R.string.appearance_picture_themes)) {
                    ThemeGrid(state.presets.filter { themeArtwork(it.id) != null }, state, onEvent)
                }
            }
            item {
                Section(stringResource(R.string.appearance_depth)) { EmphasisSelector(state.theme.emphasis, onEvent) }
            }
            if (state.supportsWallpaperColors) {
                item { WallpaperRow(state, onEvent) }
            }
            item {
                TextButton(
                    onClick = { onEvent(AppearanceEvent.Reset) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.reset_to_defaults)) }
            }
        }
    }
}

/* ----------------------------------------------------------------------- */

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        content()
    }
}

/**
 * A small home screen in the chosen theme: page, balance, the two totals and
 * the main action, so every colour a theme brings can be judged before leaving.
 */
@Composable
private fun PreviewCard() {
    val resolved = LocalResolvedColors.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = resolved.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, resolved.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .themedPreviewBackground()
                .padding(20.dp),
        ) {
            Text(
                text = stringResource(R.string.balance),
                style = MaterialTheme.typography.labelLarge,
                color = resolved.gray,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "12,480.50",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = resolved.onSurface,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PreviewTotal("Income", "2,100.00", resolved.incomeFill, Modifier.weight(1f))
                PreviewTotal("Expenses", "840.00", resolved.expenseFill, Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(
                        gradientBrush(
                            start = resolved.primary.primary,
                            end = resolved.primary.kindaLight,
                            emphasis = LocalEmphasis.current,
                        ),
                    )
                    .padding(vertical = 12.dp),
                text = stringResource(R.string.add_transaction),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = resolved.onPrimary,
            )
        }
    }
}

@Composable
private fun PreviewTotal(label: String, amount: String, fill: TintedFill, modifier: Modifier) {
    val resolved = LocalResolvedColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(fill.background)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = resolved.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = amount,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = fill.figure,
        )
    }
}

@Composable
private fun ModeSelector(mode: ThemeMode, onEvent: (AppearanceEvent) -> Unit) {
    val modes = ThemeMode.entries.toList()
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        modes.forEachIndexed { index, m ->
            SegmentedButton(
                selected = mode == m,
                onClick = { onEvent(AppearanceEvent.SetMode(m)) },
                shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                colors = cohesiveSegmentColors(),
                label = { Text(m.label(), style = MaterialTheme.typography.labelMedium) },
            )
        }
    }
}

/**
 * Keeps the selected segment tied to the active theme's primary (a soft tint,
 * not a loud fill), so the control reads as one with the rest of the screen in
 * both light and dark.
 */
@Composable
private fun cohesiveSegmentColors() = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
    activeContentColor = MaterialTheme.colorScheme.primary,
    activeBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
    inactiveContainerColor = MaterialTheme.colorScheme.surface,
    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    inactiveBorderColor = MaterialTheme.colorScheme.outline,
)

private fun ThemeMode.label(): String = when (this) {
    ThemeMode.SystemAuto -> "System"
    ThemeMode.Light -> "Light"
    ThemeMode.Dark -> "Dark"
    ThemeMode.Amoled -> "AMOLED"
}

@Composable
private fun ThemeGrid(
    presets: List<Palette>,
    state: AppearanceState,
    onEvent: (AppearanceEvent) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        presets.forEach { preset ->
            ThemeSwatch(
                palette = preset,
                selected = state.theme.palette.id == preset.id,
                onClick = { onEvent(AppearanceEvent.SetPreset(preset)) },
            )
        }
    }
}

/**
 * A circular token: the theme's picture, or its page on top and its primary /
 * income / expense below. The name goes underneath. Selected state gets an accent ring and a small corner check, so
 * the active theme is obvious without shouting.
 */
@Composable
private fun ThemeSwatch(palette: Palette, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        // The name is part of the target, not only the circle.
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) cs.primary else cs.outline,
                        shape = CircleShape,
                    ),
            ) {
                val artwork = themeArtwork(palette.id)
                val tones = palette.tones.let { if (LocalResolvedColors.current.isLight) it.light else it.dark }
                if (artwork != null) {
                    ThemeArtworkImage(artwork, Modifier.fillMaxSize())
                } else Column(Modifier.fillMaxSize().background(Color(tones.page.argb.toInt()))) {
                    Spacer(Modifier.weight(1f))
                    Row(Modifier.weight(1f)) {
                        SwatchBand(Color(palette.primary.argb.toInt()))
                        SwatchBand(Color(palette.income.argb.toInt()))
                        SwatchBand(Color(palette.expense.argb.toInt()))
                    }
                }
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(cs.surface)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(cs.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = cs.onPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = palette.name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) cs.onSurface else cs.onSurfaceVariant,
            maxLines = 2,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun RowScope.SwatchBand(color: Color) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .weight(1f)
            .background(color),
    )
}

@Composable
private fun EmphasisSelector(emphasis: Emphasis, onEvent: (AppearanceEvent) -> Unit) {
    val options = Emphasis.entries.toList()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, e ->
                SegmentedButton(
                    selected = emphasis == e,
                    onClick = { onEvent(AppearanceEvent.SetEmphasis(e)) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    colors = cohesiveSegmentColors(),
                    label = { Text(e.name, style = MaterialTheme.typography.labelMedium) },
                )
            }
        }
        Text(
            text = emphasis.describe(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Emphasis.describe(): String = when (this) {
    Emphasis.Flat -> stringResource(R.string.emphasis_flat)
    Emphasis.Subtle -> stringResource(R.string.emphasis_subtle)
    Emphasis.Vivid -> stringResource(R.string.emphasis_vivid)
}

@Composable
private fun WallpaperRow(state: AppearanceState, onEvent: (AppearanceEvent) -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.material_you),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.use_your_wallpapers_colours_for_pages),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.size(16.dp))
            Switch(
                checked = state.theme.useWallpaperColors,
                onCheckedChange = { onEvent(AppearanceEvent.SetWallpaperColors(it)) },
            )
        }
    }
}
