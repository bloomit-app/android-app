package com.bloomit.android.ui.screen.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.bloomit.android.BuildConfig
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/** Asks Android for a Google ID token with Credential Manager */

sealed interface GoogleResult {
    data class Token(val idToken: String) : GoogleResult
    data object Canceled : GoogleResult
    data object NoAccount : GoogleResult
    data object NotConfigured : GoogleResult
    data object Failed : GoogleResult
}

// context must be an activity, the account picker is shown above it
suspend fun requestGoogleIdToken(context: Context): GoogleResult {
    if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) return GoogleResult.NotConfigured
    val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    return try {
        val credential = CredentialManager.create(context).getCredential(context, request).credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            GoogleResult.Token(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } else {
            GoogleResult.Failed
        }
    } catch (_: GetCredentialCancellationException) {
        GoogleResult.Canceled
    } catch (_: NoCredentialException) {
        GoogleResult.NoAccount
    } catch (_: GetCredentialException) {
        GoogleResult.Failed
    } catch (_: GoogleIdTokenParsingException) {
        GoogleResult.Failed
    }
}
