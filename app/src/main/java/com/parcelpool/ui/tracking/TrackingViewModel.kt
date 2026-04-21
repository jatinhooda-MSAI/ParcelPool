package com.parcelpool.ui.tracking

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.parcelpool.data.model.Trip
import com.parcelpool.data.repository.TripRepository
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

@HiltViewModel
class TrackingViewModel @Inject constructor(
    private val tripRepository: TripRepository,
    private val supabase: SupabaseClient,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val tripId: String = checkNotNull(savedStateHandle["tripId"])
    val isDriver: Boolean = savedStateHandle["isDriver"] ?: false

    private val _trip = MutableStateFlow<Trip?>(null)
    val trip: StateFlow<Trip?> = _trip.asStateFlow()

    private val _isTracking = MutableStateFlow(false)
    val isTracking: StateFlow<Boolean> = _isTracking.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var realtimeChannel: RealtimeChannel? = null

    init {
        loadTrip()
        subscribeToLocationUpdates()
    }

    private fun loadTrip() {
        viewModelScope.launch {
            try {
                _trip.value = tripRepository.fetchTrip(tripId)
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    private fun subscribeToLocationUpdates() {
        try {
            val ch = supabase.channel("trip-location-$tripId")
            realtimeChannel = ch

            ch.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
                table = "trips"
                filter = "id=eq.$tripId"
            }
            .onEach { update ->
                val newTrip = update.decodeRecord<Trip>()
                _trip.value = newTrip
            }
            .launchIn(viewModelScope)

            viewModelScope.launch {
                try {
                    supabase.realtime.connect()
                    ch.subscribe()
                } catch (e: Exception) {
                    _error.value = "Live updates unavailable. Pull down to refresh."
                }
            }
        } catch (e: Exception) {
            _error.value = e.message
        }
    }

    fun setTracking(tracking: Boolean) {
        _isTracking.value = tracking
    }

    fun clearError() {
        _error.value = null
    }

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
