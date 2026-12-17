package com.homeapp.features.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.homeapp.data.AppContainer
import com.homeapp.data.model.ChatConversation
import com.homeapp.data.model.ChatMessage
import com.homeapp.data.repository.ChatRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatThreadUiState(
    val conversation: ChatConversation? = null,
    val messages: List<ChatMessage> = emptyList(),
    val draft: String = "",
    val error: String? = null,
    val sending: Boolean = false,
    val draftRevision: Long = 0,
)

class ChatThreadViewModel(
    savedStateHandle: SavedStateHandle,
    private val repo: ChatRepository = AppContainer.chatRepository,
    scope: CoroutineScope? = null,
) : ViewModel() {

    private val conversationId: Long = savedStateHandle["conversationId"] ?: 0L
    private val workScope = scope ?: viewModelScope

    private val _ui = MutableStateFlow(ChatThreadUiState())
    val ui: StateFlow<ChatThreadUiState> = _ui.asStateFlow()

    init {
        workScope.launch {
            repo.observeConversation(conversationId).collect { convo ->
                _ui.update { it.copy(conversation = convo) }
            }
        }
        workScope.launch {
            repo.observeMessages(conversationId).collect { messages ->
                _ui.update { it.copy(messages = messages) }
                // Only acknowledge the messages actually delivered to this open thread.
                messages.sortedBy { it.id }.takeWhile { it.readable }.maxOfOrNull { it.id }?.let { throughId ->
                    try {
                        repo.markRead(conversationId, throughId)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // A failed receipt must not stop subsequent message updates.
                    }
                }
            }
        }
    }

    fun onDraftChange(text: String) = _ui.update { it.copy(draft = text, draftRevision = it.draftRevision + 1) }

    fun send() {
        val submitted = _ui.value
        val text = submitted.draft
        if (text.isBlank() || submitted.sending) return
        _ui.update { it.copy(sending = true,error=null) }
        workScope.launch {
            try {
                repo.sendMessage(conversationId, text)
                _ui.update { it.copy(draft = if (it.draftRevision == submitted.draftRevision) "" else it.draft, sending = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(sending = false, error = e.message) }
            }
        }
    }
}
