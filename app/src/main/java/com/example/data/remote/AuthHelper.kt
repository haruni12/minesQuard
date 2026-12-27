package com.example.data.remote

import android.util.Log
import com.example.data.local.ShiftType
import com.example.data.local.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

private const val AUTH_TAG = "Auth"

/**
 * In-memory registration draft held only while transitioning from account creation
 * to saving the Firestore profile. Intentionally excludes passwords.
 */
data class AccountRegistrationDraft(
    val role: UserRole = UserRole.WORKER,
    val displayName: String = "",
    val contactEmail: String = "",
    val phoneNumber: String = "",
    val jobTitle: String = "",
    val badgeId: String = "",
    val emergencyContact: String = "",
    val mineSiteName: String = "",
    val siteCode: String = "",
    val defaultShift: ShiftType = ShiftType.MORNING,
)

suspend fun signInWithEmail(email: String, password: String): Result<String> {
    return try {
        val result = Firebase.auth
            .signInWithEmailAndPassword(email.trim(), password)
            .await()
        val uid = result.user?.uid
            ?: return Result.failure(IllegalStateException("Sign-in succeeded but user ID is missing."))
        Result.success(uid)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(AUTH_TAG, "Email sign-in failed: ${e.message}")
        Result.failure(IllegalArgumentException(friendlyAuthError(e)))
    }
}

suspend fun registerWithEmail(email: String, password: String): Result<String> {
    return try {
        val result = Firebase.auth
            .createUserWithEmailAndPassword(email.trim(), password)
            .await()
        val uid = result.user?.uid
            ?: return Result.failure(IllegalStateException("Account creation succeeded but user ID is missing."))
        Result.success(uid)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(AUTH_TAG, "Account creation failed: ${e.message}")
        Result.failure(IllegalArgumentException(friendlyAuthError(e)))
    }
}

suspend fun sendPasswordReset(email: String): Result<Unit> {
    return try {
        Firebase.auth.sendPasswordResetEmail(email.trim()).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(AUTH_TAG, "Password reset failed: ${e.message}")
        Result.failure(IllegalArgumentException(friendlyAuthError(e)))
    }
}

fun signOutUser(onSignOutComplete: () -> Unit = {}) {
    Firebase.auth.signOut()
    onSignOutComplete()
}

private fun friendlyAuthError(error: Throwable): String {
    return when {
        error is FirebaseAuthWeakPasswordException ->
            "Password is too weak. Use at least 6 characters."
        error is FirebaseAuthUserCollisionException ->
            "An account with this email already exists. Switch to Sign In."
        error is FirebaseAuthInvalidCredentialsException ->
            "Invalid email address or password."
        error is FirebaseAuthInvalidUserException ->
            "No account found with this email address."
        error is FirebaseAuthException && error.errorCode == "ERROR_OPERATION_NOT_ALLOWED" ->
            "Email/Password sign-in is not enabled yet in your Firebase project. Enable it in Firebase Console → Authentication → Sign-in method."
        error is FirebaseAuthException && error.errorCode == "ERROR_TOO_MANY_REQUESTS" ->
            "Too many attempts. Please wait a moment and try again."
        else -> error.localizedMessage ?: "Authentication failed. Check your connection and Firebase setup."
    }
}
