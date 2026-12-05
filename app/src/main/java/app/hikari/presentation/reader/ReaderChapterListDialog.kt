package app.hikari.presentation.reader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.hikari.domain.chapter.model.bookmarkNote
import app.hikari.i18n.MR
import app.hikari.icons.materialsymbols.MaterialSymbols
import app.hikari.icons.materialsymbols.automirroredrounded.Sort
import app.hikari.icons.materialsymbols.rounded.Bookmark
import app.hikari.icons.materialsymbols.rounded.EditNote
import app.hikari.icons.materialsymbols.roundedfilled.Bookmark
import app.hikari.presentation.components.AdaptiveSheet
import app.hikari.presentation.components.DropdownMenu
import app.hikari.presentation.components.RadioMenuItem
import app.hikari.presentation.components.relativeDateText
import app.hikari.presentation.core.components.material.padding
import app.hikari.presentation.core.i18n.stringResource
import app.hikari.presentation.core.util.selectedBackground
import app.hikari.presentation.manga.components.ChapterBookmarkNoteDialog
import app.hikari.presentation.manga.components.ChapterDownloadedIcon
import app.hikari.presentation.manga.components.ChapterHeader
import app.hikari.presentation.manga.components.ChapterListRow
import app.hikari.presentation.util.formatChapterNumber
import app.hikari.ui.reader.model.ReaderChapterListFilter
import app.hikari.ui.reader.model.ReaderChapterListItem
import app.hikari.ui.reader.model.filterAndSortReaderChapters

@Composable
internal fun ReaderChapterListDialog(
    chapters: List<ReaderChapterListItem>?,
    showChapterNumber: Boolean,
    isJumping: Boolean,
    onDismissRequest: () -> Unit,
    onToggleBookmark: (Long) -> Unit,
    onEditBookmarkNote: (Long, String?) -> Unit,
    onChapterSelected: (Long) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    var filter by rememberSaveable { mutableStateOf(ReaderChapterListFilter.ALL) }
    var showSkipped by rememberSaveable { mutableStateOf(false) }
    var descending by rememberSaveable { mutableStateOf(false) }
    var positioned by rememberSaveable { mutableStateOf(false) }
    var editingNoteChapterId by rememberSaveable { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()
    val editingNoteChapter = remember(chapters, editingNoteChapterId) {
        chapters?.firstOrNull { it.chapter.id == editingNoteChapterId }?.chapter
    }
    val visibleChapters = remember(chapters, query, filter, showSkipped, descending) {
        filterAndSortReaderChapters(chapters.orEmpty(), query.orEmpty(), filter, showSkipped, descending)
    }
    val hasSkipped = remember(chapters) { chapters.orEmpty().any { it.isSkippedByReader && !it.isCurrent } }
    LaunchedEffect(visibleChapters) {
        if (!positioned && chapters != null) {
            val index = visibleChapters.indexOfFirst { it.isCurrent }
            if (index >= 0) listState.scrollToItem(index)
            positioned = true
        }
    }

    AdaptiveSheet(onDismissRequest = onDismissRequest, enableImplicitDismiss = !isJumping) {
        BackHandler(enabled = query != null && !isJumping) { query = null }
        BoxWithConstraints {
            Column(Modifier.heightIn(max = maxHeight * 0.75f)) {
                ChapterHeader(
                    enabled = !isJumping,
                    chapterCount = visibleChapters.size.takeIf { chapters != null },
                    missingChapterCount = 0,
                    onClick = null,
                    searchQuery = query,
                    onSearchQueryChange = { query = it },
                ) {
                    if (query == null) {
                        ChapterListSortMenu(
                            descending = descending,
                            enabled = !isJumping,
                            onChange = { descending = it },
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = MaterialTheme.padding.small),
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                ) {
                    for (option in ReaderChapterListFilter.entries) {
                        val label = when (option) {
                            ReaderChapterListFilter.ALL -> MR.strings.all
                            ReaderChapterListFilter.UNREAD -> MR.strings.action_filter_unread
                            ReaderChapterListFilter.BOOKMARKED -> MR.strings.action_filter_bookmarked
                        }
                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option },
                            label = { Text(stringResource(label)) },
                            enabled = !isJumping,
                        )
                    }
                    if (hasSkipped) {
                        FilterChip(
                            selected = showSkipped,
                            onClick = { showSkipped = !showSkipped },
                            label = { Text(stringResource(MR.strings.reader_chapter_list_show_skipped)) },
                            enabled = !isJumping,
                        )
                    }
                }

                if (isJumping) LinearProgressIndicator(Modifier.fillMaxWidth()) else HorizontalDivider()

                when {
                    chapters == null -> Box(
                        Modifier.fillMaxWidth().padding(MaterialTheme.padding.large),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                    visibleChapters.isEmpty() -> Box(
                        Modifier.fillMaxWidth().padding(MaterialTheme.padding.large),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(MR.strings.no_results_found), style = MaterialTheme.typography.bodyMedium)
                    }
                    else -> LazyColumn(state = listState, modifier = Modifier.weight(1f, fill = false)) {
                        items(visibleChapters, key = { it.chapter.id }) { item ->
                            ReaderChapterListRow(
                                item = item,
                                showChapterNumber = showChapterNumber,
                                enabled = !isJumping,
                                onClick = { onChapterSelected(item.chapter.id) },
                                onToggleBookmark = { onToggleBookmark(item.chapter.id) },
                                onEditBookmarkNote = { editingNoteChapterId = item.chapter.id },
                            )
                        }
                    }
                }
            }
        }
    }

    if (editingNoteChapter != null) {
        ChapterBookmarkNoteDialog(
            chapter = editingNoteChapter,
            onDismissRequest = { editingNoteChapterId = null },
            onSave = { note -> onEditBookmarkNote(editingNoteChapter.id, note) },
        )
    }
}

