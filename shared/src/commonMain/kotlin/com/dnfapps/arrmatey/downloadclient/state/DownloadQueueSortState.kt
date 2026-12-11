package com.dnfapps.arrmatey.downloadclient.state

import com.dnfapps.arrmatey.compose.utils.SortBy
import com.dnfapps.arrmatey.compose.utils.SortOrder
import com.dnfapps.arrmatey.downloadclient.model.DownloadGroupByMode
import com.dnfapps.arrmatey.downloadclient.model.DownloadLayoutMode
import kotlinx.serialization.Serializable

@Serializable
data class DownloadQueueSortState(
    val sortBy: SortBy = SortBy.Title,
    val sortOrder: SortOrder = SortOrder.Asc,
    val layoutMode: DownloadLayoutMode = DownloadLayoutMode.STANDARD,
    val groupByMode: DownloadGroupByMode = DownloadGroupByMode.NONE,
) {
    constructor() : this(sortBy = SortBy.Title)
}
