package pt.isec.a2024152576.cityfix.ui.screens

import android.content.res.Configuration
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.Category
import pt.isec.a2024152576.cityfix.model.PickedMedia
import pt.isec.a2024152576.cityfix.model.Situation
import pt.isec.a2024152576.cityfix.model.Visibility
import pt.isec.a2024152576.cityfix.ui.components.AppDropdown
import pt.isec.a2024152576.cityfix.ui.components.LocationPicker
import pt.isec.a2024152576.cityfix.ui.components.MediaSection
import pt.isec.a2024152576.cityfix.ui.components.SectionLabel
import pt.isec.a2024152576.cityfix.ui.label
import pt.isec.a2024152576.cityfix.ui.theme.CityFixTheme
import pt.isec.a2024152576.cityfix.viewmodel.IncidentFormUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidentFormScreen(
    state: IncidentFormUiState,
    onCategoryChange: (Category) -> Unit,
    onSituationChange: (Situation) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onVisibilityChange: (Visibility) -> Unit,
    onLocationSelected: (Double, Double) -> Unit,
    onUseCurrentLocation: () -> Unit,
    onSubmitClick: () -> Unit,
    onRetryCategories: () -> Unit,
    onMediaPicked: (Uri) -> Unit,
    onMediaRemoved: (PickedMedia) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.incident_new)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        },
        modifier = modifier
    ) { padding ->
        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

        val fields: @Composable ColumnScope.() -> Unit = {
            AppDropdown(
                label = R.string.field_category,
                options = state.categories,
                selected = state.category,
                optionLabel = { it.name },
                onSelected = onCategoryChange
            )
            if (state.categories.isEmpty() && state.formError == R.string.error_load_categories) {
                TextButton(onClick = onRetryCategories) {
                    Text(stringResource(R.string.retry))
                }
            }

            SectionLabel(R.string.field_situation)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Situation.entries.forEach { situation ->
                    SegmentChip(
                        text = stringResource(situation.label),
                        selected = state.situation == situation,
                        onClick = { onSituationChange(situation) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = state.description,
                onValueChange = onDescriptionChange,
                label = { Text(stringResource(R.string.field_description)) },
                isError = state.descriptionError != null,
                supportingText = state.descriptionError?.let { { Text(stringResource(it)) } },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        }

        val mediaAndLocation: @Composable ColumnScope.() -> Unit = {
            MediaSection(state.media, onMediaPicked, onMediaRemoved)

            LocationPicker(state.latitude, state.longitude, onLocationSelected, onUseCurrentLocation)
        }

        val submit: @Composable ColumnScope.() -> Unit = {
            ScopeSwitch(state.visibility, onVisibilityChange)

            state.formError?.let {
                Text(stringResource(it), color = MaterialTheme.colorScheme.error)
            }
            state.submittedId?.let {
                Text(stringResource(R.string.incident_submitted, it), color = MaterialTheme.colorScheme.primary)
            }

            state.duplicateId?.let { DuplicateCard(it) }

            Button(
                onClick = onSubmitClick,
                enabled = state.isValid,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(stringResource(R.string.incident_submit))
                }
            }
        }

        if (isLandscape) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .padding(16.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                ) {
                    fields()
                    submit()
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                ) {
                    mediaAndLocation()
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                fields()
                mediaAndLocation()
                submit()
            }
        }
    }
}

@Composable
private fun DuplicateCard(id: Long) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(Icons.Default.Info, contentDescription = null)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.incident_duplicate_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.incident_duplicate_text, id), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun SegmentChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.heightIn(min = 36.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ScopeSwitch(visibility: Visibility, onVisibilityChange: (Visibility) -> Unit) {
    val isPublic = visibility == Visibility.PUBLIC
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = isPublic,
                role = Role.Switch,
                onValueChange = { onVisibilityChange(if (it) Visibility.PUBLIC else Visibility.PRIVATE) }
            )
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.field_visibility), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(if (isPublic) R.string.visibility_public_hint else R.string.visibility_private_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = isPublic, onCheckedChange = null)
    }
}

@Preview(showBackground = true)
@Composable
private fun IncidentFormScreenPreview() {
    CityFixTheme {
        IncidentFormScreen(
            state = IncidentFormUiState(
                situation = Situation.DAMAGE,
                description = "Pothole",
                latitude = 40.2096,
                longitude = -8.4195
            ),
            onCategoryChange = {},
            onSituationChange = {},
            onDescriptionChange = {},
            onVisibilityChange = {},
            onLocationSelected = { _, _ -> },
            onUseCurrentLocation = {},
            onSubmitClick = {},
            onRetryCategories = {},
            onMediaPicked = {},
            onMediaRemoved = {},
            onBackClick = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 800, heightDp = 400)
@Composable
private fun IncidentFormScreenLandscapePreview() {
    CityFixTheme {
        IncidentFormScreen(
            state = IncidentFormUiState(
                situation = Situation.DAMAGE,
                description = "Pothole",
                latitude = 40.2096,
                longitude = -8.4195
            ),
            onCategoryChange = {},
            onSituationChange = {},
            onDescriptionChange = {},
            onVisibilityChange = {},
            onLocationSelected = { _, _ -> },
            onUseCurrentLocation = {},
            onSubmitClick = {},
            onRetryCategories = {},
            onMediaPicked = {},
            onMediaRemoved = {},
            onBackClick = {}
        )
    }
}
