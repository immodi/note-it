package com.immodi.noteit.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

object GoogleAuthConfig {
    /**
     * Filled after the Google provider is enabled in Firebase and the web OAuth
     * client ID is available. The Android Credential Manager flow uses this as
     * the server client ID.
     */
    const val WEB_CLIENT_ID =
        "795269764522-a0hr3stp9s2tjulus0a613uin2r289i4.apps.googleusercontent.com"
}

suspend fun signInWithGoogle(context: Context, auth: FirebaseAuth) {
    val clientId = GoogleAuthConfig.WEB_CLIENT_ID
    check(clientId.isNotBlank()) {
        "Google sign-in is not configured yet. Add the web client ID first."
    }

    val credentialManager = CredentialManager.create(context)
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(false)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    val response = credentialManager.getCredential(context, request)
    val credential = response.credential
    if (
        credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
        val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCredential = GoogleAuthProvider.getCredential(
            googleCredential.idToken,
            null,
        )
        auth.signInWithCredential(firebaseCredential).await()
    } else {
        error("Google sign-in did not return an ID token.")
    }
}
