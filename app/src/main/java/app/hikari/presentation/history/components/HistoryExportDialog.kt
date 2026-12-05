package app.hikari.presentation.history.components

import androidx.compose.runtime.Composable
import app.hikari.i18n.MR
import app.hikari.presentation.components.ExportFormatChoice
import app.hikari.presentation.components.ExportFormatDialog

enum class HistoryExportFormat {
    CSV,
    JSON,
}

@Composable
fun HistoryExportDialog(
    onDismissRequest: () -> Unit,
    onExport: (HistoryExportFormat) -> Unit,
) {
    ExportFormatDialog(
        titleRes = MR.strings.export_history_dialog_title,
        confirmLabelRes = MR.strings.action_export_history,
        choices = listOf(
            ExportFormatChoice(
                value = HistoryExportFormat.CSV,
                labelRes = MR.strings.export_history_as_csv,
            ),
            ExportFormatChoice(
                value = HistoryExportFormat.JSON,
                labelRes = MR.strings.export_history_as_json,
            ),
        ),
        defaultChoice = HistoryExportFormat.CSV,
        keyOf = { it.name },
        onDismissRequest = onDismissRequest,
        onExport = onExport,
    )
}
