package pt.isec.a2024152576.cityfix.ui.screens

import android.content.res.Configuration
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.res.painterResource
import pt.isec.a2024152576.cityfix.ui.components.ReadOnlyFullScreenMap
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.Contact
import pt.isec.a2024152576.cityfix.model.IncidentDetail
import pt.isec.a2024152576.cityfix.model.IncidentStatus
import pt.isec.a2024152576.cityfix.model.IncidentView
import pt.isec.a2024152576.cityfix.model.Situation
import pt.isec.a2024152576.cityfix.model.StatusChange
import pt.isec.a2024152576.cityfix.ui.color
import pt.isec.a2024152576.cityfix.ui.components.MediaGallery
import pt.isec.a2024152576.cityfix.ui.components.OsmMap
import pt.isec.a2024152576.cityfix.ui.components.SectionLabel
import pt.isec.a2024152576.cityfix.ui.components.StatusBadge
import pt.isec.a2024152576.cityfix.ui.components.ZOOM_CITY
import pt.isec.a2024152576.cityfix.ui.components.formatCoordinates
import pt.isec.a2024152576.cityfix.ui.label
import pt.isec.a2024152576.cityfix.ui.theme.CityFixTheme
import pt.isec.a2024152576.cityfix.utils.TimeUtils
import pt.isec.a2024152576.cityfix.viewmodel.IncidentDetailUiState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.graphics.vector.ImageVector
import pt.isec.a2024152576.cityfix.model.IncidentMedia
import pt.isec.a2024152576.cityfix.model.PickedMedia
import pt.isec.a2024152576.cityfix.model.Message
import pt.isec.a2024152576.cityfix.ui.components.AddMediaTile
import pt.isec.a2024152576.cityfix.ui.components.MediaTile
import pt.isec.a2024152576.cityfix.ui.components.TextInputDialog
import pt.isec.a2024152576.cityfix.viewmodel.DetailDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidentDetailScreen(
    state: IncidentDetailUiState,
    onRetry: () -> Unit,
    onBackClick: () -> Unit,
    onMessageChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onOpenDialog: (DetailDialog) -> Unit,
    onCloseDialog: () -> Unit,
    onConfirmDialog: (String) -> Unit,
    onStartWork: () -> Unit,
    onResolve: () -> Unit,
    onProofPicked: (Uri) -> Unit,
    onProofRemoved: (PickedMedia) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.incident_detail)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        },
        modifier = modifier
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            val incident = state.incident
            when {
                incident != null -> IncidentDetailContent(
                    incident = incident,
                    state = state,
                    onMessageChange = onMessageChange,
                    onSendMessage = onSendMessage,
                    onOpenDialog = onOpenDialog,
                    onStartWork = onStartWork,
                    onResolve = onResolve,
                    onProofPicked = onProofPicked,
                    onProofRemoved = onProofRemoved
                )
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.error != null -> CenteredMessage(
                    text = stringResource(state.error),
                    action = { TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) } }
                )
            }
        }
    }

    when (state.dialog) {
        DetailDialog.REQUEST_INFO -> TextInputDialog(
            title = R.string.dialog_request_info,
            text = R.string.dialog_request_info_text,
            label = R.string.message,
            confirmLabel = R.string.send_message,
            onConfirm = onConfirmDialog,
            onDismiss = onCloseDialog
        )
        DetailDialog.REOPEN -> TextInputDialog(
            title = R.string.dialog_reopen,
            text = R.string.dialog_reopen_text,
            label = R.string.justification,
            confirmLabel = R.string.action_reopen,
            onConfirm = onConfirmDialog,
            onDismiss = onCloseDialog
        )
        DetailDialog.NONE -> Unit
    }
}

