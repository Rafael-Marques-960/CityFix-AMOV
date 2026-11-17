package pt.isec.a2024152576.cityfix.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.IncidentSummary
import pt.isec.a2024152576.cityfix.model.IncidentStatus
import pt.isec.a2024152576.cityfix.ui.color
import pt.isec.a2024152576.cityfix.ui.label
import pt.isec.a2024152576.cityfix.utils.TimeUtils
import java.io.File

@Composable
fun IncidentCard(
    incident: IncidentSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val authors = pluralStringResource(R.plurals.authors, incident.authorCount, incident.authorCount)
    val details = if (incident.authorPhone != null) {
        listOfNotNull(incident.street, authors, incident.authorPhone.ifBlank { null })
    } else {
        listOfNotNull(
            stringResource(incident.situation.label),
            if (incident.isPrivate) stringResource(R.string.visibility_private_short) else null,
            when {
                incident.isPending -> stringResource(R.string.incident_pending_sync)
                incident.authorCount > 1 -> stringResource(R.string.group_incident, authors)
                else -> TimeUtils.relative(incident.createdAt)
            }
        )
    }.joinToString(" · ")

    Surface(
        onClick = { if (!incident.isPending) onClick() },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            IncidentThumbnail(incident.thumbUrl)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                Text(
                    incident.categoryName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(incident.status)
                    if (incident.isPending) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = stringResource(R.string.incident_pending_sync),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (incident.authorCount > 1) {
                        Icon(
                            Icons.Default.Group,
                            contentDescription = stringResource(R.string.group_incident, authors),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IncidentThumbnail(url: String?) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(72.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer)
    ) {
        if (url == null) {
            Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        } else {
            AsyncImage(
                model = if (url.startsWith("/")) File(url) else url,
                contentDescription = stringResource(R.string.media_image_description),
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(72.dp)
            )
        }
    }
}

@Composable
fun StatusBadge(status: IncidentStatus, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(status.label),
        style = MaterialTheme.typography.labelMedium,
        color = if (status == IncidentStatus.INFO_REQUEST) Color.Black else Color.White,
        modifier = modifier
            .background(status.color, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 2.dp)
    )
}
