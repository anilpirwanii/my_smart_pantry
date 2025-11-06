package com.example.mysmartpantry

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mysmartpantry.data.remote.UserBootstrap
import com.example.mysmartpantry.databinding.ActivityLoginBinding
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var auth: FirebaseAuth

    // This is the modern way to handle an activity result
    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                // Google Sign In was successful
                val account = task.getResult(ApiException::class.java)!!
                Log.d("LoginActivity", "Firebase auth with Google: ${account.id}")
                firebaseAuthWithGoogle(account.idToken!!)
            } catch (e: ApiException) {
                // Google Sign In failed
                Log.w("LoginActivity", "Google sign in failed", e)
                Toast.makeText(this, "Google sign-in failed", Toast.LENGTH_SHORT).show()
            }
        } else {
            Log.w("LOGIN_CANCELLED", "Result code was not OK: ${result.resultCode}")
            Toast.makeText(this, "Google Sign-In was cancelled.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 1. Initialize Firebase Auth
        auth = Firebase.auth

        // 2. Configure Google Sign-In options
        // You MUST get this string from your google-services.json file
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id)) // This is crucial
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)

        // 3. Set click listener for the button
        binding.googleSignInButton.setOnClickListener {
            signIn()
        }
    }

    // 4. Check if the user is already signed in
    override fun onStart() {
        super.onStart()
        val currentUser = auth.currentUser
        if (currentUser != null) {
            // User is already signed in, go to MainActivity
            Log.d("LoginActivity", "User already signed in: ${currentUser.email}")
            goToMainActivity()
        }
    }

    // 5. Launch the Google Sign-In flow
    private fun signIn() {
        val signInIntent = googleSignInClient.signInIntent
        googleSignInLauncher.launch(signInIntent)
    }

    // 6. Authenticate the user with Firebase using the Google ID token
    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    // Sign in success, update UI
                    Log.d("LoginActivity", "signInWithCredential success")
                    val user = auth.currentUser
                    lifecycleScope.launch {
                        try {
                            UserBootstrap.ensureUserDocument()
                        } catch (e: Exception) {
                            Log.w("LoginActivity", "ensureUserDocument failed", e)
                        }
                        goToMainActivity()
                    }
                } else {
                    // Sign in failed
                    Log.w("LoginActivity", "signInWithCredential failure", task.exception)
                    Toast.makeText(this, "Authentication failed.", Toast.LENGTH_SHORT).show()
                }
            }
    }

    // 7. Helper function to navigate to your main app screen
    private fun goToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish() // Call finish() to prevent user from coming back to LoginActivity
    }
}