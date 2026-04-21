package com.parcelpool.ui.booking

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.parcelpool.data.model.BookingStatus
import com.parcelpool.ui.home.StatusChip

/**
 * @param onOpenChat  Called with (bookingId, otherPartyName, otherPartyRole)
 *                    to open the chat screen. Phase 2 addition.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingDetailScreen(
    bookingId: String,
    currentUserId: String,
    onBack: () -> Unit,
    onOpenChat: (bookingId: String, otherName: String, otherRole: String) -> Unit = { _, _, _ -> },
    onOpenTracking: (tripId: String, isDriver: Boolean) -> Unit = { _, _ -> },
    viewModel: BookingViewModel = hiltViewModel()
) {
    val state by viewModel.detailState.collectAsState()

    LaunchedEffect(bookingId) { viewModel.loadBookingDetail(bookingId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Booking details") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
                },
                // Phase 2 — Chat action in top bar (shown when booking is accepted or beyond)
                actions = {
                    val booking = state.booking
                    val canChat = booking != null &&
                        booking.status != BookingStatus.PENDING &&
                        booking.status != BookingStatus.REJECTED &&
                        booking.status != BookingStatus.CANCELLED

                    if (canChat && booking != null) {
                        val driverIsCurrentUser = booking.senderId != currentUserId
                        val otherName = if (driverIsCurrentUser)
                            booking.sender?.name ?: "Sender"
                        else
                            booking.trip?.driver?.name ?: "Driver"
                        val otherRole = if (driverIsCurrentUser) "Sender" else "Driver"

                        IconButton(
                            onClick = { onOpenChat(bookingId, otherName, otherRole) }
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = "Open chat")
                        }
                    }
                }
            )
        }
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.error != null -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(state.error!!, color = MaterialTheme.colorScheme.error)
            }
            state.booking != null -> {
                val booking  = state.booking!!
                val trip     = booking.trip

                // Determine roles: sender vs driver
                val driverIsCurrentUser = booking.senderId != currentUserId

                // Resolve the other party's name and role for the chat button
                val otherName = if (driverIsCurrentUser)
                    booking.sender?.name ?: "Sender"
                else
                    trip?.driver?.name ?: "Driver"
                val otherRole = if (driverIsCurrentUser) "Sender" else "Driver"

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // ── Status banner ─────────────────────────────────────────
                    Surface(
                        color = androidx.compose.ui.graphics.Color(booking.status.color.toInt())
                            .copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Status",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            StatusChip(booking.status.displayName, booking.status.color)
                        }
                    }

                    // ── Phase 2 — Chat banner (accepted or beyond) ────────────
                    if (booking.status == BookingStatus.ACCEPTED ||
                        booking.status == BookingStatus.PICKED_UP
                    ) {
                        OutlinedButton(
                            onClick  = { onOpenChat(bookingId, otherName, otherRole) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Chat, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Chat with $otherName")
                        }
                    }

                    // ── Phase 3 — Tracking buttons ───────────────────────────
                    // Sender: "Track package" when status is PICKED_UP
                    if (!driverIsCurrentUser && booking.status == BookingStatus.PICKED_UP) {
                        Button(
                            onClick  = { onOpenTracking(booking.tripId, false) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Track package")
                        }
                    }
                    // Driver: "Share location" when status is PICKED_UP
                    if (driverIsCurrentUser && booking.status == BookingStatus.PICKED_UP) {
                        OutlinedButton(
                            onClick  = { onOpenTracking(booking.tripId, true) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Share location")
                        }
                    }

                    // ── Trip info ─────────────────────────────────────────────
                    trip?.let { t ->
                        InfoCard("Trip") {
                            DetailRow("Route", "${t.originName} → ${t.destinationName}")
                            DetailRow("Departure", t.departureTime.take(16).replace("T", " at "))
                            DetailRow("Vehicle", "${t.vehicleType.icon} ${t.vehicleType.displayName}")
                        }
                    }

                    // ── Package info ──────────────────────────────────────────
                    InfoCard("Package") {
                        DetailRow("Description", booking.packageDescription)
                        booking.packageWeightKg?.let { DetailRow("Weight", "${it} kg") }
                        DetailRow("Fragile", if (booking.fragile) "⚠️ Yes" else "No")
                        booking.specialInstructions?.let { DetailRow("Instructions", it) }
                    }

                    // ── Addresses ─────────────────────────────────────────────
                    InfoCard("Pickup & Drop-off") {
                        DetailRow("↑ Pickup",   booking.pickupAddress)
                        DetailRow("↓ Drop-off", booking.dropoffAddress)
                    }

                    // ── Pricing ───────────────────────────────────────────────
                    booking.totalPrice?.let { price ->
                        InfoCard("Pricing") {
                            DetailRow("Total", "$${"%.2f".format(price)}", highlight = true)
                        }
                    }

                    // ── Error from actions ────────────────────────────────────
                    if (state.actionState is ActionState.Error) {
                        Text(
                            (state.actionState as ActionState.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    val isActing = state.actionState is ActionState.Loading

                    // ── Driver: accept / reject ───────────────────────────────
                    if (driverIsCurrentUser && booking.status == BookingStatus.PENDING) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick  = { viewModel.rejectBooking(bookingId) },
                                enabled  = !isActing,
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors   = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                if (isActing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                else { Icon(Icons.Default.Close, null); Spacer(Modifier.width(4.dp)); Text("Reject") }
                            }
                            Button(
                                onClick  = { viewModel.acceptBooking(bookingId) },
                                enabled  = !isActing,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                if (isActing) CircularProgressIndicator(
                                    Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                else { Icon(Icons.Default.Check, null); Spacer(Modifier.width(4.dp)); Text("Accept") }
                            }
                        }
                    }

                    // ── Driver: mark picked up ────────────────────────────────
                    if (driverIsCurrentUser && booking.status == BookingStatus.ACCEPTED) {
                        Button(
                            onClick  = { viewModel.markPickedUp(bookingId) },
                            enabled  = !isActing,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Mark as Picked Up 📦") }
                    }

                    // ── Driver: mark delivered ────────────────────────────────
                    if (driverIsCurrentUser && booking.status == BookingStatus.PICKED_UP) {
                        Button(
                            onClick  = { viewModel.markDelivered(bookingId) },
                            enabled  = !isActing,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Mark as Delivered ✅") }
                    }

                    // ── Sender: cancel pending ────────────────────────────────
                    if (!driverIsCurrentUser && booking.status == BookingStatus.PENDING) {
                        OutlinedButton(
                            onClick  = { viewModel.cancelBooking(bookingId) },
                            enabled  = !isActing,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors   = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) { Text("Cancel booking") }
                    }
                }
            }
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

@Composable
private fun InfoCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            value,
            style      = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color      = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
            modifier   = Modifier.weight(0.6f)
        )
    }
}
