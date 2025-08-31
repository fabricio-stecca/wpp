package com.example.wpp.data.model

data class User(
    val id: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val name: String = "",
    val profileImageUrl: String = "",
    val status: String = "Disponível",
    val isOnline: Boolean = false,
    val lastSeen: Long = System.currentTimeMillis()
)
