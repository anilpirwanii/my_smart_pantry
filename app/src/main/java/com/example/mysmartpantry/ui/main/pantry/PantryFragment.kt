package com.example.mysmartpantry.ui.main.pantry

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mysmartpantry.data.remote.FirestorePantryRepository
import com.example.mysmartpantry.databinding.FragmentPantryBinding
import kotlinx.coroutines.launch

class PantryFragment : Fragment() {

    private var _binding: FragmentPantryBinding? = null
    private val binding get() = _binding!!

    // Firestore repository instead of Room + ViewModel
    private val pantryRepo = FirestorePantryRepository()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPantryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

//        val adapter = PantryAdapter { selectedItem ->
//            val intent = Intent(requireContext(), EditPantryItemActivity::class.java)
//            intent.putExtra("item_id", selectedItem.id)
//            intent.putExtra("item_name", selectedItem.name)
//            startActivity(intent)
//        }

        val adapter = PantryAdapter { selectedItem ->
            // selectedItem is the representative of the group
            val intent = Intent(requireContext(), PantryIndividualDetailActivity::class.java)
            intent.putExtra("group_name", selectedItem.name ?: "")
            intent.putExtra("group_brand", selectedItem.brand ?: "")
            intent.putExtra("group_category", selectedItem.category ?: "")
            startActivity(intent)
        }

        binding.pantryList.layoutManager = LinearLayoutManager(requireContext())
        binding.pantryList.adapter = adapter

        // Collect Firestore items and update the list
        viewLifecycleOwner.lifecycleScope.launch {
            pantryRepo.items.collect { items ->
                adapter.submitList(items)
            }
        }

        binding.manualBtn.setOnClickListener {
            val intent = Intent(requireContext(), ManualEntryActivity::class.java)
            startActivity(intent)
        }

        binding.scanBtn.setOnClickListener {
            val intent = Intent(requireContext(), ReceiptScanActivity::class.java)
            startActivity(intent)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
