package com.parcelpool.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Mirrors the `bookings` table in Supabase.
 * A Booking is a sender's request to place a package on a specific Trip.
 */
@Serializable
data class Booking(
    @SerialName("id")                    val id: String              = "",
    @SerialName("trip_id")               val tripId: String          = "",
    @SerialName("sender_id")             val senderId: String        = "",
    @SerialName("pickup_address")        val pickupAddress: String   = "",
    @SerialName("pickup_lat")            val pickupLat: Double?      = null,
    @SerialName("pickup_lng")            val pickupLng: Double?      = null,
    @SerialName("dropoff_address")       val dropoffAddress: String  = "",
    @SerialName("dropoff_lat")           val dropoffLat: Double?     = null,
    @SerialName("dropoff_lng")           val dropoffLng: Double?     = null,
    @SerialName("package_description")   val packageDescription: String = "",
    @SerialName("package_weight_kg")     val packageWeightKg: Double? = null,
    @SerialName("fragile")               val fragile: Boolean        = false,
    @SerialName("special_instructions")  val specialInstructions: String? = null,
    @SerialName("status")                val status: BookingStatus   = BookingStatus.PENDING,
    @SerialName("total_price")           val totalPrice: Double?     = null,
    @SerialName("created_at")            val createdAt: String       = "",
    @SerialName("updated_at")            val updatedAt: String       = "",

    // Joined fields
    @SerialName("trip")                  val trip: Trip?             = null,
    @SerialName("sender")               val sender: UserProfile?    = null
)

@Serializable
enum class BookingStatus {
    @SerialName("pending")    PENDING,
    @SerialName("accepted")   ACCEPTED,
    @SerialName("rejected")   REJECTED,
    @SerialName("picked_up")  PICKED_UP,
    @SerialName("delivered")  DELIVERED,
    @SerialName("cancelled")  CANCELLED;

    val displayName get() = name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

    val color get() = when (this) {
        PENDING   -> 0xFFFF8C00L // Amber
        ACCEPTED  -> 0xFF4CAF50L // Green
        REJECTED  -> 0xFFF44336L // Red
        PICKED_UP -> 0xFF2196F3L // Blue
        DELIVERED -> 0xFF4CAF50L // Green
        CANCELLED -> 0xFF9E9E9EL // Grey
    }
}

/** Lightweight model used in the booking creation form. */
data class NewBookingForm(
    val pickupAddress: String        = "",
    val dropoffAddress: String       = "",
    val packageDescription: String   = "",
    val packageWeightKg: String      = "",
    val fragile: Boolean             = false,
    val specialInstructions: String  = ""
) {
    val isValid get() =
        pickupAddress.isNotBlank() &&
        dropoffAddress.isNotBlank() &&
        packageDescription.isNotBlank()
}
