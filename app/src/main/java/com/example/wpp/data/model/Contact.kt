package com.example.wpp.data.model

data class Contact(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val profileImageUrl: String = "",
    val status: String = "",
    val addedAt: Long = System.currentTimeMillis()
)
