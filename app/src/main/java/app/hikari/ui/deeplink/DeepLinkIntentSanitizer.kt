package app.hikari.ui.deeplink

import android.app.SearchManager
import android.content.Intent
import app.hikari.ui.main.MainActivity

internal data class SanitizedDeepLink(
    val action: String,
    val query: String? = null,
    val filter: String? = null,
)

internal fun sanitizeDeepLink(
    action: String?,
    searchQuery: String?,
    extraText: String?,
    hikariQuery: String?,
    hikariFilter: String?,
): SanitizedDeepLink? {
    return when (action) {
        Intent.ACTION_SEARCH,
        GOOGLE_SEARCH_ACTION,
        -> {
            val query = searchQuery?.takeIf { it.isNotBlank() }
                ?: extraText?.takeIf { it.isNotBlank() }
                ?: return null
            SanitizedDeepLink(action = action, query = query)
        }
        Intent.ACTION_SEND -> {
            val query = extraText?.takeIf { it.isNotBlank() } ?: return null
            SanitizedDeepLink(action = action, query = query)
        }
        MainActivity.INTENT_SEARCH -> {
            val query = hikariQuery?.takeIf { it.isNotBlank() } ?: return null
            SanitizedDeepLink(
                action = action,
                query = query,
                filter = hikariFilter?.takeIf { it.isNotBlank() },
            )
        }
        Intent.ACTION_APPLICATION_PREFERENCES -> SanitizedDeepLink(action = action)
        else -> null
    }
}

internal fun SanitizedDeepLink.applyExtras(target: Intent) {
    when (action) {
        Intent.ACTION_SEARCH,
        GOOGLE_SEARCH_ACTION,
        -> target.putExtra(SearchManager.QUERY, query)
        Intent.ACTION_SEND -> target.putExtra(Intent.EXTRA_TEXT, query)
        MainActivity.INTENT_SEARCH -> {
            target.putExtra(MainActivity.INTENT_SEARCH_QUERY, query)
            if (filter != null) {
                target.putExtra(MainActivity.INTENT_SEARCH_FILTER, filter)
            }
        }
    }
}

internal const val GOOGLE_SEARCH_ACTION = "com.google.android.gms.actions.SEARCH_ACTION"
