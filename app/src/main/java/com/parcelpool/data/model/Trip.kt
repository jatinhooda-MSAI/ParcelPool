package com.parcelpool.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Mirrors the `trips` table in Supabase.
 * A Trip is a route posted by a driver who has spare capacity.
 */
@Serializable
data class Trip(
    @SerialName("id")               val id: String           = "",
    @SerialName("driver_id")        val driverId: String     = "",
    @SerialName("origin_name")      val originName: String   = "",
    @SerialName("origin_lat")       val originLat: Double    = 0.0,
    @SerialName("origin_lng")       val originLng: Double    = 0.0,
    @SerialName("destination_name") val destinationName: String = "",
    @SerialName("destination_lat")  val destinationLat: Double  = 0.0,
    @SerialName("destination_lng")  val destinationLng: Double  = 0.0,
    @SerialName("departure_time")   val departureTime: String   = "",
    @SerialName("available_slots")  val availableSlots: Int     = 1,
    @SerialName("max_weight_kg")    val maxWeightKg: Double?    = null,
    @SerialName("price_per_kg")     val pricePerKg: Double?     = null,
    @SerialName("vehicle_type")     val vehicleType: VehicleType = VehicleType.CAR,
    @SerialName("notes")            val notes: String?          = null,
    @SerialName("status")           val status: TripStatus      = TripStatus.ACTIVE,
    @SerialName("created_at")       val createdAt: String       = "",

    // Phase 3 — live driver location
    @SerialName("driver_lat")       val driverLat: Double?      = null,
    @SerialName("driver_lng")       val driverLng: Double?      = null,
    @SerialName("driver_last_seen") val driverLastSeen: String? = null,

    // Joined fields (populated by views/RPCs, not stored directly)
    @SerialName("driver")           val driver: UserProfile?    = null,
    @SerialName("booking_count")    val bookingCount: Int       = 0
)

@Serializable
enum class TripStatus {
    @SerialName("active")      ACTIVE,
    @SerialName("in_progress") IN_PROGRESS,
    @SerialName("completed")   COMPLETED,
    @SerialName("cancelled")   CANCELLED
}

@Serializable
enum class VehicleType {
    @SerialName("car")   CAR,
    @SerialName("van")   VAN,
    @SerialName("truck") TRUCK,
    @SerialName("bike")  BIKE;

    val displayName get() = name.lowercase().replaceFirstChar { it.uppercase() }
    val icon get() = when (this) {
        CAR   -> "🚗"
        VAN   -> "🚐"
        TRUCK -> "🚚"
        BIKE  -> "🛵"
    }
}

/** Lightweight model used in the trip creation form. */
data class NewTripForm(
    val originName: String      = "",
    val originLat: String       = "",
    val originLng: String       = "",
    val destinationName: String = "",
    val destinationLat: String  = "",
    val destinationLng: String  = "",
    val departureDate: String   = "",
    val departureTime: String   = "",
    val availableSlots: String  = "1",
    val maxWeightKg: String     = "",
    val pricePerKg: String      = "",
    val vehicleType: VehicleType = VehicleType.CAR,
    val notes: String           = ""
) {
    val isValid get() =
        originName.isNotBlank() &&
        destinationName.isNotBlank() &&
        departureDate.isNotBlank() &&
        departureTime.isNotBlank() &&
        availableSlots.toIntOrNull() != null
}
