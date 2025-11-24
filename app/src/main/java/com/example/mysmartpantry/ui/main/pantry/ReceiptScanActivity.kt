package com.example.mysmartpantry.ui.main.pantry

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.example.mysmartpantry.BuildConfig
import com.example.mysmartpantry.data.remote.ReceiptItem
import com.example.mysmartpantry.databinding.ActivityScanReceiptBinding
import com.google.android.gms.common.api.Api
import com.veryfi.android.Client
import com.veryfi.android.VeryfiClientFactory
import org.json.JSONObject
import java.io.File

class ReceiptScanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScanReceiptBinding
    private val tempReceiptImageName = "temp_receipt_photo.jpg"
    private var tempReceiptImageUri: Uri? = null
//
//    // Veryfi client
//    private lateinit var veryfiClient: Api.Client
//
    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempReceiptImageUri != null) {
            binding.imgReceipt.setImageURI(tempReceiptImageUri)
//            sendReceiptToVeryfi()
        } else {
            Toast.makeText(this, "Picture not taken", Toast.LENGTH_SHORT).show()
        }
    }
//
    override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    binding = ActivityScanReceiptBinding.inflate(layoutInflater)
    setContentView(binding.root)

    // Toolbar
    setSupportActionBar(binding.toolbar)
    supportActionBar?.title = "Scan Receipt"
    supportActionBar?.setDisplayHomeAsUpEnabled(true)


//        // Initialize Veryfi client with BuildConfig values
//        veryfiClient = VeryfiClientFactory.createClient(
//            BuildConfig.VERYFI_CLIENT_ID,
//            BuildConfig.VERYFI_CLIENT_SECRET,
//            BuildConfig.VERYFI_USERNAME,
//            BuildConfig.VERYFI_API_KEY
//        ) as Api.Client
//
//        Log.d(
//            "VeryfiCheck",
//            "CID='${BuildConfig.VERYFI_CLIENT_ID}', USER='${BuildConfig.VERYFI_USERNAME}', " +
//                    "SECRET length=${BuildConfig.VERYFI_CLIENT_SECRET.length}, API_KEY length=${BuildConfig.VERYFI_API_KEY.length}"
//        )
//
        binding.btnScanReceipt.setOnClickListener {
            if (pantryUtils.hasPermission(this, android.Manifest.permission.CAMERA)) {
                startCamera()
            } else {
                Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show()
                pantryUtils.checkPermissions(this)
            }
        }

        binding.btnCancelItem.setOnClickListener {
            finish()
        }

        binding.btnSaveItem.setOnClickListener {
            finish()
        }
    }

    private fun startCamera() {
        val file = File(getExternalFilesDir(null), tempReceiptImageName)
        tempReceiptImageUri = FileProvider.getUriForFile(
            this,
            "${packageName}.fileprovider",
            file
        )

        val uri = tempReceiptImageUri
        if (uri != null) {
            takePictureLauncher.launch(uri)
        } else {
            Toast.makeText(this, "Unable to create image file", Toast.LENGTH_SHORT).show()
        }
    }
