package com.dnfapps.arrmatey.arr.api.model

import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class EpisodeFile(
    override val id: Long = 0,
    override val relativePath: String = "",
    override val path: String? = null,
    override val size: Long = 0,
    @Contextual override val dateAdded: Instant? = null,
    override val sceneName: String? = null,
    override val releaseGroup: String? = null,
    override val languages: List<Language> = emptyList(),
    override val quality: QualityInfo? = null,
    override val customFormats: List<CustomFormat> = emptyList(),
    override val customFormatScore: Int? = null,
    override val indexerFlags: Int? = null,
    override val mediaInfo: MediaInfo? = null,
    override val qualityCutoffNotMet: Boolean = false,
    override val originalFilePath: String? = null,
    val seriesId: Long = 0,
    val seasonNumber: Int = 0,
    val releaseType: String? = null,
) : MediaFile
