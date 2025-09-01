package com.example.wpp.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wpp.data.model.Chat
import com.example.wpp.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatListViewModel @Inject constructor(
    private val chatRepository: ChatRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatListUiState())
    val uiState: StateFlow<ChatListUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    init {
        loadChats()
    }

    private fun loadChats() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            try {
                chatRepository.getUserChats()
                    .combine(searchQuery) { chats, query ->
                        if (query.isBlank()) {
                            chats
                        } else {
                            chats.filter { chat ->
                                chat.displayName.contains(query, ignoreCase = true) ||
                                chat.groupName.contains(query, ignoreCase = true) ||
                                chat.lastMessage.contains(query, ignoreCase = true)
                            }
                        }
                    }
                    .collect { filteredChats ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            chats = filteredChats,
                            error = null
                        )
                    }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Erro ao carregar chats"
                )
            }
        }
    }

    fun searchChats(query: String) {
        _searchQuery.value = query
    }

    fun clearSearch() {
        _searchQuery.value = ""
    }

    fun refresh() {
        loadChats()
    }
}

data class ChatListUiState(
    val isLoading: Boolean = false,
    val chats: List<Chat> = emptyList(),
    val error: String? = null
)
