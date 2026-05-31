package com.example.lgfitness

import android.content.Context
import android.content.Intent

import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions

import android.os.Handler
import android.os.Looper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

object  GoogleAuthManager {

    private lateinit var googleSignInClient: GoogleSignInClient

    private val auth =
        FirebaseAuth.getInstance()

    fun initialize(
        context: Context
    ) {

        val gso =
            GoogleSignInOptions.Builder(
                GoogleSignInOptions.DEFAULT_SIGN_IN
            )

                .requestIdToken(
                    "48749090593-9865kip0c8btcf6569ladp6gmbe43e5s.apps.googleusercontent.com"
                )

                .requestEmail()

                .build()

        googleSignInClient =
            GoogleSignIn.getClient(
                context,
                gso
            )
    }

    fun getSignInIntent(): Intent {

        return googleSignInClient.signInIntent
    }

    fun signOut(onComplete: () -> Unit = {}) {
        auth.signOut()
        if (::googleSignInClient.isInitialized) {
            googleSignInClient.signOut().addOnCompleteListener { onComplete() }
        } else {
            onComplete()
        }
    }

    fun firebaseAuthWithGoogle(
        idToken: String,
        onResult: (Boolean, String?, com.google.firebase.auth.FirebaseUser?) -> Unit
    ) {
        val credential =
            GoogleAuthProvider.getCredential(
                idToken,
                null
            )

        val mainHandler = Handler(Looper.getMainLooper())

        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                mainHandler.post {
                    if (task.isSuccessful) {
                        val user = auth.currentUser
                        android.util.Log.d(
                            "RUKD_LOG",
                            "FIREBASE_AUTH_SUCCESS uid=${user?.uid} email=${user?.email}"
                        )
                        onResult(true, null, user)
                    } else {
                        val errorMsg = task.exception?.message ?: "Firebase sign-in failed"
                        android.util.Log.e("RUKD_LOG", "FIREBASE_AUTH_FAILED: $errorMsg")
                        onResult(false, errorMsg, null)
                    }
                }
            }
    }
}