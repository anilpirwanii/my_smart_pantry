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

class PantryIndividualDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPantryIndividualDetailBinding
    private val pantryRepo = FirestorePantryRepository()
    private lateinit var adapter: PantryIndividualAdapter

    private lateinit var groupName: String
    private lateinit var groupBrand: String
    private lateinit var groupCategory: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPantryIndividualDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Item List"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Read group keys from Intent
        groupName = intent.getStringExtra("group_name") ?: ""
        groupBrand = intent.getStringExtra("group_brand") ?: ""
        groupCategory = intent.getStringExtra("group_category") ?: ""

        // Optional title
        title = if (groupBrand.isNotBlank())
            "$groupName - $groupBrand"
        else
            groupName

        // RecyclerView + adapter
        adapter = PantryIndividualAdapter { selectedItem ->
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

        // Collect Firestore items and filter for this group
        lifecycleScope.launch {
            pantryRepo.items.collectLatest { allItems ->
                val today = System.currentTimeMillis()
                val filtered = allItems.filter { item ->
                    (item.name ?: "") == groupName &&
                            (item.brand ?: "") == groupBrand &&
                            (item.category ?: "") == groupCategory &&
                            run {
                                val expiry = item.expirationDate ?: 0L
                                // Show items with no expiry or expiry >= today
                                expiry == 0L || expiry >= today
                            }
                }
                adapter.submitList(filtered)
            }
        }
    }
}
