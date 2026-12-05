package com.example.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private fun isReauthError(error: Throwable): Boolean {
    val detail = buildString {
        append(error.message.orEmpty())
        if (error is GetCredentialException) {
            append(' ')
            append(error.errorMessage?.toString().orEmpty())
            append(' ')
            append(error.type)
        }
    }.lowercase()
    return detail.contains("reauth") ||
        detail.contains("[16]") ||
        (detail.contains("16") && detail.contains("account"))
}

private suspend fun signInWithCredentialResult(
    credentialManager: CredentialManager,
    activity: Activity,
    request: GetCredentialRequest
): String? {
    val cred = credentialManager.getCredential(activity, request).credential
    return if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        null
    } else {
        "Tipo de credencial inesperado: ${cred.type}"
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: Exception) {
            if (isReauthError(e)) {
                Log.w(TAG, "Silent auto sign-in hit reauth error; clearing stale credential state", e)
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (_: Exception) {
                }
            }
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: (String) -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Falta configuración de Google Sign-In (default_web_client_id).")
        return
    }

    val allAccountsGoogleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setAutoSelectEnabled(false)
        .setServerClientId(clientId)
        .build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(allAccountsGoogleIdOption)
        .build()

    val fallbackSignInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val fallbackRequest = GetCredentialRequest.Builder()
        .addCredentialOption(fallbackSignInOption)
        .build()

    scope.launch {
        val activity = context as? Activity
            ?: run {
                onAuthError("No se encontró la actividad para iniciar sesión.")
                return@launch
            }

        try {
            val errorText = signInWithCredentialResult(credentialManager, activity, primaryRequest)
            if (errorText == null) {
                onAuthSuccess()
            } else {
                onAuthError(errorText)
            }
            return@launch
        } catch (e: GetCredentialCancellationException) {
            if (!isReauthError(e)) {
                Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
                val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                    ?: e.localizedMessage
                    ?: "Selector cancelado por el usuario."
                onAuthCancelled("Inicio cancelado: $detail")
                return@launch
            }
            Log.w(TAG, "Primary GoogleIdOption hit reauth [16]; falling back to GetSignInWithGoogleOption", e)
        } catch (e: NoCredentialException) {
            Log.w(TAG, "Primary GoogleIdOption found no credential; falling back to GetSignInWithGoogleOption", e)
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Primary GoogleIdOption failed [${e.type}]; falling back to GetSignInWithGoogleOption", e)
        } catch (e: Exception) {
            Log.w(TAG, "Primary GoogleIdOption failed; falling back to GetSignInWithGoogleOption", e)
        }

        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (_: Exception) {
        }

        try {
            val fallbackError = signInWithCredentialResult(credentialManager, activity, fallbackRequest)
            if (fallbackError == null) {
                onAuthSuccess()
            } else {
                onAuthError(fallbackError)
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: e.localizedMessage
                ?: "Selector cancelado o rechazado por configuración SHA-1."
            onAuthCancelled("Inicio cancelado: $detail")
        } catch (e: NoCredentialException) {
            Log.e(TAG, "No Google credentials available: ${e.errorMessage}", e)
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: e.localizedMessage
                ?: "No hay cuentas de Google configuradas en el dispositivo."
            onAuthError("Sin credenciales disponibles: $detail")
        } catch (e: GetCredentialException) {
            Log.e(TAG, "CredentialManager error [${e.type}]: ${e.errorMessage}", e)
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: e.localizedMessage
                ?: e.type
            onAuthError("Error CredentialManager (${e::class.java.simpleName}): $detail")
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            onAuthError("Error al autenticar (${e::class.java.simpleName}): ${e.localizedMessage ?: e.toString()}")
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeFirebaseSignOut: suspend () -> Unit = {},
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                onBeforeFirebaseSignOut()
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
