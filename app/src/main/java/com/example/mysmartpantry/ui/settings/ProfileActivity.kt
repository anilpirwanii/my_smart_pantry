package com.example.mysmartpantry.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.mysmartpantry.R
import com.example.mysmartpantry.data.remote.FirestoreSettingsRepository
import com.example.mysmartpantry.data.remote.FirestoreUserRepository
import com.example.mysmartpantry.domain.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class ProfileActivity : AppCompatActivity() {

    private val vm by viewModels<SettingsViewModel> {
        SettingsVmFactory(FirestoreUserRepository(), FirestoreSettingsRepository())
    }

    private lateinit var photo: ImageView
    private lateinit var name: EditText
    private lateinit var email: EditText
    private lateinit var age: EditText
    private lateinit var phone: EditText
    private lateinit var gender: EditText
    private lateinit var save: Button
    private var currentPhotoUri: Uri? = null
    private var isInitialLoad = true

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            openCamera()
        } else {
            Toast.makeText(this, "Camera permission is required to take photos", Toast.LENGTH_SHORT).show()
        }
    }

    private var photoFile: File? = null
    
    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && photoFile != null) {
            currentPhotoUri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                photoFile!!
            )
            loadImage(currentPhotoUri)
            uploadProfilePicture(currentPhotoUri)
        }
    }

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            currentPhotoUri = it
            loadImage(it)
            uploadProfilePicture(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        photo = findViewById(R.id.photo)
        name = findViewById(R.id.name)
        email = findViewById(R.id.email)
        age = findViewById(R.id.age)
        phone = findViewById(R.id.phone)
        gender = findViewById(R.id.gender)
        save = findViewById(R.id.saveBtn)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)

        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        email.setText(FirebaseAuth.getInstance().currentUser?.email.orEmpty())
        email.isEnabled = false

        // Load profile data and photo - listen to Flow for real-time updates
        lifecycleScope.launch {
            vm.profile.collect { p ->
                android.util.Log.d("ProfileActivity", "Profile loaded: displayName=${p.displayName}, age=${p.age}, phone=${p.phone}, gender=${p.gender}")
                
                // Always update fields when profile changes
                name.setText(p.displayName)
                age.setText(p.age?.toString() ?: "")
                phone.setText(p.phone)
                gender.setText(p.gender)
                
                // Set current photo URI from saved profile
                if (p.photoUrl.isNotEmpty()) {
                    try {
                        // Only update if different to avoid unnecessary reloads
                        if (currentPhotoUri?.toString() != p.photoUrl) {
                            currentPhotoUri = Uri.parse(p.photoUrl)
                            loadImage(currentPhotoUri)
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("ProfileActivity", "Error loading photo", e)
                        photo.setImageResource(R.mipmap.ic_launcher_round)
                    }
                } else {
                    photo.setImageResource(R.mipmap.ic_launcher_round)
                }
                
                isInitialLoad = false
            }
        }

        // Photo click to change picture
        photo.setOnClickListener {
            showImagePickerDialog()
        }

        save.setOnClickListener {
            lifecycleScope.launch {
                try {
                    val currentProfile = vm.profile.value
                    val newProfile = UserProfile(
                        displayName = name.text.toString().trim(),
                        email = email.text.toString().trim(),
                        age = age.text.toString().trim().toIntOrNull(),
                        phone = phone.text.toString().trim(),
                        gender = gender.text.toString().trim(),
                        photoUrl = currentPhotoUri?.toString() ?: currentProfile.photoUrl,
                        dietary = currentProfile.dietary, // Preserve dietary preferences
                        domainPrefs = currentProfile.domainPrefs // Preserve domain preferences
                    )
                    
                    android.util.Log.d("ProfileActivity", "Saving profile - Name: ${newProfile.displayName}, Age: ${newProfile.age}, Phone: ${newProfile.phone}, Gender: ${newProfile.gender}")
                    
                    // Save profile through ViewModel, this ensures the same repository instance is used
                    vm.saveProfile(newProfile)
                    
                    android.util.Log.d("ProfileActivity", "Profile saved to Firestore, waiting for confirmation...")
                    
                    // Wait for Firestore to complete the write and Flow to update
                    kotlinx.coroutines.delay(1000)
                    
                    // Verify it was saved by checking the current profile value
                    val savedProfile = vm.profile.value
                    android.util.Log.d("ProfileActivity", "After save, profile value: displayName=${savedProfile.displayName}, phone=${savedProfile.phone}, gender=${savedProfile.gender}")
                    
                    Toast.makeText(this@ProfileActivity, "Profile saved successfully", Toast.LENGTH_SHORT).show()
                    finish()
                } catch (e: Exception) {
                    android.util.Log.e("ProfileActivity", "Error saving profile", e)
                    Toast.makeText(this@ProfileActivity, "Failed to save profile: ${e.message}", Toast.LENGTH_LONG).show()
                    e.printStackTrace()
                }
            }
        }
    }

    private fun showImagePickerDialog() {
        val options = arrayOf("Take Photo", "Choose from Gallery", "View Photo", "Cancel")
        AlertDialog.Builder(this)
            .setTitle("Profile Picture")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> requestCameraPermission()
                    1 -> pickImageLauncher.launch("image/*")
                    2 -> viewPhoto()
                    3 -> { /* Cancel */ }
                }
            }
            .show()
    }

    private fun viewPhoto() {
        val photoUri = currentPhotoUri ?: Uri.parse(vm.profile.value.photoUrl)
        if (photoUri.toString().isNotEmpty() && photoUri.toString() != "null") {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(photoUri, "image/*")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                startActivity(viewIntent)
            } catch (e: Exception) {
                Toast.makeText(this, "Cannot view image", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, "No photo available", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestCameraPermission() {
        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> {
                openCamera()
            }
            ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA) -> {
                AlertDialog.Builder(this)
                    .setTitle("Camera Permission")
                    .setMessage("Camera permission is needed to take profile photos")
                    .setPositiveButton("Grant") { _, _ ->
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            else -> {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    private fun openCamera() {
        try {
            photoFile = createImageFile()
            photoFile?.let { file ->
                val photoURI = FileProvider.getUriForFile(
                    this,
                    "${packageName}.fileprovider",
                    file
                )
                takePictureLauncher.launch(photoURI)
            }
        } catch (e: IOException) {
            Toast.makeText(this, "Error creating image file", Toast.LENGTH_SHORT).show()
        }
    }

    @Throws(IOException::class)
    private fun createImageFile(): File {
        val imageFileName = "JPEG_Profile_${System.currentTimeMillis()}_"
        val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile(imageFileName, ".jpg", storageDir)
    }

    private fun loadImage(uri: Uri?) {
        uri?.let {
            Glide.with(this)
                .load(it)
                .circleCrop()
                .placeholder(R.mipmap.ic_launcher_round)
                .error(R.mipmap.ic_launcher_round)
                .into(photo)
        }
    }

    private fun uploadProfilePicture(uri: Uri?) {
        uri ?: return
        
        lifecycleScope.launch {
            try {
                val userId = FirebaseAuth.getInstance().currentUser?.uid
                    ?: return@launch
                
                // Use the same path for each user - this automatically replaces the old picture
                val storageRef = FirebaseStorage.getInstance().reference
                    .child("profile_pictures")
                    .child("${userId}.jpg")
                
                // Delete old picture if it exists (optional - Firebase will overwrite anyway)
                try {
                    storageRef.delete().await()
                } catch (e: Exception) {
                    // Old picture doesn't exist, that's fine
                }
                
                // Handle content URIs (from gallery) vs file URIs (from camera)
                val inputStream = contentResolver.openInputStream(uri)
                    ?: throw Exception("Cannot open image file")
                
                // Upload new picture using InputStream
                val uploadTask = storageRef.putStream(inputStream)
                uploadTask.await()
                inputStream.close()
                
                // Get download URL from the storage reference
                val downloadUrl = storageRef.downloadUrl.await()
                
                // Update currentPhotoUri and profile with new photo URL
                currentPhotoUri = downloadUrl
                
                // Update profile with new photo URL
                val currentProfile = vm.profile.value
                vm.saveProfile(currentProfile.copy(photoUrl = downloadUrl.toString()))
                
                // Reload image with new URL
                loadImage(downloadUrl)
                
                Toast.makeText(this@ProfileActivity, "Photo uploaded successfully", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@ProfileActivity, "Failed to upload photo: ${e.message}", Toast.LENGTH_SHORT).show()
                e.printStackTrace()
            }
        }
    }
}
