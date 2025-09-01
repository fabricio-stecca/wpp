package com.example.wpp.data.repository

import com.example.wpp.data.model.Chat
import com.example.wpp.data.model.Message
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val database: FirebaseDatabase,
    private val auth: FirebaseAuth
) {
    
    private val chatsRef = database.getReference("chats")
    private val messagesRef = database.getReference("messages")
    
    fun getUserChats(): Flow<List<Chat>> = callbackFlow {
        val currentUserId = auth.currentUser?.uid ?: return@callbackFlow
        
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                launch {
                    val chats = mutableListOf<Chat>()
                    for (chatSnapshot in snapshot.children) {
                        val chat = chatSnapshot.getValue(Chat::class.java)
                        if (chat != null && chat.participants.contains(currentUserId)) {
                            chats.add(chat)
                        }
                    }
                    
                    // Preencher informações de exibição para cada chat
                    val chatsWithDisplayInfo = chats.map { chat ->
                        enrichChatWithDisplayInfo(chat, currentUserId)
                    }
                    
                    // Ordenar por última mensagem
                    val sortedChats = chatsWithDisplayInfo.sortedByDescending { it.lastMessageTime }
                    trySend(sortedChats)
                }
            }
            
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        
        chatsRef.addValueEventListener(listener)
        
        awaitClose {
            chatsRef.removeEventListener(listener)
        }
    }
    
    private suspend fun enrichChatWithDisplayInfo(chat: Chat, currentUserId: String): Chat {
        return try {
            if (chat.isGroup) {
                // Para grupos, usar o nome do grupo
                chat.copy(
                    displayName = chat.groupName.ifEmpty { "Grupo" },
                    displayImageUrl = chat.groupImageUrl
                )
            } else {
                // Para chats individuais, buscar informações do outro usuário
                val otherUserId = chat.participants.find { it != currentUserId }
                if (otherUserId != null) {
                    val userSnapshot = database.getReference("users").child(otherUserId).get().await()
                    val userName = userSnapshot.child("name").getValue(String::class.java) ?: "Usuário"
                    val userImageUrl = userSnapshot.child("profileImageUrl").getValue(String::class.java) ?: ""
                    
                    chat.copy(
                        displayName = userName,
                        displayImageUrl = userImageUrl
                    )
                } else {
                    chat.copy(displayName = "Contato")
                }
            }
        } catch (e: Exception) {
            // Em caso de erro, retornar com nome padrão
            chat.copy(displayName = if (chat.isGroup) "Grupo" else "Contato")
        }
    }
    
    fun getChatMessages(chatId: String): Flow<List<Message>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val messages = mutableListOf<Message>()
                for (messageSnapshot in snapshot.children) {
                    val message = messageSnapshot.getValue(Message::class.java)
                    if (message != null) {
                        messages.add(message)
                    }
                }
                // Ordenar por timestamp
                messages.sortBy { it.timestamp }
                trySend(messages)
            }
            
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        
        messagesRef.child(chatId).addValueEventListener(listener)
        
        awaitClose {
            messagesRef.child(chatId).removeEventListener(listener)
        }
    }
    
    suspend fun sendMessage(message: Message): Result<Unit> {
        return try {
            val messageId = messagesRef.child(message.chatId).push().key ?: return Result.failure(Exception("Erro ao gerar ID da mensagem"))
            val messageWithId = message.copy(id = messageId)
            
            // Salvar mensagem
            messagesRef.child(message.chatId).child(messageId).setValue(messageWithId).await()
            
            // Atualizar última mensagem do chat
            updateLastMessage(message.chatId, messageWithId)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private suspend fun updateLastMessage(chatId: String, message: Message) {
        try {
            val updates = mapOf(
                "lastMessage" to message.content,
                "lastMessageTime" to message.timestamp,
                "lastMessageSenderId" to message.senderId
            )
            chatsRef.child(chatId).updateChildren(updates).await()
        } catch (e: Exception) {
            // Log error
        }
    }
    
    suspend fun createChat(participantIds: List<String>, isGroup: Boolean = false, groupName: String = ""): Result<String> {
        return try {
            val chatId = chatsRef.push().key ?: return Result.failure(Exception("Erro ao gerar ID do chat"))
            val chat = Chat(
                id = chatId,
                participants = participantIds,
                isGroup = isGroup,
                groupName = groupName,
                createdAt = System.currentTimeMillis()
            )
            
            chatsRef.child(chatId).setValue(chat).await()
            Result.success(chatId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getOrCreateChat(otherUserId: String): Result<String> {
        return try {
            val currentUserId = auth.currentUser?.uid ?: return Result.failure(Exception("Usuário não autenticado"))
            
            // Buscar conversas existentes
            val snapshot = chatsRef.get().await()
            for (chatSnapshot in snapshot.children) {
                val chat = chatSnapshot.getValue(Chat::class.java)
                if (chat != null && 
                    !chat.isGroup && 
                    chat.participants.contains(currentUserId) && 
                    chat.participants.contains(otherUserId)) {
                    return Result.success(chat.id)
                }
            }
            
            // Se não existe, criar nova conversa
            val participants = listOf(currentUserId, otherUserId)
            return createChat(participants)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getChatInfo(chatId: String): Result<Chat> {
        return try {
            val snapshot = chatsRef.child(chatId).get().await()
            val chat = snapshot.getValue(Chat::class.java)
            if (chat != null) {
                Result.success(chat)
            } else {
                Result.failure(Exception("Chat não encontrado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getChatName(chatId: String): Result<String> {
        return try {
            val currentUserId = auth.currentUser?.uid ?: return Result.failure(Exception("Usuário não autenticado"))
            val chatResult = getChatInfo(chatId)
            
            chatResult.fold(
                onSuccess = { chat ->
                    if (chat.isGroup) {
                        Result.success(chat.groupName.ifEmpty { "Grupo" })
                    } else {
                        // Para chat individual, buscar o nome do outro usuário
                        val otherUserId = chat.participants.find { it != currentUserId }
                        if (otherUserId != null) {
                            // Buscar informações do usuário no Firebase
                            val userSnapshot = database.getReference("users").child(otherUserId).get().await()
                            val userName = userSnapshot.child("name").getValue(String::class.java)
                            Result.success(userName ?: "Usuário")
                        } else {
                            Result.success("Chat")
                        }
                    }
                },
                onFailure = { Result.failure(it) }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun pinMessage(messageId: String, chatId: String): Result<Unit> {
        return try {
            messagesRef.child(chatId).child(messageId).child("isPinned").setValue(true).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun unpinMessage(messageId: String, chatId: String): Result<Unit> {
        return try {
            messagesRef.child(chatId).child(messageId).child("isPinned").setValue(false).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun searchMessages(chatId: String, query: String): Flow<List<Message>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val messages = mutableListOf<Message>()
                for (messageSnapshot in snapshot.children) {
                    val message = messageSnapshot.getValue(Message::class.java)
                    if (message != null && message.content.contains(query, ignoreCase = true)) {
                        messages.add(message)
                    }
                }
                messages.sortBy { it.timestamp }
                trySend(messages)
            }
            
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        
        messagesRef.child(chatId).addValueEventListener(listener)
        
        awaitClose {
            messagesRef.child(chatId).removeEventListener(listener)
        }
    }
    
    suspend fun getOrCreateGroupChat(groupId: String): Result<String> {
        return try {
            val currentUserId = auth.currentUser?.uid
            if (currentUserId == null) {
                return Result.failure(Exception("Usuário não autenticado"))
            }

            // Buscar chat do grupo existente
            val existingChatQuery = chatsRef
                .orderByChild("isGroup")
                .equalTo(true)
                .get()
                .await()

            for (chatSnapshot in existingChatQuery.children) {
                val chat = chatSnapshot.getValue(Chat::class.java)
                if (chat != null && chat.participants.contains(currentUserId)) {
                    return Result.success(chat.id)
                }
            }

            // Buscar dados do grupo
            val groupSnapshot = database.getReference("groups").child(groupId).get().await()
            val group = groupSnapshot.getValue(com.example.wpp.data.model.Group::class.java)
                ?: throw Exception("Grupo não encontrado")

            // Criar chat do grupo
            val chatId = chatsRef.push().key ?: throw Exception("Erro ao gerar ID do chat")
            val newChat = Chat(
                id = chatId,
                participants = group.participantIds,
                isGroup = true,
                groupId = groupId,
                groupName = group.name,
                groupImageUrl = group.imageUrl,
                createdAt = System.currentTimeMillis()
            )

            chatsRef.child(chatId).setValue(newChat).await()
            Result.success(chatId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
