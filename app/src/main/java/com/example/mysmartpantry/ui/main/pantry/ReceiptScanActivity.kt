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
import com.example.mysmartpantry.data.remote.FirestorePantryRepository
import com.example.mysmartpantry.data.remote.FirestoreReceiptRepository
import com.example.mysmartpantry.data.remote.PantryItem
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
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

class ReceiptScanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScanReceiptBinding
    private val tempReceiptImageName = "temp_receipt_photo.jpg"
    private val purchaseCalendar = java.util.Calendar.getInstance()
    private var tempReceiptImageUri: Uri? = null

    private lateinit var scannedItemsAdapter: ScannedItemsAdapter


    // Pantry and Receipt Repository for saving in collections
    private val pantryRepo = FirestorePantryRepository()
    private val receiptRepo = FirestoreReceiptRepository()

    // Keep the last parsed receipt so we can save it later
    private var lastParsedReceipt: ParsedReceipt? = null

    // url for my backend
    private val PARSE_RECEIPT_URL =
        "https://us-central1-my-smart-pantry-836b0.cloudfunctions.net/parseReceipt"

    // Simple OkHttp client for calling your backend
    private val httpClient: OkHttpClient by lazy { OkHttpClient() }


    // function to take picture of the receipt
    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempReceiptImageUri != null) {
            binding.imgReceipt.setImageURI(tempReceiptImageUri)
            sendReceiptToDocAi()
        } else {
            Toast.makeText(this, "Picture not taken", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // bind the activity to ActivityScanReceiptBinding xml
        binding = ActivityScanReceiptBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // RecyclerView + adapter for scanned items
        scannedItemsAdapter = ScannedItemsAdapter()

        // bind the items to the layout
        binding.rvScannedItems.apply {
            layoutManager = LinearLayoutManager(this@ReceiptScanActivity)
            adapter = scannedItemsAdapter
        }


        binding.etPurchaseDate.setOnClickListener {
            android.app.DatePickerDialog(
                this,
                { _, year, month, day ->
                    // Update Calendar
                    purchaseCalendar.set(java.util.Calendar.YEAR, year)
                    purchaseCalendar.set(java.util.Calendar.MONTH, month)
                    purchaseCalendar.set(java.util.Calendar.DAY_OF_MONTH, day)

                    // Update Text
                    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
                    binding.etPurchaseDate.setText(sdf.format(purchaseCalendar.time))
                },
                purchaseCalendar.get(java.util.Calendar.YEAR),
                purchaseCalendar.get(java.util.Calendar.MONTH),
                purchaseCalendar.get(java.util.Calendar.DAY_OF_MONTH)
            ).show()
        }

        // bind toolbar to the activity Toolbar

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Scan Receipt"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)


        // On Click of scan button, make sure you have permissions if not get the permissions
        binding.btnScanReceipt.setOnClickListener {
            if (pantryUtils.hasPermission(this, android.Manifest.permission.CAMERA)) {
                startCamera()
            } else {
                Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show()
                pantryUtils.checkPermissions(this)
            }
        }


        // On click of cancel button finish current activity and go back to previous one
        binding.btnCancelItem.setOnClickListener {
            finish()
        }

        // In click of save button save parsed receipt info and pantry items
        binding.btnSaveItem.setOnClickListener {
            saveParsedItemsToFirestore()
        }
    }

    // camera function to take picture
    private fun startCamera() {
        // temp Uri to save the picture to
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

    // Read the captured image, convert to Base64, send to  Cloud Function that calls Google Document AI, then parse the JSON into a ParsedReceipt.

    private fun sendReceiptToDocAi() {
        val uri = tempReceiptImageUri ?: run {
            Toast.makeText(this, "No image to send", Toast.LENGTH_SHORT).show()
            Log.e("DocAI", "tempReceiptImageUri is null")
            return
        }

        // use a coroutine to send image to backend
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                Log.d("DocAI", "Using uri = $uri")

                // Query the content resolver for metadata about the file pointed to by this Uri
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

                // Try to open an InputStream for the file pointed to by this Uri
                val inputStream = contentResolver.openInputStream(uri) ?: run {

                    // if null go back to main thread and show toast
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@ReceiptScanActivity,
                            "Unable to read image data",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    // Log an error for debugging
                    Log.e("DocAI", "openInputStream() returned null")

                    // Exit the coroutine early (we’re inside a launch { ... } block)
                    return@launch
                }

                val bytes = inputStream.readBytes()
                Log.d("DocAI", "About to send ${bytes.size} bytes to Doc AI backend")

                if (bytes.isEmpty()) {
                    Log.e("DocAI", "Image bytes are empty – nothing to send")
                }

                // Decode the raw bytes into a Bitmap so we can preview the image in the UI
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

                // Update the ImageView on the main thread
                withContext(Dispatchers.Main) {
                    if (bitmap != null) {
                        binding.imgReceipt.setImageBitmap(bitmap)
                    } else {
                        Log.e("DocAI", "BitmapFactory.decodeByteArray returned null")
                    }
                }

                // Convert to Base64
                val imageBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)

                // Build JSON body according to the API
                val json = JSONObject().apply {
                    put("imageBase64", imageBase64)
                }

                // Create a MediaType for JSON so OkHttp knows what we're sending
                val mediaType = "application/json; charset=utf-8".toMediaType()

                // Convert the JSON object into a RequestBody
                val body = json.toString().toRequestBody(mediaType)

                // Build an HTTP POST request to  Cloud Function URL
                val request = Request.Builder()
                    .url(PARSE_RECEIPT_URL)
                    .post(body)
                    .build()


                // Let the user know we’re sending the receipt to the backend
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@ReceiptScanActivity,
                        "Sending receipt to Google parser...",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                // Execute the HTTP request synchronously
                val response = httpClient.newCall(request).execute()
                val responseBody = response.body?.string()

                // If HTTP status is not 2xx or body is null, treat it as an error
                if (!response.isSuccessful || responseBody == null) {
                    Log.e("DocAI", "Backend error: code=${response.code}, body=$responseBody")

                    // Show a toast on the main thread for error
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@ReceiptScanActivity,
                            "Doc AI backend error: ${response.code}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    // Exit the coroutine early
                    return@launch
                }

                Log.d("DocAI", "Raw Doc AI JSON: $responseBody")

                // Convert the raw JSON String into ParsedReceipt
                val parsed = parseDocAiJson(responseBody)
                lastParsedReceipt = parsed
                val items = parsed.items

                // Switch to main thread to update the UI with parsed data
                withContext(Dispatchers.Main) {
                    // Fill header fields
                    binding.etStore.setText(parsed.storeName ?: "")

                    val dateStr = parsed.purchaseDate ?: ""
                    binding.etPurchaseDate.setText(dateStr)

                    if (dateStr.isNotBlank()) {
                        val millis = parseDateToLong(dateStr)
                        if (millis > 0) {
                            purchaseCalendar.timeInMillis = millis
                        }
                    }

                    binding.erNumItem.setText(parsed.itemCount.toString())
                    binding.etTotalPrice.setText(
                        parsed.totalAmount?.let { String.format("%.2f", it) } ?: ""
                    )

                    // Show line items in RecyclerView
                    scannedItemsAdapter.setItems(items)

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
                    // If error show toast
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

    // Save the ParsedReceipt summary info + PantryItems to Firestore.
    private fun saveParsedItemsToFirestore() {
        val parsed = lastParsedReceipt

        // If nothing to save show toast
        if (parsed == null || parsed.items.isEmpty()) {
            Toast.makeText(this, "No parsed items to save", Toast.LENGTH_SHORT).show()
            return
        }

        // Update from UI if changed
        val storeNameFromUi = binding.etStore.text.toString().trim()
        val purchaseDateText = binding.etPurchaseDate.text.toString().trim()
        val purchaseDateMillis = if (purchaseDateText.isNotBlank()) {
            parseDateToLong(purchaseDateText)
        } else {
            0L
        }

        // Fill the view with the info from parsed receipt
        val totalAmountFromUi =
            binding.etTotalPrice.text.toString().trim().toDoubleOrNull()

        // save the parsed items in the receipt
        val items: List<ReceiptItem> = parsed.items

        // Build summary values to save in receipts collection
        val summaryStoreName = storeNameFromUi.ifBlank { parsed.storeName }
        val summaryPurchaseDate = purchaseDateText.ifBlank { parsed.purchaseDate }
        val summaryTotalAmount = totalAmountFromUi ?: parsed.totalAmount
        val summaryTotalTax = parsed.totalTax
        val summaryNetAmount = parsed.netAmount
        val summaryItemCount = items.size


        // use coroutine to save the values
        lifecycleScope.launch {
            try {
                // Save the receipt summary (no items) and get its ID
                val receiptId = receiptRepo.addReceiptSummary(
                    storeName = summaryStoreName,
                    purchaseDateRaw = summaryPurchaseDate,
                    purchaseDateMillis = purchaseDateMillis,
                    totalAmount = summaryTotalAmount,
                    totalTax = summaryTotalTax,
                    netAmount = summaryNetAmount,
                    itemCount = summaryItemCount
                )

                // Save each pantry item, linked by this receiptId
                items.forEach { receiptItem ->
                    val pantryItem = PantryItem(
                        name = receiptItem.name,
                        quantity = 1,
                        expirationDate = 0L,
                        purchaseDate = purchaseDateMillis,
                        price = receiptItem.price,
                        category = "",
                        brand = summaryStoreName,
                        weight = "",
                        notes = "Imported from receipt",
                        barcode = "",
                        receiptId = receiptId
                    )
                    pantryRepo.addItem(pantryItem)
                }

                Toast.makeText(
                    this@ReceiptScanActivity,
                    "Saved receipt + ${items.size} items to pantry",
                    Toast.LENGTH_SHORT
                ).show()
                finish()

                // if error show the toast
            } catch (e: Exception) {
                Log.e("ReceiptScan", "Error saving receipt/items", e)
                Toast.makeText(
                    this@ReceiptScanActivity,
                    "Failed to save: ${e.localizedMessage ?: "unknown error"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // Parse Google Document AI JSON (Document object) into a ParsedReceipt.
    private fun parseDocAiJson(jsonString: String): ParsedReceipt {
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

                    "receipt_date" -> {
                        if (purchaseDate == null) {
                            val raw = entity.optString("mentionText", "")
                            val dateOnly = raw
                                .lineSequence()
                                .firstOrNull()
                                ?.trim()
                                ?: ""
                            purchaseDate = dateOnly
                        }
                    }

                    "purchase_time" -> {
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

                    // items in the list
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

    // Parse a money amount out of a Document AI entity JSON as Document AI’s JSON for money is annoying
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

    // convert date to long to save in the firestore database
    private fun parseDateToLong(dateString: String): Long {
        return try {
            val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            format.parse(dateString)?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }


    // if back button pressed on the toolbar finish the activity
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
