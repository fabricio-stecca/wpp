package com.example.wpp.ui.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wpp.data.model.Contact
import com.example.wpp.data.model.User
import com.example.wpp.data.repository.UserRepository
import com.example.wpp.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ContactsViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val chatRepository: ChatRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContactsUiState())
    val uiState: StateFlow<ContactsUiState> = _uiState.asStateFlow()

    fun loadContacts() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                userRepository.getContacts().collect { contacts ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        contacts = contacts
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Erro ao carregar contatos"
                )
            }
        }
    }

    fun searchContacts(query: String) {
        if (query.isEmpty()) {
            _uiState.value = _uiState.value.copy(searchResults = emptyList())
            return
        }

        val filteredContacts = _uiState.value.contacts.filter { contact ->
            contact.name.contains(query, ignoreCase = true) ||
            contact.email.contains(query, ignoreCase = true) ||
            contact.phoneNumber.contains(query, ignoreCase = true)
        }
        
        _uiState.value = _uiState.value.copy(searchResults = filteredContacts)
    }

    fun searchUsers(query: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSearchingUsers = true, error = null)
            try {
                val users = userRepository.searchUsers(query)
                _uiState.value = _uiState.value.copy(
                    isSearchingUsers = false,
                    userSearchResults = users
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSearchingUsers = false,
                    error = e.message ?: "Erro ao buscar usuários"
                )
            }
        }
    }

    fun addContact(userId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                // Find the user in search results
                val userToAdd = _uiState.value.userSearchResults.find { it.id == userId }
                if (userToAdd != null) {
                    val result = userRepository.addContact(userToAdd)
                    result.fold(
                        onSuccess = { contactId ->
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                userSearchResults = emptyList()
                            )
                            // O Flow já vai atualizar automaticamente quando os dados mudarem no Firebase
                        },
                        onFailure = { error ->
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                error = error.message ?: "Erro ao adicionar contato"
                            )
                        }
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Usuário não encontrado"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Erro ao adicionar contato"
                )
            }
        }
    }

    fun removeContact(userId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val result = userRepository.removeContact(userId)
                result.fold(
                    onSuccess = {
                        // O Flow já vai atualizar automaticamente quando os dados mudarem no Firebase
                    },
                    onFailure = { error ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = error.message ?: "Erro ao remover contato"
                        )
                    }
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Erro ao remover contato"
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    fun startChatWithContact(userId: String, onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            val result = chatRepository.getOrCreateChat(userId)
            result.onSuccess { chatId ->
                onSuccess(chatId)
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    error = error.message ?: "Erro ao iniciar conversa"
                )
            }
        }
    }
}

data class ContactsUiState(
    val isLoading: Boolean = false,
    val contacts: List<Contact> = emptyList(),
    val searchResults: List<Contact> = emptyList(),
    val userSearchResults: List<User> = emptyList(),
    val isSearchingUsers: Boolean = false,
    val error: String? = null
)
