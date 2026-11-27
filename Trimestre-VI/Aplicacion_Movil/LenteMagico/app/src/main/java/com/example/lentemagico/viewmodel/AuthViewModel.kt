package com.example.lentemagico.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lentemagico.data.local.TokenManager
import com.example.lentemagico.data.model.LoggedInUser
import com.example.lentemagico.data.remote.ApiService
import com.example.lentemagico.data.remote.LoginRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

class AuthViewModel(
    private val api: ApiService,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState

    fun login(correo: String, contrasenia: String) {
        if (correo.isBlank() || contrasenia.isBlank()) {
            _uiState.value = AuthUiState.Error("Completa todos los campos")
            return
        }
        if (contrasenia.length < 6) {
            _uiState.value = AuthUiState.Error("La contraseña debe tener al menos 6 caracteres")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val response = api.login(LoginRequest(correo.trim(), contrasenia))
                val data = response.data
                if (!response.success || data == null) {
                    _uiState.value = AuthUiState.Error("No se pudo iniciar sesión")
                    return@launch
                }

                tokenManager.saveToken(data.token)

                val u = data.user
                val rol = u.autorizacion
                    ?.mapNotNull { it.nombre }
                    ?.joinToString(", ")
                    ?.ifBlank { null }
                    ?: "usuario"

                _uiState.value = AuthUiState.Success(
                    LoggedInUser(
                        userId = u.id,
                        displayName = u.correo ?: correo.trim(),
                        rol = rol
                    )
                )
            } catch (e: HttpException) {
                _uiState.value = AuthUiState.Error(parseError(e))
            } catch (e: IOException) {
                _uiState.value = AuthUiState.Error("Sin conexión con el servidor")
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error("Error inesperado: ${e.message}")
            }
        }
    }


    private fun parseError(e: HttpException): String {
        return try {
            val body = e.response()?.errorBody()?.string() ?: ""
            val json = JSONObject(body)
            val errors = json.optJSONObject("errors")
            if (errors != null && errors.keys().hasNext()) {
                val firstKey = errors.keys().next()
                errors.getJSONArray(firstKey).getString(0)
            } else {
                json.optString("message", "").ifBlank { "Error del servidor (${e.code()})" }
            }
        } catch (_: Exception) {
            "Error del servidor (${e.code()})"
        }
    }

    // Comprueba que el token guardado siga siendo válido (los JWT expiran)
    fun hasSession(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            if (tokenManager.getToken() == null) {
                onResult(false)
                return@launch
            }
            try {
                api.me()
                onResult(true)
            } catch (e: HttpException) {
                if (e.code() == 401) {
                    tokenManager.clearToken()
                    onResult(false)
                } else {
                    onResult(true)
                }
            } catch (e: IOException) {
                onResult(true) // sin red: confiamos en el token guardado
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            try {
                api.logout() // invalida el JWT en Laravel
            } catch (_: Exception) {
                // si falla la red, igual cerramos sesión localmente
            }
            tokenManager.clearToken()
            onDone()
        }
    }

    fun resetState() {
        _uiState.value = AuthUiState.Idle
    }
}