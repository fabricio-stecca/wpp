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
import com.example.wpp.ui.group.CreateGroupScreen
import com.example.wpp.ui.group.GroupManagementScreen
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
                onCreateGroupClick = {
                    navController.navigate("create_group")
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
                onContactClick = { chatId ->
                    // Navigate to chat with the created/existing chat ID
                    navController.navigate("chat/$chatId")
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
        
        composable("create_group") {
            CreateGroupScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onGroupCreated = { groupId ->
                    navController.navigate("group_management/$groupId") {
                        popUpTo("chat_list")
                    }
                }
            )
        }
        
        composable("group_management/{groupId}") { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: return@composable
            GroupManagementScreen(
                groupId = groupId,
                onBackClick = {
                    navController.popBackStack()
                },
                onGroupLeft = {
                    navController.popBackStack("chat_list", false)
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
    const val CREATE_GROUP = "create_group"
    const val GROUP_MANAGEMENT = "group_management/{groupId}"
    const val SETTINGS = "settings"
    
    fun chat(chatId: String) = "chat/$chatId"
}
