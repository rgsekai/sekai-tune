/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.datastore.preferences.core.edit
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.tasks.await
import moe.rgsekai.sekaitune.constants.FirebaseGoogleEmailKey
import moe.rgsekai.sekaitune.utils.dataStore
import timber.log.Timber
import java.security.SecureRandom
import java.util.Base64

object GoogleAuthHelper {
    const val WEB_CLIENT_ID = "1008894048566-hcoqeifkn31kllrq6i3lf9f83c9283jm.apps.googleusercontent.com"

    fun generateNonce(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    suspend fun signInWithGoogle(
        context: Context,
        onSuccess: (FirebaseUser?) -> Unit = {},
        onError: (Exception) -> Unit = {},
    ) {
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(WEB_CLIENT_ID)
            .setAutoSelectEnabled(false)
            .setNonce(generateNonce())
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        try {
            val result = credentialManager.getCredential(
                request = request,
                context = context,
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken
                val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = FirebaseAuth.getInstance().signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                if (user != null) {
                    val googleName = googleIdTokenCredential.displayName?.trim()?.takeIf { it.isNotBlank() }
                    val googlePhoto = googleIdTokenCredential.profilePictureUri
                    val needsNameSync = googleName != null && googleName != user.displayName
                    val needsPhotoSync = googlePhoto != null && googlePhoto != user.photoUrl
                    if (needsNameSync || needsPhotoSync) {
                        runCatching {
                            val profileUpdates = UserProfileChangeRequest.Builder().apply {
                                if (needsNameSync) setDisplayName(googleName)
                                if (needsPhotoSync) setPhotoUri(googlePhoto)
                            }.build()
                            user.updateProfile(profileUpdates).await()
                        }.onFailure { err ->
                            Timber.w(err, "Failed to sync Google profile fields to FirebaseUser")
                        }
                    }
                }
                val googleEmail = googleIdTokenCredential.id.trim()
                if (googleEmail.isNotBlank()) {
                    runCatching {
                        context.dataStore.edit { it[FirebaseGoogleEmailKey] = googleEmail }
                    }
                }
                val updatedUser = FirebaseAuth.getInstance().currentUser ?: user
                Timber.d("Google sign-in success: ${updatedUser?.displayName}")
                onSuccess(updatedUser)
            }
        } catch (e: Exception) {
            Timber.e(e, "Google sign-in failed")
            onError(e)
        }
    }
}
