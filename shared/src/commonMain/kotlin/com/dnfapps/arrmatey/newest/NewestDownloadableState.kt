package com.dnfapps.arrmatey.newest

import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.seerr.api.model.RequestType

/** A grouped release, with its Seerr title when Seerr is configured and found it. */
data class NewestDownloadableItem(
    val release: NewestRelease,
    val match: DiscoverResult? = null,
) {
    val key: String
        get() = NewestReleaseGrouper.keyOf(release.parsed, release.kind)

    val displayTitle: String
        get() = match?.title ?: match?.name ?: release.parsed.title

    val displayYear: Int?
        get() = (match?.releaseDate ?: match?.firstAirDate)?.take(4)?.toIntOrNull() ?: release.parsed.year

    val isInLibrary: Boolean
        get() = match?.mediaInfo?.status == AVAILABLE_STATUS

    /**
     * The Seerr title for list and card views. A release Seerr did not match gets a stand-in
     * with its parsed title and year, no poster, and a negative id so it cannot be opened.
     */
    fun asDiscoverResult(): DiscoverResult = match ?: DiscoverResult(
        id = -(key.hashCode().toLong() and 0x7fffffffL) - 1,
        mediaType = if (release.kind == ReleaseKind.Movie) RequestType.Movie else RequestType.Tv,
        title = release.parsed.title.takeIf { release.kind == ReleaseKind.Movie },
        name = release.parsed.title.takeIf { release.kind == ReleaseKind.Tv },
        releaseDate = release.parsed.year?.takeIf { release.kind == ReleaseKind.Movie }?.let { "$it-01-01" },
        firstAirDate = release.parsed.year?.takeIf { release.kind == ReleaseKind.Tv }?.let { "$it-01-01" },
    )

    companion object {
        /** Seerr's media status for a title that is fully available. */
        const val AVAILABLE_STATUS = 5

        /** True for a stand-in from [asDiscoverResult], which has no details page. */
        fun isUnmatched(result: DiscoverResult): Boolean = result.id < 0

        /**
         * The Seerr titles behind [items], once each, in feed order. Several releases (two
         * seasons of a show, say) can match the same title. With [includeUnmatched], releases
         * Seerr did not match are kept as stand-ins.
         */
        fun asDiscoverResults(
            items: List<NewestDownloadableItem>,
            includeUnmatched: Boolean,
        ): List<DiscoverResult> = items
            .filter { includeUnmatched || it.match != null }
            .map { it.asDiscoverResult() }
            .distinctBy { "${it.mediaType}_${it.id}" }
    }
}

sealed interface NewestDownloadableState {
    object Initial : NewestDownloadableState

    object Loading : NewestDownloadableState

    data class Success(
        val items: List<NewestDownloadableItem>,
        /** True while Seerr lookups are still filling in posters and details. */
        val isMatching: Boolean = false,
    ) : NewestDownloadableState

    data class Error(
        val message: String,
    ) : NewestDownloadableState

    companion object {
        /**
         * Two lists as one, newest upload first. Whatever has loaded shows while the other
         * list is still loading, and an error only shows when neither list loaded.
         */
        fun merge(
            first: NewestDownloadableState,
            second: NewestDownloadableState,
        ): NewestDownloadableState {
            val loaded = listOf(first, second).filterIsInstance<Success>()
            return when {
                loaded.isNotEmpty() -> Success(
                    items = loaded.flatMap { it.items }.sortedByDescending { it.release.publishDate ?: "" },
                    isMatching = loaded.any { it.isMatching },
                )
                first is Error -> first
                second is Error -> second
                first is Loading || second is Loading -> Loading
                else -> Initial
            }
        }
    }
}
