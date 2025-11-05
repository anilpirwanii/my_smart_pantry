package com.example.mysmartpantry.ui.settings

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import com.example.mysmartpantry.R
import com.example.mysmartpantry.data.fake.FakeSettingsRepository
import com.example.mysmartpantry.data.fake.FakeUserRepository
import com.example.mysmartpantry.utils.ThemeUtils
import com.example.mysmartpantry.utils.dp
import kotlinx.coroutines.launch

class SettingsFragment : PreferenceFragmentCompat() {

    private val vm by viewModels<SettingsViewModel> {
        SettingsVmFactory(FakeUserRepository(), FakeSettingsRepository())
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.prefs_settings, rootKey)

        // Non-view-dependent listeners are fine here
        findPreference<Preference>("open_profile")?.setOnPreferenceClickListener {
            startActivity(Intent(requireContext(), ProfileActivity::class.java)); true
        }

        findPreference<Preference>("edit_dietary")?.setOnPreferenceClickListener {
            DietaryPrefsDialogFragment.newInstance()
                .show(parentFragmentManager, DietaryPrefsDialogFragment.TAG)
            true
        }

        // Save changes -> VM (these don’t touch viewLifecycleOwner)
        findPreference<ListPreference>("units")?.setOnPreferenceChangeListener { _, v ->
            vm.setUnits(v as String); true
        }
        findPreference<ListPreference>("theme")?.setOnPreferenceChangeListener { _, v ->
            vm.setTheme(v as String); ThemeUtils.apply(v); true
        }
        findPreference<ListPreference>("sort_default")?.setOnPreferenceChangeListener { _, v ->
            vm.setSort(v as String); true
        }
        findPreference<SwitchPreferenceCompat>("notifications_enabled")?.setOnPreferenceChangeListener { _, v ->
            vm.setNotif(v as Boolean); true
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        listView.setBackgroundResource(R.drawable.bg_gradient_teal_orange)
        listView.setPadding(16.dp, 12.dp, 16.dp, 24.dp)
        listView.clipToPadding = false

        // Now it’s safe to use viewLifecycleOwner
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // existing prefs collector...
                launch {
                    vm.prefs.collect { p ->
                        findPreference<ListPreference>("units")?.value = p.units
                        findPreference<ListPreference>("theme")?.value = p.theme
                        findPreference<ListPreference>("sort_default")?.value = p.sortDefault
                        findPreference<SwitchPreferenceCompat>("notifications_enabled")?.isChecked = p.notificationsEnabled
                    }
                }

                launch {
                    vm.profile.collect { prof ->
                        val d = prof.dietary
                        val chips = buildList {
                            if (d.vegetarian) add("Vegetarian")
                            if (d.vegan) add("Vegan")
                            if (d.glutenFree) add("Gluten Free")
                            if (d.nutAllergy) add("Nut Allergy")
                            if (d.halal) add("Halal")
                            if (d.kosher) add("Kosher")
                            if (d.lowCarb) add("Low Carb")
                        }
                        val summary = if (chips.isEmpty()) "None set" else chips.joinToString(", ")
                        findPreference<Preference>("edit_dietary")?.summary = summary
                    }
                }
            }
        }
    }
}
