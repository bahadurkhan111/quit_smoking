package com.spendwise.app.auth

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await

data class AuthUser(val name: String, val email: String, val photoUrl: String?)

class AuthError(message: String) : Exception(message)

/**
 * Optional accounts through Firebase Authentication.
 * If the app was built without google-services.json, [available] is false and the app runs account-free.
 */
object AuthManager {
    private val _user = MutableStateFlow<AuthUser?>(null)
    val user: StateFlow<AuthUser?> = _user

    var available: Boolean = false
        private set

    private var started = false

    fun start(context: Context) {
        if (started) return
        started = true
        available = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        if (!available) return
        val auth = FirebaseAuth.getInstance()
        _user.value = auth.currentUser?.toAuthUser()
        auth.addAuthStateListener { _user.value = it.currentUser?.toAuthUser() }
    }

    private fun FirebaseUser.toAuthUser() = AuthUser(
        name = displayName?.takeIf { it.isNotBlank() } ?: email?.substringBefore('@').orEmpty(),
        email = email.orEmpty(),
        photoUrl = photoUrl?.toString(),
    )

    private fun auth(): FirebaseAuth {
        if (!available) throw AuthError("Accounts aren't switched on in this version yet.")
        return FirebaseAuth.getInstance()
    }

    suspend fun signUp(name: String, email: String, password: String) {
        wrap {
            val result = auth().createUserWithEmailAndPassword(email.trim(), password).await()
            val u = result.user ?: throw AuthError("Couldn't create the account. Try again.")
            u.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()).await()
            runCatching { u.sendEmailVerification().await() }
            u.reload().await()
            _user.value = auth().currentUser?.toAuthUser()
        }
    }

    suspend fun signIn(email: String, password: String) {
        wrap { auth().signInWithEmailAndPassword(email.trim(), password).await() }
    }

    suspend fun sendReset(email: String) {
        wrap { auth().sendPasswordResetEmail(email.trim()).await() }
    }

    suspend fun signInWithGoogle(activity: Activity) {
        val clientIdRes = activity.resources.getIdentifier("default_web_client_id", "string", activity.packageName)
        if (!available || clientIdRes == 0) throw AuthError("Google sign-in isn't set up yet.")
        // The "Sign in with Google" option always shows Google's account picker
        // (and lets people add an account), unlike the one-tap bottom sheet.
        val option = GetSignInWithGoogleOption.Builder(activity.getString(clientIdRes)).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val credential = try {
            CredentialManager.create(activity).getCredential(activity, request).credential
        } catch (e: GetCredentialCancellationException) {
            throw AuthError("")
        } catch (e: NoCredentialException) {
            throw AuthError(
                "Google couldn't verify this copy of the app. Make sure the app's SHA-1 fingerprint is added in Firebase, " +
                    "and that you installed a build signed with your release key.",
            )
        } catch (e: GetCredentialException) {
            val detail = e.errorMessage?.toString().orEmpty()
            throw AuthError(
                if (detail.contains("28444") || detail.contains("developer", ignoreCase = true)) {
                    "Google sign-in isn't fully set up yet (fingerprint missing in Firebase). Use email for now."
                } else {
                    "Google sign-in didn't work. Try email instead."
                },
            )
        } catch (e: Exception) {
            throw AuthError("Google sign-in didn't work. Try email instead.")
        }
        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw AuthError("Google sign-in didn't work. Try email instead.")
        }
        val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
        wrap { auth().signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await() }
    }

    fun signOut() {
        if (available) FirebaseAuth.getInstance().signOut()
        _user.value = null
    }

    private suspend fun <T> wrap(block: suspend () -> T): T = try {
        block()
    } catch (e: AuthError) {
        throw e
    } catch (e: FirebaseAuthException) {
        throw AuthError(friendly(e.errorCode))
    } catch (e: Exception) {
        val msg = e.message.orEmpty()
        throw AuthError(
            if (msg.contains("network", ignoreCase = true)) "No internet connection. Check it and try again."
            else "Something went wrong. Please try again.",
        )
    }

    private fun friendly(code: String): String = when (code) {
        "ERROR_INVALID_EMAIL" -> "That email address doesn't look right."
        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Email or password is incorrect."
        "ERROR_USER_NOT_FOUND" -> "No account with that email. Sign up instead?"
        "ERROR_EMAIL_ALREADY_IN_USE" -> "An account with this email already exists. Sign in instead."
        "ERROR_WEAK_PASSWORD" -> "Pick a stronger password: at least 6 characters."
        "ERROR_TOO_MANY_REQUESTS" -> "Too many tries. Wait a minute and try again."
        "ERROR_USER_DISABLED" -> "This account has been disabled."
        "ERROR_NETWORK_REQUEST_FAILED" -> "No internet connection. Check it and try again."
        else -> "Something went wrong. Please try again."
    }
}
