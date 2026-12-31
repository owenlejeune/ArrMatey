package com.dnfapps.arrmatey.arr.api.model

import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.seerr.api.model.CastMember
import com.dnfapps.arrmatey.seerr.api.model.CrewMember
import com.dnfapps.arrmatey.seerr.api.model.Credits
import kotlinx.serialization.Serializable

@Serializable
data class RadarrCredit(
    val id: Long = 0L,
    val personName: String? = null,
    val creditTmdbId: String? = null,
    val personTmdbId: Long? = null,
    val movieMetadataId: Long? = null,
    val images: List<ArrImage> = emptyList(),
    val character: String? = null,
    val order: Int = 0,
    val type: String? = null,
    val department: String? = null,
    val job: String? = null,
) {
    fun withLocalImages(
        instance: Instance,
        apiBase: String? = null,
    ): RadarrCredit = copy(images = images.map { it.rebuildWithLocalUrls(instance, apiBase) })

    val isCast: Boolean get() = type.equals("cast", ignoreCase = true)
    val isCrew: Boolean get() = type.equals("crew", ignoreCase = true)

    val headshotUrl: String?
        get() = images.firstOrNull { it.coverType == CoverType.Headshot }?.let { it.remoteUrl ?: it.url }
            ?: images.firstOrNull()?.let { it.remoteUrl ?: it.url }
}

fun List<RadarrCredit>.toCredits(): Credits {
    val castMembers =
        filter { it.isCast }
            .sortedBy { it.order }
            .map { credit ->
                CastMember(
                    id = credit.personTmdbId ?: credit.id,
                    character = credit.character ?: "",
                    creditId = credit.creditTmdbId ?: "",
                    name = credit.personName ?: "",
                    order = credit.order,
                    profilePath = credit.headshotUrl,
                )
            }
    val crewMembers =
        filter { it.isCrew }
            .sortedBy { it.order }
            .map { credit ->
                CrewMember(
                    id = credit.personTmdbId ?: credit.id,
                    job = credit.job ?: "",
                    department = credit.department ?: "",
                    creditId = credit.creditTmdbId ?: "",
                    name = credit.personName ?: "",
                    profilePath = credit.headshotUrl,
                )
            }
    return Credits(
        cast = castMembers,
        crew = crewMembers,
    )
}
