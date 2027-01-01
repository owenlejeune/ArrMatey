package com.dnfapps.arrmatey.arr.api.model

import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.seerr.api.model.CastMember
import com.dnfapps.arrmatey.seerr.api.model.Credits
import com.dnfapps.arrmatey.seerr.api.model.CrewMember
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
        get() = images.firstOrNull { it.coverType == CoverType.Headshot }?.resolvedHttpUrl()
            ?: images.firstOrNull()?.resolvedHttpUrl()
}

private fun ArrImage.resolvedHttpUrl(): String? = (remoteUrl ?: url)?.takeIf {
    it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
}

fun List<RadarrCredit>.toCredits(): Credits {
    if (isEmpty()) return Credits()
    val sorted = sortedBy { it.order }
    val castMembers = ArrayList<CastMember>()
    val crewMembers = ArrayList<CrewMember>()
    sorted.forEachIndexed { index, credit ->
        val resolvedId = credit.personTmdbId?.takeIf { it > 0 }
            ?: -(credit.id.takeIf { it > 0 } ?: (index + 1L))
        when {
            credit.isCast ->
                castMembers.add(
                    CastMember(
                        id = resolvedId,
                        character = credit.character.orEmpty(),
                        creditId = credit.creditTmdbId.orEmpty(),
                        name = credit.personName.orEmpty(),
                        order = credit.order,
                        profilePath = credit.headshotUrl,
                    ),
                )
            credit.isCrew ->
                crewMembers.add(
                    CrewMember(
                        id = resolvedId,
                        job = credit.job.orEmpty(),
                        department = credit.department.orEmpty(),
                        creditId = credit.creditTmdbId.orEmpty(),
                        name = credit.personName.orEmpty(),
                        profilePath = credit.headshotUrl,
                    ),
                )
        }
    }
    return Credits(
        cast = castMembers,
        crew = crewMembers,
    )
}
