package com.example.wpp.data.model

data class Message(
    val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val content: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val messageType: MessageType = MessageType.TEXT,
    val status: MessageStatus = MessageStatus.SENT,
    val mediaUrl: String = "",
    val isPinned: Boolean = false,
    val replyToMessageId: String = ""
)

enum class MessageType {
    TEXT, IMAGE, VIDEO, AUDIO, FILE
}

enum class MessageStatus {
    SENDING, SENT, DELIVERED, READ
}
