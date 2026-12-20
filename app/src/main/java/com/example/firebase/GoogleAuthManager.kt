package com.example.firebase

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object GoogleAuthManager {
  private const val TAG = "GoogleAuthManager"

  suspend fun signInWithGoogle(context: Context): Result<FirebaseUser> {
    return try {
      val webClientResId = context.resources.getIdentifier(
        "default_web_client_id",
        "string",
        context.packageName,
      )
      val webClientId = if (webClientResId != 0) context.getString(webClientResId).trim() else ""
      if (webClientId.isBlank()) {
        return Result.failure(
          IllegalStateException("Configuração do Google Sign-In ausente (google-services.json)."),
        )
      }
      val googleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
      val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleOption)
        .build()

      val credentialManager = CredentialManager.create(context)
      val response = credentialManager.getCredential(context, request)
      val credential = response.credential

      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val googleIdCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCred = GoogleAuthProvider.getCredential(googleIdCredential.idToken, null)
        val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
        val user = authResult.user
          ?: return Result.failure(IllegalStateException("Falha ao obter usuário após login"))
        Result.success(user)
      } else {
        Result.failure(IllegalStateException("Tipo de credencial Google não suportado"))
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      Result.failure(e)
    } catch (e: NoCredentialException) {
      Log.w(TAG, "No Google credential found on device", e)
      Result.failure(IllegalStateException("Nenhuma conta Google disponível neste aparelho. Adicione uma conta Google nas configurações.", e))
    } catch (e: GetCredentialException) {
      Log.e(TAG, "Credential Manager error", e)
      Result.failure(IllegalStateException("Erro no login Google: ${e.errorMessage ?: e.localizedMessage}", e))
    } catch (e: Exception) {
      Log.e(TAG, "Unexpected sign-in error", e)
      Result.failure(e)
    }
  }

  suspend fun signOut(context: Context) {
    withContext(NonCancellable) {
      try {
        Firebase.auth.signOut()
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w(TAG, "Sign out cleanup warning: ${e.message}")
      }
    }
  }
}
