package pt.isec.a2024152576.cityfix.viewmodel

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.data.IncidentRepository
import pt.isec.a2024152576.cityfix.data.MediaRepository
import pt.isec.a2024152576.cityfix.data.UploadQueue
import pt.isec.a2024152576.cityfix.model.IncidentDetail
import pt.isec.a2024152576.cityfix.model.IncidentMedia
import pt.isec.a2024152576.cityfix.model.IncidentStatus
import pt.isec.a2024152576.cityfix.model.IncidentView
import pt.isec.a2024152576.cityfix.model.Message
import pt.isec.a2024152576.cityfix.model.PendingAction
import pt.isec.a2024152576.cityfix.model.PickedMedia
import pt.isec.a2024152576.cityfix.utils.TimeUtils

enum class DetailDialog { NONE, REQUEST_INFO, REOPEN }

data class IncidentDetailUiState(
    val incident: IncidentDetail? = null,
    val messages: List<Message> = emptyList(),
    val userId: String? = null,
    val messageText: String = "",
    val dialog: DetailDialog = DetailDialog.NONE,
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val pendingStatus: IncidentStatus? = null,
    val pendingProofs: List<IncidentMedia> = emptyList(),
    val draftProofs: List<PickedMedia> = emptyList(),
    @StringRes val error: Int? = null,
    @StringRes val actionError: Int? = null
) {
    val status: IncidentStatus?
        get() = pendingStatus ?: incident?.status

    val hasPendingActions: Boolean
        get() = pendingStatus != null || pendingProofs.isNotEmpty()

    private val isOperator: Boolean
        get() = incident?.view == IncidentView.OPERATOR

    val hasMessages: Boolean
        get() = incident != null && incident.view != IncidentView.PUBLIC

    val canWrite: Boolean
        get() = hasMessages && status != IncidentStatus.CLOSED

    val canRequestInfo: Boolean
        get() = status == IncidentStatus.OPEN || status == IncidentStatus.IN_RESOLUTION

    val canAnswer: Boolean
        get() = status == IncidentStatus.INFO_REQUEST &&
                incident?.history?.lastOrNull { it.status == IncidentStatus.INFO_REQUEST }?.changedBy != userId

    val canStartWork: Boolean
        get() = isOperator && (status == IncidentStatus.OPEN ||
                (status == IncidentStatus.INFO_REQUEST && incident?.previousStatus == IncidentStatus.OPEN))

    val canAddProof: Boolean
        get() = isOperator && status == IncidentStatus.IN_RESOLUTION

    val isWorking: Boolean
        get() = isBusy

    val canResolve: Boolean
        get() = canAddProof && (draftProofs.isNotEmpty() || pendingProofs.isNotEmpty() ||
                incident?.media?.any { it.proof } == true)

    val canReopen: Boolean
        get() {
            val resolvedAt = incident?.resolvedAt ?: return false
            return incident.view == IncidentView.CITIZEN && status == IncidentStatus.RESOLVED &&
                    TimeUtils.millis(resolvedAt) + TimeUtils.REOPEN_WINDOW_MS > System.currentTimeMillis()
        }
}

