package com.example.composechat.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.composechat.data.ChatDataSource
import com.example.composechat.data.ChatRepository
import com.example.composechat.model.ChatMessage
import com.example.composechat.model.Conversation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ChatUiState(
    val conversation: Conversation? = null,
    val draftText: String = "",
    val replyingTo: ChatMessage? = null
)

class ChatViewModel(
    private val conversationId: String,
    private val repository: ChatDataSource = ChatRepository
) : ViewModel() {

    private val draftText = MutableStateFlow("")
    private val replyingTo = MutableStateFlow<ChatMessage?>(null)

    val uiState: StateFlow<ChatUiState> = combine(
        repository.observeConversation(conversationId),
        draftText,
        replyingTo
    ) { conversation, draft, reply ->
        ChatUiState(
            conversation = conversation,
            draftText = draft,
            replyingTo = reply
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatUiState()
    )

    init {
        repository.markAsRead(conversationId)
    }

    fun onDraftChange(value: String) {
        draftText.value = value
    }

    fun onSend() {
        val text = draftText.value.trim()
        if (text.isEmpty()) return
        repository.sendMessage(
            conversationId = conversationId,
            text = text,
            replyToMessageId = replyingTo.value?.id
        )
        draftText.value = ""
        replyingTo.value = null
    }

    fun onStartReply(message: ChatMessage) {
        replyingTo.value = message
    }

    fun onClearReply() {
        replyingTo.value = null
    }

    fun onToggleReaction(messageId: String, emoji: String) {
        repository.toggleReaction(conversationId, messageId, emoji)
    }

    companion object {
        fun provideFactory(conversationId: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ChatViewModel(conversationId) as T
                }
            }
    }
}
