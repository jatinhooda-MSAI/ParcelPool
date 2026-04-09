package com.parcelpool.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.parcelpool.data.model.Message
import com.parcelpool.data.repository.AuthRepository
import com.parcelpool.data.repository.MessageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val messages: List<Message> = emptyList(),
    val isLoadingHistory: Boolean = true,
    val isSending: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val messageRepository: MessageRepository,
    private val authRepository: AuthRepository,
    private val supabase: SupabaseClient
) : ViewModel() {

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    /** Exposed so the Compose text field binds directly to this. */
    val inputText = MutableStateFlow("")

    val currentUserId: String get() = authRepository.currentUserId() ?: ""

    private var realtimeChannel: RealtimeChannel? = null
    private var initializedForBooking: String? = null

    // ── Entry point called from ChatScreen ────────────────────────────────────

    fun initialize(bookingId: String) {
        // Guard against re-initialization when screen recomposes
        if (initializedForBooking == bookingId) return
        initializedForBooking = bookingId

        viewModelScope.launch {
            loadHistory(bookingId)
            subscribeRealtime(bookingId)
        }
    }

    // ── History load ──────────────────────────────────────────────────────────

    private suspend fun loadHistory(bookingId: String) {
        _state.value = _state.value.copy(isLoadingHistory = true, error = null)
        try {
            val messages = messageRepository.fetchMessages(bookingId)
            _state.value = _state.value.copy(messages = messages, isLoadingHistory = false)
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                isLoadingHistory = false,
                error = "Couldn't load messages: ${e.message}"
            )
        }
    }

    // ── Supabase Realtime subscription ────────────────────────────────────────

    /**
     * Opens a Postgres CDC channel for the messages table filtered to this
     * booking. When a new INSERT arrives the message is appended to state,
     * deduplicating against anything added via optimistic updates.
     */
    private fun subscribeRealtime(bookingId: String) {
        try {
            val ch = supabase.channel("chat-$bookingId")
            realtimeChannel = ch

            ch.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
                table  = "messages"
                filter = "booking_id=eq.$bookingId"
            }
            .onEach { change ->
                val incoming = change.decodeRecord<Message>()
                val current  = _state.value.messages
                // Skip if we already have this message (e.g. from optimistic add)
                if (current.none { it.id == incoming.id }) {
                    _state.value = _state.value.copy(messages = current + incoming)
                }
            }
            .launchIn(viewModelScope)

            viewModelScope.launch {
                try {
                    supabase.realtime.connect()
                    ch.subscribe()
                } catch (e: Exception) {
                    // Realtime unavailable — app still works, just no live updates
                    _state.value = _state.value.copy(
                        error = "Live updates unavailable. Pull down to refresh."
                    )
                }
            }
        } catch (e: Exception) {
            // Silently degrade — chat history still works
        }
    }

    // ── Send message ──────────────────────────────────────────────────────────

    fun sendMessage(bookingId: String) {
        val content = inputText.value.trim()
        if (content.isBlank() || _state.value.isSending) return

        viewModelScope.launch {
            val senderId = currentUserId
            if (senderId.isEmpty()) return@launch

            // Optimistic update: add a temporary message immediately
            val optimisticMsg = Message(
                id        = "optimistic-${System.currentTimeMillis()}",
                bookingId = bookingId,
                senderId  = senderId,
                content   = content,
                createdAt = java.time.Instant.now().toString()
            )
            inputText.value = "" // clear input immediately for snappy UX
            _state.value = _state.value.copy(
                messages = _state.value.messages + optimisticMsg,
                isSending = true
            )

            try {
                val confirmed = messageRepository.sendMessage(bookingId, senderId, content)

                // Replace the optimistic message with the server-confirmed one
                val updated = _state.value.messages.map {
                    if (it.id == optimisticMsg.id) confirmed else it
                }
                _state.value = _state.value.copy(messages = updated, isSending = false)
            } catch (e: Exception) {
                // Roll back: remove optimistic message, restore input
                val rolledBack = _state.value.messages.filter { it.id != optimisticMsg.id }
                inputText.value = content
                _state.value = _state.value.copy(
                    messages  = rolledBack,
                    isSending = false,
                    error     = "Send failed. Check your connection."
                )
            }
        }
    }

    fun clearError() { _state.value = _state.value.copy(error = null) }

    // ── Cleanup ───────────────────────────────────────────────────────────────

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            try {
                realtimeChannel?.unsubscribe()
                realtimeChannel?.let { supabase.realtime.removeChannel(it) }
            } catch (_: Exception) {}
        }
    }
}
