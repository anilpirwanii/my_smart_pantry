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

    // Firestore repository
    private val pantryRepo = FirestorePantryRepository()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // bind correct xml with the fragment
        _binding = FragmentPantryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Adapter to view the list in the fragment
        val adapter = PantryAdapter { selectedItem ->
            // If a row selected open PantryIndividualDetailActivity using intent put extra info required by the other activity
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
                // This will trigger the custom submitList() in PantryAdapter,
                // which groups and aggregates the counts.
                adapter.submitList(items)
            }
        }

        // If Manual Button selected start ManualEntryActivity via intent
        binding.manualBtn.setOnClickListener {
            val intent = Intent(requireContext(), ManualEntryActivity::class.java)
            startActivity(intent)
        }

        // If Receipt scan Button selected start ReceiptScanActivity via intent
        binding.scanBtn.setOnClickListener {
            val intent = Intent(requireContext(), ReceiptScanActivity::class.java)
            startActivity(intent)
        }
    }

    // when the Fragment’s view is destroyed, clear the binding so it doesn’t leak the view.
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
