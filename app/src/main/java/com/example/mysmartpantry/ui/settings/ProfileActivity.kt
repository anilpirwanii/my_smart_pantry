package com.example.mysmartpantry.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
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
import com.example.mysmartpantry.CameraActivity
import com.example.mysmartpantry.R
import com.example.mysmartpantry.data.remote.FirestoreSettingsRepository
import com.example.mysmartpantry.data.remote.FirestoreUserRepository
import com.example.mysmartpantry.domain.UserProfile
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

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
    private var isUpdatingPhoto = false // Flag to prevent profile loading from overwriting during photo update

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val photoUriString = result.data?.getStringExtra(CameraActivity.EXTRA_PHOTO_URI)
            photoUriString?.let {
                val photoUri = Uri.parse(it)
                
                // Grant read permission for FileProvider URI
                if (photoUri.scheme == "content" && photoUri.authority == "${packageName}.fileprovider") {
                    try {
                        grantUriPermission(
                            packageName,
                            photoUri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (e: Exception) {
                        android.util.Log.w("ProfileActivity", "Could not grant URI permission: ${e.message}")
                    }
                }
                // This ensures the profile picture updates correctly
                uploadProfilePicture(photoUri)
            }
        }
    }

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            android.util.Log.d("ProfileActivity", "Gallery image selected: $uri, scheme: ${uri.scheme}")
            
            // Grant read permission for gallery content URI
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                android.util.Log.w("ProfileActivity", "Could not take persistable URI permission: ${e.message}")
                // Try regular grant instead
                try {
                    grantUriPermission(
                        packageName,
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (e2: Exception) {
                    android.util.Log.w("ProfileActivity", "Could not grant URI permission: ${e2.message}")
                }
            }
            // This ensures the profile picture updates correctly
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
                // Don't update photo if we're currently updating it (to prevent overwriting)
                if (!isUpdatingPhoto) {
                    if (p.photoUrl.isNotEmpty()) {
                        try {
                            // Only update if different to avoid unnecessary reloads
                            if (currentPhotoUri?.toString() != p.photoUrl) {
                                val photoUri = Uri.parse(p.photoUrl)
                                
                                // If it's a FileProvider URI, grant permission
                                if (photoUri.scheme == "content" && photoUri.authority == "${packageName}.fileprovider") {
                                    try {
                                        grantUriPermission(
                                            packageName,
                                            photoUri,
                                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        )
                                    } catch (e: Exception) {
                                        android.util.Log.w("ProfileActivity", "Could not grant URI permission: ${e.message}")
                                    }
                                }
                                
                                currentPhotoUri = photoUri
                                loadImage(photoUri)
                                android.util.Log.d("ProfileActivity", "Profile photo loaded from Firestore: $photoUri")
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("ProfileActivity", "Error loading photo", e)
                            photo.setImageResource(R.mipmap.ic_launcher_round)
                        }
                    } else {
                        photo.setImageResource(R.mipmap.ic_launcher_round)
                    }
                } else {
                    android.util.Log.d("ProfileActivity", "Skipping profile photo load - photo update in progress")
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
            // Create a custom dialog to show the photo full screen
            val dialogView = layoutInflater.inflate(R.layout.dialog_view_photo, null)
            val imageView = dialogView.findViewById<ImageView>(R.id.fullScreenImage)
            val closeButton = dialogView.findViewById<Button>(R.id.closeButton)
            
            // Load the image using Glide
            Glide.with(this)
                .load(photoUri)
                .placeholder(R.mipmap.ic_launcher_round)
                .error(R.mipmap.ic_launcher_round)
                .into(imageView)
            
            // Create and show the dialog
            val dialog = android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
            dialog.setContentView(dialogView)
            dialog.window?.setLayout(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            )
            
            // Close button
            closeButton.setOnClickListener {
                dialog.dismiss()
            }
            
            // Also allow tapping the image to close
            imageView.setOnClickListener {
                dialog.dismiss()
            }
            
            dialog.show()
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
                        ActivityCompat.requestPermissions(
                            this,
                            arrayOf(Manifest.permission.CAMERA),
                            CAMERA_PERMISSION_REQUEST_CODE
                        )
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            else -> {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.CAMERA),
                    CAMERA_PERMISSION_REQUEST_CODE
                )
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else {
                Toast.makeText(this, "Camera permission is required to take photos", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openCamera() {
        val intent = Intent(this, CameraActivity::class.java).apply {
            putExtra(CameraActivity.EXTRA_MODE, CameraActivity.MODE_PHOTO)
        }
        cameraLauncher.launch(intent)
    }

    companion object {
        private const val CAMERA_PERMISSION_REQUEST_CODE = 100
    }

    private fun loadImage(uri: Uri?) {
        uri?.let {
            android.util.Log.d("ProfileActivity", "Loading image with URI: $uri, scheme: ${uri.scheme}")
            try {
                // Clear Glide requests for this ImageView
                Glide.with(this).clear(photo)
                
                // Clear the ImageView drawable
                photo.setImageDrawable(null)
                photo.invalidate()
                
                // Load with Glide - skip all caches to ensure fresh load
                Glide.with(this)
                    .load(it)
                    .circleCrop()
                    .placeholder(R.mipmap.ic_launcher_round)
                    .error(R.mipmap.ic_launcher_round)
                    .skipMemoryCache(true) // Skip memory cache
                    .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.NONE) // Skip disk cache
                    .into(photo)
                android.util.Log.d("ProfileActivity", "Image load requested for URI: $uri")
            } catch (e: Exception) {
                android.util.Log.e("ProfileActivity", "Error in loadImage: ${e.message}", e)
                photo.setImageResource(R.mipmap.ic_launcher_round)
            }
        }
    }

    private fun uploadProfilePicture(uri: Uri?) {
        uri ?: return
        
        // Set flag to prevent profile loading from overwriting
        isUpdatingPhoto = true
        
        lifecycleScope.launch {
            try {
                val userId = FirebaseAuth.getInstance().currentUser?.uid
                    ?: return@launch
                
                // Save image to local storage instead of Firebase Storage
                android.util.Log.d("ProfileActivity", "Saving photo locally from URI: $uri, scheme: ${uri.scheme}")
                
                // Open input stream from the source URI
                val inputStream: InputStream = try {
                    // Try content resolver first (works for content:// URIs from FileProvider and gallery)
                    contentResolver.openInputStream(uri) ?: throw Exception("ContentResolver returned null InputStream")
                } catch (e: Exception) {
                    android.util.Log.e("ProfileActivity", "Failed to open URI with contentResolver: ${e.message}", e)
                    // Fallback: if it's a file:// URI, try FileInputStream directly
                    if (uri.scheme == "file") {
                        try {
                            java.io.FileInputStream(File(uri.path ?: throw Exception("Invalid file path")))
                        } catch (fileEx: Exception) {
                            android.util.Log.e("ProfileActivity", "Failed to open file directly: ${fileEx.message}", fileEx)
                            throw Exception("Cannot open image file: ${fileEx.message}")
                        }
                    } else {
                        throw Exception("Cannot open image file: ${e.message}")
                    }
                }
                
                // Create directory for profile pictures in app's internal storage
                val profilePicturesDir = File(filesDir, "profile_pictures")
                if (!profilePicturesDir.exists()) {
                    profilePicturesDir.mkdirs()
                }
                
                // Create file for this user's profile picture
                val profilePictureFile = File(profilePicturesDir, "${userId}.jpg")
                
                // Copy the image to local storage
                inputStream.use { input ->
                    FileOutputStream(profilePictureFile).use { output ->
                        input.copyTo(output)
                    }
                }
                
                android.util.Log.d("ProfileActivity", "Photo saved locally at: ${profilePictureFile.absolutePath}")
                
                // Verify file was created and has content
                if (!profilePictureFile.exists() || profilePictureFile.length() == 0L) {
                    throw Exception("Failed to save image file - file is empty or doesn't exist")
                }
                
                // Create a FileProvider URI for the saved image (works with Glide on all Android versions)
                val savedFileUri = FileProvider.getUriForFile(
                    this@ProfileActivity,
                    "${packageName}.fileprovider",
                    profilePictureFile
                )
                android.util.Log.d("ProfileActivity", "Created FileProvider URI: $savedFileUri")
                
                // Grant read permission for this URI
                grantUriPermission(
                    packageName,
                    savedFileUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                
                // Update currentPhotoUri with local file path
                // Store the FileProvider URI as a string
                val localFilePath = savedFileUri.toString()
                currentPhotoUri = savedFileUri
                
                // Update profile with local file path
                val currentProfile = vm.profile.value
                vm.saveProfile(currentProfile.copy(photoUrl = localFilePath))
                android.util.Log.d("ProfileActivity", "Profile updated with photo URL: $localFilePath")
                
                // Load image with local file on UI thread
                runOnUiThread {
                    try {
                        // Verify file exists and has content
                        if (!profilePictureFile.exists() || profilePictureFile.length() == 0L) {
                            android.util.Log.e("ProfileActivity", "File does not exist or is empty: ${profilePictureFile.absolutePath}")
                            Toast.makeText(this@ProfileActivity, "Failed to save image file", Toast.LENGTH_SHORT).show()
                            isUpdatingPhoto = false
                            return@runOnUiThread
                        }
                        
                        // Clear Glide cache completely for this ImageView
                        Glide.with(this@ProfileActivity).clear(photo)
                        
                        // Small delay to ensure file is fully written and accessible
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                            try {
                                // Load the image with FileProvider URI
                                currentPhotoUri = savedFileUri // Update before loading
                                loadImage(savedFileUri)
                                android.util.Log.d("ProfileActivity", "Image loaded with FileProvider URI: $savedFileUri")
                            } catch (e: Exception) {
                                android.util.Log.e("ProfileActivity", "Error loading image: ${e.message}", e)
                                Toast.makeText(this@ProfileActivity, "Error loading image: ${e.message}", Toast.LENGTH_SHORT).show()
                                isUpdatingPhoto = false
                            }
                        }, 200)
                    } catch (e: Exception) {
                        android.util.Log.e("ProfileActivity", "Error in UI thread: ${e.message}", e)
                        isUpdatingPhoto = false
                    }
                }
                
                // Reset flag after image is loaded
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    isUpdatingPhoto = false
                    android.util.Log.d("ProfileActivity", "Photo update complete, flag reset")
                }, 500)
                
                Toast.makeText(this@ProfileActivity, "Photo saved successfully", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                android.util.Log.e("ProfileActivity", "Failed to save photo: ${e.message}", e)
                e.printStackTrace()
                isUpdatingPhoto = false // Reset flag on error
                runOnUiThread {
                    Toast.makeText(this@ProfileActivity, "Failed to save photo: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
