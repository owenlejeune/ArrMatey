package com.dnfapps.arrmatey.downloadclient.viewmodel

import com.dnfapps.arrmatey.database.EncryptedString
import com.dnfapps.arrmatey.downloadclient.model.DownloadClient
import com.dnfapps.arrmatey.downloadclient.model.DownloadClientType
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.model.DownloadItemStatus
import kotlin.test.Test
import kotlin.test.assertEquals

class DownloadClientDashboardViewModelTest {
    private val mockClient = DownloadClient(
        id = 1,
        type = DownloadClientType.QBittorrent,
        label = "Test Client",
        url = "http://localhost:8080",
        username = EncryptedString(""),
        password = EncryptedString(""),
        apiKey = EncryptedString(""),
    )

    private val item1 = DownloadItem(
        client = mockClient,
        id = "1",
        name = "Torrent A",
        size = 1000L,
        downloaded = 500L,
        progress = 0.5,
        downloadSpeed = 100L,
        uploadSpeed = 50L,
        status = DownloadItemStatus.Downloading,
        category = "Movies",
        addedOn = 100L,
        eta = 50L,
        uploadedSession = 200L,
        downloadedSession = 500L,
    )

    private val item2 = DownloadItem(
        client = mockClient,
        id = "2",
        name = "Torrent B",
        size = 2000L,
        downloaded = 2000L,
        progress = 1.0,
        downloadSpeed = 0L,
        uploadSpeed = 2000L,
        status = DownloadItemStatus.Uploading,
        category = "TV",
        addedOn = 200L,
        eta = 0L,
        uploadedSession = 5000L,
        downloadedSession = 100L,
    )

    private val item3 = DownloadItem(
        client = mockClient,
        id = "3",
        name = "Torrent C",
        size = 1500L,
        downloaded = 1500L,
        progress = 1.0,
        downloadSpeed = 0L,
        uploadSpeed = 500L,
        status = DownloadItemStatus.Uploading,
        category = "Movies",
        addedOn = 150L,
        eta = 0L,
        uploadedSession = 1000L,
        downloadedSession = 300L,
    )

    @Test
    fun testSortBySessionUploaded() {
        val downloads = listOf(item1, item2, item3)
        val sortedAscending = downloads.sortedBy { it.uploadedSession ?: 0L }
        val sortedDescending = downloads.sortedByDescending { it.uploadedSession ?: 0L }

        assertEquals(listOf(item1, item3, item2), sortedAscending)
        assertEquals(listOf(item2, item3, item1), sortedDescending)
    }

    @Test
    fun testSortBySessionDownloaded() {
        val downloads = listOf(item1, item2, item3)
        val sortedAscending = downloads.sortedBy { it.downloadedSession ?: 0L }
        val sortedDescending = downloads.sortedByDescending { it.downloadedSession ?: 0L }

        assertEquals(listOf(item2, item3, item1), sortedAscending)
        assertEquals(listOf(item1, item3, item2), sortedDescending)
    }
}
