package com.example.mysmartpantry.ui.main.pantry

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

object pantryUtils {

    fun hasPermission(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    // making sure that the app has permission required
    fun checkPermissions(activity: Activity?) {
        if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return

        if (!com.example.mysmartpantry.ui.main.pantry.pantryUtils.hasPermission(
                activity,
                Manifest.permission.CAMERA)
        ) {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.CAMERA,
                ), 0
            )
        }
    }
    fun getBitmap(context: Context, imageUri: Uri): Bitmap {
        var bitmap = BitmapFactory.decodeStream(context.contentResolver.openInputStream(imageUri))


        // ref: https://stackoverflow.com/questions/3647993/android-bitmaps-loaded-from-gallery-are-rotated-in-imageview
        val orientation = context.contentResolver.openInputStream(imageUri).use { input ->
            // reads metadata (like orientation, camera info) from the image file
            val exif = ExifInterface(input!!)
            // ask for the orientation tag
            exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }

        // create a new Matrix object to transform bitmaps
        val matrix = Matrix()

        // If the photo was taken sideways/upside down, applies the matching rotation to the matrix
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        }
        // create new bitmap
        var ret = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        return ret
    }

    // function to retrieve the barcode number from the image
    fun scanBarcodeFromUri(
        context: Context,
        imageUri: Uri,
        onResult: (String?) -> Unit,
        onError: (Exception) -> Unit = {}
    ) {
        try {
            // Convert the image at the given Uri into an ML Kit InputImage
            val image = InputImage.fromFilePath(context, imageUri)

            // Configure which barcode formats we want ML Kit to detect
            val options = BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_EAN_13,
                    Barcode.FORMAT_EAN_8,
                    Barcode.FORMAT_UPC_A,
                    Barcode.FORMAT_UPC_E,
                    Barcode.FORMAT_CODE_128,
                    Barcode.FORMAT_QR_CODE
                )
                .build()

            val scanner = BarcodeScanning.getClient(options)

            // Start processing the image asynchronously
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    if (barcodes.isNotEmpty()) {
                        val first = barcodes[0]
                        val value = first.rawValue
                        onResult(value)
                    } else {
                        onResult(null)
                    }
                }
                .addOnFailureListener { e ->
                    e.printStackTrace()
                    onError(e)
                }

        } catch (e: Exception) {
            e.printStackTrace()
            onError(e)
        }
    }
}
