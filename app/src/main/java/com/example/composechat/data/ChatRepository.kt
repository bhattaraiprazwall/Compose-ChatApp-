package com.example.composechat.data

import com.example.composechat.model.CURRENT_USER_ID
import com.example.composechat.model.ChatMessage
import com.example.composechat.model.Conversation
import com.example.composechat.model.MessageStatus
import com.example.composechat.model.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

interface ChatDataSource {
    val conversations: StateFlow<List<Conversation>>
    fun observeConversation(conversationId: String): Flow<Conversation?>
    fun sendMessage(conversationId: String, text: String, replyToMessageId: String? = null)
    fun markAsRead(conversationId: String)
    fun togglePin(conversationId: String)
    fun toggleReaction(conversationId: String, messageId: String, emoji: String)
    fun createConversation(contactName: String): String
}

object ChatRepository : ChatDataSource {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val avatarPalette = listOf(
        0xFF3F51B5L,
        0xFF00897BL,
        0xFFE65100L,
        0xFF6A1B9AL,
        0xFF2E7D32L,
        0xFFC2185BL
    )

    private val _conversations = MutableStateFlow(seedConversations())
    override val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    override fun observeConversation(conversationId: String): Flow<Conversation?> =
        conversations.map { list -> list.firstOrNull { it.id == conversationId } }

    override fun sendMessage(
        conversationId: String,
        text: String,
        replyToMessageId: String?
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        val messageId = UUID.randomUUID().toString()
        val newMessage = ChatMessage(
            id = messageId,
            conversationId = conversationId,
            senderId = CURRENT_USER_ID,
            text = trimmed,
            timestampMillis = System.currentTimeMillis(),
            status = MessageStatus.SENDING,
            replyToMessageId = replyToMessageId
        )

        _conversations.update { list ->
            list.map { convo ->
                if (convo.id == conversationId) {
                    convo.copy(
                        messages = convo.messages + newMessage,
                        unreadCount = 0
                    )
                } else convo
            }
        }

        // Simulate delivery confirmation, typing indicator, and a contextual auto-reply
        scope.launch {
            delay(250)
            updateMessageStatus(conversationId, messageId, MessageStatus.DELIVERED)

            delay(500)
            setTyping(conversationId, true)

            delay(1300)
            updateMessageStatus(conversationId, messageId, MessageStatus.READ)

            val replyText = buildSimulatedReply(trimmed)
            _conversations.update { list ->
                list.map { convo ->
                    if (convo.id == conversationId) {
                        val reply = ChatMessage(
                            id = UUID.randomUUID().toString(),
                            conversationId = conversationId,
                            senderId = convo.participant.id,
                            text = replyText,
                            timestampMillis = System.currentTimeMillis(),
                            status = MessageStatus.READ
                        )
                        convo.copy(
                            messages = convo.messages + reply,
                            isTyping = false
                        )
                    } else convo
                }
            }
        }
    }

    override fun markAsRead(conversationId: String) {
        _conversations.update { list ->
            list.map { convo ->
                if (convo.id == conversationId && convo.unreadCount > 0) {
                    convo.copy(unreadCount = 0)
                } else convo
            }
        }
    }

    override fun togglePin(conversationId: String) {
        _conversations.update { list ->
            list.map { convo ->
                if (convo.id == conversationId) {
                    convo.copy(isPinned = !convo.isPinned)
                } else convo
            }
        }
    }

    override fun toggleReaction(conversationId: String, messageId: String, emoji: String) {
        _conversations.update { list ->
            list.map { convo ->
                if (convo.id != conversationId) return@map convo
                val updatedMessages = convo.messages.map { msg ->
                    if (msg.id != messageId) return@map msg
                    val nextReactions = if (emoji in msg.reactions) {
                        msg.reactions - emoji
                    } else {
                        msg.reactions + emoji
                    }
                    msg.copy(reactions = nextReactions)
                }
                convo.copy(messages = updatedMessages)
            }
        }
    }

    override fun createConversation(contactName: String): String {
        val cleanName = contactName.trim()
        val existing = _conversations.value.firstOrNull {
            it.participant.name.equals(cleanName, ignoreCase = true)
        }
        if (existing != null) return existing.id

        val newId = "c_${UUID.randomUUID().toString().take(8)}"
        val initials = cleanName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "?" }
        val color = avatarPalette[_conversations.value.size % avatarPalette.size]

