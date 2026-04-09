package com.parcelpool.ui.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.parcelpool.data.model.Booking
import com.parcelpool.data.model.BookingStatus
import com.parcelpool.data.model.NewBookingForm
import com.parcelpool.data.model.Trip
import com.parcelpool.data.repository.AuthRepository
import com.parcelpool.data.repository.BookingRepository
import com.parcelpool.data.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// ── Book Package state ─────────────────────────────────────────────────────────

sealed class BookPackageState {
    object Idle    : BookPackageState()
    object Loading : BookPackageState()
    data class Success(val bookingId: String) : BookPackageState()
    data class Error(val message: String)     : BookPackageState()
}

// ── Booking detail state ───────────────────────────────────────────────────────

data class BookingDetailState(
    val booking: Booking?  = null,
    val isLoading: Boolean = true,
    val error: String?     = null,
    val actionState: ActionState = ActionState.Idle
)

sealed class ActionState {
    object Idle    : ActionState()
    object Loading : ActionState()
    object Success : ActionState()
    data class Error(val message: String) : ActionState()
}

// ── ViewModel ─────────────────────────────────────────────────────────────────

@HiltViewModel
class BookingViewModel @Inject constructor(
    private val bookingRepository: BookingRepository,
    private val tripRepository: TripRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    // Book Package
    val form               = MutableStateFlow(NewBookingForm())
    private val _bookState = MutableStateFlow<BookPackageState>(BookPackageState.Idle)
    val bookState: StateFlow<BookPackageState> = _bookState.asStateFlow()

    // For displaying the trip summary in the booking form
    private val _tripForBooking = MutableStateFlow<Trip?>(null)
    val tripForBooking: StateFlow<Trip?> = _tripForBooking.asStateFlow()

    // Booking detail
    private val _detailState = MutableStateFlow(BookingDetailState())
    val detailState: StateFlow<BookingDetailState> = _detailState.asStateFlow()

    // ── Form mutators ──────────────────────────────────────────────────────────

    fun updateForm(update: NewBookingForm.() -> NewBookingForm) { form.value = form.value.update() }

    // ── Load trip summary for booking form ─────────────────────────────────────

    fun loadTripForBooking(tripId: String) {
        viewModelScope.launch {
            try { _tripForBooking.value = tripRepository.fetchTrip(tripId) }
            catch (_: Exception) {}
        }
    }

    // ── Submit booking ─────────────────────────────────────────────────────────

    fun submitBooking(tripId: String) {
        val currentForm = form.value
        if (!currentForm.isValid) {
            _bookState.value = BookPackageState.Error("Please fill in pickup address, drop-off address, and package description.")
            return
        }
        viewModelScope.launch {
            _bookState.value = BookPackageState.Loading
            try {
                val senderId = authRepository.currentUserId()
                    ?: throw IllegalStateException("Not authenticated.")
                val pricePerKg = _tripForBooking.value?.pricePerKg
                val booking = bookingRepository.createBooking(tripId, senderId, currentForm, pricePerKg)
                form.value = NewBookingForm() // reset
                _bookState.value = BookPackageState.Success(booking.id)
            } catch (e: Exception) {
                _bookState.value = BookPackageState.Error(e.message ?: "Booking failed.")
            }
        }
    }

    fun resetBookState() { _bookState.value = BookPackageState.Idle }

    // ── Load booking detail ────────────────────────────────────────────────────

    fun loadBookingDetail(bookingId: String) {
        viewModelScope.launch {
            _detailState.value = BookingDetailState(isLoading = true)
            try {
                val booking = bookingRepository.fetchBooking(bookingId)
                _detailState.value = BookingDetailState(booking = booking, isLoading = false)
            } catch (e: Exception) {
                _detailState.value = BookingDetailState(isLoading = false, error = e.message)
            }
        }
    }

    // ── Driver actions: accept / reject ────────────────────────────────────────

    fun acceptBooking(bookingId: String) = updateBookingStatus(bookingId, BookingStatus.ACCEPTED)
    fun rejectBooking(bookingId: String) = updateBookingStatus(bookingId, BookingStatus.REJECTED)
    fun markPickedUp(bookingId: String)  = updateBookingStatus(bookingId, BookingStatus.PICKED_UP)
    fun markDelivered(bookingId: String) = updateBookingStatus(bookingId, BookingStatus.DELIVERED)
    fun cancelBooking(bookingId: String) = updateBookingStatus(bookingId, BookingStatus.CANCELLED)

    private fun updateBookingStatus(bookingId: String, status: BookingStatus) {
        viewModelScope.launch {
            _detailState.value = _detailState.value.copy(actionState = ActionState.Loading)
            try {
                bookingRepository.updateBookingStatus(bookingId, status)
                // Reload
                val updated = bookingRepository.fetchBooking(bookingId)
                _detailState.value = BookingDetailState(booking = updated, actionState = ActionState.Success)
            } catch (e: Exception) {
                _detailState.value = _detailState.value.copy(
                    actionState = ActionState.Error(e.message ?: "Action failed.")
                )
            }
        }
    }
}
