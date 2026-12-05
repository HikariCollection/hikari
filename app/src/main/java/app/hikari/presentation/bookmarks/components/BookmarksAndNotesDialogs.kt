package app.hikari.presentation.bookmarks.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.hikari.i18n.MR
import app.hikari.presentation.components.ExportFormatChoice
import app.hikari.presentation.components.ExportFormatDialog
import app.hikari.presentation.core.components.LabeledCheckbox
import app.hikari.presentation.core.i18n.stringResource

enum class BookmarksExportFormat {
    MARKDOWN,
    JSON,
}

@Composable
fun BookmarksExportDialog(
    onDismissRequest: () -> Unit,
    onExport: (BookmarksExportFormat) -> Unit,
) {
    ExportFormatDialog(
        titleRes = MR.strings.export_bookmarks_dialog_title,
        confirmLabelRes = MR.strings.export,
        choices = listOf(
            ExportFormatChoice(
                value = BookmarksExportFormat.MARKDOWN,
                labelRes = MR.strings.export_bookmarks_as_markdown,
            ),
            ExportFormatChoice(
                value = BookmarksExportFormat.JSON,
                labelRes = MR.strings.export_history_as_json,
            ),
        ),
        defaultChoice = BookmarksExportFormat.MARKDOWN,
        keyOf = { it.name },
        onDismissRequest = onDismissRequest,
        onExport = onExport,
    )
}

@Composable
fun UnbookmarkConfirmDialog(
    onDismissRequest: () -> Unit,
    onConfirm: (clearNotes: Boolean) -> Unit,
) {
    var clearNotes by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(text = stringResource(MR.strings.unbookmark_confirm_title))
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LabeledCheckbox(
                    label = stringResource(MR.strings.unbookmark_clear_notes_option),
                    checked = clearNotes,
                    onCheckedChange = { clearNotes = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(clearNotes)
                    onDismissRequest()
                },
            ) {
                Text(text = stringResource(MR.strings.action_remove_bookmark))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
    )
}