class IncidentDetailViewModel(
    private val incidentId: Long,
    private val view: IncidentView,
    private val incidentRepository: IncidentRepository,
    private val mediaRepository: MediaRepository,
    private val uploadQueue: UploadQueue
) : ViewModel() {

    private val _state = MutableStateFlow(IncidentDetailUiState(userId = incidentRepository.currentUserId()))
    val state: StateFlow<IncidentDetailUiState> = _state.asStateFlow()
    private var subscribed = false

    init {
        if (view != IncidentView.PUBLIC) {
            subscribeMessagesAndUpdates()
        }
        if (view == IncidentView.OPERATOR) {
            watchActions()
        }
        refresh()
    }

    private fun subscribeMessagesAndUpdates() {
        if (subscribed) return
        subscribed = true
        loadMessages()
        viewModelScope.launch {
            incidentRepository.newMessages(incidentId).catch { }.collect { message ->
                _state.update { state ->
                    if (state.messages.any { it.id == message.id }) state
                    else state.copy(messages = state.messages + message)
                }
            }
        }
        viewModelScope.launch {
            incidentRepository.incidentUpdates(incidentId).catch { }.collect { refresh() }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val effectiveView = if (view == IncidentView.PUBLIC && incidentRepository.isAuthor(incidentId)) {
                subscribeMessagesAndUpdates()
                IncidentView.CITIZEN
            } else {
                view
            }
            val result = if (effectiveView == IncidentView.PUBLIC) incidentRepository.publicIncident(incidentId)
            else incidentRepository.incident(incidentId, effectiveView)
            result
                .onSuccess { detail -> _state.update { it.copy(incident = detail, isLoading = false) } }
                .onFailure { _state.update { it.copy(isLoading = false, error = R.string.error_load_incident) } }
        }
    }

    private fun loadMessages() {
        viewModelScope.launch {
            incidentRepository.messages(incidentId).onSuccess { list -> _state.update { it.copy(messages = list) } }
        }
    }

    fun onMessageChange(text: String) = _state.update { it.copy(messageText = text) }

    fun sendMessage() {
        val text = _state.value.messageText
        if (text.isBlank()) return
        action {
            val incident = _state.value.incident.takeIf { _state.value.canAnswer }
            incidentRepository.sendMessage(incidentId, text)
                .mapCatching { if (incident != null) changeBack(incident, text) }
                .onSuccess {
                    _state.update { it.copy(messageText = "") }
                    loadMessages()
                    if (incident != null) refresh()
                }
        }
    }

    fun openDialog(dialog: DetailDialog) = _state.update { it.copy(dialog = dialog, actionError = null) }

    fun closeDialog() = _state.update { it.copy(dialog = DetailDialog.NONE) }

    fun confirmDialog(text: String) {
        val dialog = _state.value.dialog
        closeDialog()
        action {
            when (dialog) {
                DetailDialog.REQUEST_INFO -> incidentRepository.sendMessage(incidentId, text)
                    .mapCatching { incidentRepository.changeStatus(incidentId, IncidentStatus.INFO_REQUEST, text).getOrThrow() }
                DetailDialog.REOPEN -> incidentRepository.changeStatus(incidentId, IncidentStatus.OPEN, text)
                DetailDialog.NONE -> Result.success(Unit)
            }.onSuccess {
                loadMessages()
                refresh()
            }
        }
    }

    private suspend fun changeBack(incident: IncidentDetail, text: String) {
        val back = incident.previousStatus ?: IncidentStatus.OPEN
        incidentRepository.changeStatus(incidentId, back, text).getOrThrow()
    }

    private fun watchActions() {
        viewModelScope.launch {
            uploadQueue.actionChanges().collect { loadPending() }
        }
    }

    private suspend fun loadPending() {
        val actions = withContext(Dispatchers.IO) { uploadQueue.pendingActions(incidentId) }
        val proofs = actions.flatMap { it.media }
            .filterNot { it.uploaded }
            .mapIndexed { index, item -> IncidentMedia(-(index + 1L), item.type, item.path, item.thumbPath, proof = true) }
        val hadPending = _state.value.hasPendingActions
        _state.update { it.copy(pendingStatus = actions.lastOrNull()?.status, pendingProofs = proofs) }
        if (hadPending && actions.isEmpty()) refresh()
    }

    private fun enqueue(action: PendingAction) {
        _state.update { it.copy(actionError = null) }
        viewModelScope.launch {
            withContext(Dispatchers.IO) { uploadQueue.enqueueAction(action) }
            loadPending()
        }
    }

    fun startWork() {
        val fromInfoRequest = _state.value.incident?.status == IncidentStatus.INFO_REQUEST
        enqueue(PendingAction(incidentId, IncidentStatus.IN_RESOLUTION, fromInfoRequest))
    }

    fun resolve() {
        val drafts = _state.value.draftProofs
        _state.update { it.copy(draftProofs = emptyList()) }
        enqueue(PendingAction(incidentId, IncidentStatus.RESOLVED, media = drafts))
    }

    fun onProofRemoved(media: PickedMedia) {
        mediaRepository.delete(media)
        _state.update { it.copy(draftProofs = it.draftProofs - media) }
    }

    override fun onCleared() {
        _state.value.draftProofs.forEach { mediaRepository.delete(it) }
        super.onCleared()
    }

    fun onProofPicked(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, actionError = null) }
            val media = mediaRepository.prepare(uri)
            if (media == null) {
                _state.update { it.copy(isBusy = false, actionError = R.string.error_action) }
                return@launch
            }
            _state.update { it.copy(isBusy = false, draftProofs = it.draftProofs + media) }
        }
    }

    private fun action(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, actionError = null) }
            val result = block()
            _state.update {
                it.copy(isBusy = false, actionError = if (result.isFailure) R.string.error_action else null)
            }
        }
    }
}
