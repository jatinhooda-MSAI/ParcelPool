package com.parcelpool.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.parcelpool.data.model.Message
import kotlinx.coroutines.launch

/**
 * @param bookingId  The booking whose thread we're showing
 * @param otherName  Name of the other participant (shown in the top bar)
 * @param otherRole  "Driver" or "Sender" — shown as a subtitle
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    bookingId: String,
    otherName: String,
    otherRole: String,
    onBack: () -> Unit,
    viewModel: ChatViewModel = hiltViewModel()
) {
    val state       by viewModel.state.collectAsState()
    val inputText   by viewModel.inputText.collectAsState()
    val currentUser  = viewModel.currentUserId
    val listState    = rememberLazyListState()
    val scope        = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    // Initialize once
    LaunchedEffect(bookingId) { viewModel.initialize(bookingId) }

    // Auto-scroll to the bottom whenever messages list grows
    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            scope.launch {
                listState.animateScrollToItem(state.messages.lastIndex)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(otherName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            otherRole,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
                }
            )
        },
        // Bottom input bar sits above the system navigation bar
        bottomBar = {
            ChatInputBar(
                text     = inputText,
                onTextChange = { viewModel.inputText.value = it },
                isSending = state.isSending,
                onSend   = {
                    focusManager.clearFocus()
                    viewModel.sendMessage(bookingId)
                }
            )
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when {
                // Initial load spinner
                state.isLoadingHistory -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }

                // Empty state
                state.messages.isEmpty() -> {
                    Column(
                        Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("💬", fontSize = 48.sp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "No messages yet.\nSay hello to ${otherName.split(" ").first()}!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                // Message list
                else -> {
                    LazyColumn(
                        state           = listState,
                        modifier        = Modifier.fillMaxSize(),
                        contentPadding  = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(state.messages, key = { it.id }) { message ->
                            MessageBubble(
                                message     = message,
                                isOwn       = message.senderId == currentUser,
                                showSender  = message.senderId != currentUser
                            )
                        }
                    }
                }
            }

            // Error snackbar
            AnimatedVisibility(
                visible = state.error != null,
                enter   = fadeIn(),
                exit    = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 80.dp)
            ) {
                state.error?.let { err ->
                    Surface(
                        color  = MaterialTheme.colorScheme.errorContainer,
                        shape  = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.clearError() }) {
                                Text("OK", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Message bubble ────────────────────────────────────────────────────────────

@Composable
private fun MessageBubble(
    message: Message,
    isOwn: Boolean,
    showSender: Boolean
) {
    val bubbleColor = if (isOwn)
        MaterialTheme.colorScheme.primary
    else
        MaterialTheme.colorScheme.surfaceVariant

    val textColor = if (isOwn)
        MaterialTheme.colorScheme.onPrimary
    else
        MaterialTheme.colorScheme.onSurfaceVariant

    val bubbleShape = if (isOwn)
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp)
    else
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp)

    val alignment = if (isOwn) Alignment.End else Alignment.Start

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (isOwn) 56.dp else 0.dp,
                end   = if (isOwn) 0.dp  else 56.dp
            ),
        horizontalAlignment = alignment
    ) {
        // Sender name + avatar for the other person
        if (showSender) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 2.dp)
            ) {
                AvatarBubble(
                    name = message.sender?.name ?: "?",
                    size = 20.dp,
                    textStyle = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text  = message.sender?.name ?: "Unknown",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Bubble
        Surface(
            color  = bubbleColor,
            shape  = bubbleShape,
        ) {
            Text(
                text     = message.content,
                style    = MaterialTheme.typography.bodyMedium,
                color    = textColor,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        // Timestamp
        Text(
            text     = message.createdAt.formatMessageTime(),
            style    = MaterialTheme.typography.labelSmall,
            color    = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
        )

        Spacer(Modifier.height(2.dp))
    }
}

// ── Input bar ─────────────────────────────────────────────────────────────────

@Composable
private fun ChatInputBar(
    text: String,
    onTextChange: (String) -> Unit,
    isSending: Boolean,
    onSend: () -> Unit
) {
    Surface(
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value         = text,
                onValueChange = onTextChange,
                placeholder   = { Text("Message…", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                maxLines  = 4,
                shape     = RoundedCornerShape(24.dp),
                modifier  = Modifier.weight(1f)
            )

            Spacer(Modifier.width(8.dp))

            val canSend = text.isNotBlank() && !isSending
            FilledIconButton(
                onClick  = onSend,
                enabled  = canSend,
                modifier = Modifier.size(48.dp),
                colors   = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    disabledContainerColor = MaterialTheme.colorScheme.outline
                )
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        modifier    = Modifier.size(18.dp),
                        color       = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        Icons.Default.Send,
                        contentDescription = "Send",
                        tint = if (canSend) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

// ── Shared avatar composable ──────────────────────────────────────────────────

@Composable
fun AvatarBubble(
    name: String,
    size: androidx.compose.ui.unit.Dp = 36.dp,
    textStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium
) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text  = name.firstOrNull()?.uppercase() ?: "?",
            style = textStyle,
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ── Timestamp formatter ───────────────────────────────────────────────────────

private fun String.formatMessageTime(): String {
    return try {
        val instant = java.time.Instant.parse(
            if (this.endsWith("Z")) this else "${this.take(19)}Z"
        )
        val local = java.time.ZonedDateTime.ofInstant(
            instant, java.time.ZoneId.systemDefault()
        )
        val now   = java.time.ZonedDateTime.now()
        val fmt   = java.time.format.DateTimeFormatter.ofPattern("h:mm a")

        when {
            local.toLocalDate() == now.toLocalDate() -> local.format(fmt)
            local.toLocalDate() == now.toLocalDate().minusDays(1) -> "Yesterday ${local.format(fmt)}"
            else -> local.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, h:mm a"))
        }
    } catch (_: Exception) {
        this.take(16).replace("T", " ")
    }
}
