package com.parcelpool.data.repository

import com.parcelpool.data.model.Message
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import javax.inject.Inject

/**
 * Handles sending and fetching chat messages.
 *
 * Real-time subscription lives in [ChatViewModel] so it's tied to
 * the screen lifecycle and can be cleanly cancelled on onCleared().
 */
class MessageRepository @Inject constructor(
    private val supabase: SupabaseClient
) {

    /**
     * Fetches the full message history for a booking, oldest-first.
     * Joins the sender's profile so the UI can show avatar initials + name.
     */
    suspend fun fetchMessages(bookingId: String): List<Message> {
        return supabase.postgrest["messages"]
            .select(Columns.raw("*, sender:profiles(id, name, avatar_url)")) {
                filter { eq("booking_id", bookingId) }
                order("created_at", Order.ASCENDING)
            }
            .decodeList()
    }

    /**
     * Inserts a new message and returns the server-generated row.
     * The Supabase Realtime subscription in [ChatViewModel] will also
     * fire for this insert — the ViewModel deduplicates by ID.
     */
    suspend fun sendMessage(
        bookingId: String,
        senderId: String,
        content: String
    ): Message {
        return supabase.postgrest["messages"].insert(
            mapOf(
                "booking_id" to bookingId,
                "sender_id"  to senderId,
                "content"    to content
            )
        ) { select(Columns.ALL) }.decodeAs()
    }
}
