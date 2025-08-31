package com.example.wpp.ui.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wpp.data.model.User
import com.example.wpp.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadUserProfile()
    }

    private fun loadUserProfile() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            val result = userRepository.getCurrentUserData()
            result.fold(
                onSuccess = { user ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        user = user,
                        error = null
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Erro ao carregar perfil"
                    )
                }
            )
        }
    }

    fun updateProfile(name: String, status: String, phoneNumber: String) {
        viewModelScope.launch {
            val currentUser = _uiState.value.user ?: return@launch
            
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            val updatedUser = currentUser.copy(
                name = name,
                status = status,
                phoneNumber = phoneNumber
            )
            
            val result = userRepository.updateUserProfile(updatedUser)
            result.fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        user = updatedUser,
                        profileUpdated = true
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Erro ao atualizar perfil"
                    )
                }
            )
        }
    }

    fun uploadProfileImage(imageUri: Uri) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isUploadingImage = true)
            
            val result = userRepository.uploadProfileImage(imageUri)
            result.fold(
                onSuccess = { imageUrl ->
                    val currentUser = _uiState.value.user ?: return@launch
                    val updatedUser = currentUser.copy(profileImageUrl = imageUrl)
                    
                    // Atualizar o perfil com a nova imagem
                    updateUserImageUrl(updatedUser)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isUploadingImage = false,
                        error = error.message ?: "Erro ao fazer upload da imagem"
                    )
                }
            )
        }
    }

    private fun updateUserImageUrl(user: User) {
        viewModelScope.launch {
            val result = userRepository.updateUserProfile(user)
            result.fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isUploadingImage = false,
                        user = user,
                        profileUpdated = true
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isUploadingImage = false,
                        error = error.message ?: "Erro ao atualizar perfil"
                    )
                }
            )
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun clearProfileUpdated() {
        _uiState.value = _uiState.value.copy(profileUpdated = false)
    }
}

data class ProfileUiState(
    val isLoading: Boolean = false,
    val isUploadingImage: Boolean = false,
    val user: User? = null,
    val error: String? = null,
    val profileUpdated: Boolean = false
)
