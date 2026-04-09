package com.parcelpool.data.repository

import com.parcelpool.data.model.UserProfile
import com.parcelpool.data.model.UserRole
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val supabase: SupabaseClient
) {

    // ── Auth state ──────────────────────────────────────────────────────────

    /** Emits the current Supabase user whenever auth state changes. */
    val currentUserFlow: Flow<UserInfo?> = supabase.auth.sessionStatus.map { status ->
        supabase.auth.currentUserOrNull()
    }

    fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    fun isLoggedIn(): Boolean = supabase.auth.currentUserOrNull() != null

    // ── Sign up ─────────────────────────────────────────────────────────────

    /**
     * Creates a new Supabase Auth user.
     * The `handle_new_user` Postgres trigger will insert a matching row in `profiles`.
     */
    suspend fun signUp(name: String, email: String, password: String, role: UserRole) {
        supabase.auth.signUpWith(Email) {
            this.email    = email
            this.password = password
            data = buildJsonObject {
                put("name", name)
                put("role", role.name.lowercase())
            }
        }
    }

    // ── Sign in ─────────────────────────────────────────────────────────────

    suspend fun signIn(email: String, password: String) {
        supabase.auth.signInWith(Email) {
            this.email    = email
            this.password = password
        }
    }

    // ── Sign out ────────────────────────────────────────────────────────────

    suspend fun signOut() {
        supabase.auth.signOut()
    }

    // ── Profile ─────────────────────────────────────────────────────────────

    suspend fun fetchProfile(userId: String): UserProfile {
        return supabase.postgrest["profiles"]
            .select(Columns.ALL) {
                filter { eq("id", userId) }
                limit(1)
                single()
            }
            .decodeAs()
    }

    suspend fun updateProfile(userId: String, name: String, phone: String?) {
        supabase.postgrest["profiles"].update(
            {
                set("name", name)
                set("phone", phone)
            }
        ) {
            filter { eq("id", userId) }
        }
    }
}
