package app.hikari.ui.deeplink

import android.app.Activity
import android.app.SearchManager
import android.content.Intent
import android.os.Bundle
import app.hikari.ui.main.MainActivity

class DeepLinkActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sanitized = sanitizeDeepLink(
            action = intent?.action,
            searchQuery = intent?.getStringExtra(SearchManager.QUERY),
            extraText = intent?.getStringExtra(Intent.EXTRA_TEXT),
            hikariQuery = intent?.getStringExtra(MainActivity.INTENT_SEARCH_QUERY),
            hikariFilter = intent?.getStringExtra(MainActivity.INTENT_SEARCH_FILTER),
        )

        if (sanitized != null) {
            val forwardIntent = Intent(applicationContext, MainActivity::class.java).apply {
                action = sanitized.action
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                sanitized.applyExtras(this)
            }
            startActivity(forwardIntent)
        }
        finish()
    }
}
