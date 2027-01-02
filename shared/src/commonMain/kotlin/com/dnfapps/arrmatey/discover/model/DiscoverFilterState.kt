package com.dnfapps.arrmatey.discover.model

import com.dnfapps.arrmatey.compose.utils.SortOrder
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.popularity
import com.dnfapps.arrmatey.shared.rating
import com.dnfapps.arrmatey.shared.release_date
import com.dnfapps.arrmatey.shared.title
import dev.icerock.moko.resources.StringResource
import kotlinx.serialization.Serializable

@Serializable
enum class DiscoverSortBy(val resource: StringResource) {
    POPULARITY(MR.strings.popularity),
    RATING(MR.strings.rating),
    RELEASE_DATE(MR.strings.release_date),
    TITLE(MR.strings.title),
}

@Serializable
data class DiscoverFilterState(
    val sortBy: DiscoverSortBy = DiscoverSortBy.POPULARITY,
    val sortOrder: SortOrder = SortOrder.Desc,
    /** Empty means all genres. A title passes when it has any of these. */
    val selectedGenreIds: Set<Int> = emptySet(),
    /** Empty means all languages, as lower-case codes. A title passes when its original language is any of these. */
    val selectedLanguages: Set<String> = emptySet(),
    val hideInLibrary: Boolean = false,
) {
    val isActive: Boolean
        get() = sortBy != DiscoverSortBy.POPULARITY ||
            sortOrder != SortOrder.Desc ||
            selectedGenreIds.isNotEmpty() ||
            selectedLanguages.isNotEmpty() ||
            hideInLibrary

    /** Adds or removes [genreId]. Removing the last one returns to all genres. */
    fun toggleGenre(genreId: Int): DiscoverFilterState = copy(
        selectedGenreIds = if (genreId in selectedGenreIds) selectedGenreIds - genreId else selectedGenreIds + genreId,
    )

    /** Adds or removes [language]. Removing the last one returns to all languages. */
    fun toggleLanguage(language: String): DiscoverFilterState {
        val code = language.lowercase()
        return copy(selectedLanguages = if (code in selectedLanguages) selectedLanguages - code else selectedLanguages + code)
    }

    fun isGenreSelected(genreId: Int): Boolean = genreId in selectedGenreIds

    fun isLanguageSelected(language: String): Boolean = language.lowercase() in selectedLanguages

    /** Back to all genres. */
    fun clearGenres(): DiscoverFilterState = copy(selectedGenreIds = emptySet())

    /** Back to all languages. */
    fun clearLanguages(): DiscoverFilterState = copy(selectedLanguages = emptySet())

    fun matchesGenres(genreIds: List<Int>): Boolean = selectedGenreIds.isEmpty() || genreIds.any { it in selectedGenreIds }

    fun matchesLanguage(language: String?): Boolean = selectedLanguages.isEmpty() || language?.lowercase() in selectedLanguages
}
