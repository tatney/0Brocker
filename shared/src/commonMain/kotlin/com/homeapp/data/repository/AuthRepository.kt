package com.homeapp.data.repository

import com.homeapp.data.model.AuthState
import com.homeapp.data.model.User
import kotlinx.coroutines.flow.Flow

/** Outcome of a successful sign-in; tells the UI whether onboarding still needs to run. */
data class SignInResult(
    val user: User,
    val isOnboarded: Boolean,
)

interface AuthRepository {
    /** Emits the current auth state reactively. */
    fun observeSession(): Flow<AuthState>

    /**
     * Signs [email] in with [password]. Returns the signed-in user on success,
     * or a failure (invalid credentials) when the email or password is wrong.
     */
    suspend fun signIn(email: String, password: String): Result<SignInResult>

    /**
     * Creates a new account for [email] with [password] and signs the user in.
     * The new user still needs to complete onboarding before entering the app.
     */
    suspend fun signUp(email: String, password: String): Result<Unit>
    suspend fun signUp(email: String, password: String, details: com.homeapp.features.auth.RegistrationDetails): Result<Unit>

    suspend fun sendEmailCode(email: String, confirmation: Boolean): Result<Unit> = Result.failure(IllegalStateException("Email recovery requires a live account"))
    suspend fun confirmEmail(email: String, code: String): Result<Unit> = Result.failure(IllegalStateException("Email confirmation requires a live account"))
    suspend fun resetPassword(email: String, code: String, password: String): Result<Unit> = Result.failure(IllegalStateException("Password recovery requires a live account"))

    /** Persists the finished onboarding details (name + avatar) for the session user. */
    suspend fun completeOnboarding(fullName: String, avatarEmoji: String)

    suspend fun refreshProfile():Result<Unit> = Result.success(Unit)
    suspend fun updateProfile(name: String, phone: String): Result<Unit> = Result.failure(IllegalStateException("Profile editing is unavailable"))
    suspend fun updatePhoto(photo: com.homeapp.data.cloud.ServicePhoto?): Result<Unit> = Result.failure(IllegalStateException("Photo editing is unavailable"))
    suspend fun submitIdentity(nin: String): Result<Unit> = Result.failure(IllegalStateException("Identity submission is unavailable"))
    suspend fun deleteAccount(password: String): Result<Unit> = Result.failure(IllegalStateException("Account deletion is unavailable"))

    /** Clears the active session (log out). */
    suspend fun signOut()
}
