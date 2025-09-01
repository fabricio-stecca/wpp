package com.example.wpp.data.model

data class Chat(
    val id: String = "",
    val participants: List<String> = emptyList(),
    val isGroup: Boolean = false,
    val groupId: String = "", // ID do grupo quando isGroup = true
    val groupName: String = "",
    val groupImageUrl: String = "",
    val lastMessage: String = "",
    val lastMessageTime: Long = 0L,
    val lastMessageSenderId: String = "",
    val unreadCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val displayName: String = "", // Nome para exibição na lista
    val displayImageUrl: String = "" // Imagem para exibição na lista
)
