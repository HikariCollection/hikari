package app.hikari.ui.browse.source

import app.hikari.domain.source.model.Source

internal fun Source.matchesSourceSearch(
    query: String?,
    languageDisplayName: (String) -> String,
): Boolean {
    val trimmed = query?.trim()
    if (trimmed.isNullOrEmpty()) return true
    return name.contains(trimmed, ignoreCase = true) ||
        lang.contains(trimmed, ignoreCase = true) ||
        languageDisplayName(lang).contains(trimmed, ignoreCase = true) ||
        id.toString().contains(trimmed, ignoreCase = true)
}
