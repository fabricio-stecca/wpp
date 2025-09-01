package com.example.wpp.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wpp.data.model.Message
import com.example.wpp.data.model.MessageType
import com.example.wpp.data.repository.AuthRepository
import com.example.wpp.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private var currentChatId = ""

    fun loadChat(chatId: String) {
        currentChatId = chatId
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            try {
                // Carregar informações do usuário atual e nome do chat
                val currentUser = authRepository.getCurrentUser()
                val currentUserId = currentUser?.id ?: ""
                
                val chatNameResult = chatRepository.getChatName(chatId)
                val chatName = chatNameResult.getOrElse { "Chat" }
                
                combine(
                    chatRepository.getChatMessages(chatId),
                    searchQuery
                ) { messages, query ->
                    if (query.isBlank()) {
                        messages
                    } else {
                        messages.filter { it.content.contains(query, ignoreCase = true) }
                    }
                }.collect { filteredMessages ->
                    val pinnedMessages = filteredMessages.filter { it.isPinned }
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        messages = filteredMessages,
                        pinnedMessages = pinnedMessages,
                        currentUserId = currentUserId,
                        chatName = chatName,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Erro ao carregar mensagens"
                )
            }
        }
    }

    fun sendMessage(content: String, messageType: MessageType = MessageType.TEXT) {
        viewModelScope.launch {
            val currentUser = authRepository.getCurrentUser() ?: return@launch
            
            val message = Message(
                chatId = currentChatId,
                senderId = currentUser.id,
                senderName = currentUser.name,
                content = content,
                messageType = messageType,
                timestamp = System.currentTimeMillis()
            )

            val result = chatRepository.sendMessage(message)
            result.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    error = error.message ?: "Erro ao enviar mensagem"
                )
            }
        }
    }

    fun pinMessage(messageId: String) {
        viewModelScope.launch {
            val result = chatRepository.pinMessage(messageId, currentChatId)
            result.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    error = error.message ?: "Erro ao fixar mensagem"
                )
            }
        }
    }

    fun unpinMessage(messageId: String) {
        viewModelScope.launch {
            val result = chatRepository.unpinMessage(messageId, currentChatId)
            result.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    error = error.message ?: "Erro ao desfixar mensagem"
                )
            }
        }
    }

    fun searchMessages(query: String) {
        _searchQuery.value = query
    }

    fun clearSearch() {
        _searchQuery.value = ""
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}

data class ChatUiState(
    val isLoading: Boolean = false,
    val messages: List<Message> = emptyList(),
    val pinnedMessages: List<Message> = emptyList(),
    val currentUserId: String = "",
    val chatName: String = "",
    val error: String? = null
)
