package com.parcelpool.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Mirrors the `profiles` table in Supabase.
 * Created automatically via a Postgres trigger when a user registers.
 */
@Serializable
data class UserProfile(
    @SerialName("id")          val id: String        = "",
    @SerialName("name")        val name: String       = "",
    @SerialName("email")       val email: String      = "",
    @SerialName("phone")       val phone: String?     = null,
    @SerialName("avatar_url")  val avatarUrl: String? = null,
    @SerialName("role")        val role: UserRole     = UserRole.SENDER,
    @SerialName("rating")      val rating: Double     = 5.0,
    @SerialName("trip_count")  val tripCount: Int     = 0,
    @SerialName("created_at")  val createdAt: String  = ""
)

@Serializable
enum class UserRole {
    @SerialName("driver") DRIVER,
    @SerialName("sender") SENDER,
    @SerialName("both")   BOTH;

    val isDriver get() = this == DRIVER || this == BOTH
    val isSender get() = this == SENDER || this == BOTH
}
