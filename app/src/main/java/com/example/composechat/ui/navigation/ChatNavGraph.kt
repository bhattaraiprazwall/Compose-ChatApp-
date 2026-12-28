package com.example.composechat.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.composechat.ui.chat.ChatScreen
import com.example.composechat.ui.conversations.ConversationListScreen

object ChatRoutes {
    const val CONVERSATIONS = "conversations"
    const val CHAT = "chat/{conversationId}"

    fun chatRoute(conversationId: String): String = "chat/$conversationId"
}

@Composable
fun ChatNavGraph() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = ChatRoutes.CONVERSATIONS
    ) {
        composable(ChatRoutes.CONVERSATIONS) {
            ConversationListScreen(
                onOpenConversation = { conversationId ->
                    navController.navigate(ChatRoutes.chatRoute(conversationId))
                }
            )
        }

        composable(
            route = ChatRoutes.CHAT,
            arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
        ) { backStackEntry ->
            val conversationId = backStackEntry.arguments?.getString("conversationId") ?: return@composable
            ChatScreen(
                conversationId = conversationId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
