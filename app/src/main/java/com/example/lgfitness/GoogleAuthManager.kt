package com.example.lgfitness

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

/**
 * Google Sign-In for Anup Fitness.
 *
 * Uses the **Web client ID** (client_type 3 from google-services.json) for [requestIdToken].
 * This must match the OAuth client configured in Firebase / Google Cloud Console.
 */
object GoogleAuthManager {

    /** Web client ID from Firebase (client_type: 3). */
    private const val WEB_CLIENT_ID =
        "48749090593-9865kip0c8btcf6569ladp6gmbe43e5s.apps.googleusercontent.com"

    private lateinit var googleSignInClient: GoogleSignInClient
    private val firebaseAuth = FirebaseAuth.getInstance()

    fun initialize(context: Context) {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(WEB_CLIENT_ID)
            .requestEmail()
            .requestProfile()
            .build()

        googleSignInClient = GoogleSignIn.getClient(context.applicationContext, gso)
    }

    fun getSignInIntent(): Intent = googleSignInClient.signInIntent

    fun signOut(onComplete: () -> Unit = {}) {
        firebaseAuth.signOut()
        if (::googleSignInClient.isInitialized) {
            googleSignInClient.signOut().addOnCompleteListener { onComplete() }
        } else {
            onComplete()
        }
    }

    /**
     * Parses the account picker result. Returns null on cancel/failure.
     */
    fun getAccountFromActivityResult(data: Intent?): GoogleSignInAccount? {
        return try {
            GoogleSignIn.getSignedInAccountFromIntent(data)
                .getResult(ApiException::class.java)
        } catch (e: ApiException) {
            android.util.Log.e("ANUP_LOG", "GOOGLE_LOGIN_FAILED ApiException code=${e.statusCode}", e)
            null
        } catch (e: Exception) {
            android.util.Log.e("ANUP_LOG", "GOOGLE_LOGIN_FAILED", e)
            null
        }
    }

    /** Optional: sync Firebase session after backend JWT login succeeds. */
    fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val mainHandler = Handler(Looper.getMainLooper())
        firebaseAuth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                mainHandler.post {
                    if (task.isSuccessful) {
                        android.util.Log.d("ANUP_LOG", "FIREBASE_AUTH_SUCCESS uid=${firebaseAuth.currentUser?.uid}")
                    } else {
                        android.util.Log.w(
                            "ANUP_LOG",
                            "FIREBASE_AUTH_FAILED (non-blocking): ${task.exception?.message}"
                        )
                    }
                }
            }
    }
}
