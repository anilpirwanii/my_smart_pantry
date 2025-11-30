package com.example.mysmartpantry.ui.main.pantry

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mysmartpantry.data.remote.ParsedReceipt
import com.example.mysmartpantry.data.remote.ReceiptItem
import com.example.mysmartpantry.databinding.ActivityScanReceiptBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ReceiptScanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScanReceiptBinding
    private val tempReceiptImageName = "temp_receipt_photo.jpg"
    private var tempReceiptImageUri: Uri? = null
    private lateinit var scannedItemsAdapter: ScannedItemsAdapter

    private val PARSE_RECEIPT_URL =
        "https://us-central1-my-smart-pantry-836b0.cloudfunctions.net/parseReceipt"

    // Simple OkHttp client for calling your backend
    private val httpClient: OkHttpClient by lazy { OkHttpClient() }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempReceiptImageUri != null) {
            // Show the captured image
            binding.imgReceipt.setImageURI(tempReceiptImageUri)

            // Now send to your Google Doc AI backend
            sendReceiptToDocAi()
        } else {
            Toast.makeText(this, "Picture not taken", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScanReceiptBinding.inflate(layoutInflater)
        setContentView(binding.root)
        scannedItemsAdapter = ScannedItemsAdapter()
        binding.rvScannedItems.apply {
            layoutManager = LinearLayoutManager(this@ReceiptScanActivity)
            adapter = scannedItemsAdapter
        }

        // Toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Scan Receipt"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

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
            // Later you can save parsed items into Room/Firestore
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

    /**
     * Read the captured image, convert to Base64, send to your Cloud Function
     * that calls Google Document AI, then parse the JSON into ReceiptItem list.
     */
    private fun sendReceiptToDocAi() {
        val uri = tempReceiptImageUri ?: run {
            Toast.makeText(this, "No image to send", Toast.LENGTH_SHORT).show()
            Log.e("DocAI", "tempReceiptImageUri is null")
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                Log.d("DocAI", "Using uri = $uri")

                // Just for debugging: log name & size from the content resolver
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (cursor.moveToFirst()) {
                        val name =
                            if (nameIndex >= 0) cursor.getString(nameIndex) else "unknown_name"
                        val size =
                            if (sizeIndex >= 0) cursor.getLong(sizeIndex) else -1L
                        Log.d("DocAI", "Uri meta: name=$name size=$size bytes")
                    }
                }

                val inputStream = contentResolver.openInputStream(uri) ?: run {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@ReceiptScanActivity,
                            "Unable to read image data",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    Log.e("DocAI", "openInputStream() returned null")
                    return@launch
                }

                val bytes = inputStream.readBytes()
                Log.d("DocAI", "About to send ${bytes.size} bytes to Doc AI backend")

                if (bytes.isEmpty()) {
                    Log.e("DocAI", "Image bytes are empty – nothing to send")
                }

                // Show bitmap in ImageView for confirmation (on main thread)
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                withContext(Dispatchers.Main) {
                    if (bitmap != null) {
                        binding.imgReceipt.setImageBitmap(bitmap)
                    } else {
                        Log.e("DocAI", "BitmapFactory.decodeByteArray returned null")
                    }
                }

                // Convert to Base64 (NO_WRAP = no \n)
                val imageBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)

                // Build JSON body: { "imageBase64": "..." }
                val json = JSONObject().apply {
                    put("imageBase64", imageBase64)
                }

                val mediaType = "application/json; charset=utf-8".toMediaType()
                val body = json.toString().toRequestBody(mediaType)

                val request = Request.Builder()
                    .url(PARSE_RECEIPT_URL)
                    .post(body)
                    .build()

                // Inform the user
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@ReceiptScanActivity,
                        "Sending receipt to Google parser...",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                // Call your Cloud Function
                val response = httpClient.newCall(request).execute()
                val responseBody = response.body?.string()

                if (!response.isSuccessful || responseBody == null) {
                    Log.e("DocAI", "Backend error: code=${response.code}, body=$responseBody")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@ReceiptScanActivity,
                            "Doc AI backend error: ${response.code}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    return@launch
                }

                Log.d("DocAI", "Raw Doc AI JSON: $responseBody")

                // Parse JSON from Document AI into your ReceiptItem list
                val parsed = parseDocAiJson(responseBody)
                val items = parsed.items

                items.forEach {
                    Log.d("DocAI", "Parsed Item: ${it.name} | Price: ${it.price}")
                }

                withContext(Dispatchers.Main) {
                    // 1) Fill the header fields from ParsedReceipt
                    binding.etStore.setText(parsed.storeName ?: "")

                    // You can later format this better if needed
                    binding.etPurchaseDate.setText(parsed.purchaseDate ?: "")

                    // itemCount was computed as sum of quantities in parseDocAiJson
                    binding.erNumItem.setText(parsed.itemCount.toString())

                    // Format total with 2 decimal places if present
                    binding.etTotalPrice.setText(
                        parsed.totalAmount?.let { String.format("%.2f", it) } ?: ""
                    )
                    binding.etStore.setText(parsed.storeName ?: "")
                    binding.etPurchaseDate.setText(parsed.purchaseDate ?: "")
                    binding.erNumItem.setText(parsed.itemCount.toString())
                    binding.etTotalPrice.setText(
                        parsed.totalAmount?.let { String.format("%.2f", it) } ?: ""
                    )
                    scannedItemsAdapter.setItems(items)

                    // 2) (Optional) keep a small Toast for debugging
                    val toastText = if (items.isNotEmpty()) {
                        items.joinToString("\n") { i -> "${i.name}  ${i.price}" }
                    } else {
                        "Doc AI: no items parsed"
                    }

                    Toast.makeText(
                        this@ReceiptScanActivity,
                        toastText.take(200),
                        Toast.LENGTH_LONG
                    ).show()
                }

            } catch (e: Exception) {
                e.printStackTrace()
                Log.e("DocAI", "Exception in sendReceiptToDocAi: ${e.message}")
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@ReceiptScanActivity,
                        "Failed to send to Doc AI",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    /**
     * Parse Google Document AI JSON (Document object) into a list of ReceiptItem.
     *
     * This assumes:
     * - Your backend returns the raw Document JSON from Document AI.
     * - Line items are entities of type "line_item" with nested "properties":
     *      "line_item/description", "line_item/amount", "line_item/quantity"
     *
     * For now we only use description + amount and map to:
     *   data class ReceiptItem(val name: String, val price: Double)
     */
    private fun parseDocAiJson(jsonString: String): ParsedReceipt  {
        val items = mutableListOf<ReceiptItem>()

        var storeName: String? = null
        var purchaseDate: String? = null
        var totalAmount: Double? = null
        var totalTax: Double? = null
        var netAmount: Double? = null
        var itemCount = 0

        try {
            val root = JSONObject(jsonString)
            val entities = root.optJSONArray("entities") ?: return ParsedReceipt(
                items, storeName, purchaseDate, totalAmount, totalTax, netAmount, itemCount
            )

            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val type = entity.optString("type")

                when (type) {
                    // ---- HEADER / SUMMARY FIELDS ----
                    "supplier_name" -> {
                        storeName = entity.optString("mentionText", "")
                    }

                    // You can pick either "receipt_date" or "purchase_time"
                    "receipt_date" -> {
                        if (purchaseDate == null) {
                            val raw = entity.optString("mentionText", "")

                            // Take only the first non-blank line (e.g. "12/03/2019")
                            val dateOnly = raw
                                .lineSequence()              // split on \n
                                .firstOrNull()               // first line
                                ?.trim()                     // remove spaces
                                ?: ""

                            purchaseDate = dateOnly
                        }
                    }

                    "purchase_time" -> {
                        // you can read it into a local val if you ever want to log it:
                        val time = entity.optString("mentionText", "")
                        Log.d("DocAI", "purchase_time = $time")
                    }

                    "total_amount" -> {
                        totalAmount = parseMoneyEntity(entity)
                    }

                    "total_tax_amount" -> {
                        totalTax = parseMoneyEntity(entity)
                    }

                    "net_amount" -> {
                        netAmount = parseMoneyEntity(entity)
                    }

                    // ---- LINE ITEMS ----
                    "line_item" -> {
                        val props = entity.optJSONArray("properties") ?: continue

                        var description = ""
                        var amount = 0.0
                        var quantity = 1.0

                        for (j in 0 until props.length()) {
                            val prop = props.getJSONObject(j)
                            val pType = prop.optString("type")
                            val mentionText = prop.optString("mentionText", "")

                            when (pType) {
                                "line_item/description" -> description = mentionText
                                "line_item/amount" -> amount = parseMoneyEntity(prop)
                                "line_item/quantity" -> {
                                    quantity = mentionText.toDoubleOrNull() ?: 1.0
                                }
                            }
                        }

                        if (description.isNotBlank()) {
                            items.add(ReceiptItem(name = description, price = amount))
                            itemCount += quantity.toInt()
                        }
                    }
                }
            }

        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("DocAI", "Error parsing Doc AI JSON: ${e.message}")
        }

        return ParsedReceipt(
            items = items,
            storeName = storeName,
            purchaseDate = purchaseDate,
            totalAmount = totalAmount,
            totalTax = totalTax,
            netAmount = netAmount,
            itemCount = itemCount
        )
    }
    private fun parseMoneyEntity(entity: JSONObject): Double {
        val normalized = entity.optJSONObject("normalizedValue")
        return if (normalized != null) {
            val money = normalized.optJSONObject("moneyValue")
            if (money != null) {
                val units = money.optLong("units", 0L).toDouble()
                val nanos = money.optInt("nanos", 0)
                units + nanos / 1_000_000_000.0
            } else {
                normalized.optString("text", "0").toDoubleOrNull() ?: 0.0
            }
        } else {
            entity.optString("mentionText", "0").toDoubleOrNull() ?: 0.0
        }
    }
}
