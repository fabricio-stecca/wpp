package com.example.wpp.utils

import java.text.SimpleDateFormat
import java.util.*

object DateUtils {
    
    fun formatChatTime(timestamp: Long): String {
        if (timestamp == 0L) return ""
        
        val now = System.currentTimeMillis()
        val diff = now - timestamp
        
        return when {
            diff < 24 * 60 * 60 * 1000 -> { // Menos de 24 horas
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
            }
            diff < 7 * 24 * 60 * 60 * 1000 -> { // Menos de 1 semana
                SimpleDateFormat("EEE", Locale.getDefault()).format(Date(timestamp))
            }
            else -> {
                SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(timestamp))
            }
        }
    }
    
    fun formatMessageTime(timestamp: Long): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
    }
    
    fun formatFullDate(timestamp: Long): String {
        return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
    }
}
