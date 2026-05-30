package com.example.lr3.ui

import com.example.lr3.model.Character

sealed class CharacterUiState {
    object Loading : CharacterUiState()
    data class Success(val characters: List<Character>) : CharacterUiState()
    object Empty : CharacterUiState()
    data class Error(val message: String) : CharacterUiState()
}