@Composable
private fun ChapterListSortMenu(descending: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled) {
            Icon(MaterialSymbols.AutoMirroredRounded.Sort, stringResource(MR.strings.action_sort))
        }
        DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
            RadioMenuItem(
                text = { Text(stringResource(MR.strings.sort_oldest)) },
                isChecked = !descending,
                onClick = {
                    expanded = false
                    onChange(false)
                },
            )
            RadioMenuItem(
                text = { Text(stringResource(MR.strings.sort_recent)) },
                isChecked = descending,
                onClick = {
                    expanded = false
                    onChange(true)
                },
            )
        }
    }
}

@Composable
private fun ReaderChapterListRow(
    item: ReaderChapterListItem,
    showChapterNumber: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onEditBookmarkNote: () -> Unit,
) {
    val chapter = item.chapter
    val hasNote = !chapter.bookmarkNote.isNullOrBlank()
    ChapterListRow(
        title = if (showChapterNumber) {
            stringResource(MR.strings.display_mode_chapter, formatChapterNumber(chapter.chapterNumber))
        } else {
            chapter.name
        },
        date = relativeDateText(chapter.dateUpload),
        readProgress = chapter.lastPageRead.takeIf { !chapter.read && it > 0 }?.let {
            stringResource(MR.strings.chapter_progress, it + 1)
        },
        scanlator = chapter.scanlator?.takeIf { it.isNotBlank() },
        read = chapter.read,
        bookmark = chapter.bookmark,
        bookmarkNote = chapter.bookmarkNote,
        onNoteClick = if (enabled) onEditBookmarkNote else null,
        current = item.isCurrent,
        modifier = Modifier
            .fillMaxWidth()
            .selectedBackground(item.isCurrent)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { selected = item.isCurrent },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (item.isDownloaded) {
                ChapterDownloadedIcon(stringResource(MR.strings.label_downloaded))
            }
            IconButton(onClick = onEditBookmarkNote, enabled = enabled) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.EditNote,
                    contentDescription = stringResource(MR.strings.action_edit_bookmark_note),
                    tint = if (hasNote) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            IconButton(onClick = onToggleBookmark, enabled = enabled) {
                Icon(
                    imageVector = if (chapter.bookmark) {
                        MaterialSymbols.RoundedFilled.Bookmark
                    } else {
                        MaterialSymbols.Rounded.Bookmark
                    },
                    contentDescription = stringResource(
                        if (chapter.bookmark) MR.strings.action_remove_bookmark else MR.strings.action_bookmark,
                    ),
                )
            }
        }
    }
}
