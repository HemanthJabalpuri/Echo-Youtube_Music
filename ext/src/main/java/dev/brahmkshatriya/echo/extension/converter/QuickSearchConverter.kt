package dev.brahmkshatriya.echo.extension.converter

import dev.brahmkshatriya.echo.common.models.QuickSearchItem
import dev.toastbits.ytmkt.endpoint.SearchSuggestion

/**
 * Converts ytm-kt suggestion items to Echo [QuickSearchItem.Query].
 */
class QuickSearchConverter {

    fun fromSuggestion(item: SearchSuggestion): QuickSearchItem.Query {
        return QuickSearchItem.Query(item.text, item.is_from_history)
    }
}
