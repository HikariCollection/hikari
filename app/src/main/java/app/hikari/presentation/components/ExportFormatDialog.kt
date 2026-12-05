package app.hikari.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.hikari.i18n.MR
import app.hikari.i18n.StringResource
import app.hikari.presentation.core.i18n.stringResource

data class ExportFormatChoice<T>(
    val value: T,
    val labelRes: StringResource,
)

@Composable
fun <T> ExportFormatDialog(
    titleRes: StringResource,
    confirmLabelRes: StringResource,
    choices: List<ExportFormatChoice<T>>,
    defaultChoice: T,
    keyOf: (T) -> String,
    onDismissRequest: () -> Unit,
    onExport: (T) -> Unit,
) {
    var selectedKey by rememberSaveable { mutableStateOf(keyOf(defaultChoice)) }
    val selectedChoice = choices.firstOrNull { keyOf(it.value) == selectedKey } ?: choices.first()

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(text = stringResource(titleRes))
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                choices.forEach { choice ->
                    val choiceKey = keyOf(choice.value)
                    ExportFormatOption(
                        title = stringResource(choice.labelRes),
                        selected = choiceKey == keyOf(selectedChoice.value),
                        onClick = { selectedKey = choiceKey },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onExport(selectedChoice.value)
                    onDismissRequest()
                },
            ) {
                Text(text = stringResource(confirmLabelRes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
    )
}

@Composable
private fun ExportFormatOption(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
