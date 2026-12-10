package app.hikari.presentation.reader

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import app.hikari.i18n.MR
import app.hikari.presentation.core.i18n.stringResource

internal fun parsePageJumpIndex(input: String, totalPages: Int): Int? {
    if (totalPages <= 0) return null
    val page = input.trim().toIntOrNull() ?: return null
    if (page !in 1..totalPages) return null
    return page - 1
}

@Composable
fun ReaderGoToPageDialog(
    currentPage: Int,
    totalPages: Int,
    onDismissRequest: () -> Unit,
    onConfirm: (pageIndex: Int) -> Unit,
) {
    val initialText = currentPage.coerceIn(1, totalPages.coerceAtLeast(1)).toString()
    var textValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = initialText,
                selection = TextRange(0, initialText.length),
            ),
        )
    }
    val focusRequester = remember { FocusRequester() }
    val parsedIndex = parsePageJumpIndex(textValue.text, totalPages)
    val isError = textValue.text.isNotEmpty() && parsedIndex == null

    val submit: () -> Unit = {
        if (parsedIndex != null) {
            onConfirm(parsedIndex)
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(text = stringResource(MR.strings.action_go_to_page))
        },
        text = {
            OutlinedTextField(
                value = textValue,
                onValueChange = { updated ->
                    if (updated.text.all { it.isDigit() }) {
                        textValue = updated
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                label = { Text(text = stringResource(MR.strings.reader_go_to_page_label)) },
                placeholder = { Text(text = stringResource(MR.strings.reader_go_to_page_range, totalPages)) },
                supportingText = if (isError) {
                    { Text(text = stringResource(MR.strings.reader_go_to_page_error, totalPages)) }
                } else {
                    null
                },
                isError = isError,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(
                    onGo = { submit() },
                ),
            )
        },
        confirmButton = {
            TextButton(
                onClick = submit,
                enabled = parsedIndex != null,
            ) {
                Text(text = stringResource(MR.strings.action_go))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
    )

    LaunchedEffect(focusRequester) {
        focusRequester.requestFocus()
    }
}
