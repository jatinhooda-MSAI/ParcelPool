package com.parcelpool.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.parcelpool.data.model.UserProfile
import com.parcelpool.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val profile: UserProfile?  = null,
    val isLoading: Boolean     = true,
    val isSaving: Boolean      = false,
    val error: String?         = null,
    val saveSuccess: Boolean   = false
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    val editName  = MutableStateFlow("")
    val editPhone = MutableStateFlow("")

    init { loadProfile() }

    fun loadProfile() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val userId  = authRepository.currentUserId() ?: return@launch
                val profile = authRepository.fetchProfile(userId)
                editName.value  = profile.name
                editPhone.value = profile.phone ?: ""
                _state.value = ProfileUiState(profile = profile, isLoading = false)
            } catch (e: Exception) {
                _state.value = ProfileUiState(isLoading = false, error = e.message)
            }
        }
    }

    fun saveProfile() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null, saveSuccess = false)
            try {
                val userId = authRepository.currentUserId() ?: return@launch
                authRepository.updateProfile(userId, editName.value.trim(), editPhone.value.trim().ifBlank { null })
                _state.value = _state.value.copy(isSaving = false, saveSuccess = true)
            } catch (e: Exception) {
                _state.value = _state.value.copy(isSaving = false, error = e.message)
            }
        }
    }

    fun dismissSaveSuccess() { _state.value = _state.value.copy(saveSuccess = false) }

    fun signOut(onComplete: () -> Unit) {
        viewModelScope.launch {
            try { authRepository.signOut() } catch (_: Exception) {}
            onComplete()
        }
    }
}
