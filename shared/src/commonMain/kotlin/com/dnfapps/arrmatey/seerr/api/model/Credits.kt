package com.dnfapps.arrmatey.seerr.api.model

import kotlinx.serialization.Serializable

internal fun resolveCreditProfileUrl(profilePath: String?): String? = profilePath?.takeIf { it.isNotBlank() }?.let {
    if (it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)) {
        it
    } else {
        "https://image.tmdb.org/t/p/w600_and_h900_bestv2/${it.trimStart('/')}"
    }
}

@Serializable
data class Credits(
    val id: Long = 0L,
    val cast: List<CastMember> = emptyList(),
    val crew: List<CrewMember> = emptyList(),
) {
    val isNotEmpty: Boolean
        get() = cast.isNotEmpty() || crew.isNotEmpty()

    val groupedCast: List<CastMember> by lazy {
        cast.groupByPersonName(
            nameSelector = { it.name },
            roleSelector = { it.character },
            profileSelector = { it.profilePath },
        ) { first, combinedRole, profile ->
            first.copy(
                character = combinedRole.ifEmpty { first.character },
                profilePath = profile ?: first.profilePath,
            )
        }
    }

    val groupedCrew: List<CrewMember> by lazy {
        crew.groupByPersonName(
            nameSelector = { it.name },
            roleSelector = { it.job },
            profileSelector = { it.profilePath },
        ) { first, combinedRole, profile ->
            first.copy(
                job = combinedRole.ifEmpty { first.job },
                profilePath = profile ?: first.profilePath,
            )
        }
    }
}

private inline fun <T> List<T>.groupByPersonName(
    nameSelector: (T) -> String,
    roleSelector: (T) -> String,
    profileSelector: (T) -> String?,
    merge: (first: T, combinedRole: String, profile: String?) -> T,
): List<T> = groupBy { nameSelector(it).trim() }
    .values
    .map { members ->
        val first = members.first()
        val combinedRole =
            members
                .map { roleSelector(it).trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString("/")
        val profile = members.firstNotNullOfOrNull(profileSelector)
        merge(first, combinedRole, profile)
    }
