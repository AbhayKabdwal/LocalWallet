package com.localwallet.design.l2_components

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.InputType
import android.util.Log
import android.util.TypedValue
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.widget.addTextChangedListener
import com.localwallet.design.l0_system.*
import com.localwallet.design.utils.*
import kotlin.math.roundToInt

/**
 * Limitations:
 * - font cannot be set
 * - handles color must be set Theme XML `accentColor`
 */
@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Suppress("ParameterNaming")
@Composable
fun InputField(
    modifier: Modifier = Modifier,
    initialText: String = "",
    hint: String = "",
    textStyle: TextStyle = UI.typo.b1.style(
        color = UI.colors.pureInverse,
        textAlign = TextAlign.Start
    ),
    hintStyle: TextStyle = UI.typo.b1.style(
        color = Color.Gray,
        textAlign = TextAlign.Start
    ),
    inputType: WalletInputType = WalletInputType.SHORT_TEXT,
    imeAction: WalletImeAction = WalletImeAction.DONE,
    onImeActionListener: ((EditText) -> Unit)? = null,
    cursorColor: Color = UI.colors.pureInverse,
    highlightColor: Color = if (UI.colors.isLight) Purple1Light else Purple1Dark,
    focus: InputFieldFocus? = null,
    onTextChanged: (String) -> Unit
) {
    AndroidView(
        modifier = modifier,
        factory = {
            EditText(it).apply {
                setText(initialText)
                backgroundTintList = ColorStateList.valueOf(Transparent.toArgb())
                setPadding(0, 0, 0, 0)
                setHint(hint)

                setupInputType(
                    inputType = inputType,
                    imeAction = imeAction,
                    onImeActionListener = onImeActionListener
                )

                dynamicStyle(
                    cursorColor = cursorColor,
                    highlightColor = highlightColor,

                    textStyle = textStyle,
                    hintStyle = hintStyle,
                )

                addTextChangedListener { editable ->
                    editable?.toString()?.let { text ->
                        onTextChanged(text)
                    }
                }

                selectTextEnd()
            }
        },
        update = {
            it.dynamicStyle(
                cursorColor = cursorColor,
                highlightColor = highlightColor,

                textStyle = textStyle,
                hintStyle = hintStyle,
            )

            when (inputType) {
                WalletInputType.PASSWORD, WalletInputType.PASSWORD_NUMBER,
                WalletInputType.PASSWORD_VISIBLE, WalletInputType.PASSWORD_NUMBER_VISIBLE -> {
                    it.setupInputType(
                        inputType = inputType,
                        imeAction = imeAction,
                        onImeActionListener = onImeActionListener
                    )
                }
                else -> {
                    // do nothing, no need to set input type
                }
            }

            // Log focus.triggerRecomposition so recomposition can be triggered
            Log.d("walletInputField", "Triggering recomposition: ${focus?.triggerRecomposition}")
            if (focus?.consumeFocus() == true) {
                it.requestFocus()
                it.selectTextEnd()
                postDelayed(100) {
                    // ensure that the EditText is initialized
                    it.showKeyboard()
                }
            }
        }
    )
}

private fun EditText.dynamicStyle(
    highlightColor: Color,
    cursorColor: Color,

    textStyle: TextStyle,
    hintStyle: TextStyle,
) {
    val originalSelection = this.selectionEnd

    this.highlightColor = highlightColor.toArgb()
    setCursorColor(cursorColor)

    setTextSize(TypedValue.COMPLEX_UNIT_SP, textStyle.fontSize.value)
    setTextColor(textStyle.color.toArgb())
    textAlignment = when (textStyle.textAlign) {
        TextAlign.Start -> EditText.TEXT_ALIGNMENT_VIEW_START
        TextAlign.Center -> EditText.TEXT_ALIGNMENT_CENTER
        TextAlign.End -> EditText.TEXT_ALIGNMENT_VIEW_END
        else -> EditText.TEXT_ALIGNMENT_VIEW_START
    }

    // hint text size cannot be set to EditText
    setHintTextColor(hintStyle.color.toArgb())
    // hint text alignment cannot be set to EditText

    // restore original selection
    setSelection(originalSelection)
}

