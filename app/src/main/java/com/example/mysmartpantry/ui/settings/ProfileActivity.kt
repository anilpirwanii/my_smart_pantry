package com.example.mysmartpantry.ui.settings

import android.os.Bundle
import android.widget.*
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mysmartpantry.R
import com.example.mysmartpantry.data.remote.FirestoreSettingsRepository
import com.example.mysmartpantry.data.remote.FirestoreUserRepository
import com.example.mysmartpantry.domain.UserProfile
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class ProfileActivity : AppCompatActivity() {

    private val vm by viewModels<SettingsViewModel> {
        SettingsVmFactory(FirestoreUserRepository(), FirestoreSettingsRepository())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val name   = findViewById<EditText>(R.id.name)
        val email  = findViewById<EditText>(R.id.email)
        val age    = findViewById<EditText>(R.id.age)
        val phone  = findViewById<EditText>(R.id.phone)
        val gender = findViewById<EditText>(R.id.gender)
        val save   = findViewById<Button>(R.id.saveBtn)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)

        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        email.setText(FirebaseAuth.getInstance().currentUser?.email.orEmpty())
        email.isEnabled = false

        lifecycleScope.launch {
            vm.profile.collect { p ->
                name.setText(p.displayName)
                age.setText(p.age?.toString() ?: "")
                phone.setText(p.phone)
                gender.setText(p.gender)
            }
        }

        save.setOnClickListener {
            val newProfile = UserProfile(
                displayName = name.text.toString(),
                email = email.text.toString(), // persists the seeded auth email
                age = age.text.toString().toIntOrNull(),
                phone = phone.text.toString(),
                gender = gender.text.toString(),
            )
            lifecycleScope.launch {
                vm.saveProfile(newProfile)
                Toast.makeText(this@ProfileActivity, "Saved", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}
