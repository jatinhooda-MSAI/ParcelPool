package com.parcelpool.data.repository

import com.parcelpool.data.model.NewTripForm
import com.parcelpool.data.model.Trip
import com.parcelpool.data.model.TripStatus
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import java.time.Instant
import javax.inject.Inject

class TripRepository @Inject constructor(
    private val supabase: SupabaseClient
) {

    // ── Fetch trips (sender browse) ─────────────────────────────────────────

    /**
     * Returns all active trips, most recent first.
     * Joins the driver profile so the card can show driver name + rating.
     */
    suspend fun fetchActiveTrips(): List<Trip> {
        return supabase.postgrest["trips"]
            .select(Columns.raw("*, driver:profiles(id, name, avatar_url, rating)")) {
                filter { eq("status", TripStatus.ACTIVE.name.lowercase()) }
                order("departure_time", Order.ASCENDING)
            }
            .decodeList()
    }

    /** Trips posted by a specific driver. */
    suspend fun fetchDriverTrips(driverId: String): List<Trip> {
        return supabase.postgrest["trips"]
            .select(Columns.raw("*, driver:profiles(id, name, avatar_url, rating)")) {
                filter { eq("driver_id", driverId) }
                order("departure_time", Order.DESCENDING)
            }
            .decodeList()
    }

    /** Single trip by ID (for the detail screen). */
    suspend fun fetchTrip(tripId: String): Trip {
        return supabase.postgrest["trips"]
            .select(Columns.raw("*, driver:profiles(id, name, avatar_url, rating)")) {
                filter { eq("id", tripId) }
                limit(1)
                single()
            }
            .decodeAs()
    }

    // ── Create a trip (driver) ───────────────────────────────────────────────

    suspend fun createTrip(form: NewTripForm, driverId: String): Trip {
        val departureIso = "${form.departureDate}T${form.departureTime}:00"

        return supabase.postgrest["trips"].insert(
            buildMap {
                put("driver_id",        driverId)
                put("origin_name",      form.originName)
                put("origin_lat",       form.originLat.toDoubleOrNull() ?: 0.0)
                put("origin_lng",       form.originLng.toDoubleOrNull() ?: 0.0)
                put("destination_name", form.destinationName)
                put("destination_lat",  form.destinationLat.toDoubleOrNull() ?: 0.0)
                put("destination_lng",  form.destinationLng.toDoubleOrNull() ?: 0.0)
                put("departure_time",   departureIso)
                put("available_slots",  form.availableSlots.toIntOrNull() ?: 1)
                form.maxWeightKg.toDoubleOrNull()?.let { put("max_weight_kg", it) }
                form.pricePerKg.toDoubleOrNull()?.let  { put("price_per_kg",  it) }
                put("vehicle_type",     form.vehicleType.name.lowercase())
                if (form.notes.isNotBlank()) put("notes", form.notes)
            }
        ) { select(Columns.ALL) }.decodeAs()
    }

    // ── Update trip status ───────────────────────────────────────────────────

    suspend fun updateTripStatus(tripId: String, status: TripStatus) {
        supabase.postgrest["trips"].update({ set("status", status.name.lowercase()) }) {
            filter { eq("id", tripId) }
        }
    }

    // ── Phase 3 — driver location ────────────────────────────────────────────

    suspend fun updateDriverLocation(tripId: String, lat: Double, lng: Double) {
        supabase.postgrest["trips"].update(
            mapOf(
                "driver_lat" to lat,
                "driver_lng" to lng,
                "driver_last_seen" to Instant.now().toString()
            )
        ) { filter { eq("id", tripId) } }
    }
}
