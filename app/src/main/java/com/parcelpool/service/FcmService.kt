package com.parcelpool.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.parcelpool.MainActivity
import com.parcelpool.R
import com.parcelpool.data.repository.AuthRepository
import dagger.hilt.android.AndroidEntryPoint
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Firebase Cloud Messaging service.
 *
 * Responsibilities:
 * 1. [onNewToken] — When FCM issues a new registration token, persist it
 *    to the `profiles.fcm_token` column so the backend Edge Function can
 *    look it up when sending notifications.
 *
 * 2. [onMessageReceived] — Build and show a local notification when a
 *    message arrives while the app is in the background / killed.
 *    (Foreground messages are handled by the chat UI's Realtime subscription.)
 *
 * Setup required:
 *   - Add app/google-services.json from your Firebase project.
 *   - Enable Cloud Messaging in the Firebase Console.
 *   - Uncomment the google-services plugin in build.gradle.kts files.
 */
@AndroidEntryPoint
class FcmService : FirebaseMessagingService() {

    @Inject lateinit var supabase: SupabaseClient
    @Inject lateinit var authRepository: AuthRepository

    private val serviceScope = CoroutineScope(Dispatchers.IO)

    companion object {
        const val CHANNEL_MESSAGES = "parcelpool_messages"
        const val CHANNEL_BOOKINGS = "parcelpool_bookings"

        // Notification data keys (must match Edge Function payload)
        const val KEY_TYPE       = "type"       // "new_message" | "booking_update"
        const val KEY_TITLE      = "title"
        const val KEY_BODY       = "body"
        const val KEY_BOOKING_ID = "booking_id"

        /** Call on app start to ensure the latest FCM token is on file. */
        fun syncToken(supabase: SupabaseClient, userId: String) {
            try {
                com.google.firebase.messaging.FirebaseMessaging.getInstance().token
                    .addOnSuccessListener { token ->
                        CoroutineScope(Dispatchers.IO).launch {
                            persistToken(supabase, userId, token)
                        }
                    }
            } catch (_: Exception) {
                // Firebase not initialized (google-services.json not added yet) — skip
            }
        }

        suspend fun persistToken(supabase: SupabaseClient, userId: String, token: String) {
            try {
                supabase.postgrest["profiles"].update(
                    { set("fcm_token", token) }
                ) { filter { eq("id", userId) } }
            } catch (_: Exception) {}
        }
    }

    // ── Token refresh ─────────────────────────────────────────────────────────

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val userId = authRepository.currentUserId() ?: return
        serviceScope.launch { persistToken(supabase, userId, token) }
    }

    // ── Incoming notification ─────────────────────────────────────────────────

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data

        val title     = data[KEY_TITLE]      ?: message.notification?.title ?: "ParcelPool"
        val body      = data[KEY_BODY]       ?: message.notification?.body  ?: ""
        val bookingId = data[KEY_BOOKING_ID] ?: ""
        val type      = data[KEY_TYPE]       ?: "new_message"

        val channelId = if (type == "booking_update") CHANNEL_BOOKINGS else CHANNEL_MESSAGES

        showNotification(title, body, channelId, bookingId)
    }

    // ── Notification builder ──────────────────────────────────────────────────

    private fun showNotification(
        title: String,
        body: String,
        channelId: String,
        bookingId: String
    ) {
        ensureNotificationChannels()

        // Deep link: open the booking detail screen on tap
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("bookingId", bookingId)
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_email) // replace with R.drawable.ic_notification
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun ensureNotificationChannels() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (manager.getNotificationChannel(CHANNEL_MESSAGES) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_MESSAGES,
                    "Chat messages",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "New chat messages from drivers and senders" }
            )
        }
        if (manager.getNotificationChannel(CHANNEL_BOOKINGS) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_BOOKINGS,
                    "Booking updates",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Booking accepted, rejected, and status changes" }
            )
        }
    }
}
