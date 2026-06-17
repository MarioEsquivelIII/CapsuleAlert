package com.capsulealert.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Wraps Supabase Auth (GoTrue). All calls are suspend and return [Result] so the UI
 * can show errors without try/catch. Session persistence is handled by the SDK.
 *
 * The app is usable offline before sign-in (guest mode); [currentUserId] returns a
 * stable local id in that case so Room rows still have an owner.
 */
@Singleton
class AuthRepository @Inject constructor(
    private val client: SupabaseClient,
) {
    val sessionStatus: Flow<SessionStatus> = client.auth.sessionStatus

    suspend fun signUp(email: String, password: String): Result<Unit> = runCatching {
        client.auth.signUpWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun signOut(): Result<Unit> = runCatching { client.auth.signOut() }

    fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    companion object {
        /** Owner id for rows created before the user signs in. */
        const val GUEST_USER_ID = "guest-local"
    }
}
