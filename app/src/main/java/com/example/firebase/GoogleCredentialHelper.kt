package com.example.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

sealed interface GoogleSignInAttempt {
    data class Success(val idToken: String) : GoogleSignInAttempt
    data object Cancelled : GoogleSignInAttempt
    data class Error(val message: String) : GoogleSignInAttempt
}

object GoogleCredentialHelper {

    fun isGoogleSignInConfigured(context: Context): Boolean {
        return try {
            val webClientId = context.getString(R.string.default_web_client_id)
            val databaseId = context.getString(R.string.firestore_database_id)
            webClientId.isNotBlank() && databaseId.isNotBlank()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun signInInteractive(context: Context): GoogleSignInAttempt {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            Log.e("Auth", "Missing default_web_client_id resource", e)
            return GoogleSignInAttempt.Error("Google Sign-In is not configured for this build.")
        }

        if (clientId.isBlank()) {
            return GoogleSignInAttempt.Error("Google Sign-In configuration is incomplete.")
        }

        val credentialManager = CredentialManager.create(context)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        val uiContext: Context = context.findActivityOrNull() ?: context
        return try {
            val result = credentialManager.getCredential(
                context = uiContext,
                request = request
            )
            val credential = result.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleSignInAttempt.Success(googleIdTokenCredential.idToken)
            } else {
                GoogleSignInAttempt.Error("Unexpected credential type returned by Google Sign-In.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
            GoogleSignInAttempt.Cancelled
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credentials available on device: ${e.message}", e)
            GoogleSignInAttempt.Error(
                "No Google account was found on this device. Add a Google account in device Settings or sign up with email."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            GoogleSignInAttempt.Error(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
        }
    }

    suspend fun clearCredentialState(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context.applicationContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear Credential Manager state: ${e.message}")
            }
        }
    }

    private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivityOrNull()
        else -> null
    }
}