@Composable
private fun IncidentDetailContent(
    incident: IncidentDetail,
    state: IncidentDetailUiState,
    onMessageChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onOpenDialog: (DetailDialog) -> Unit,
    onStartWork: () -> Unit,
    onResolve: () -> Unit,
    onProofPicked: (Uri) -> Unit,
    onProofRemoved: (PickedMedia) -> Unit
) {
    val context = LocalContext.current
    val visibility = stringResource(
        if (incident.isPrivate) R.string.visibility_private_short else R.string.visibility_public_short
    )
    val details = when (incident.view) {
        IncidentView.PUBLIC -> listOf(stringResource(incident.situation.label))
        IncidentView.CITIZEN -> {
            val authors = pluralStringResource(R.plurals.authors, incident.authorCount, incident.authorCount)
            listOfNotNull(
                stringResource(incident.situation.label),
                visibility,
                if (incident.authorCount > 1) stringResource(R.string.group_incident, authors) else null,
                stringResource(R.string.incident_opened, TimeUtils.date(context, incident.createdAt))
            )
        }
        IncidentView.OPERATOR -> listOf(
            stringResource(incident.situation.label),
            visibility,
            pluralStringResource(R.plurals.authors, incident.authorCount, incident.authorCount)
        )
    }.joinToString(" · ")

    val topBlock: @Composable ColumnScope.() -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(incident.categoryName, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            StatusBadge(state.status ?: incident.status)
        }
        Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (state.hasPendingActions) {
            Text(
                stringResource(R.string.incident_pending_sync),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.tertiary
            )
        }

        if (incident.view == IncidentView.CITIZEN && incident.status == IncidentStatus.RESOLVED && incident.resolvedAt != null) {
            ClosingNotice(incident.resolvedAt)
        }

        val photos = incident.media.filterNot { it.proof }
        if (photos.isNotEmpty()) {
            MediaGallery(photos)
        }
        Text(incident.description, style = MaterialTheme.typography.bodyLarge)
    }

    val sideBlock: @Composable ColumnScope.() -> Unit = {
        if (incident.view == IncidentView.PUBLIC) {
            PublicLocation(incident)
        } else {
            DetailCard(R.string.location_title) {
                OsmMap(
                    latitude = incident.latitude,
                    longitude = incident.longitude,
                    modifier = Modifier.fillMaxWidth().height(160.dp)
                )
                if (incident.view == IncidentView.OPERATOR) {
                    Text(
                        stringResource(R.string.location_coordinates, formatCoordinates(incident.latitude, incident.longitude)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (incident.view == IncidentView.OPERATOR && incident.contacts.isNotEmpty()) {
            DetailCard(R.string.incident_contacts) {
                incident.contacts.forEach { ContactRow(it) }
            }
        }

        val proofs = incident.media.filter { it.proof } + state.pendingProofs
        if (state.canAddProof) {
            ProofCard(proofs, state.draftProofs, onProofPicked, onProofRemoved)
        } else if (proofs.isNotEmpty()) {
            SectionLabel(R.string.incident_proof)
            MediaGallery(proofs)
        }
    }

    val historyBlock: @Composable ColumnScope.() -> Unit = {
        if (incident.history.isNotEmpty()) {
            SectionLabel(R.string.incident_history)
            Column {
                incident.history.forEachIndexed { index, change ->
                    HistoryItem(change, isLast = index == incident.history.lastIndex)
                }
            }
        }
    }

    val messagesBlock: @Composable ColumnScope.() -> Unit = {
        if (state.hasMessages) {
            SectionLabel(R.string.messages)
            if (state.messages.isEmpty()) {
                Text(
                    stringResource(R.string.messages_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            state.messages.forEach { message ->
                MessageBubble(message, isMine = message.senderId == state.userId, view = incident.view)
            }
            if (state.canWrite) {
                MessageComposer(state.messageText, onMessageChange, onSendMessage, enabled = !state.isWorking)
            }
        }
    }

    val bottomBlock: @Composable ColumnScope.() -> Unit = {
        state.actionError?.let {
            Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }

        if (state.hasMessages && state.canRequestInfo) {
            OutlinedButton(onClick = { onOpenDialog(DetailDialog.REQUEST_INFO) }, enabled = !state.isWorking, modifier = Modifier.fillMaxWidth()) {
                ActionLabel(Icons.AutoMirrored.Filled.Chat, R.string.action_request_info)
            }
        }
        if (state.canStartWork) {
            FilledTonalButton(onClick = onStartWork, enabled = !state.isWorking, modifier = Modifier.fillMaxWidth()) {
                ActionLabel(Icons.Default.Schedule, R.string.action_start_work)
            }
        }
        if (state.canAddProof) {
            Button(onClick = onResolve, enabled = state.canResolve && !state.isWorking, modifier = Modifier.fillMaxWidth()) {
                ActionLabel(Icons.Default.Check, R.string.action_resolve)
            }
        }
        if (state.canReopen) {
            OutlinedButton(onClick = { onOpenDialog(DetailDialog.REOPEN) }, enabled = !state.isWorking, modifier = Modifier.fillMaxWidth()) {
                ActionLabel(Icons.Default.Refresh, R.string.action_reopen)
            }
        }
    }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
            ) {
                topBlock()
                historyBlock()
                bottomBlock()
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
            ) {
                sideBlock()
                messagesBlock()
            }
        }
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            topBlock()
            sideBlock()
            historyBlock()
            messagesBlock()
            bottomBlock()
        }
    }
}

@Composable
private fun ActionLabel(icon: ImageVector, @StringRes label: Int) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text(stringResource(label))
}

@Composable
private fun ProofCard(
    proofs: List<IncidentMedia>,
    drafts: List<PickedMedia>,
    onProofPicked: (Uri) -> Unit,
    onProofRemoved: (PickedMedia) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel(R.string.incident_proof)
            Text(
                stringResource(R.string.incident_proof_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AddMediaTile(onProofPicked)
                drafts.forEach { item -> MediaTile(item, onRemove = { onProofRemoved(item) }) }
                MediaGallery(proofs, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MessageBubble(message: Message, isMine: Boolean, view: IncidentView) {
    val context = LocalContext.current
    val sender = stringResource(
        when {
            isMine -> R.string.message_you
            view == IncidentView.OPERATOR -> R.string.message_citizen
            else -> R.string.message_municipality
        }
    )
    Box(Modifier.fillMaxWidth(), contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .background(
                    if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                sender + " · " + TimeUtils.dateTime(context, message.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(message.body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageComposer(text: String, onTextChange: (String) -> Unit, onSend: () -> Unit, enabled: Boolean) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.bringIntoViewRequester(bringIntoViewRequester)
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            label = { Text(stringResource(R.string.message)) },
            modifier = Modifier
                .weight(1f)
                .onFocusChanged {
                    if (it.isFocused) {
                        scope.launch {
                            delay(300)
                            bringIntoViewRequester.bringIntoView()
                        }
                    }
                }
        )
        FilledIconButton(
            onClick = onSend,
            enabled = enabled && text.isNotBlank(),
            modifier = Modifier.size(56.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.send_message))
        }
    }
}

@Composable
private fun DetailCard(@StringRes title: Int, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel(title)
            content()
        }
    }
}

@Composable
private fun ClosingNotice(resolvedAt: String) {
    val remaining = TimeUtils.millis(resolvedAt) + TimeUtils.REOPEN_WINDOW_MS - System.currentTimeMillis()
    if (remaining <= 0) return
    val days = (remaining / TimeUtils.DAY_MS).toInt()
    val hours = ((remaining % TimeUtils.DAY_MS) / TimeUtils.HOUR_MS).toInt()

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Icon(
            Icons.Default.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(20.dp)
        )
        Text(
            stringResource(R.string.incident_closes_in, days, hours),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun PublicLocation(incident: IncidentDetail) {
    var expanded by remember { mutableStateOf(false) }
    val marker = listOf(incident.latitude to incident.longitude)
    DetailCard(R.string.location_approximate) {
        Box {
            OsmMap(
                latitude = incident.latitude,
                longitude = incident.longitude,
                zoom = ZOOM_CITY,
                showMarker = false,
                markers = marker,
                useAreaCircles = true,
                modifier = Modifier.fillMaxWidth().height(150.dp)
            )
            IconButton(
                onClick = { expanded = true },
                modifier = Modifier.align(Alignment.TopEnd).requiredSize(48.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_expand),
                    contentDescription = stringResource(R.string.map_expand),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
    if (expanded) {
        ReadOnlyFullScreenMap(
            title = stringResource(R.string.location_approximate),
            latitude = incident.latitude,
            longitude = incident.longitude,
            markers = marker,
            useAreaCircles = true,
            onClose = { expanded = false }
        )
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(stringResource(R.string.incident_public_notice), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ContactRow(contact: Contact) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
        ) {
            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Column {
            Text(contact.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                listOf(contact.phone, contact.email).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HistoryItem(change: StatusChange, isLast: Boolean) {
    val context = LocalContext.current
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    Row(Modifier.height(IntrinsicSize.Min)) {
        Box(Modifier.width(24.dp).fillMaxHeight()) {
            if (!isLast) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(lineColor)
                )
            }
            Box(
                Modifier
                    .padding(top = 4.dp)
                    .align(Alignment.TopCenter)
                    .size(12.dp)
                    .background(change.status.color, CircleShape)
            )
        }
        Column(Modifier.padding(start = 8.dp, bottom = if (isLast) 0.dp else 16.dp)) {
            Text(
                "${stringResource(change.status.label)} · ${TimeUtils.dateTime(context, change.createdAt)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            change.note?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun IncidentDetailScreenPreview() {
    CityFixTheme {
        IncidentDetailScreen(
            state = IncidentDetailUiState(
                incident = IncidentDetail(
                    id = 1,
                    view = IncidentView.OPERATOR,
                    categoryName = "Public roads",
                    situation = Situation.DAMAGE,
                    status = IncidentStatus.IN_RESOLUTION,
                    createdAt = "2026-11-12T09:14:00Z",
                    resolvedAt = null,
                    description = "Large pothole in the right lane",
                    latitude = 40.2096,
                    longitude = -8.4195,
                    media = emptyList(),
                    isPrivate = false,
                    authorCount = 2,
                    history = listOf(
                        StatusChange(IncidentStatus.OPEN, null, "2026-11-12T09:14:00Z"),
                        StatusChange(IncidentStatus.IN_RESOLUTION, "Work started", "2026-11-13T08:30:00Z")
                    ),
                    contacts = listOf(Contact("Ana Costa", "912 345 678", "ana@email.pt"))
                ),
                isLoading = false
            ),
            onRetry = {},
            onBackClick = {},
            onMessageChange = {},
            onSendMessage = {},
            onOpenDialog = {},
            onCloseDialog = {},
            onConfirmDialog = {},
            onStartWork = {},
            onResolve = {},
            onProofPicked = {},
            onProofRemoved = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 800, heightDp = 400)
@Composable
private fun IncidentDetailScreenLandscapePreview() {
    CityFixTheme {
        IncidentDetailScreen(
            state = IncidentDetailUiState(
                incident = IncidentDetail(
                    id = 1,
                    view = IncidentView.OPERATOR,
                    categoryName = "Public roads",
                    situation = Situation.DAMAGE,
                    status = IncidentStatus.IN_RESOLUTION,
                    createdAt = "2026-11-12T09:14:00Z",
                    resolvedAt = null,
                    description = "Large pothole in the right lane",
                    latitude = 40.2096,
                    longitude = -8.4195,
                    media = emptyList(),
                    isPrivate = false,
                    authorCount = 2,
                    history = listOf(
                        StatusChange(IncidentStatus.OPEN, null, "2026-11-12T09:14:00Z"),
                        StatusChange(IncidentStatus.IN_RESOLUTION, "Work started", "2026-11-13T08:30:00Z")
                    ),
                    contacts = listOf(Contact("Ana Costa", "912 345 678", "ana@email.pt"))
                ),
                isLoading = false
            ),
            onRetry = {},
            onBackClick = {},
            onMessageChange = {},
            onSendMessage = {},
            onOpenDialog = {},
            onCloseDialog = {},
            onConfirmDialog = {},
            onStartWork = {},
            onResolve = {},
            onProofPicked = {},
            onProofRemoved = {}
        )
    }
}
