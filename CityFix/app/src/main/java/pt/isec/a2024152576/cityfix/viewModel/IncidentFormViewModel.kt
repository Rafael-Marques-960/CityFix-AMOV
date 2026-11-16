package pt.isec.a2024152576.cityfix.viewmodel

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.data.CategoryRepository
import pt.isec.a2024152576.cityfix.data.IncidentRepository
import pt.isec.a2024152576.cityfix.data.LocationRepository
import pt.isec.a2024152576.cityfix.data.MediaRepository
import pt.isec.a2024152576.cityfix.data.UploadQueue
import pt.isec.a2024152576.cityfix.model.Category
import pt.isec.a2024152576.cityfix.model.IncidentView
import pt.isec.a2024152576.cityfix.model.PendingIncident
import pt.isec.a2024152576.cityfix.model.PickedMedia
import pt.isec.a2024152576.cityfix.model.Situation
import pt.isec.a2024152576.cityfix.model.SubmitIncidentParams
import pt.isec.a2024152576.cityfix.model.Visibility
import pt.isec.a2024152576.cityfix.utils.Validators

data class IncidentFormUiState(
    val categories: List<Category> = emptyList(),
    val category: Category? = null,
    val situation: Situation? = null,
    val description: String = "",
    val visibility: Visibility = Visibility.PUBLIC,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val media: List<PickedMedia> = emptyList(),
    @StringRes val descriptionError: Int? = null,
    val isLoading: Boolean = false,
    @StringRes val formError: Int? = null,
    val submittedId: Long? = null,
    val joinedGroup: Boolean = false,
    val queued: Boolean = false
) {
    val isValid: Boolean
        get() = category != null && situation != null && description.isNotBlank() &&
                latitude != null && longitude != null && media.isNotEmpty() && !isLoading
}

class IncidentFormViewModel(
    private val categoryRepository: CategoryRepository,
    private val incidentRepository: IncidentRepository,
    private val locationRepository: LocationRepository,
    private val mediaRepository: MediaRepository,
    private val uploadQueue: UploadQueue,
    private val prefillPavement: Boolean = false
) : ViewModel() {

    companion object {
        const val PAVEMENT_CATEGORY = "Public roads"
    }

    private val _state = MutableStateFlow(IncidentFormUiState())
    val state: StateFlow<IncidentFormUiState> = _state.asStateFlow()

    init {
        loadCategories()
        useCurrentLocation()
    }

    fun loadCategories() {
        viewModelScope.launch {
            categoryRepository.active()
                .onSuccess { list ->
                    _state.update {
                        val pavement = if (prefillPavement && it.category == null) {
                            list.firstOrNull { category -> category.name == PAVEMENT_CATEGORY }
                        } else null
                        if (pavement != null) {
                            it.copy(categories = list, category = pavement, situation = Situation.DAMAGE, formError = null)
                        } else {
                            it.copy(categories = list, formError = null)
                        }
                    }
                }
                .onFailure { _state.update { it.copy(formError = R.string.error_load_categories) } }
        }
    }

    fun onCategoryChange(category: Category) = _state.update { it.copy(category = category) }

    fun onSituationChange(situation: Situation) = _state.update { it.copy(situation = situation) }

    fun onDescriptionChange(value: String) =
        _state.update { it.copy(description = value, descriptionError = Validators.required(value)) }

    fun onVisibilityChange(visibility: Visibility) = _state.update { it.copy(visibility = visibility) }

    fun onLocationSelected(latitude: Double, longitude: Double) =
        _state.update { it.copy(latitude = latitude, longitude = longitude) }

    fun useCurrentLocation() {
        viewModelScope.launch {
            locationRepository.current()?.let { onLocationSelected(it.latitude, it.longitude) }
        }
    }

    fun onMediaPicked(uri: Uri) {
        viewModelScope.launch {
            val media = mediaRepository.prepare(uri)
            if (media == null) {
                _state.update { it.copy(formError = R.string.error_media) }
            } else {
                _state.update { it.copy(media = it.media + media, formError = null) }
            }
        }
    }

    fun onMediaRemoved(media: PickedMedia) {
        mediaRepository.delete(media)
        _state.update { it.copy(media = it.media - media) }
    }

    fun submit() {
        val current = _state.value
        if (!current.isValid) return

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, formError = null, submittedId = null, queued = false) }
            val params = SubmitIncidentParams(
                categoryId = current.category!!.id,
                situation = current.situation!!,
                description = current.description.trim(),
                visibility = current.visibility,
                latitude = current.latitude!!,
                longitude = current.longitude!!
            )
            if (!uploadQueue.isOnline()) {
                queue(PendingIncident(params, current.media))
                return@launch
            }
            val id = incidentRepository.submit(params).getOrElse {
                if (!uploadQueue.isOnline()) {
                    queue(PendingIncident(params, current.media))
                } else {
                    _state.update { it.copy(isLoading = false, formError = R.string.error_submit_incident) }
                }
                return@launch
            }
            mediaRepository.upload(id, current.media)
                .onSuccess {
                    current.media.forEach { mediaRepository.delete(it) }
                    val joined = incidentRepository.incident(id, IncidentView.CITIZEN)
                        .getOrNull()
                        ?.let { it.authorCount > 1 }
                        ?: false
                    _state.update { it.copy(isLoading = false, submittedId = id, joinedGroup = joined) }
                }
                .onFailure { queue(PendingIncident(params, current.media, id)) }
        }
    }

    private fun queue(pending: PendingIncident) {
        uploadQueue.enqueue(pending)
        _state.update { it.copy(isLoading = false, queued = true) }
    }
}