//
//
//    private fun sendReceiptToVeryfi() {
//        val uri = tempReceiptImageUri ?: run {
//            Toast.makeText(this, "No image to send to Veryfi", Toast.LENGTH_SHORT).show()
//            Log.e("VeryfiCheck", "tempReceiptImageUri is null")
//            return
//        }
//
//        try {
//            Log.d("VeryfiCheck", "Using uri = $uri")
//
//            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
//                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
//                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
//                if (cursor.moveToFirst()) {
//                    val name =
//                        if (nameIndex >= 0) cursor.getString(nameIndex) else "unknown_name"
//                    val size =
//                        if (sizeIndex >= 0) cursor.getLong(sizeIndex) else -1L
//                    Log.d("VeryfiCheck", "Uri meta: name=$name size=$size bytes")
//                }
//            }
//
//            val originalStream = contentResolver.openInputStream(uri) ?: run {
//                Toast.makeText(this, "Unable to read image data", Toast.LENGTH_SHORT).show()
//                Log.e("VeryfiCheck", "openInputStream() returned null")
//                return
//            }
//
//            val bytes = originalStream.readBytes()
//
//            Log.d("VeryfiCheck", "About to send ${bytes.size} bytes to Veryfi")
//
//            if (bytes.isEmpty()) {
//                Log.e("VeryfiCheck", "Image bytes are empty – nothing to send")
//            }
//
//            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
//            if (bitmap != null) {
//                binding.imgReceipt.setImageBitmap(bitmap)
//            } else {
//                Log.e("VeryfiCheck", "BitmapFactory.decodeByteArray returned null")
//            }
//
//            try {
//                val debugFile = File(cacheDir, "veryfi_debug_receipt.jpg")
//                debugFile.outputStream().use { it.write(bytes) }
//                Log.d(
//                    "VeryfiCheck",
//                    "Saved debug image to: ${debugFile.absolutePath}"
//                )
//            } catch (e: Exception) {
//                Log.e("VeryfiCheck", "Failed to save debug image: ${e.message}")
//            }
//
//            val inputStreamForVeryfi = bytes.inputStream()
//
//            val fileName = tempReceiptImageName
//            val categories = listOf("Groceries")
//
//            Toast.makeText(this, "Sending receipt to Veryfi...", Toast.LENGTH_SHORT).show()
//
//            veryfiClient.processDocument(
//                inputStreamForVeryfi,
//                fileName,
//                categories,
//                /* async = */ false,
//                /* additionalParams = */ null,
//                { jsonString ->
//                    Log.d("Veryfi", "Response: $jsonString")
//
//                    // Extra: log status/message if present (to understand 400 errors)
//                    try {
//                        val root = JSONObject(jsonString)
//                        val status = root.optString("status")
//                        val code = root.optInt("code")
//                        val message = root.optString("message")
//                        Log.d("VeryfiCheck", "status=$status code=$code message=$message")
//                    } catch (e: Exception) {
//                        Log.e("VeryfiCheck", "Failed to parse status/message: ${e.message}")
//                    }
//
//                    val items = parseVeryfiJson(jsonString)
//
//                    items.forEach {
//                        Log.d("Veryfi", "Parsed Item: ${it.name} | Price: ${it.price}")
//                    }
//
//                    runOnUiThread {
//                        val text = if (items.isNotEmpty()) {
//                            items.joinToString("\n") { i ->
//                                "${i.name}  ${i.price}"
//                            }
//                        } else {
//                            "Veryfi: no items parsed"
//                        }
//
//                        Toast.makeText(
//                            this,
//                            text.take(200),
//                            Toast.LENGTH_LONG
//                        ).show()
//                    }
//                },
//                { errorMessage ->
//                    Log.e("Veryfi", "Error: $errorMessage")
//                    runOnUiThread {
//                        Toast.makeText(
//                            this,
//                            "Veryfi error: $errorMessage",
//                            Toast.LENGTH_LONG
//                        ).show()
//                    }
//                }
//            )
//
//        } catch (e: Exception) {
//            e.printStackTrace()
//            Log.e("VeryfiCheck", "Exception in sendReceiptToVeryfi: ${e.message}")
//            Toast.makeText(this, "Failed to send to Veryfi", Toast.LENGTH_SHORT).show()
//        }
//    }
//
//    // Parse Veryfi JSON "items" array into ReceiptItem list
//    private fun parseVeryfiJson(jsonString: String): List<ReceiptItem> {
//        val result = mutableListOf<ReceiptItem>()
//
//        try {
//            val root = JSONObject(jsonString)
//
//            // 1) Optional: log blueprint/template for debugging
//            val blueprint = root.optString("blueprint_name", "")
//            val template = root.optString("template_name", "")
//            Log.d("VeryfiCheck", "blueprint=$blueprint, template=$template")
//
//            // 2) The items are under "items"
//            val itemsArray = root.optJSONArray("items") ?: return result
//
//            for (i in 0 until itemsArray.length()) {
//                val obj = itemsArray.getJSONObject(i)
//
//                val name = obj.optString("description", "").trim()
//                // You can choose "total" or "price"; here I use total
//                val price = obj.optDouble("total", 0.0)
//
//                if (name.isNotEmpty()) {
//                    result.add(ReceiptItem(name, price))
//                }
//            }
//
//            Log.d("VeryfiCheck", "Parsed ${result.size} items from Veryfi")
//        } catch (e: Exception) {
//            e.printStackTrace()
//            Log.e("Veryfi", "Error parsing Veryfi JSON: ${e.message}")
//        }
//
//        return result
//    }
}
