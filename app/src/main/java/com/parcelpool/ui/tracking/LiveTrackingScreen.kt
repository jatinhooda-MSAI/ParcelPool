package com.parcelpool.ui.tracking

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.parcelpool.service.LocationTrackingService
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun LiveTrackingScreen(
    tripId: String,
    isDriver: Boolean,
    onBack: () -> Unit,
    viewModel: TrackingViewModel = hiltViewModel()
) {
    val trip by viewModel.trip.collectAsState()
    val isTracking by viewModel.isTracking.collectAsState()
    val error by viewModel.error.collectAsState()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val locationPermission = rememberPermissionState(
        android.Manifest.permission.ACCESS_FINE_LOCATION
    )

    // Request permission on first composition for drivers
    LaunchedEffect(isDriver) {
        if (isDriver && !locationPermission.status.isGranted) {
            locationPermission.launchPermissionRequest()
        }
    }

    // Show errors via snackbar
    LaunchedEffect(error) {
        error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    // Default camera to trip origin, or 0,0 if no trip yet
    val originLat = trip?.originLat ?: 0.0
    val originLng = trip?.originLng ?: 0.0
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(originLat, originLng), 12f)
    }

    // Auto-animate camera to driver location when it updates
    LaunchedEffect(trip?.driverLat, trip?.driverLng) {
        val lat = trip?.driverLat
        val lng = trip?.driverLng
        if (lat != null && lng != null) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(LatLng(lat, lng), 15f)
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Live Tracking") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ── Google Map ──────────────────────────────────────────────────
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState
            ) {
                // Driver location marker (blue)
                val driverLat = trip?.driverLat
                val driverLng = trip?.driverLng
                if (driverLat != null && driverLng != null) {
                    Marker(
                        state = MarkerState(position = LatLng(driverLat, driverLng)),
                        title = "Driver",
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                    )
                }

                // Origin marker (green)
                trip?.let { t ->
                    Marker(
                        state = MarkerState(position = LatLng(t.originLat, t.originLng)),
                        title = "Origin: ${t.originName}",
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
                    )

                    // Destination marker (red)
                    Marker(
                        state = MarkerState(position = LatLng(t.destinationLat, t.destinationLng)),
                        title = "Destination: ${t.destinationName}",
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
                    )
                }
            }

            // ── Sender overlay: waiting message ─────────────────────────────
            if (!isDriver && trip?.driverLat == null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        "Waiting for driver to share location...",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }

            // ── Sender overlay: last-seen card ──────────────────────────────
            if (!isDriver && trip?.driverLat != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Last updated: ${formatTimestamp(trip?.driverLastSeen)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // ── Driver controls ─────────────────────────────────────────────
            if (isDriver) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!locationPermission.status.isGranted) {
                            Text(
                                "Location permission is required to share your position.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { locationPermission.launchPermissionRequest() }) {
                                Text("Grant permission")
                            }
                        } else if (!isTracking) {
                            Button(
                                onClick = {
                                    viewModel.setTracking(true)
                                    val intent = LocationTrackingService.startIntent(context, tripId)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        context.startForegroundService(intent)
                                    } else {
                                        context.startService(intent)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.LocationOn, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Start sharing location")
                            }
                        } else {
                            Button(
                                onClick = {
                                    viewModel.setTracking(false)
                                    context.stopService(
                                        LocationTrackingService.startIntent(context, tripId)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.LocationOn, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Stop sharing location")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTimestamp(iso: String?): String {
    if (iso.isNullOrBlank()) return "Unknown"
    return try {
        val instant = Instant.parse(iso)
        val zoned = instant.atZone(ZoneId.systemDefault())
        zoned.format(DateTimeFormatter.ofPattern("h:mm a"))
    } catch (_: Exception) {
        iso
    }
}
