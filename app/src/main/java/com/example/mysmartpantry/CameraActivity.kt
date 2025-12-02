package com.example.mysmartpantry

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.example.mysmartpantry.databinding.ActivityCameraBinding
import com.example.mysmartpantry.utils.CameraXHelper
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

// Reusable Camera Activity for photo capture and barcode scanning
class CameraActivity : AppCompatActivity() {
    
    companion object {
        const val EXTRA_MODE = "camera_mode" // "photo" or "barcode"
        const val EXTRA_PHOTO_URI = "photo_uri"
        const val EXTRA_BARCODE_VALUE = "barcode_value"
        
        const val MODE_PHOTO = "photo"
        const val MODE_BARCODE = "barcode"
    }
    
    private lateinit var binding: ActivityCameraBinding
    private var imageCapture: ImageCapture? = null
    private var imageAnalysis: ImageAnalysis? = null
    private lateinit var cameraExecutor: ExecutorService
    private var cameraProvider: ProcessCameraProvider? = null
    private var cameraMode: String = MODE_PHOTO
    private var isBackCamera = true // Track current camera facing direction
    
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startCamera()
        } else {
            Toast.makeText(this, "Camera permission is required", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCameraBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        cameraMode = intent.getStringExtra(EXTRA_MODE) ?: MODE_PHOTO
        cameraExecutor = Executors.newSingleThreadExecutor()
        
        // Set up UI based on mode
        if (cameraMode == MODE_BARCODE) {
            binding.captureButton.text = "Scan Barcode"
            // Barcode scanning is continuous, button is just for UI
        } else {
            binding.captureButton.text = "Capture Photo"
        }
        
        // Request camera permission
        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
        
        // Capture button
        binding.captureButton.setOnClickListener {
            when (cameraMode) {
                MODE_PHOTO -> capturePhoto()
                MODE_BARCODE -> {
                    // Barcode scanning is continuous, just show message
                    Toast.makeText(this, "Point camera at barcode", Toast.LENGTH_SHORT).show()
                }
            }
        }
        
        // Cancel button
        binding.cancelButton.setOnClickListener {
            setResult(RESULT_CANCELED)
            finish()
        }
        
        // Flip camera button
        binding.flipCameraButton.setOnClickListener {
            flipCamera()
        }
        
        // Make flip button visible
        binding.flipCameraButton.visibility = android.view.View.VISIBLE
    }
    
    private fun allPermissionsGranted() = ContextCompat.checkSelfPermission(
        this, Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED
    
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        
        cameraProviderFuture.addListener({
            val provider = cameraProviderFuture.get()
            cameraProvider = provider
            
            // Get display rotation from PreviewView (handles rotation automatically)
            val rotation = binding.previewView.display?.rotation ?: windowManager.defaultDisplay.rotation
            
            // Convert display rotation to degrees
            val rotationDegrees = when (rotation) {
                android.view.Surface.ROTATION_0 -> 0
                android.view.Surface.ROTATION_90 -> 90
                android.view.Surface.ROTATION_180 -> 180
                android.view.Surface.ROTATION_270 -> 270
                else -> 0
            }
            
            // Preview - PreviewView handles rotation automatically, but we set it for consistency
            val preview = Preview.Builder()
                .setTargetRotation(rotationDegrees)
                .build().also {
                    it.setSurfaceProvider(binding.previewView.surfaceProvider)
                }
            
            // ImageCapture for photo mode - must set target rotation to prevent sideways images
            if (cameraMode == MODE_PHOTO) {
                imageCapture = CameraXHelper.createImageCapture(rotationDegrees)
            }
            
            // ImageAnalysis for barcode mode
            if (cameraMode == MODE_BARCODE) {
                imageAnalysis = CameraXHelper.createImageAnalysis(
                    onBarcodeDetected = { barcodeValue ->
                        runOnUiThread {
                            handleBarcodeDetected(barcodeValue)
                        }
                    },
                    executor = cameraExecutor
                )
            }
            
            // Select camera based on current facing direction
            val cameraSelector = if (isBackCamera) {
                CameraSelector.DEFAULT_BACK_CAMERA
            } else {
                CameraSelector.DEFAULT_FRONT_CAMERA
            }
            
            try {
                provider.unbindAll()
                
                val useCases = mutableListOf<UseCase>(preview)
                imageCapture?.let { useCases.add(it) }
                imageAnalysis?.let { useCases.add(it) }
                
                provider.bindToLifecycle(
                    this,
                    cameraSelector,
                    *useCases.toTypedArray()
                )
            } catch (e: Exception) {
                Toast.makeText(this, "Camera initialization failed: ${e.message}", Toast.LENGTH_LONG).show()
                finish()
            }
        }, ContextCompat.getMainExecutor(this))
    }
    
    private fun capturePhoto() {
        val imageCapture = imageCapture ?: return
        
        // Create output file
        val photoFile = createImageFile()
        val outputFileOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
        
        imageCapture.takePicture(
            outputFileOptions,
            cameraExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    runOnUiThread {
                        // Use FileProvider to create a content URI that can be shared securely
                        val savedUri = FileProvider.getUriForFile(
                            this@CameraActivity,
                            "${packageName}.fileprovider",
                            photoFile
                        )
                        val resultIntent = Intent().apply {
                            putExtra(EXTRA_PHOTO_URI, savedUri.toString())
                        }
                        setResult(RESULT_OK, resultIntent)
                        finish()
                    }
                }
                
                override fun onError(exception: ImageCaptureException) {
                    runOnUiThread {
                        Toast.makeText(
                            this@CameraActivity,
                            "Photo capture failed: ${exception.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )
    }
    
    private fun handleBarcodeDetected(barcodeValue: String) {
        // Stop scanning after first detection
        imageAnalysis?.clearAnalyzer()
        
        val resultIntent = Intent().apply {
            putExtra(EXTRA_BARCODE_VALUE, barcodeValue)
        }
        setResult(RESULT_OK, resultIntent)
        
        Toast.makeText(this, "Barcode scanned: $barcodeValue", Toast.LENGTH_SHORT).show()
        finish()
    }
    
    private fun flipCamera() {
        // Toggle camera facing direction
        isBackCamera = !isBackCamera
        
        // Restart camera with new facing direction
        startCamera()
    }
    
    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val imageFileName = "JPEG_${timeStamp}_"
        val storageDir = getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES)
        return File.createTempFile(imageFileName, ".jpg", storageDir)
    }
    
    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        cameraProvider?.unbindAll()
    }
}

