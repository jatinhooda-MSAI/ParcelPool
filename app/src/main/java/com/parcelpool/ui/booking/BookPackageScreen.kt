package com.parcelpool.ui.booking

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookPackageScreen(
    tripId: String,
    onBooked: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: BookingViewModel = hiltViewModel()
) {
    val form       by viewModel.form.collectAsState()
    val bookState  by viewModel.bookState.collectAsState()
    val trip       by viewModel.tripForBooking.collectAsState()

    LaunchedEffect(tripId) { viewModel.loadTripForBooking(tripId) }

    LaunchedEffect(bookState) {
        if (bookState is BookPackageState.Success) {
            viewModel.resetBookState()
            onBooked((bookState as BookPackageState.Success).bookingId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Book a package slot") },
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
            // Trip summary banner
            trip?.let { t ->
                Surface(
                    color  = MaterialTheme.colorScheme.primaryContainer,
                    shape  = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "${t.originName} → ${t.destinationName}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            t.departureTime.take(16).replace("T", " at "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        t.pricePerKg?.let {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Price: $${"%.2f".format(it)}/kg",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // ── Package details ───────────────────────────────────────────────
            Text("Package details", style = MaterialTheme.typography.titleSmall)

            OutlinedTextField(
                value = form.packageDescription,
                onValueChange = { viewModel.updateForm { copy(packageDescription = it) } },
                label = { Text("What are you sending? *") },
                leadingIcon = { Icon(Icons.Default.Inventory2, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = form.packageWeightKg,
                    onValueChange = { viewModel.updateForm { copy(packageWeightKg = it) } },
                    label = { Text("Weight (kg, opt)") },
                    leadingIcon = { Icon(Icons.Default.Scale, null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                // Fragile toggle
                Column(
                    Modifier
                        .weight(1f)
                        .padding(top = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Fragile?", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Switch(
                        checked  = form.fragile,
                        onCheckedChange = { viewModel.updateForm { copy(fragile = it) } }
                    )
                }
            }

            // Estimated price display
            val estimated = remember(form.packageWeightKg, trip?.pricePerKg) {
                val w = form.packageWeightKg.toDoubleOrNull()
                val p = trip?.pricePerKg
                if (w != null && p != null) "Estimated: $${"%.2f".format(w * p)}" else null
            }
            estimated?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }

            // ── Pickup & drop-off ─────────────────────────────────────────────
            Divider(Modifier.padding(vertical = 4.dp))
            Text("Pickup & drop-off", style = MaterialTheme.typography.titleSmall)

            OutlinedTextField(
                value = form.pickupAddress,
                onValueChange = { viewModel.updateForm { copy(pickupAddress = it) } },
                label = { Text("Pickup address *") },
                leadingIcon = { Icon(Icons.Default.TripOrigin, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = form.dropoffAddress,
                onValueChange = { viewModel.updateForm { copy(dropoffAddress = it) } },
                label = { Text("Drop-off address *") },
                leadingIcon = { Icon(Icons.Default.Place, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // ── Special instructions ──────────────────────────────────────────
            OutlinedTextField(
                value = form.specialInstructions,
                onValueChange = { viewModel.updateForm { copy(specialInstructions = it) } },
                label = { Text("Special instructions (opt)") },
                minLines = 2, maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // ── Error ─────────────────────────────────────────────────────────
            if (bookState is BookPackageState.Error) {
                Text(
                    (bookState as BookPackageState.Error).message,
                    color  = MaterialTheme.colorScheme.error,
                    style  = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(4.dp))

            // ── Submit ────────────────────────────────────────────────────────
            Button(
                onClick  = { viewModel.submitBooking(tripId) },
                enabled  = bookState !is BookPackageState.Loading,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(12.dp)
            ) {
                if (bookState is BookPackageState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color    = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.LocalShipping, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Request booking", style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
