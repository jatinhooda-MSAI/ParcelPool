package com.parcelpool.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Parses an ISO-8601 timestamp (e.g. "2025-06-01T14:30:00") and returns
 * a human-friendly string like "Jun 1 at 2:30 PM".
 */
fun String.formatDeparture(): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val date = sdf.parse(this.take(19)) ?: return this
        SimpleDateFormat("MMM d 'at' h:mm a", Locale.US).format(date)
    } catch (_: Exception) {
        this.take(16).replace("T", " at ")
    }
}

/** Returns initials from a full name (e.g. "John Doe" → "JD"). */
fun String.initials(): String =
    split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }

/** Rounds a Double to N decimal places. */
fun Double.round(decimals: Int = 2): Double {
    var multiplier = 1.0
    repeat(decimals) { multiplier *= 10 }
    return kotlin.math.round(this * multiplier) / multiplier
}
