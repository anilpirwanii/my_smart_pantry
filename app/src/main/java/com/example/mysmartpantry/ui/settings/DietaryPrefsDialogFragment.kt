package com.example.mysmartpantry.ui.settings

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.CheckBox
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import com.example.mysmartpantry.R
import com.example.mysmartpantry.data.remote.FirestoreSettingsRepository
import com.example.mysmartpantry.data.remote.FirestoreUserRepository
import com.example.mysmartpantry.domain.DietaryPrefs
import kotlinx.coroutines.runBlocking

class DietaryPrefsDialogFragment : DialogFragment() {

    // get the same VM pattern you use elsewhere (still pointing to fakes for demo)
    private val vm by viewModels<SettingsViewModel> {
        SettingsVmFactory(FirestoreUserRepository(), FirestoreSettingsRepository())
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_dietary_prefs, null, false)

        // bind
        val vegetarian = view.findViewById<CheckBox>(R.id.chkVegetarian)
        val vegan = view.findViewById<CheckBox>(R.id.chkVegan)
        val gluten = view.findViewById<CheckBox>(R.id.chkGlutenFree)
        val nuts = view.findViewById<CheckBox>(R.id.chkNutAllergy)
        val halal = view.findViewById<CheckBox>(R.id.chkHalal)
        val kosher = view.findViewById<CheckBox>(R.id.chkKosher)
        val lowCarb = view.findViewById<CheckBox>(R.id.chkLowCarb)

        // load current values (blocking just for dialog init)
        val profile = runBlocking { vm.profile.value }  // StateFlow has current value
        val d = profile.dietary
        vegetarian.isChecked = d.vegetarian
        vegan.isChecked = d.vegan
        gluten.isChecked = d.glutenFree
        nuts.isChecked = d.nutAllergy
        halal.isChecked = d.halal
        kosher.isChecked = d.kosher
        lowCarb.isChecked = d.lowCarb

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
                // update the profile with new dietary prefs
                val current = vm.profile.value
                vm.saveProfile(current.copy(dietary = newDiet))
            }
            .create()
    }

    companion object {
        const val TAG = "DietaryPrefsDialog"
        fun newInstance() = DietaryPrefsDialogFragment()
    }
}
