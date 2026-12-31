package com.dnfapps.arrmatey.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.model.InfoItem
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.utils.mokoString
import dev.icerock.moko.resources.StringResource
import dev.icerock.moko.resources.compose.painterResource

data class InfoCardData(
    val items: List<InfoItem>,
    val header: (@Composable () -> Unit)? = null,
    val footer: (@Composable () -> Unit)? = null,
    val content: (@Composable () -> Unit)? = null,
)

@Composable
fun InfoCardInstanceFooter(
    instance: Instance,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(instance.type.tabIcon),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = instance.type.associatedColor,
        )
        Text(
            text = instance.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun InfoCardTmdbFooter(
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(
            painter = painterResource(MR.images.tmdb_primary_short),
            contentDescription = "TMDB",
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(16.dp),
        )
        Text(
            text = "TMDB",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun InfoAreaCard(
    infoItems: List<InfoItem>,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            header?.invoke()
            if (header != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }
            infoItems.forEachIndexed { index, item ->
                val (key, value) = item
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (item.onClick != null) {
                                Modifier.clickable { item.onClick.invoke() }
                            } else {
                                Modifier
                            },
                        ).padding(vertical = 4.dp),
                ) {
                    Text(text = key, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = value,
                        color = MaterialTheme.colorScheme.primary,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.widthIn(max = 200.dp),
                    )
                }
                if (index < infoItems.size - 1 || content != null || footer != null) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
            }
            if (content != null) {
                content.invoke()
                if (footer != null) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
            }
            footer?.invoke()
        }
    }
}

@Composable
fun InfoArea(
    infoItems: List<InfoItem>,
    modifier: Modifier = Modifier,
    title: StringResource? = MR.strings.information,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    if (infoItems.isEmpty()) return
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (title != null) {
            Text(
                text = mokoString(title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        }
        InfoAreaCard(
            infoItems = infoItems,
            header = header,
            footer = footer,
        )
    }
}

@Composable
fun InfoArea(
    cards: List<InfoCardData>,
    modifier: Modifier = Modifier,
    title: StringResource? = MR.strings.information,
    useDualColumn: Boolean = false,
) {
    val validCards = cards.filter { it.items.isNotEmpty() || it.content != null }
    if (validCards.isEmpty()) return
    Column(modifier = modifier) {
        if (title != null) {
            Text(
                text = mokoString(title),
                style = MaterialTheme.typography.titleLarge,
                modifier =
                Modifier
                    .semantics { heading() }
                    .padding(bottom = 12.dp),
            )
        }
        if (useDualColumn) {
            FlowRow(
                maxItemsInEachRow = 2,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                validCards.forEach { card ->
                    InfoAreaCard(
                        infoItems = card.items,
                        header = card.header,
                        footer = card.footer,
                        content = card.content,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                validCards.forEach { card ->
                    InfoAreaCard(
                        infoItems = card.items,
                        header = card.header,
                        footer = card.footer,
                        content = card.content,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
fun InfoArea(
    arrCards: List<InfoItem>,
    seerrCards: List<InfoItem>,
    modifier: Modifier = Modifier,
    title: StringResource? = MR.strings.information,
) {
    if (arrCards.isEmpty() && seerrCards.isEmpty()) return
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (title != null) {
            Text(
                text = mokoString(title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        }
        arrCards.takeUnless { it.isEmpty() }?.let { cardItems ->
            InfoAreaCard(infoItems = cardItems)
        }
        seerrCards.takeUnless { it.isEmpty() }?.let { cardItems ->
            InfoAreaCard(infoItems = cardItems)
        }
    }
}
