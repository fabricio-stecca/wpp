package com.example.wpp.ui.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wpp.data.model.User
import com.example.wpp.data.repository.GroupRepository
import com.example.wpp.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreateGroupViewModel @Inject constructor(
    private val groupRepository: GroupRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateGroupUiState())
    val uiState: StateFlow<CreateGroupUiState> = _uiState.asStateFlow()

    private val _contacts = MutableStateFlow<List<User>>(emptyList())
    val contacts: StateFlow<List<User>> = _contacts.asStateFlow()

    private val _selectedContacts = MutableStateFlow<Set<String>>(emptySet())
    val selectedContacts: StateFlow<Set<String>> = _selectedContacts.asStateFlow()

    init {
        loadContacts()
    }

    private fun loadContacts() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingContacts = true)
            
            val result = userRepository.getAllUsers()
            result.fold(
                onSuccess = { users ->
                    _contacts.value = users
                    _uiState.value = _uiState.value.copy(
                        isLoadingContacts = false,
                        error = null
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoadingContacts = false,
                        error = error.message ?: "Erro ao carregar contatos"
                    )
                }
            )
        }
    }

    fun toggleContactSelection(userId: String) {
        val currentSelected = _selectedContacts.value.toMutableSet()
        if (currentSelected.contains(userId)) {
            currentSelected.remove(userId)
        } else {
            currentSelected.add(userId)
        }
        _selectedContacts.value = currentSelected
    }

    fun createGroup(name: String, description: String) {
        if (name.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Nome do grupo é obrigatório")
            return
        }

        if (_selectedContacts.value.isEmpty()) {
            _uiState.value = _uiState.value.copy(error = "Selecione pelo menos um contato")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isCreating = true, error = null)
            
            val result = groupRepository.createGroup(
                name = name,
                description = description,
                participantIds = _selectedContacts.value.toList()
            )
            
            result.fold(
                onSuccess = { groupId ->
                    _uiState.value = _uiState.value.copy(
                        isCreating = false,
                        groupCreated = true,
                        createdGroupId = groupId
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isCreating = false,
                        error = error.message ?: "Erro ao criar grupo"
                    )
                }
            )
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun clearGroupCreated() {
        _uiState.value = _uiState.value.copy(groupCreated = false, createdGroupId = null)
    }
}

data class CreateGroupUiState(
    val isLoadingContacts: Boolean = false,
    val isCreating: Boolean = false,
    val groupCreated: Boolean = false,
    val createdGroupId: String? = null,
    val error: String? = null
)
