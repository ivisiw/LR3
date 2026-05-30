package com.example.lr3.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.lr3.data.CharacterRepository
import com.example.lr3.model.Character
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CharacterListState(
    val characters: List<Character> = emptyList(),
    val searchQuery: String = "",
    val selectedStatus: String = "",
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val loadMoreError: String? = null,
    val isEmpty: Boolean = false,
    val currentPage: Int = 1,
    val endReached: Boolean = false
)

sealed class CharacterDetailUiState {
    object Loading : CharacterDetailUiState()
    data class Success(val character: Character) : CharacterDetailUiState()
    data class Error(val message: String) : CharacterDetailUiState()
}

class CharacterViewModel(
    private val repository: CharacterRepository
) : ViewModel() {

    private val _listState = MutableStateFlow(CharacterListState())
    val listState: StateFlow<CharacterListState> = _listState.asStateFlow()

    private val _detailState = MutableStateFlow<CharacterDetailUiState>(CharacterDetailUiState.Loading)
    val detailState: StateFlow<CharacterDetailUiState> = _detailState.asStateFlow()

    private var searchJob: Job? = null
    private var loadJob: Job? = null

    init {
        loadInitial()
    }

    fun loadInitial() {
        _listState.update {
            it.copy(
                currentPage = 1,
                endReached = false,
                characters = emptyList(),
                error = null,
                isEmpty = false
            )
        }
        load(loadMore = false)
    }

    fun onSearchChange(query: String) {
        _listState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(500)
            _listState.update {
                it.copy(currentPage = 1, endReached = false, characters = emptyList())
            }
            load(loadMore = false)
        }
    }

    fun onStatusChange(status: String) {
        _listState.update {
            it.copy(
                selectedStatus = status,
                currentPage = 1,
                endReached = false,
                characters = emptyList()
            )
        }
        load(loadMore = false)
    }

    fun loadNextPage() {
        val state = _listState.value
        if (state.isLoading || state.isLoadingMore || state.endReached) return
        load(loadMore = true)
    }

    fun retry() = loadInitial()

    fun retryLoadMore() = load(loadMore = true)

    private fun load(loadMore: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val state = _listState.value

            if (loadMore) {
                _listState.update { it.copy(isLoadingMore = true, loadMoreError = null) }
            } else {
                _listState.update { it.copy(isLoading = true, error = null, isEmpty = false) }
            }

            try {
                val result = repository.searchCharacters(
                    query = state.searchQuery,
                    page = if (loadMore) state.currentPage else 1,
                    status = state.selectedStatus
                )

                if (result.isEmpty()) {
                    _listState.update {
                        it.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            endReached = true,
                            isEmpty = !loadMore && it.characters.isEmpty()
                        )
                    }
                } else {
                    _listState.update {
                        val newList = if (loadMore) it.characters + result else result
                        it.copy(
                            characters = newList,
                            isLoading = false,
                            isLoadingMore = false,
                            currentPage = (if (loadMore) it.currentPage else 1) + 1,
                            isEmpty = false
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (loadMore) {
                    _listState.update {
                        it.copy(isLoadingMore = false, loadMoreError = "Не удалось загрузить страницу")
                    }
                } else {
                    _listState.update {
                        it.copy(isLoading = false, error = "Ошибка загрузки")
                    }
                }
            }
        }
    }

    fun loadCharacter(id: Int) {
        viewModelScope.launch {
            _detailState.value = CharacterDetailUiState.Loading
            try {
                val result = repository.getCharacter(id)
                _detailState.value = CharacterDetailUiState.Success(result)
            } catch (_: Exception) {
                _detailState.value = CharacterDetailUiState.Error("Ошибка загрузки")
            }
        }
    }

    class Factory(private val repository: CharacterRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CharacterViewModel(repository) as T
        }
    }
}