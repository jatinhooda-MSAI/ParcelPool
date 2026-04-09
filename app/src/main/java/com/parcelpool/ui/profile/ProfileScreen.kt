package com.parcelpool.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.parcelpool.ui.theme.Indigo600

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onSignOut: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state    by viewModel.state.collectAsState()
    val editName  by viewModel.editName.collectAsState()
    val editPhone by viewModel.editPhone.collectAsState()

    LaunchedEffect(state.saveSuccess) {
        if (state.saveSuccess) viewModel.dismissSaveSuccess()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile") },
                actions = {
                    TextButton(onClick = { viewModel.signOut(onSignOut) }) {
                        Icon(Icons.Default.Logout, null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(4.dp))
                        Text("Sign out", color = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(Indigo600),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    state.profile?.name?.firstOrNull()?.toString() ?: "?",
                    style = MaterialTheme.typography.displayMedium,
                    color = androidx.compose.ui.graphics.Color.White
                )
            }

            // Role badge
            state.profile?.let { profile ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        when (profile.role) {
                            com.parcelpool.data.model.UserRole.DRIVER -> "🚗 Driver"
                            com.parcelpool.data.model.UserRole.SENDER -> "📦 Sender"
                            com.parcelpool.data.model.UserRole.BOTH   -> "🚗 Driver & 📦 Sender"
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style    = MaterialTheme.typography.labelSmall
                    )
                }

                // Stats row
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatBox("⭐ Rating", "${"%.1f".format(profile.rating)} / 5.0")
                    StatBox("🚀 Trips",  "${profile.tripCount}")
                    StatBox("📧 Email",  profile.email.take(18))
                }
            }

            Divider()

            // Editable fields
            Text(
                "Edit profile",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = editName,
                onValueChange = { viewModel.editName.value = it },
                label  = { Text("Full name") },
                leadingIcon = { Icon(Icons.Default.Person, null) },
                singleLine  = true,
                modifier    = Modifier.fillMaxWidth(),
                shape       = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = editPhone,
                onValueChange = { viewModel.editPhone.value = it },
                label  = { Text("Phone number (optional)") },
                leadingIcon = { Icon(Icons.Default.Phone, null) },
                singleLine  = true,
                modifier    = Modifier.fillMaxWidth(),
                shape       = RoundedCornerShape(12.dp)
            )

            state.error?.let { err ->
                Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (state.saveSuccess) {
                Text("Profile saved!", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick  = { viewModel.saveProfile() },
                enabled  = !state.isSaving,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape    = RoundedCornerShape(12.dp)
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text("Save changes")
                }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
