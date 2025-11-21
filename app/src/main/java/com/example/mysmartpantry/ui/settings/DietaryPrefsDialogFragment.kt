package com.example.mysmartpantry.ui.settings

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import com.google.android.material.checkbox.MaterialCheckBox
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.example.mysmartpantry.R
import com.example.mysmartpantry.data.remote.FirestoreSettingsRepository
import com.example.mysmartpantry.data.remote.FirestoreUserRepository
import com.example.mysmartpantry.domain.DietaryPrefs
import kotlinx.coroutines.launch

class DietaryPrefsDialogFragment : DialogFragment() {

    // Use activityViewModels to share the same ViewModel instance
    private val vm by activityViewModels<SettingsViewModel> {
        SettingsVmFactory(FirestoreUserRepository(), FirestoreSettingsRepository())
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_dietary_prefs, null, false)

        // bind checkboxes - use MaterialCheckBox to match layout
        val vegetarian = view.findViewById<MaterialCheckBox>(R.id.chkVegetarian)
        val vegan = view.findViewById<MaterialCheckBox>(R.id.chkVegan)
        val gluten = view.findViewById<MaterialCheckBox>(R.id.chkGlutenFree)
        val nuts = view.findViewById<MaterialCheckBox>(R.id.chkNutAllergy)
        val halal = view.findViewById<MaterialCheckBox>(R.id.chkHalal)
        val kosher = view.findViewById<MaterialCheckBox>(R.id.chkKosher)
        val lowCarb = view.findViewById<MaterialCheckBox>(R.id.chkLowCarb)

        // Get current dietary preferences from ViewModel
        val currentProfile = vm.profile.value
        val currentDietary = currentProfile.dietary
        
        android.util.Log.d("DietaryPrefsDialog", "Loading dietary prefs: vegetarian=${currentDietary.vegetarian}, vegan=${currentDietary.vegan}, glutenFree=${currentDietary.glutenFree}, nutAllergy=${currentDietary.nutAllergy}, halal=${currentDietary.halal}, kosher=${currentDietary.kosher}, lowCarb=${currentDietary.lowCarb}")
        
        // Set checked states immediately
        vegetarian.isChecked = currentDietary.vegetarian
        vegan.isChecked = currentDietary.vegan
        gluten.isChecked = currentDietary.glutenFree
        nuts.isChecked = currentDietary.nutAllergy
        halal.isChecked = currentDietary.halal
        kosher.isChecked = currentDietary.kosher
        lowCarb.isChecked = currentDietary.lowCarb
        
        android.util.Log.d("DietaryPrefsDialog", "Checkbox states set - vegetarian=${vegetarian.isChecked}, vegan=${vegan.isChecked}, gluten=${gluten.isChecked}, nuts=${nuts.isChecked}, halal=${halal.isChecked}, kosher=${kosher.isChecked}, lowCarb=${lowCarb.isChecked}")

        return AlertDialog.Builder(requireContext())
            .setTitle("Dietary Preferences")
            .setView(view)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val newDiet = DietaryPrefs(
                    vegetarian = vegetarian.isChecked,
                    vegan = vegan.isChecked,
                    glutenFree = gluten.isChecked,
                    nutAllergy = nuts.isChecked,
                    halal = halal.isChecked,
                    kosher = kosher.isChecked,
                    lowCarb = lowCarb.isChecked
                )
                android.util.Log.d("DietaryPrefsDialog", "Saving dietary prefs: $newDiet")
                // update the profile with new dietary prefs
                val current = vm.profile.value
                lifecycleScope.launch {
                    vm.saveProfile(current.copy(dietary = newDiet))
                }
            }
            .create()
    }

    companion object {
        const val TAG = "DietaryPrefsDialog"
        fun newInstance() = DietaryPrefsDialogFragment()
    }
}
