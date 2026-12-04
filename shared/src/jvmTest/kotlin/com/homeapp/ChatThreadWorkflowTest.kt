package com.homeapp

import androidx.lifecycle.SavedStateHandle
import com.homeapp.data.model.ChatConversation
import com.homeapp.data.model.ChatMessage
import com.homeapp.data.repository.ChatRepository
import com.homeapp.features.chat.ChatThreadViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlin.test.*

class ChatThreadWorkflowTest {
    @Test fun unreadableEncryptedMessagesDoNotAdvanceReadReceipts() = runBlocking {
        val chat=Chat();val scope=CoroutineScope(SupervisorJob()+Dispatchers.Unconfined)
        try {
            ChatThreadViewModel(SavedStateHandle(mapOf("conversationId" to 7L)),chat,scope)
            chat.messages.value=listOf(ChatMessage(1,7,"owner","legacy",0),ChatMessage(2,7,"owner","locked",0,false),ChatMessage(3,7,"owner","later",0))
            assertEquals(listOf(1L),chat.receipts)
            chat.messages.value=chat.messages.value.map {it.copy(readable=true)}
            assertEquals(listOf(1L,3L),chat.receipts)
        } finally {scope.cancel()}
    }
    private class Chat : ChatRepository {
        val messages = MutableStateFlow(emptyList<ChatMessage>())
        val sent = mutableListOf<String>()
        val receipts = mutableListOf<Long>()
        val delivery = CompletableDeferred<Unit>()
        var receiptFails = false
        override fun observeConversations(): Flow<List<ChatConversation>> = flowOf(emptyList())
        override fun observeConversation(conversationId: Long): Flow<ChatConversation?> = flowOf(null)
        override fun observeMessages(conversationId: Long): Flow<List<ChatMessage>> = messages
        override suspend fun openOwnerConversation(propertyId: Long, userId: Long, ownerName: String): Long = 7L
        override suspend fun conversationCount(): Long = 1L
        override suspend fun unreadTotal(): Long = 0L
        override suspend fun sendMessage(conversationId: Long, text: String) { sent += text; delivery.await() }
        override suspend fun markRead(conversationId: Long, throughMessageId: Long) {
            receipts += throughMessageId
            if (receiptFails) error("Receipt unavailable")
        }
    }

    @Test fun sendKeepsEditsMadeWhileDeliveryIsPending() = runBlocking {
        val chat = Chat()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = ChatThreadViewModel(SavedStateHandle(mapOf("conversationId" to 7L)), chat, scope)
            vm.onDraftChange("First message"); vm.send()
            vm.onDraftChange("Next message")
            chat.delivery.complete(Unit)
            assertEquals(listOf("First message"), chat.sent)
            assertEquals("Next message", vm.ui.value.draft)
            assertFalse(vm.ui.value.sending)
        } finally { scope.cancel() }
    }

    @Test fun editingBackToSameTextStillKeepsTheNewDraft() = runBlocking {
        val chat = Chat()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = ChatThreadViewModel(SavedStateHandle(), chat, scope)
            vm.onDraftChange("Same text"); vm.send()
            vm.onDraftChange(""); vm.onDraftChange("Same text")
            chat.delivery.complete(Unit)
            assertEquals("Same text", vm.ui.value.draft)
        } finally { scope.cancel() }
    }

    @Test fun unchangedDraftClearsOnlyAfterSuccessfulDelivery() = runBlocking {
        val chat = Chat()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = ChatThreadViewModel(SavedStateHandle(), chat, scope)
            vm.onDraftChange("Message"); vm.send()
            assertEquals("Message", vm.ui.value.draft)
            chat.delivery.complete(Unit)
            assertEquals("", vm.ui.value.draft)
        } finally { scope.cancel() }
    }

    @Test fun receiptsUseFetchedMessageBoundaryAndFailuresKeepObservationAlive() = runBlocking {
        val chat = Chat()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = ChatThreadViewModel(SavedStateHandle(mapOf("conversationId" to 7L)), chat, scope)
            assertTrue(chat.receipts.isEmpty())
            chat.receiptFails = true
            chat.messages.value = listOf(ChatMessage(12, 7, "owner", "Hello", 0))
            chat.receiptFails = false
            chat.messages.value = listOf(ChatMessage(14, 7, "owner", "New", 0), ChatMessage(12, 7, "owner", "Hello", 0))
            assertEquals(listOf(12L, 14L), chat.receipts)
            assertEquals(2, vm.ui.value.messages.size)
        } finally { scope.cancel() }
    }
}
