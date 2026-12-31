package com.localwallet.widgets

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.localwallet.design.system.colors.PaletteResolver
import com.localwallet.design.system.colors.ResolvedColors
import com.localwallet.domain.AppStarter
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.ThemeRepository
import com.localwallet.widget.R
import com.localwallet.ui.R as UiR
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/** Widgets are drawn without the app's screens, so they fetch what they need themselves. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun themes(): ThemeRepository
    fun appStarter(): AppStarter

    companion object {
        fun of(context: Context): WidgetEntryPoint =
            EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
    }
}

/** The theme chosen in the app, in both its light and its dark version. */
class WidgetColors(theme: AppTheme) {
    private val day = PaletteResolver.resolve(theme, systemInDark = false)
    private val night = PaletteResolver.resolve(theme, systemInDark = true)

    private fun of(pick: (ResolvedColors) -> Color): ColorProvider = ColorProvider(day = pick(day), night = pick(night))

    val card = of { it.surface }
    val tile = of { it.surfaceVariant }
    val line = of { it.outline }
    val ink = of { it.onSurface }
    val muted = of { it.gray }
    val accent = of { it.primary.primary }
    val onAccent = of { it.onPrimary }
    val income = of { it.income.primary }
    val expense = of { it.expense.primary }
    val warning = of { it.warning.primary }
}

@Suppress("CompositionLocalAllowlist")
val LocalWidgetColors = staticCompositionLocalOf<WidgetColors> { error("Not inside a WidgetTheme") }

/** Repaints when the theme changes while the widget is on the screen. [initial] avoids a wrong first frame. */
@Composable
fun WidgetTheme(themes: ThemeRepository, initial: AppTheme, content: @Composable () -> Unit) {
    val theme by themes.theme.collectAsState(initial)
    CompositionLocalProvider(LocalWidgetColors provides WidgetColors(theme), content = content)
}

/** The rounded page every widget sits on. */
@Composable
fun WidgetCard(
    onClick: Action,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(R.drawable.widget_card, LocalWidgetColors.current.card)
            .clickable(onClick)
            .padding(padding),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** A rounded shape in a colour of the theme. Android before 12 can't round corners by itself. */
fun GlanceModifier.background(@DrawableRes shape: Int, color: ColorProvider): GlanceModifier =
    background(ImageProvider(shape), colorFilter = ColorFilter.tint(color))

@Composable
fun WidgetTitle(@DrawableRes icon: Int, text: String, onAdd: Action? = null, addLabel: String? = null) {
    val colors = LocalWidgetColors.current
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(icon, size = 28.dp, background = colors.tile, tint = colors.accent)
        Spacer(GlanceModifier.width(8.dp))
        WidgetText(text, GlanceModifier.defaultWeight(), size = 13.sp, color = colors.muted, weight = FontWeight.Medium, maxLines = 2)
        if (onAdd != null) {
            RoundIcon(
                icon = UiR.drawable.ic_plus,
                size = 40.dp,
                background = colors.accent,
                tint = colors.onAccent,
                label = addLabel,
                modifier = GlanceModifier.clickable(onAdd),
            )
        }
    }
}

@Composable
fun RoundIcon(
    @DrawableRes icon: Int,
    size: Dp,
    background: ColorProvider,
    tint: ColorProvider,
    modifier: GlanceModifier = GlanceModifier,
    label: String? = null,
) {
    Box(
        modifier = modifier.size(size).background(R.drawable.widget_dot, background),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = label,
            modifier = GlanceModifier.size(size * ICON_SHARE),
            colorFilter = ColorFilter.tint(tint),
        )
    }
}

@Composable
fun WidgetText(
    text: String,
    modifier: GlanceModifier = GlanceModifier,
    size: TextUnit = 14.sp,
    color: ColorProvider = LocalWidgetColors.current.ink,
    weight: FontWeight = FontWeight.Normal,
    maxLines: Int = 1,
) {
    Text(
        text = text,
        modifier = modifier,
        maxLines = maxLines,
        style = TextStyle(color = color, fontSize = size, fontWeight = weight),
    )
}

private const val ICON_SHARE = 0.62f
