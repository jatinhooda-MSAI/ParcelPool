package com.parcelpool.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.parcelpool.data.model.Booking
import com.parcelpool.data.model.Trip
import com.parcelpool.data.model.UserProfile
import com.parcelpool.data.repository.AuthRepository
import com.parcelpool.data.repository.BookingRepository
import com.parcelpool.data.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val profile: UserProfile?    = null,
    val trips: List<Trip>        = emptyList(),   // Active trips (sender view)
    val myTrips: List<Trip>      = emptyList(),   // Driver's own trips
    val myBookings: List<Booking> = emptyList(),  // Sender's bookings
    val pendingRequests: List<Booking> = emptyList(), // Driver's incoming requests
    val isLoading: Boolean       = true,
    val error: String?           = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val tripRepository: TripRepository,
    private val bookingRepository: BookingRepository
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init { loadData() }

    fun loadData() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val userId = authRepository.currentUserId() ?: return@launch

                // Load profile first to know the role
                val profile = authRepository.fetchProfile(userId)

                // Load data in parallel based on role
                val tripsDeferred    = async { if (profile.role.isSender) tripRepository.fetchActiveTrips() else emptyList() }
                val myTripsDeferred  = async { if (profile.role.isDriver) tripRepository.fetchDriverTrips(userId) else emptyList() }
                val bookingsDeferred = async { if (profile.role.isSender) bookingRepository.fetchSenderBookings(userId) else emptyList() }
                val requestsDeferred = async { if (profile.role.isDriver) bookingRepository.fetchDriverBookingRequests(userId) else emptyList() }

                _state.value = HomeUiState(
                    profile         = profile,
                    trips           = tripsDeferred.await(),
                    myTrips         = myTripsDeferred.await(),
                    myBookings      = bookingsDeferred.await(),
                    pendingRequests = requestsDeferred.await(),
                    isLoading       = false
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error     = e.message ?: "Failed to load data."
                )
            }
        }
    }

    fun signOut(onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                authRepository.signOut()
                onComplete()
            } catch (_: Exception) { onComplete() }
        }
    }
}
