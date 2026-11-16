package pt.isec.a2024152576.cityfix.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.data.CategoryRepository
import pt.isec.a2024152576.cityfix.model.Category

data class CategoriesUiState(
    val isLoading: Boolean = true,
    val categories: List<Category> = emptyList(),
    val errorMessage: String? = null,
    val showCreateDialog: Boolean = false,
    val isCreating: Boolean = false
)

class CategoriesViewModel(
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CategoriesUiState())
    val state: StateFlow<CategoriesUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            categoryRepository.all()
                .onSuccess { list ->
                    _state.update { it.copy(isLoading = false, categories = list) }
                }
                .onFailure { e ->
                    _state.update { it.copy(isLoading = false, errorMessage = e.localizedMessage) }
                }
        }
    }

    fun toggleCategory(categoryId: Long, active: Boolean) {
        viewModelScope.launch {
            _state.update { s ->
                s.copy(categories = s.categories.map {
                    if (it.id == categoryId) it.copy(active = active) else it
                })
            }
            categoryRepository.toggle(categoryId, active).onFailure {
                refresh()
            }
        }
    }

    fun openCreateDialog() {
        _state.update { it.copy(showCreateDialog = true) }
    }

    fun closeCreateDialog() {
        _state.update { it.copy(showCreateDialog = false) }
    }

    fun createCategory(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(isCreating = true) }
            val result = categoryRepository.create(name)
            result.onSuccess {
                _state.update { it.copy(isCreating = false, showCreateDialog = false) }
                refresh()
            }.onFailure { e ->
                _state.update { it.copy(isCreating = false, errorMessage = e.localizedMessage ?: "Failed to create category") }
            }
        }
    }
}
