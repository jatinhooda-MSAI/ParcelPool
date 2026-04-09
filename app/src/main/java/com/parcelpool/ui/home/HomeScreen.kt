package com.parcelpool.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.parcelpool.data.model.Booking
import com.parcelpool.data.model.Trip
import com.parcelpool.data.model.UserRole
import com.parcelpool.ui.trip.TripCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onTripClick: (String) -> Unit,
    onBookingClick: (String) -> Unit,
    onPostTrip: () -> Unit,
    onBrowseTrips: () -> Unit,
    onSignOut: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val profile = state.profile
    val role    = profile?.role ?: UserRole.SENDER

    // Tab state — drivers see [My Trips | Requests], senders see [Find Trips | My Packages]
    var selectedTab by remember { mutableStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("ParcelPool", style = MaterialTheme.typography.titleLarge)
                        profile?.let {
                            Text(
                                "Hi, ${it.name.split(" ").first()} 👋",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    // Show pending requests badge for drivers
                    if (role.isDriver && state.pendingRequests.isNotEmpty()) {
                        BadgedBox(
                            badge = { Badge { Text("${state.pendingRequests.size}") } }
                        ) {
                            Icon(Icons.Default.Notifications, "Requests")
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    IconButton(onClick = { viewModel.signOut(onSignOut) }) {
                        Icon(Icons.Default.Logout, "Sign out")
                    }
                }
            )
        },
        floatingActionButton = {
            if (role.isDriver) {
                ExtendedFloatingActionButton(
                    onClick = onPostTrip,
                    icon    = { Icon(Icons.Default.Add, null) },
                    text    = { Text("Post a trip") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Tab row
            val tabs = if (role.isDriver) listOf("My Trips", "Requests") else listOf("Find Trips", "My Packages")
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { i, label ->
                    Tab(
                        selected = selectedTab == i,
                        onClick  = { selectedTab = i },
                        text     = { Text(label) }
                    )
                }
            }

            // Pull to refresh indicator
            if (state.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Error banner
            state.error?.let { msg ->
                Surface(
                    color    = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Error, null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { viewModel.loadData() }) { Text("Retry") }
                    }
                }
            }

            // Content
            when {
                // Driver tabs
                role.isDriver && selectedTab == 0 -> TripListTab(
                    trips       = state.myTrips,
                    emptyMessage = "You haven't posted any trips yet.\nTap + to post your first trip.",
                    onTripClick = onTripClick
                )
                role.isDriver && selectedTab == 1 -> RequestsTab(
                    bookings = state.pendingRequests,
                    onBookingClick = onBookingClick
                )

                // Sender tabs
                !role.isDriver && selectedTab == 0 -> TripListTab(
                    trips        = state.trips,
                    emptyMessage = "No active trips found right now.\nCheck back soon!",
                    onTripClick  = onTripClick,
                    actionLabel  = "Browse all trips",
                    onAction     = onBrowseTrips
                )
                !role.isDriver && selectedTab == 1 -> BookingsTab(
                    bookings      = state.myBookings,
                    onBookingClick = onBookingClick
                )
            }
        }
    }
}

// ── Sub-tabs ──────────────────────────────────────────────────────────────────

@Composable
private fun TripListTab(
    trips: List<Trip>,
    emptyMessage: String,
    onTripClick: (String) -> Unit,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    if (trips.isEmpty()) {
        EmptyState(emptyMessage, actionLabel, onAction)
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(trips, key = { it.id }) { trip ->
                TripCard(trip = trip, onClick = { onTripClick(trip.id) })
            }
        }
    }
}

@Composable
private fun RequestsTab(bookings: List<Booking>, onBookingClick: (String) -> Unit) {
    if (bookings.isEmpty()) {
        EmptyState("No pending package requests.\nThey'll appear here when senders book your trips.")
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(bookings, key = { it.id }) { booking ->
                BookingRequestCard(booking = booking, onClick = { onBookingClick(booking.id) })
            }
        }
    }
}

@Composable
private fun BookingsTab(bookings: List<Booking>, onBookingClick: (String) -> Unit) {
    if (bookings.isEmpty()) {
        EmptyState("You haven't sent any packages yet.\nFind a trip and book a slot!")
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(bookings, key = { it.id }) { booking ->
                SenderBookingCard(booking = booking, onClick = { onBookingClick(booking.id) })
            }
        }
    }
}

// ── Cards ─────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingRequestCard(booking: Booking, onClick: () -> Unit) {
    Card(
        onClick   = onClick,
        modifier  = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    booking.sender?.name ?: "Sender",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.weight(1f))
                StatusChip(booking.status.displayName, booking.status.color)
            }
            Spacer(Modifier.height(8.dp))
            Text("📦 ${booking.packageDescription}", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            Text("↑ ${booking.pickupAddress}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("↓ ${booking.dropoffAddress}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            booking.packageWeightKg?.let {
                Spacer(Modifier.height(4.dp))
                Text("${it}kg${if (booking.fragile) " · ⚠️ Fragile" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SenderBookingCard(booking: Booking, onClick: () -> Unit) {
    Card(
        onClick   = onClick,
        modifier  = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val trip = booking.trip
                Text(
                    "${trip?.originName ?: "?"} → ${trip?.destinationName ?: "?"}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(booking.status.displayName, booking.status.color)
            }
            Spacer(Modifier.height(8.dp))
            Text("📦 ${booking.packageDescription}", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            Text("↑ ${booking.pickupAddress}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("↓ ${booking.dropoffAddress}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            booking.totalPrice?.let {
                Spacer(Modifier.height(4.dp))
                Text("$${"%.2f".format(it)}", style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun StatusChip(label: String, colorLong: Long) {
    val color = androidx.compose.ui.graphics.Color(colorLong.toInt())
    Surface(
        color  = color.copy(alpha = 0.15f),
        shape  = MaterialTheme.shapes.small
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style    = MaterialTheme.typography.labelSmall,
            color    = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EmptyState(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("📭", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(16.dp))
        Text(
            message,
            style   = MaterialTheme.typography.bodyMedium,
            color   = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}
