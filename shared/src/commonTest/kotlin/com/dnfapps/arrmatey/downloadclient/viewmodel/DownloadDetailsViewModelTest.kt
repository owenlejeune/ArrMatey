package com.dnfapps.arrmatey.downloadclient.viewmodel

import com.dnfapps.arrmatey.compose.utils.SortBy
import com.dnfapps.arrmatey.compose.utils.SortOrder
import com.dnfapps.arrmatey.database.EncryptedString
import com.dnfapps.arrmatey.downloadclient.model.DownloadClient
import com.dnfapps.arrmatey.downloadclient.model.DownloadClientType
import com.dnfapps.arrmatey.downloadclient.model.DownloadDetailsTab
import com.dnfapps.arrmatey.downloadclient.model.DownloadFile
import com.dnfapps.arrmatey.downloadclient.model.DownloadFilePriority
import com.dnfapps.arrmatey.downloadclient.model.DownloadGroupByMode
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadItemDetails
import com.dnfapps.arrmatey.downloadclient.model.DownloadItemStatus
import com.dnfapps.arrmatey.downloadclient.model.DownloadLayoutMode
import com.dnfapps.arrmatey.downloadclient.model.DownloadPeer
import com.dnfapps.arrmatey.downloadclient.model.DownloadTracker
import com.dnfapps.arrmatey.downloadclient.state.DownloadQueueSortState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DownloadDetailsViewModelTest {
    private val mockClient = DownloadClient(
        id = 1,
        type = DownloadClientType.QBittorrent,
        label = "Test Client",
        url = "http://localhost:8080",
        username = EncryptedString(""),
        password = EncryptedString(""),
        apiKey = EncryptedString(""),
    )

    private val testItem = DownloadItem(
        client = mockClient,
        id = "hash123",
        name = "Big Buck Bunny",
        size = 500_000_000L,
        downloaded = 250_000_000L,
        progress = 0.5,
        downloadSpeed = 5_000_000L,
        uploadSpeed = 500_000L,
        status = DownloadItemStatus.Downloading,
        category = "Movies",
        addedOn = 1700000000L,
    )

    @Test
    fun testDownloadQueueSortStateDefaults() {
        val sortState = DownloadQueueSortState()
        assertEquals(SortBy.Title, sortState.sortBy)
        assertEquals(SortOrder.Asc, sortState.sortOrder)
        assertEquals(DownloadLayoutMode.STANDARD, sortState.layoutMode)
        assertEquals(DownloadGroupByMode.NONE, sortState.groupByMode)
    }

    @Test
    fun testDownloadLayoutMode() {
        assertTrue(DownloadLayoutMode.TABLE.isLargeScreenOnly)
        assertTrue(!DownloadLayoutMode.STANDARD.isLargeScreenOnly)
        assertTrue(!DownloadLayoutMode.COMPACT.isLargeScreenOnly)
        assertTrue(!DownloadLayoutMode.DETAILED_GRID.isLargeScreenOnly)
    }

    @Test
    fun testDownloadDetailsUiState() {
        val details = DownloadItemDetails(
            id = testItem.id,
            hashV1 = testItem.id,
            savePath = "/downloads/movies",
            comment = "Test comment",
        )
        val files = listOf(
            DownloadFile(
                id = "0",
                name = "bunny.mkv",
                path = "/downloads/movies/bunny.mkv",
                size = 500_000_000L,
                downloaded = 250_000_000L,
                progress = 0.5,
                priority = DownloadFilePriority.NORMAL,
            ),
        )
        val trackers = listOf(
            DownloadTracker(
                url = "https://tracker.example.com/announce",
                status = "Working",
                seeds = 10,
                peers = 25,
            ),
        )
        val peers = listOf(
            DownloadPeer(
                ip = "192.168.1.50",
                port = 6881,
                client = "qBittorrent/4.6.0",
                downloadSpeed = 2_000_000L,
            ),
        )

        val success = DownloadDetailsUiState.Success(
            item = testItem,
            details = details,
            files = files,
            trackers = trackers,
            peers = peers,
            activeTab = DownloadDetailsTab.OVERVIEW,
        )

        assertEquals("Big Buck Bunny", success.item.name)
        assertEquals("/downloads/movies", success.details?.savePath)
        assertEquals(1, success.files.size)
        assertEquals(1, success.trackers.size)
        assertEquals(1, success.peers.size)
        assertEquals(DownloadDetailsTab.OVERVIEW, success.activeTab)
    }
}
