package com.parcelpool.ui.trip

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.parcelpool.data.model.VehicleType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostTripScreen(
    onTripPosted: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: TripViewModel = hiltViewModel()
) {
    val form      by viewModel.form.collectAsState()
    val postState by viewModel.postState.collectAsState()

    LaunchedEffect(postState) {
        if (postState is PostTripState.Success) {
            viewModel.resetPostState()
            onTripPosted((postState as PostTripState.Success).tripId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Post a trip") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── Route ─────────────────────────────────────────────────────────
            SectionHeader(icon = "🗺️", title = "Route")

            OutlinedTextField(
                value = form.originName,
                onValueChange = { viewModel.updateForm { copy(originName = it) } },
                label = { Text("Pickup city / address *") },
                leadingIcon = { Icon(Icons.Default.TripOrigin, null) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = form.originLat,
                    onValueChange = { viewModel.updateForm { copy(originLat = it) } },
                    label = { Text("Lat (opt)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = form.originLng,
                    onValueChange = { viewModel.updateForm { copy(originLng = it) } },
                    label = { Text("Lng (opt)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            OutlinedTextField(
                value = form.destinationName,
                onValueChange = { viewModel.updateForm { copy(destinationName = it) } },
                label = { Text("Drop-off city / address *") },
                leadingIcon = { Icon(Icons.Default.Place, null) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = form.destinationLat,
                    onValueChange = { viewModel.updateForm { copy(destinationLat = it) } },
                    label = { Text("Lat (opt)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = form.destinationLng,
                    onValueChange = { viewModel.updateForm { copy(destinationLng = it) } },
                    label = { Text("Lng (opt)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // ── Departure ─────────────────────────────────────────────────────
            SectionHeader(icon = "📅", title = "Departure")

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = form.departureDate,
                    onValueChange = { viewModel.updateForm { copy(departureDate = it) } },
                    label = { Text("Date * (YYYY-MM-DD)") },
                    leadingIcon = { Icon(Icons.Default.CalendarToday, null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = form.departureTime,
                    onValueChange = { viewModel.updateForm { copy(departureTime = it) } },
                    label = { Text("Time * (HH:MM)") },
                    leadingIcon = { Icon(Icons.Default.Schedule, null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // ── Capacity ──────────────────────────────────────────────────────
            SectionHeader(icon = "📦", title = "Capacity & pricing")

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = form.availableSlots,
                    onValueChange = { viewModel.updateForm { copy(availableSlots = it) } },
                    label = { Text("Package slots *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = form.maxWeightKg,
                    onValueChange = { viewModel.updateForm { copy(maxWeightKg = it) } },
                    label = { Text("Max kg (opt)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            OutlinedTextField(
                value = form.pricePerKg,
                onValueChange = { viewModel.updateForm { copy(pricePerKg = it) } },
                label = { Text("Price per kg $ (opt)") },
                leadingIcon = { Icon(Icons.Default.AttachMoney, null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // ── Vehicle ───────────────────────────────────────────────────────
            SectionHeader(icon = "🚗", title = "Vehicle")

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VehicleType.values().forEach { type ->
                    FilterChip(
                        selected = form.vehicleType == type,
                        onClick  = { viewModel.updateForm { copy(vehicleType = type) } },
                        label    = { Text("${type.icon} ${type.displayName}") }
                    )
                }
            }

            // ── Notes ─────────────────────────────────────────────────────────
            SectionHeader(icon = "📝", title = "Notes")

            OutlinedTextField(
                value = form.notes,
                onValueChange = { viewModel.updateForm { copy(notes = it) } },
                label = { Text("Any restrictions, special instructions…") },
                minLines = 3, maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // ── Error ─────────────────────────────────────────────────────────
            if (postState is PostTripState.Error) {
                Text(
                    (postState as PostTripState.Error).message,
                    color  = MaterialTheme.colorScheme.error,
                    style  = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(4.dp))

            // ── Submit ────────────────────────────────────────────────────────
            Button(
                onClick  = { viewModel.postTrip() },
                enabled  = postState !is PostTripState.Loading,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(12.dp)
            ) {
                if (postState is PostTripState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color    = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.Send, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Post trip", style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionHeader(icon: String, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
        Text(icon, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.width(8.dp))
        Divider(modifier = Modifier.weight(1f))
    }
}
