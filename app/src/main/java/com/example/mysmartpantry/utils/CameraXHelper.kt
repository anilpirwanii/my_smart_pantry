package com.example.mysmartpantry.utils

import android.content.Context
import android.net.Uri
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.io.File
import java.util.concurrent.ExecutorService
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import androidx.camera.core.ExperimentalGetImage


// Helper class for CameraX operations
// - Bind preview + barcode analysis
// - Bind preview + image capture
// - Take a photo to a File
@OptIn(ExperimentalGetImage::class)

object CameraXHelper {

    /**
     * Bind camera preview + barcode ImageAnalysis.
     */
    suspend fun bindPreviewWithBarcode(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        executor: ExecutorService,
        onBarcodeDetected: (String) -> Unit
    ): ProcessCameraProvider {
        val cameraProvider = context.getCameraProvider()

        val preview = Preview.Builder()
            .build()
            .also { it.setSurfaceProvider(previewView.surfaceProvider) }

        val imageAnalysis = createImageAnalysis(onBarcodeDetected, executor)
        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageAnalysis
            )
        } catch (e: Exception) {
            throw RuntimeException("Use case binding failed", e)
        }

        return cameraProvider
    }

    /**
     * Bind camera preview + ImageCapture (for taking still photos).
     */
    suspend fun bindPreviewAndCapture(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        imageCapture: ImageCapture
    ): ProcessCameraProvider {
        val cameraProvider = context.getCameraProvider()

        val preview = Preview.Builder()
            .build()
            .also { it.setSurfaceProvider(previewView.surfaceProvider) }

        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageCapture
            )
        } catch (e: Exception) {
            throw RuntimeException("Use case binding failed", e)
        }

        return cameraProvider
    }

    /**
     * Create ImageCapture use case.
     * @param targetRotation The rotation that the image should be captured at (0, 90, 180, 270)
     */
    fun createImageCapture(targetRotation: Int = 0): ImageCapture {
        return ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setTargetRotation(targetRotation)
            .build()
    }

    /**
     * Create ImageAnalysis use case for barcode scanning.
     */
    fun createImageAnalysis(
        onBarcodeDetected: (String) -> Unit,
        executor: ExecutorService
    ): ImageAnalysis {
        val barcodeScanner = BarcodeScanning.getClient()

        return ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { imageAnalysis ->
                imageAnalysis.setAnalyzer(executor) { imageProxy ->
                    processImageProxy(imageProxy, barcodeScanner, onBarcodeDetected)
                }
            }
    }

    /**
     * Take a photo and save it to [outputFile].
     * Calls [onResult] with the saved Uri, or null on error.
     */
    fun takePhoto(
        imageCapture: ImageCapture,
        outputFile: File,
        executor: ExecutorService,
        onResult: (Uri?) -> Unit
    ) {
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()

        imageCapture.takePicture(
            outputOptions,
            executor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val savedUri = outputFileResults.savedUri ?: Uri.fromFile(outputFile)
                    onResult(savedUri)
                }

                override fun onError(exception: ImageCaptureException) {
                    exception.printStackTrace()
                    onResult(null)
                }
            }
        )
    }

    // --- Internal helpers ---

    private suspend fun Context.getCameraProvider(): ProcessCameraProvider =
        suspendCoroutine { continuation ->
            val future = ProcessCameraProvider.getInstance(this)
            future.addListener(
                { continuation.resume(future.get()) },
                ContextCompat.getMainExecutor(this)
            )
        }

    private fun processImageProxy(
        imageProxy: ImageProxy,
        barcodeScanner: com.google.mlkit.vision.barcode.BarcodeScanner,
        onBarcodeDetected: (String) -> Unit
    ) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(
                mediaImage,
                imageProxy.imageInfo.rotationDegrees
            )

            barcodeScanner.process(image)
                .addOnSuccessListener { barcodes ->
                    for (barcode in barcodes) {
                        barcode.rawValue?.let(onBarcodeDetected)
                    }
                }
                .addOnFailureListener {
                    // optionally log error
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }
}
