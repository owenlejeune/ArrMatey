package com.dnfapps.arrmatey.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.dnfapps.arrmatey.seerr.api.model.Credits
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.ui.helpers.rememberRemoteImageData
import com.dnfapps.arrmatey.utils.mokoString

@Composable
fun SeerrCreditsSection(
    credits: Credits,
    modifier: Modifier = Modifier,
    isPersonDetailsAvailable: Boolean = true,
    onPersonClick: (Long) -> Unit = {},
) {
    val cast = credits.groupedCast
    val crew = credits.groupedCrew

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier,
    ) {
        if (cast.isNotEmpty()) {
            CreditsRowSection(
                title = mokoString(MR.strings.cast),
                items = cast,
                keySelector = { "${it.id}_${it.name}" },
                idSelector = { it.id },
                profilePathSelector = { it.fullProfilePath },
                nameSelector = { it.name },
                roleSelector = { it.character },
                isPersonDetailsAvailable = isPersonDetailsAvailable,
                onPersonClick = onPersonClick,
            )
        }

        if (crew.isNotEmpty()) {
            CreditsRowSection(
                title = mokoString(MR.strings.crew),
                items = crew,
                keySelector = { "${it.id}_${it.name}" },
                idSelector = { it.id },
                profilePathSelector = { it.fullProfilePath },
                nameSelector = { it.name },
                roleSelector = { it.job },
                isPersonDetailsAvailable = isPersonDetailsAvailable,
                onPersonClick = onPersonClick,
            )
        }
    }
}

@Composable
private fun <T> CreditsRowSection(
    title: String,
    items: List<T>,
    keySelector: (T) -> Any,
    idSelector: (T) -> Long,
    profilePathSelector: (T) -> String?,
    nameSelector: (T) -> String,
    roleSelector: (T) -> String,
    isPersonDetailsAvailable: Boolean,
    onPersonClick: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 24.dp),
        ) {
            items(items, key = keySelector) { member ->
                val personId = idSelector(member)
                CastCrewItem(
                    profilePath = profilePathSelector(member),
                    name = nameSelector(member),
                    credit = roleSelector(member),
                    modifier = if (isPersonDetailsAvailable && personId > 0) {
                        Modifier.clickable { onPersonClick(personId) }
                    } else {
                        Modifier
                    },
                )
            }
        }
    }
}

@Composable
fun CastCrewItem(
    profilePath: String?,
    name: String,
    credit: String,
    modifier: Modifier = Modifier,
) {
    ContainerCard(
        modifier =
        modifier
            .width(132.dp),
        colors =
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PersonProfileImage(
            profilePath = profilePath,
            shape = MaterialTheme.shapes.medium,
            size = 100.dp,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = credit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun PersonProfileImage(
    profilePath: String?,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    size: Dp = 76.dp,
) {
    Box(
        modifier =
        modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(size * 0.5f),
        )
        AsyncImage(
            model = rememberRemoteImageData(profilePath),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
            Modifier
                .size(size)
                .clip(shape),
        )
    }
}
