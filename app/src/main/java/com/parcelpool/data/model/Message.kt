package com.parcelpool.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Mirrors the `messages` table in Supabase.
 * Messages belong to a booking thread between driver and sender.
 * (Phase 2 feature — data model included for forward compatibility.)
 */
@Serializable
data class Message(
    @SerialName("id")          val id: String         = "",
    @SerialName("booking_id")  val bookingId: String  = "",
    @SerialName("sender_id")   val senderId: String   = "",
    @SerialName("content")     val content: String    = "",
    @SerialName("created_at")  val createdAt: String  = "",

    // Joined
    @SerialName("sender")      val sender: UserProfile? = null
)