fun EditText.setupInputType(
    inputType: WalletInputType,
    imeAction: WalletImeAction,
    onImeActionListener: ((EditText) -> Unit)?
) {
    this.inputType = when (inputType) {
        WalletInputType.SHORT_TEXT -> {
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_AUTO_COMPLETE
        }
        WalletInputType.LONG_TEXT -> {
            InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_AUTO_COMPLETE
        }
        WalletInputType.NAMES -> {
            InputType.TYPE_TEXT_VARIATION_PERSON_NAME or InputType.TYPE_TEXT_FLAG_AUTO_COMPLETE
        }
        WalletInputType.EMAIL -> {
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS or InputType.TYPE_TEXT_FLAG_AUTO_COMPLETE
        }
        WalletInputType.PHONE -> {
            InputType.TYPE_CLASS_PHONE or InputType.TYPE_TEXT_FLAG_AUTO_COMPLETE
        }
        WalletInputType.NUMBER -> {
            InputType.TYPE_CLASS_NUMBER
        }
        WalletInputType.PASSWORD -> {
            InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        WalletInputType.PASSWORD_NUMBER -> {
            InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        WalletInputType.PASSWORD_VISIBLE -> {
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        }
        WalletInputType.PASSWORD_NUMBER_VISIBLE -> {
            InputType.TYPE_CLASS_NUMBER
        }
    }

    if (inputType != WalletInputType.LONG_TEXT) {
        // Make sure we don't break the default new line action
        imeOptions = when (imeAction) {
            WalletImeAction.DONE -> EditorInfo.IME_ACTION_DONE
            WalletImeAction.NEXT -> EditorInfo.IME_ACTION_NEXT
        }

        setOnEditorActionListener { _, _, _ ->
            if (onImeActionListener != null) {
                onImeActionListener(this)
            } else {
                this.hideKeyboard()
            }
            true
        }
    }
    when (inputType) {
        WalletInputType.LONG_TEXT -> {
            isSingleLine = false
            imeOptions = EditorInfo.IME_FLAG_NO_ENTER_ACTION
        }
        else -> {
            // do nothing
        }
    }
}

@Deprecated("Old design system. Use `:wallet-design` and Material3")
fun EditText.selectTextEnd() {
    setSelection(text.length)
}

@Deprecated("Old design system. Use `:wallet-design` and Material3")
enum class WalletInputType {
    SHORT_TEXT,
    LONG_TEXT,
    NAMES,
    EMAIL,
    PHONE,
    NUMBER,
    PASSWORD,
    PASSWORD_NUMBER,
    PASSWORD_VISIBLE,
    PASSWORD_NUMBER_VISIBLE
}

@Deprecated("Old design system. Use `:wallet-design` and Material3")
enum class WalletImeAction {
    DONE,
    NEXT
}

@Deprecated("Old design system. Use `:wallet-design` and Material3")
class InputFieldFocus {
    var requestFocus: Boolean by mutableStateOf(false)
        private set
    var triggerRecomposition: Int by mutableIntStateOf(0)
        private set

    fun consumeFocus(): Boolean {
        val shouldFocus = requestFocus
        requestFocus = false
        return shouldFocus
    }

    fun requestFocus() {
        this.requestFocus = true
        triggerRecomposition++
    }
}

fun EditText.setCursorColor(color: Color) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        textCursorDrawable = cursorDrawable(
            context = context,
            widthDp = 2.5f,
            color = color
        )
        // TODO: Fix bug where cursor color isn't updated after theme switch
    }
}

private fun cursorDrawable(
    context: Context,
    widthDp: Float = 3f,
    color: Color
): GradientDrawable {
    return GradientDrawable().apply {
//            <size android:width="3dp" />
//            <solid android:color="#FFFFFF"  />
        setSize(widthDp.dpToPx(context).roundToInt(), 16.dpToPx(context))
        setColor(color.toArgb())
    }
}

@Preview
@Composable
private fun Preview() {
    WalletComponentPreview {
        InputField(
            initialText = "Test"
        ) {
        }
    }
}
