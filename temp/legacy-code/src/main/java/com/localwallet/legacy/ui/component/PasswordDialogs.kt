package com.localwallet.legacy.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.localwallet.data.backup.PasswordProtectedFile
import com.localwallet.ui.R

/** Asks for a new password before saving a file. A null password means "save it as is". */
@Composable
fun ProtectFileDialog(
    title: String,
    onDismiss: () -> Unit,
    onSave: (password: String?) -> Unit,
) {
    // Not rememberSaveable: a password must not end up in saved state on disk.
    var password by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            ProtectFileForm(
                password = password,
                repeated = repeated,
                onPasswordChange = { password = it },
                onRepeatedChange = { repeated = it },
            )
        },
        confirmButton = {
            TextButton(
                enabled = password.length >= PasswordProtectedFile.MIN_PASSWORD_LENGTH &&
                    password == repeated,
                onClick = { onSave(password) },
            ) { Text(stringResource(R.string.save_with_password)) }
        },
        dismissButton = {
            TextButton(onClick = { onSave(null) }) {
                Text(stringResource(R.string.save_without_password))
            }
        },
    )
}

/** Asks for a new password that something will be encrypted with from now on. */
@Composable
fun NewPasswordDialog(
    title: String,
    description: String,
    confirm: String,
    onDismiss: () -> Unit,
    onSave: (password: String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            ProtectFileForm(
                password = password,
                repeated = repeated,
                onPasswordChange = { password = it },
                onRepeatedChange = { repeated = it },
                description = description,
            )
        },
        confirmButton = {
            TextButton(
                enabled = password.length >= PasswordProtectedFile.MIN_PASSWORD_LENGTH &&
                    password == repeated,
                onClick = { onSave(password) },
            ) { Text(confirm) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
fun ProtectFileForm(
    password: String,
    repeated: String,
    onPasswordChange: (String) -> Unit,
    onRepeatedChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    description: String = stringResource(R.string.protect_file_description),
) {
    var visible by remember { mutableStateOf(false) }
    val tooShort = password.isNotEmpty() &&
        password.length < PasswordProtectedFile.MIN_PASSWORD_LENGTH
    val different = repeated.isNotEmpty() && !password.startsWith(repeated)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(description)
        PasswordField(
            value = password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.password),
            visible = visible,
            error = if (tooShort) {
                stringResource(
                    R.string.password_too_short,
                    PasswordProtectedFile.MIN_PASSWORD_LENGTH,
                )
            } else {
                null
            },
            imeAction = ImeAction.Next,
        )
        PasswordField(
            value = repeated,
            onValueChange = onRepeatedChange,
            label = stringResource(R.string.repeat_password),
            visible = visible,
            error = if (different) stringResource(R.string.passwords_differ) else null,
        )
        ShowPassword(visible = visible, onChange = { visible = it })
    }
}

/** Asks for the password of an existing protected file. */
@Composable
fun UnlockFileDialog(
    wrongPassword: Boolean,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (password: String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val submit = { if (password.isNotEmpty() && !busy) onSubmit(password) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.file_is_protected)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PasswordField(
                    modifier = Modifier.focusRequester(focus),
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(R.string.password),
                    visible = visible,
                    error = if (wrongPassword && !busy) {
                        stringResource(R.string.wrong_password)
                    } else {
                        null
                    },
                    onDone = submit,
                )
                ShowPassword(visible = visible, onChange = { visible = it })
                LaunchedEffect(Unit) { focus.requestFocus() }
            }
        },
        confirmButton = {
            TextButton(enabled = password.isNotEmpty() && !busy, onClick = submit) {
                Text(stringResource(if (busy) R.string.opening_file else R.string.open_file))
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Suppress("LongParameterList")
@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    error: String?,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Done,
    onDone: (() -> Unit)? = null,
) {
    OutlinedTextField(
        modifier = modifier.fillMaxWidth(),
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        visualTransformation = if (visible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        // The password type also keeps keyboards from learning it.
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction,
        ),
        keyboardActions = onDone?.let { KeyboardActions(onDone = { it() }) } ?: KeyboardActions.Default,
    )
}

@Composable
private fun ShowPassword(visible: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = visible, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = visible, onCheckedChange = null)
        Text(
            modifier = Modifier.weight(1f),
            text = "  " + stringResource(R.string.show_password),
        )
    }
}
