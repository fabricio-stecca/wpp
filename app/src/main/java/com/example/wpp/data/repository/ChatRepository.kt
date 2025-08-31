package com.example.wpp.data.repository

import com.example.wpp.data.model.Chat
import com.example.wpp.data.model.Message
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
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
                val chats = mutableListOf<Chat>()
                for (chatSnapshot in snapshot.children) {
                    val chat = chatSnapshot.getValue(Chat::class.java)
                    if (chat != null && chat.participants.contains(currentUserId)) {
                        chats.add(chat)
                    }
                }
                // Ordenar por última mensagem
                chats.sortByDescending { it.lastMessageTime }
                trySend(chats)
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
}
