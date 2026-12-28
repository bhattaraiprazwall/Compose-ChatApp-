package com.example.composechat.model

const val CURRENT_USER_ID = "me"

data class User(
    val id: String,
    val name: String,
    val initials: String,
    val avatarColorArgb: Long,
    val isOnline: Boolean,
    val statusText: String
)

enum class MessageStatus {
    SENDING,
    SENT,
    DELIVERED,
    READ
}

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val text: String,
    val timestampMillis: Long,
    val status: MessageStatus = MessageStatus.READ,
    val reactions: List<String> = emptyList(),
    val replyToMessageId: String? = null
) {
    val isFromMe: Boolean get() = senderId == CURRENT_USER_ID
}

data class Conversation(
    val id: String,
    val participant: User,
    val messages: List<ChatMessage>,
    val unreadCount: Int = 0,
    val isTyping: Boolean = false,
    val isPinned: Boolean = false
) {
    val lastMessage: ChatMessage? get() = messages.lastOrNull()
    val lastTimestampMillis: Long get() = lastMessage?.timestampMillis ?: 0L
}

enum class ConversationFilter {
    ALL,
    UNREAD,
    ONLINE
}
