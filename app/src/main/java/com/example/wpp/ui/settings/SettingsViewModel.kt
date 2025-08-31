package com.example.wpp.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wpp.data.repository.AuthRepository
import com.example.wpp.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun updatePassword(currentPassword: String, newPassword: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            // Primeiro verificar senha atual fazendo login
            val currentUser = authRepository.getCurrentUser()
            if (currentUser?.email != null) {
                val signInResult = authRepository.signInWithEmail(currentUser.email, currentPassword)
                
                signInResult.fold(
                    onSuccess = {
                        // Se login funcionou, atualizar senha
                        updateUserPassword(newPassword)
                    },
                    onFailure = { error ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = "Senha atual incorreta"
                        )
                    }
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Usuário não encontrado"
                )
            }
        }
    }

    private fun updateUserPassword(newPassword: String) {
        viewModelScope.launch {
            val result = userRepository.updatePassword(newPassword)
            result.fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        passwordChangeSuccess = true
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Erro ao atualizar senha"
                    )
                }
            )
        }
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        updatePassword(currentPassword, newPassword)
    }

    fun logout() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            authRepository.signOut()
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                logoutSuccess = true
            )
        }
    }

    fun clearPasswordChangeSuccess() {
        _uiState.value = _uiState.value.copy(passwordChangeSuccess = false)
    }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            authRepository.signOut()
            _uiState.value = SettingsUiState()
            onSignedOut()
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun clearPasswordUpdated() {
        _uiState.value = _uiState.value.copy(passwordChangeSuccess = false)
    }
}

data class SettingsUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val passwordChangeSuccess: Boolean = false,
    val logoutSuccess: Boolean = false
)
