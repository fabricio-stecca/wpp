package com.example.wpp.data.model

data class Chat(
    val id: String = "",
    val participants: List<String> = emptyList(),
    val isGroup: Boolean = false,
    val groupName: String = "",
    val groupImageUrl: String = "",
    val lastMessage: String = "",
    val lastMessageTime: Long = 0L,
    val lastMessageSenderId: String = "",
    val unreadCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
