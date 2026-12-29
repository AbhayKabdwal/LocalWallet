package com.localwallet.legacy.ui.component

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView

enum class TapFeedback { Confirm, Delete }

/** A light vibration with [onClick]. Android leaves it out when touch vibration is off. */
@Composable
fun withFeedback(feedback: TapFeedback, onClick: () -> Unit): () -> Unit {
    val view = LocalView.current
    return {
        view.performHapticFeedback(
            when {
                Build.VERSION.SDK_INT < Build.VERSION_CODES.R -> HapticFeedbackConstants.VIRTUAL_KEY
                feedback == TapFeedback.Confirm -> HapticFeedbackConstants.CONFIRM
                else -> HapticFeedbackConstants.REJECT
            }
        )
        onClick()
    }
}
