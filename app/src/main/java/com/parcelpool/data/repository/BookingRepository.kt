package com.parcelpool.data.repository

import com.parcelpool.data.model.Booking
import com.parcelpool.data.model.BookingStatus
import com.parcelpool.data.model.NewBookingForm
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import javax.inject.Inject

class BookingRepository @Inject constructor(
    private val supabase: SupabaseClient
) {

    // ── Fetch bookings ───────────────────────────────────────────────────────

    /** All bookings made by a sender. */
    suspend fun fetchSenderBookings(senderId: String): List<Booking> {
        return supabase.postgrest["bookings"]
            .select(
                Columns.raw(
                    "*, trip:trips(id, origin_name, destination_name, departure_time, vehicle_type)," +
                    "sender:profiles(id, name, avatar_url, rating)"
                )
            ) {
                filter { eq("sender_id", senderId) }
                order("created_at", Order.DESCENDING)
            }
            .decodeList()
    }

    /**
     * All bookings for trips driven by [driverId].
     * Uses a Postgres join: bookings → trips (filtered by driver_id).
     */
    suspend fun fetchDriverBookingRequests(driverId: String): List<Booking> {
        return supabase.postgrest["bookings"]
            .select(
                Columns.raw(
                    "*, trip:trips!inner(id, origin_name, destination_name, departure_time, driver_id)," +
                    "sender:profiles(id, name, avatar_url, rating)"
                )
            ) {
                filter {
                    eq("trip.driver_id", driverId)
                    eq("status", BookingStatus.PENDING.name.lowercase())
                }
                order("created_at", Order.DESCENDING)
            }
            .decodeList()
    }

    /** Single booking by ID. */
    suspend fun fetchBooking(bookingId: String): Booking {
        return supabase.postgrest["bookings"]
            .select(
                Columns.raw(
                    "*, trip:trips(id, origin_name, destination_name, departure_time, driver_id," +
                    " driver:profiles(id, name, avatar_url, rating))," +
                    "sender:profiles(id, name, avatar_url, rating)"
                )
            ) {
                filter { eq("id", bookingId) }
                limit(1)
                single()
            }
            .decodeAs()
    }

    // ── Create a booking (sender) ────────────────────────────────────────────

    suspend fun createBooking(
        tripId: String,
        senderId: String,
        form: NewBookingForm,
        pricePerKg: Double?
    ): Booking {
        val totalPrice = if (pricePerKg != null && form.packageWeightKg.toDoubleOrNull() != null) {
            pricePerKg * form.packageWeightKg.toDouble()
        } else null

        return supabase.postgrest["bookings"].insert(
            buildMap {
                put("trip_id",              tripId)
                put("sender_id",            senderId)
                put("pickup_address",       form.pickupAddress)
                put("dropoff_address",      form.dropoffAddress)
                put("package_description",  form.packageDescription)
                form.packageWeightKg.toDoubleOrNull()?.let { put("package_weight_kg", it) }
                put("fragile",              form.fragile)
                if (form.specialInstructions.isNotBlank())
                    put("special_instructions", form.specialInstructions)
                totalPrice?.let { put("total_price", it) }
            }
        ) { select(Columns.ALL) }.decodeAs()
    }

    // ── Update booking status (driver or sender) ─────────────────────────────

    suspend fun updateBookingStatus(bookingId: String, status: BookingStatus) {
        supabase.postgrest["bookings"].update(
            { set("status", status.name.lowercase()) }
        ) {
            filter { eq("id", bookingId) }
        }
    }
}
