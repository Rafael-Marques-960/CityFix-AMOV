package pt.isec.a2024152576.cityfix.viewmodel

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
import pt.isec.a2024152576.cityfix.model.Category

data class CategoriesUiState(
    val isLoading: Boolean = true,
    val categories: List<Category> = emptyList(),
    @StringRes val errorRes: Int? = null,
    val showCreateDialog: Boolean = false,
    val editingCategory: Category? = null,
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
            _state.update { it.copy(isLoading = true, errorRes = null) }
            categoryRepository.all()
                .onSuccess { list ->
                    _state.update { it.copy(isLoading = false, categories = list) }
                }
                .onFailure {
                    _state.update { it.copy(isLoading = false, errorRes = R.string.error_load_categories) }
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
        _state.update { it.copy(showCreateDialog = true, errorRes = null) }
    }

    fun closeCreateDialog() {
        _state.update { it.copy(showCreateDialog = false, errorRes = null) }
    }

    fun openEditDialog(category: Category) {
        _state.update { it.copy(editingCategory = category, errorRes = null) }
    }

    fun closeEditDialog() {
        _state.update { it.copy(editingCategory = null, errorRes = null) }
    }

    fun createCategory(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(isCreating = true, errorRes = null) }
            categoryRepository.create(name).onSuccess {
                _state.update { it.copy(isCreating = false, showCreateDialog = false) }
                refresh()
            }.onFailure { e ->
                val err = if (e.message?.contains("23505") == true) {
                    R.string.error_category_duplicate
                } else {
                    R.string.error_category_create
                }
                _state.update { it.copy(isCreating = false, errorRes = err) }
            }
        }
    }

    fun renameCategory(categoryId: Long, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(isCreating = true, errorRes = null) }
            categoryRepository.rename(categoryId, name).onSuccess {
                _state.update { it.copy(isCreating = false, editingCategory = null) }
                refresh()
            }.onFailure { e ->
                val err = if (e.message?.contains("23505") == true) {
                    R.string.error_category_duplicate
                } else {
                    R.string.error_category_rename
                }
                _state.update { it.copy(isCreating = false, errorRes = err) }
            }
        }
    }
}
