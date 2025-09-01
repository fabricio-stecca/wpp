package com.example.wpp.ui.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wpp.data.model.Group
import com.example.wpp.data.model.User
import com.example.wpp.data.repository.GroupRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GroupManagementViewModel @Inject constructor(
    private val groupRepository: GroupRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GroupManagementUiState())
    val uiState: StateFlow<GroupManagementUiState> = _uiState.asStateFlow()

    private val _groupDetails = MutableStateFlow<Group?>(null)
    val groupDetails: StateFlow<Group?> = _groupDetails.asStateFlow()

    private val _participants = MutableStateFlow<List<User>>(emptyList())
    val participants: StateFlow<List<User>> = _participants.asStateFlow()

    fun loadGroupDetails(groupId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            val result = groupRepository.getGroupDetails(groupId)
            result.fold(
                onSuccess = { group ->
                    _groupDetails.value = group
                    loadParticipants(groupId)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Erro ao carregar grupo"
                    )
                }
            )
        }
    }

    private fun loadParticipants(groupId: String) {
        viewModelScope.launch {
            val result = groupRepository.getGroupParticipants(groupId)
            result.fold(
                onSuccess = { users ->
                    _participants.value = users
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = null
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Erro ao carregar participantes"
                    )
                }
            )
        }
    }

    fun updateGroupInfo(groupId: String, name: String, description: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isUpdating = true)
            
            val result = groupRepository.updateGroupInfo(groupId, name, description)
            result.fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isUpdating = false,
                        updateSuccess = true
                    )
                    loadGroupDetails(groupId)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isUpdating = false,
                        error = error.message ?: "Erro ao atualizar grupo"
                    )
                }
            )
        }
    }

    fun removeParticipant(groupId: String, participantId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isUpdating = true)
            
            val result = groupRepository.removeParticipant(groupId, participantId)
            result.fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isUpdating = false,
                        updateSuccess = true
                    )
                    loadParticipants(groupId)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isUpdating = false,
                        error = error.message ?: "Erro ao remover participante"
                    )
                }
            )
        }
    }

    fun leaveGroup(groupId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isUpdating = true)
            
            val result = groupRepository.leaveGroup(groupId)
            result.fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isUpdating = false,
                        leftGroup = true
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isUpdating = false,
                        error = error.message ?: "Erro ao sair do grupo"
                    )
                }
            )
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun clearUpdateSuccess() {
        _uiState.value = _uiState.value.copy(updateSuccess = false)
    }

    fun clearLeftGroup() {
        _uiState.value = _uiState.value.copy(leftGroup = false)
    }
}

data class GroupManagementUiState(
    val isLoading: Boolean = false,
    val isUpdating: Boolean = false,
    val updateSuccess: Boolean = false,
    val leftGroup: Boolean = false,
    val error: String? = null
)
