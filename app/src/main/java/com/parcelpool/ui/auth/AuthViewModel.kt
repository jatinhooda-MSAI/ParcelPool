package com.parcelpool.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.parcelpool.data.model.UserRole
import com.parcelpool.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class AuthUiState {
    object Idle    : AuthUiState()
    object Loading : AuthUiState()
    object Success : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    // Form state
    val name     = MutableStateFlow("")
    val email    = MutableStateFlow("")
    val password = MutableStateFlow("")
    val role     = MutableStateFlow(UserRole.SENDER)

    fun onNameChange(v: String)     { name.value     = v; resetError() }
    fun onEmailChange(v: String)    { email.value    = v; resetError() }
    fun onPasswordChange(v: String) { password.value = v; resetError() }
    fun onRoleChange(v: UserRole)   { role.value     = v }

    private fun resetError() {
        if (_uiState.value is AuthUiState.Error) _uiState.value = AuthUiState.Idle
    }

    // ── Login ────────────────────────────────────────────────────────────────

    fun login() {
        if (email.value.isBlank() || password.value.isBlank()) {
            _uiState.value = AuthUiState.Error("Please enter your email and password.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                authRepository.signIn(email.value.trim(), password.value)
                _uiState.value = AuthUiState.Success
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message?.take(120) ?: "Login failed.")
            }
        }
    }

    // ── Register ─────────────────────────────────────────────────────────────

    fun register() {
        when {
            name.value.isBlank()     -> { _uiState.value = AuthUiState.Error("Name is required."); return }
            email.value.isBlank()    -> { _uiState.value = AuthUiState.Error("Email is required."); return }
            password.value.length < 6 -> { _uiState.value = AuthUiState.Error("Password must be at least 6 characters."); return }
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                authRepository.signUp(name.value.trim(), email.value.trim(), password.value, role.value)
                _uiState.value = AuthUiState.Success
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message?.take(120) ?: "Registration failed.")
            }
        }
    }

    fun resetState() { _uiState.value = AuthUiState.Idle }
}
