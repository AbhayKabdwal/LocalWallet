package com.localwallet.legacy.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

private const val ShortScreenDp = 480

/** A phone held sideways: too low for the keypads and sheets made for a tall screen. */
@Composable
fun isShortScreen(): Boolean = LocalConfiguration.current.screenHeightDp < ShortScreenDp