        val newConversation = Conversation(
            id = newId,
            participant = User(
                id = "u_$newId",
                name = cleanName,
                initials = initials,
                avatarColorArgb = color,
                isOnline = true,
                statusText = "Online"
            ),
            messages = listOf(
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    conversationId = newId,
                    senderId = "u_$newId",
                    text = "Hey! Good to connect here.",
                    timestampMillis = System.currentTimeMillis()
                )
            ),
            unreadCount = 0
        )

        _conversations.update { listOf(newConversation) + it }
        return newId
    }

    private fun updateMessageStatus(
        conversationId: String,
        messageId: String,
        status: MessageStatus
    ) {
        _conversations.update { list ->
            list.map { convo ->
                if (convo.id != conversationId) return@map convo
                convo.copy(
                    messages = convo.messages.map { msg ->
                        if (msg.id == messageId) msg.copy(status = status) else msg
                    }
                )
            }
        }
    }

    private fun setTyping(conversationId: String, isTyping: Boolean) {
        _conversations.update { list ->
            list.map { convo ->
                if (convo.id == conversationId) convo.copy(isTyping = isTyping) else convo
            }
        }
    }

    private fun buildSimulatedReply(userText: String): String {
        val lower = userText.lowercase()
        return when {
            "hello" in lower || "hi" in lower || "hey" in lower ->
                "Hey! How's your day going?"
            "?" in lower ->
                "Good question — let me double-check and get back to you in a minute."
            "thanks" in lower || "thank you" in lower ->
                "Anytime! Happy to help."
            "meet" in lower || "call" in lower || "time" in lower ->
                "Works for me! Let's lock it in for later today."
            else ->
                "Got it! Sounds like a plan."
        }
    }

    private fun seedConversations(): List<Conversation> {
        val now = System.currentTimeMillis()
        val min = 60_000L
        val hour = 60 * min

        val maya = User("u1", "Maya Lin", "ML", 0xFF3F51B5L, true, "Online")
        val aarav = User("u2", "Aarav Sharma", "AS", 0xFF00897BL, true, "Online")
        val elena = User("u3", "Elena Rostova", "ER", 0xFF6A1B9AL, false, "Last seen 25m ago")
        val devon = User("u4", "Devon Brooks", "DB", 0xFFE65100L, false, "Last seen 2h ago")
        val priya = User("u5", "Priya Patel", "PP", 0xFF2E7D32L, true, "Online")

        return listOf(
            Conversation(
                id = "c1",
                participant = maya,
                isPinned = true,
                unreadCount = 2,
                messages = listOf(
                    ChatMessage("m1", "c1", maya.id, "Did you get a chance to review the Compose navigation refactor?", now - 42 * min),
                    ChatMessage("m2", "c1", CURRENT_USER_ID, "Yes! The state hoisting looks super clean now.", now - 35 * min, MessageStatus.READ, listOf("👍")),
                    ChatMessage("m3", "c1", maya.id, "Awesome. I pushed the Material 3 theme tweaks as well.", now - 12 * min),
                    ChatMessage("m4", "c1", maya.id, "Ready to ship the beta build whenever you are!", now - 4 * min)
                )
            ),
            Conversation(
                id = "c2",
                participant = aarav,
                unreadCount = 0,
                messages = listOf(
                    ChatMessage("m5", "c2", CURRENT_USER_ID, "Coffee before standup tomorrow?", now - 3 * hour, MessageStatus.READ),
                    ChatMessage("m6", "c2", aarav.id, "Count me in. Same spot around 9:15?", now - 2 * hour, reactions = listOf("☕"))
                )
            ),
            Conversation(
                id = "c3",
                participant = elena,
                unreadCount = 1,
                messages = listOf(
                    ChatMessage("m7", "c3", elena.id, "I uploaded the updated icon pack and color tokens.", now - 5 * hour),
                    ChatMessage("m8", "c3", elena.id, "Let me know if the dark-mode bubble contrast looks right on OLED.", now - 4 * hour)
                )
            ),
            Conversation(
                id = "c4",
                participant = devon,
                unreadCount = 0,
                messages = listOf(
                    ChatMessage("m9", "c4", devon.id, "Weekend hike is still on for Saturday morning!", now - 26 * hour),
                    ChatMessage("m10", "c4", CURRENT_USER_ID, "Perfect, I'll bring extra trail snacks.", now - 25 * hour, MessageStatus.READ)
                )
            ),
            Conversation(
                id = "c5",
                participant = priya,
                unreadCount = 0,
                messages = listOf(
                    ChatMessage("m11", "c5", priya.id, "Welcome to ComposeChat! Long-press any message to react or reply.", now - 48 * hour)
                )
            )
        )
    }
}
