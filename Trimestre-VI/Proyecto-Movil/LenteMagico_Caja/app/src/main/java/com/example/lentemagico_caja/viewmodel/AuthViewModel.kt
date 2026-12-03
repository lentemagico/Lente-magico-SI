package com.example.lentemagico_caja.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lentemagico_caja.data.local.TokenManager
import com.example.lentemagico_caja.data.model.LoggedInUser
import com.example.lentemagico_caja.data.remote.ApiService
import com.example.lentemagico_caja.data.remote.LoginRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.HttpException

class AuthViewModel(
    private val apiService: ApiService,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState

    fun login(correo: String, contrasenia: String) {
        if (correo.isBlank() || contrasenia.isBlank()) {
            _uiState.value = AuthUiState.Error("Completa todos los campos")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val response = apiService.login(
                    LoginRequest(
                        correo = correo.trim(),
                        contrasenia = contrasenia
                    )
                )

                val token = response.data?.token
                val user = response.data?.user

                if (response.success && !token.isNullOrBlank() && user != null) {
                    val autorizaciones = user.autorizacion.orEmpty()
                    val tieneAccesoCaja = autorizaciones.isEmpty() || autorizaciones.any {
                        it.id == 5 ||
                                it.nombre.equals("Caja", ignoreCase = true) ||
                                it.nombre.equals("Cajero", ignoreCase = true) ||
                                it.nombre.equals("Administrador", ignoreCase = true)
                    }

                    if (!tieneAccesoCaja) {
                        _uiState.value = AuthUiState.Error("Acceso denegado: el usuario no tiene autorización de Caja")
                        return@launch
                    }

                    val rolNombre = autorizaciones.firstOrNull()?.nombre ?: "Caja"

                    tokenManager.saveToken(token)
                    tokenManager.saveUserId(user.id.toString())

                    _uiState.value = AuthUiState.Success(
                        LoggedInUser(
                            userId = user.id.toString(),
                            displayName = user.correo ?: correo.trim(),
                            rol = rolNombre
                        )
                    )
                } else {
                    _uiState.value = AuthUiState.Error(response.message ?: "Credenciales incorrectas")
                }
            } catch (e: HttpException) {
                val raw = e.response()?.errorBody()?.string()
                val msgBackend = try {
                    JSONObject(raw ?: "{}").optString("message")
                } catch (_: Exception) {
                    ""
                }
                val msg = msgBackend.ifBlank {
                    when (e.code()) {
                        401 -> "Correo o contraseña incorrectos"
                        422 -> "Verifica el formato del correo y que la contraseña tenga al menos 6 caracteres"
                        else -> "Error del servidor (${e.code()})"
                    }
                }
                _uiState.value = AuthUiState.Error(msg)
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error("Error de conexión con Laravel: ${e.message}")
            }
        }
    }

    fun resetState() {
        _uiState.value = AuthUiState.Idle
    }
}