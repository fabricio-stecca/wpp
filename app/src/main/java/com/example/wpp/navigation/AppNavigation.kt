package com.example.wpp.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.wpp.ui.auth.AuthScreen
import com.example.wpp.ui.chat.ChatListScreen
import com.example.wpp.ui.chat.ChatScreen
import com.example.wpp.ui.profile.ProfileScreen
import com.example.wpp.ui.contacts.ContactsScreen
import com.example.wpp.ui.settings.SettingsScreen

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = "auth"
    ) {
        composable("auth") {
            AuthScreen(
                onAuthSuccess = {
                    navController.navigate("chat_list") {
                        popUpTo("auth") { inclusive = true }
                    }
                }
            )
        }
        
        composable("chat_list") {
            ChatListScreen(
                onChatClick = { chatId ->
                    navController.navigate("chat/$chatId")
                },
                onProfileClick = {
                    navController.navigate("profile")
                },
                onContactsClick = {
                    navController.navigate("contacts")
                },
                onSettingsClick = {
                    navController.navigate("settings")
                }
            )
        }
        
        composable("chat/{chatId}") { backStackEntry ->
            val chatId = backStackEntry.arguments?.getString("chatId") ?: return@composable
            ChatScreen(
                chatId = chatId,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
        
        composable("profile") {
            ProfileScreen(
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
        
        composable("contacts") {
            ContactsScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onContactClick = { userId ->
                    // Navigate to chat with this user
                    navController.navigate("chat/$userId")
                }
            )
        }
        
        composable("settings") {
            SettingsScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onProfileClick = {
                    navController.navigate("profile")
                },
                onContactsClick = {
                    navController.navigate("contacts")
                },
                onLogout = {
                    navController.navigate("auth") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}

object Routes {
    const val AUTH = "auth"
    const val CHAT_LIST = "chat_list"
    const val CHAT = "chat/{chatId}"
    const val PROFILE = "profile"
    const val CONTACTS = "contacts"
    const val SETTINGS = "settings"
    
    fun chat(chatId: String) = "chat/$chatId"
}
