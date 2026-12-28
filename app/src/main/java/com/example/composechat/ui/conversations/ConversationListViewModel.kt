package com.example.composechat.ui.conversations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.composechat.data.ChatDataSource
import com.example.composechat.data.ChatRepository
import com.example.composechat.model.Conversation
import com.example.composechat.model.ConversationFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ConversationListUiState(
    val conversations: List<Conversation> = emptyList(),
    val searchQuery: String = "",
    val activeFilter: ConversationFilter = ConversationFilter.ALL
)

class ConversationListViewModel(
    private val repository: ChatDataSource = ChatRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val activeFilter = MutableStateFlow(ConversationFilter.ALL)

    val uiState: StateFlow<ConversationListUiState> = combine(
        repository.conversations,
        searchQuery,
        activeFilter
    ) { allConversations, query, filter ->
        val filtered = allConversations
            .filter { convo ->
                when (filter) {
                    ConversationFilter.ALL -> true
                    ConversationFilter.UNREAD -> convo.unreadCount > 0
                    ConversationFilter.ONLINE -> convo.participant.isOnline
                }
            }
            .filter { convo ->
                if (query.isBlank()) true
                else {
                    convo.participant.name.contains(query, ignoreCase = true) ||
                        convo.lastMessage?.text?.contains(query, ignoreCase = true) == true
                }
            }
            .sortedWith(
                compareByDescending<Conversation> { it.isPinned }
                    .thenByDescending { it.lastTimestampMillis }
            )

        ConversationListUiState(
            conversations = filtered,
            searchQuery = query,
            activeFilter = filter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ConversationListUiState()
    )

    fun onSearchQueryChange(newQuery: String) {
        searchQuery.value = newQuery
    }

    fun onFilterChange(filter: ConversationFilter) {
        activeFilter.value = filter
    }

    fun onTogglePin(conversationId: String) {
        repository.togglePin(conversationId)
    }

    fun onCreateConversation(contactName: String): String {
        return repository.createConversation(contactName)
    }
}
