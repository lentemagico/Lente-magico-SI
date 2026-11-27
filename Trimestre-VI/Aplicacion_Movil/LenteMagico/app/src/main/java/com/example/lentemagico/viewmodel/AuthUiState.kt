package com.example.lentemagico.viewmodel

import com.example.lentemagico.data.model.LoggedInUser

sealed class AuthUiState {
    object Idle : AuthUiState()
    object Loading : AuthUiState()
    data class Success(val user: LoggedInUser) : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}