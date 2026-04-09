package com.parcelpool.ui.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.parcelpool.data.model.NewTripForm
import com.parcelpool.data.model.Trip
import com.parcelpool.data.model.VehicleType
import com.parcelpool.data.repository.AuthRepository
import com.parcelpool.data.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// ── Trip list state ────────────────────────────────────────────────────────────

data class TripListState(
    val trips: List<Trip>  = emptyList(),
    val isLoading: Boolean = true,
    val error: String?     = null
)

// ── Post-trip form state ───────────────────────────────────────────────────────

sealed class PostTripState {
    object Idle    : PostTripState()
    object Loading : PostTripState()
    data class Success(val tripId: String) : PostTripState()
    data class Error(val message: String)  : PostTripState()
}

// ── Trip detail state ──────────────────────────────────────────────────────────

data class TripDetailState(
    val trip: Trip?       = null,
    val isLoading: Boolean = true,
    val error: String?    = null
)

// ── ViewModel ─────────────────────────────────────────────────────────────────

@HiltViewModel
class TripViewModel @Inject constructor(
    private val tripRepository: TripRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    // List
    private val _listState = MutableStateFlow(TripListState())
    val listState: StateFlow<TripListState> = _listState.asStateFlow()

    // Post form
    val form            = MutableStateFlow(NewTripForm())
    private val _postState = MutableStateFlow<PostTripState>(PostTripState.Idle)
    val postState: StateFlow<PostTripState> = _postState.asStateFlow()

    // Detail
    private val _detailState = MutableStateFlow(TripDetailState())
    val detailState: StateFlow<TripDetailState> = _detailState.asStateFlow()

    // ── Form mutators ──────────────────────────────────────────────────────────

    fun updateForm(update: NewTripForm.() -> NewTripForm) { form.value = form.value.update() }

    // ── Load active trips (sender browse) ─────────────────────────────────────

    fun loadTrips() {
        viewModelScope.launch {
            _listState.value = TripListState(isLoading = true)
            try {
                _listState.value = TripListState(trips = tripRepository.fetchActiveTrips(), isLoading = false)
            } catch (e: Exception) {
                _listState.value = TripListState(isLoading = false, error = e.message)
            }
        }
    }

    // ── Load single trip ───────────────────────────────────────────────────────

    fun loadTrip(tripId: String) {
        viewModelScope.launch {
            _detailState.value = TripDetailState(isLoading = true)
            try {
                _detailState.value = TripDetailState(trip = tripRepository.fetchTrip(tripId), isLoading = false)
            } catch (e: Exception) {
                _detailState.value = TripDetailState(isLoading = false, error = e.message)
            }
        }
    }

    // ── Create trip ────────────────────────────────────────────────────────────

    fun postTrip() {
        val currentForm = form.value
        if (!currentForm.isValid) {
            _postState.value = PostTripState.Error("Please fill in all required fields.")
            return
        }
        viewModelScope.launch {
            _postState.value = PostTripState.Loading
            try {
                val driverId = authRepository.currentUserId()
                    ?: throw IllegalStateException("Not authenticated.")
                val trip = tripRepository.createTrip(currentForm, driverId)
                _postState.value = PostTripState.Success(trip.id)
                form.value = NewTripForm() // reset form
            } catch (e: Exception) {
                _postState.value = PostTripState.Error(e.message ?: "Failed to post trip.")
            }
        }
    }

    fun resetPostState() { _postState.value = PostTripState.Idle }
}
