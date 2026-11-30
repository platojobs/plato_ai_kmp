package com.platojobs.life.feature.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platojobs.life.core.data.MessageRepository
import com.platojobs.life.core.model.Message
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MessagesUiState(
    val messages: List<Message> = emptyList(),
    val unreadCount: Int = 0
)

class MessagesViewModel(
    private val messageRepository: MessageRepository
) : ViewModel() {

    val state: StateFlow<MessagesUiState> = combine(
        messageRepository.observeMessages(),
        messageRepository.observeUnreadCount()
    ) { messages, unread ->
        MessagesUiState(messages, unread)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MessagesUiState())

    fun markAllRead() {
        viewModelScope.launch { messageRepository.markAllRead() }
    }

    fun markRead(message: Message) {
        if (message.read) return
        viewModelScope.launch { messageRepository.markRead(message.id) }
    }
}
