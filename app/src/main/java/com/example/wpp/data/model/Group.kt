package com.example.wpp.data.model

data class Group(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val adminIds: List<String> = emptyList(),
    val participantIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String = "",
    val lastMessageTime: Long = 0L,
    val lastMessage: String = "",
    val lastMessageSenderId: String = ""
)
