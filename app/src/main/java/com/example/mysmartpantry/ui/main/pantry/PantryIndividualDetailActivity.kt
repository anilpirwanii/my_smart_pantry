package com.example.mysmartpantry.ui.main.pantry

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mysmartpantry.data.remote.FirestorePantryRepository
import com.example.mysmartpantry.databinding.ActivityPantryIndividualDetailBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

class PantryIndividualDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPantryIndividualDetailBinding

    // Firestore repository
    private val pantryRepo = FirestorePantryRepository()
    private lateinit var adapter: PantryIndividualAdapter

    private lateinit var groupName: String
    private lateinit var groupCategory: String
    private var groupBrand: String? = null   // still read, but not used for filtering

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Bind the activity to correct XML
        binding = ActivityPantryIndividualDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Read group keys from Intent
        groupName = intent.getStringExtra("group_name") ?: ""
        groupBrand = intent.getStringExtra("group_brand")
        groupCategory = intent.getStringExtra("group_category") ?: ""

        // Precompute normalized keys for case-insensitive comparison (same logic as adapter)
        val groupNameKey = groupName.trim().lowercase(Locale.ROOT)
        val groupCategoryKey = groupCategory.trim().lowercase(Locale.ROOT)

        // Bind the toolbar to the activity
        setSupportActionBar(binding.toolbar)
        // Title now only based on item name (no longer brand-specific)
        supportActionBar?.title = groupName
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // RecyclerView + adapter
        adapter = PantryIndividualAdapter { selectedItem ->
            // If an item is selected from the list, get its id and open EditPantryItemActivity using intent
            val docId = selectedItem.id
            if (docId.isNullOrEmpty()) {
                Toast.makeText(this, "Missing document id", Toast.LENGTH_SHORT).show()
                return@PantryIndividualAdapter
            }

            val intent = Intent(this, EditPantryItemActivity::class.java).apply {
                putExtra("item_id", selectedItem.id)
                putExtra("item_name", selectedItem.name)
                putExtra("brand", selectedItem.brand)
                putExtra("category", selectedItem.category)
                putExtra("expiry_millis", selectedItem.expirationDate ?: 0L)
                putExtra("purchase_millis", selectedItem.purchaseDate ?: 0L)
                putExtra("price", selectedItem.price ?: 0.0)
                putExtra("quantity", selectedItem.quantity ?: 1)
                putExtra("weight", selectedItem.weight)
                putExtra("notes", selectedItem.notes)
                putExtra("barcode", selectedItem.barcode)
            }
            startActivity(intent)
        }

        binding.pantryList.layoutManager = LinearLayoutManager(this)
        binding.pantryList.adapter = adapter

        // Go Back button
        binding.backBtn.setOnClickListener {
            finish()
        }

        // Delete all items currently in this list
        binding.etDelAll.setOnClickListener {
            val ids = adapter.currentList.mapNotNull { it.id }

            if (ids.isEmpty()) {
                Toast.makeText(this, "No items to delete", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                try {
                    pantryRepo.deletePantryItems(ids)
                    Toast.makeText(
                        this@PantryIndividualDetailActivity,
                        "Deleted ${ids.size} items",
                        Toast.LENGTH_SHORT
                    ).show()
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(
                        this@PantryIndividualDetailActivity,
                        "Failed to delete items",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        // Collect Firestore items and filter for this group (by name + category only), using coroutine
        lifecycleScope.launch {
            pantryRepo.items.collectLatest { allItems ->
                val today = System.currentTimeMillis()
                val filtered = allItems.filter { item ->
                    // Case-insensitive match for name + category (same normalization as in PantryAdapter)
                    val keyName = item.name
                        ?.trim()
                        ?.lowercase(Locale.ROOT)
                        .orEmpty()
                    val keyCategory = item.category
                        ?.trim()
                        ?.lowercase(Locale.ROOT)
                        .orEmpty()

                    keyName == groupNameKey &&
                            keyCategory == groupCategoryKey &&
                            run {
                                val expiry = item.expirationDate ?: 0L
                                expiry == 0L || expiry >= today
                            }
                }
                adapter.submitList(filtered)
            }
        }
    }

    // back button in the toolbar to finish the activity
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
