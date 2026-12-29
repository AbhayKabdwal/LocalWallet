package com.localwallet.design.api

import com.localwallet.design.l0_system.UI
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import android.annotation.SuppressLint
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.localwallet.base.time.TimeConverter
import com.localwallet.base.time.TimeProvider
import com.localwallet.design.WalletContext
import com.localwallet.design.l0_system.WalletTheme
import com.localwallet.domain.theming.AppTheme
import com.localwallet.ui.time.TimeFormatter

val LocalWalletContext = compositionLocalOf<WalletContext> { error("No LocalWalletContext") }

@Suppress("CompositionLocalAllowlist")
@Deprecated("Used only for time migration to Instant. Never use it in new code!")
val LocalTimeConverter = compositionLocalOf<TimeConverter> { error("No LocalTimeConverter") }

@Suppress("CompositionLocalAllowlist")
@Deprecated("Used only for time migration to Instant. Never use it in new code!")
val LocalTimeProvider = compositionLocalOf<TimeProvider> { error("No LocalTimeProvider") }

@Suppress("CompositionLocalAllowlist")
@Deprecated("Used only for time migration to Instant. Never use it in new code!")
val LocalTimeFormatter = compositionLocalOf<TimeFormatter> { error("No LocalTimeFormatter") }

@SuppressLint("ComposeModifierMissing")
@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun WalletUI(
    timeConverter: TimeConverter,
    timeProvider: TimeProvider,
    timeFormatter: TimeFormatter,
    design: WalletDesign,
    appTheme: AppTheme = AppTheme.Default,
    includeSurface: Boolean = true,
    content: @Composable BoxWithConstraintsScope.() -> Unit
) {
    val walletContext = design.context()

    CompositionLocalProvider(
        LocalWalletContext provides walletContext,
        LocalTimeConverter provides timeConverter,
        LocalTimeProvider provides timeProvider,
        LocalTimeFormatter provides timeFormatter,
    ) {
        WalletTheme(
            appTheme = appTheme,
            design = design
        ) {
            WrapWithSurface(includeSurface = includeSurface) {
                CenteredColumn {
                    walletContext.screenWidth = with(LocalDensity.current) {
                        maxWidth.roundToPx()
                    }
                    walletContext.screenHeight = with(LocalDensity.current) {
                        maxHeight.roundToPx()
                    }

                    content()
                }
            }
        }
    }
}

/** Lines and buttons stretched over a tablet or a sideways phone are hard to use. */
private val MaxContentWidth = 640.dp

@Composable
private fun CenteredColumn(content: @Composable BoxWithConstraintsScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(UI.colors.pure),
        contentAlignment = Alignment.TopCenter,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
                .clipToBounds(),
            content = content,
        )
    }
}

@Composable
private fun WrapWithSurface(
    includeSurface: Boolean,
    content: @Composable () -> Unit,
) {
    if (includeSurface) {
        Surface {
            content()
        }
    } else {
        content()
    }
}

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun walletContext(): WalletContext {
    return LocalWalletContext.current
}
