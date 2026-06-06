package com.example.lr3.ui

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lr3.data.CharacterRepository
import com.example.lr3.model.Character
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import javax.inject.Inject

// --- UiState для списка ---
sealed class CharacterUiState {
    object Loading : CharacterUiState()
    data class Success(
        val characters: List<Character>,
        val endReached: Boolean = false,
        val paginationError: Boolean = false
    ) : CharacterUiState()
    object Empty : CharacterUiState()
    data class Error(val message: String) : CharacterUiState()
}

// --- UiState для деталки ---
sealed class CharacterDetailUiState {
    object Loading : CharacterDetailUiState()
    data class Success(val character: Character) : CharacterDetailUiState()
    data class Error(val message: String) : CharacterDetailUiState()
}

// --- ViewModel ---
@HiltViewModel
class CharacterViewModel @Inject constructor(
    private val repository: CharacterRepository
) : ViewModel() {

    var uiState by mutableStateOf<CharacterUiState>(CharacterUiState.Loading)
        private set

    var detailState by mutableStateOf<CharacterDetailUiState>(CharacterDetailUiState.Loading)
        private set

    var searchQuery by mutableStateOf("")
        private set

    var selectedStatus by mutableStateOf("")
        private set

    var favourites by mutableStateOf<List<Character>>(emptyList())
        private set

    private var currentPage = 1
    private var isLoading = false
    private var endReached = false
    private var characters = listOf<Character>()
    private var requestId = 0
    private var searchJob: Job? = null
    private var detailRequestId = 0

    init {
        loadInitial()
    }

    fun loadInitial() {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            currentPage = 1
            endReached = false
            characters = emptyList()
            loadFavourites()
            loadCharacters(loadMore = false)
        }
    }

    fun onSearchChange(query: String) {
        searchQuery = query
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(500)
            currentPage = 1
            endReached = false
            characters = emptyList()
            loadCharacters(loadMore = false)
        }
    }

    fun onStatusChange(status: String) {
        selectedStatus = status
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            currentPage = 1
            endReached = false
            characters = emptyList()
            loadCharacters(loadMore = false)
        }
    }

    private suspend fun loadFavourites() {
        try {
            favourites = repository.getFavourites()
        } catch (e: Exception) {
            favourites = emptyList()
        }
    }

    private suspend fun loadCharacters(loadMore: Boolean = false) {
        if (isLoading || endReached) return
        val currentRequest = ++requestId
        isLoading = true

        if (!loadMore) {
            uiState = CharacterUiState.Loading
        }

        try {
            val result = repository.searchCharacters(searchQuery, currentPage, selectedStatus)
            if (currentRequest != requestId) return

            if (result.isEmpty()) {
                endReached = true
                uiState = if (loadMore && characters.isNotEmpty()) {
                    CharacterUiState.Success(characters = characters, endReached = true)
                } else {
                    CharacterUiState.Empty
                }
                return
            }

            characters = if (loadMore) characters + result else result
            uiState = CharacterUiState.Success(characters = characters, endReached = endReached)
            currentPage++
        } catch (e: Exception) {
            if (!loadMore) {
                uiState = CharacterUiState.Error("Ошибка загрузки")
            } else {
                uiState = CharacterUiState.Success(
                    characters = characters,
                    endReached = endReached,
                    paginationError = true
                )
            }
        } finally {
            isLoading = false
        }
    }

    fun loadNextPage() {
        viewModelScope.launch {
            if (isLoading || endReached) return@launch
            loadCharacters(true)
        }
    }

    fun loadCharacter(id: Int) {
        viewModelScope.launch {
            val currentRequest = ++detailRequestId
            detailState = CharacterDetailUiState.Loading
            try {
                val result = repository.getCharacter(id)
                if (currentRequest != detailRequestId) return@launch
                detailState = CharacterDetailUiState.Success(result)
            } catch (e: Exception) {
                if (currentRequest != detailRequestId) return@launch
                detailState = CharacterDetailUiState.Error("Ошибка загрузки")
            }
        }
    }

    fun onFavouriteClick(character: Character) {
        viewModelScope.launch {
            try {
                repository.toggleFavourite(character)
                val newIsFav = !character.isFavourite

                // обновляем список
                val updated = characters.map {
                    if (it.id == character.id) it.copy(isFavourite = newIsFav) else it
                }
                characters = updated
                val state = uiState
                if (state is CharacterUiState.Success) {
                    uiState = state.copy(characters = updated)
                }

                // обновляем деталку если открыта
                val det = detailState
                if (det is CharacterDetailUiState.Success && det.character.id == character.id) {
                    detailState = CharacterDetailUiState.Success(
                        det.character.copy(isFavourite = newIsFav)
                    )
                }

                loadFavourites()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun retry() {
        loadInitial()
    }
}