package com.example.mysmartpantry.ui.main.pantry

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mysmartpantry.EditPantryItemActivity
import com.example.mysmartpantry.ManualEntryActivity
import com.example.mysmartpantry.PantryApplication
import com.example.mysmartpantry.R
import com.example.mysmartpantry.databinding.FragmentPantryBinding
import com.example.mysmartpantry.viewmodel.PantryViewModel
import com.example.mysmartpantry.viewmodel.PantryViewModelFactory

class PantryFragment : Fragment() {

    private var _binding: FragmentPantryBinding? = null
    private val binding get() = _binding!!

    private val pantryViewModel: PantryViewModel by viewModels {
        PantryViewModelFactory((requireActivity().application as PantryApplication).repository)
    }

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

        val adapter = PantryAdapter { selectedItem ->
            val intent = Intent(requireContext(), EditPantryItemActivity::class.java)
            intent.putExtra("item_id", selectedItem.id)
            intent.putExtra("item_name", selectedItem.name)
            startActivity(intent)
        }

        binding.pantryList.layoutManager = LinearLayoutManager(context)
        binding.pantryList.adapter = adapter

        pantryViewModel.allPantryItems.observe(viewLifecycleOwner) { items ->
            adapter.submitList(items)
        }

        binding.manualBtn.setOnClickListener {
            val intent = Intent(requireContext(), ManualEntryActivity::class.java)
            startActivity(intent)
        }

        binding.scanBtn.setOnClickListener {
            Toast.makeText(context, "Scanner coming soon!", Toast.LENGTH_SHORT).show()
        }

        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.pantry_menu, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_sync -> {
                        pantryViewModel.uploadData()
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)

        pantryViewModel.syncStatus.observe(viewLifecycleOwner) { status ->
            Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}