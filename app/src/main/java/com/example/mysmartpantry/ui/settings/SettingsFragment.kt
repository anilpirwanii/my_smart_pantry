package com.example.mysmartpantry.ui.settings

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.core.graphics.drawable.DrawableCompat
import androidx.preference.EditTextPreference
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import com.example.mysmartpantry.R
import com.example.mysmartpantry.data.remote.FirestoreSettingsRepository
import com.example.mysmartpantry.data.remote.FirestoreUserRepository
import com.example.mysmartpantry.utils.NotificationHelper
import com.example.mysmartpantry.utils.ThemeUtils
import com.example.mysmartpantry.utils.dp
import kotlinx.coroutines.launch

class SettingsFragment : PreferenceFragmentCompat() {

    // Use activityViewModels to share ViewModel with dialog fragment
    private val vm by activityViewModels<SettingsViewModel> {
        SettingsVmFactory(FirestoreUserRepository(), FirestoreSettingsRepository())
    }
    
    // Helper function to update notification preference summary
    private fun updateNotificationSummary(preference: SwitchPreferenceCompat, isEnabled: Boolean) {
        preference.summary = if (isEnabled) "Notifications are enabled" else "Notifications are disabled"
    }
    
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.prefs_settings, rootKey)
        
        // Customize preference appearance
        customizePreferences()

        findPreference<Preference>("open_profile")?.setOnPreferenceClickListener {
            startActivity(Intent(requireContext(), ProfileActivity::class.java))
            true
        }

        findPreference<Preference>("edit_dietary")?.setOnPreferenceClickListener {
            DietaryPrefsDialogFragment.newInstance()
                .show(parentFragmentManager, DietaryPrefsDialogFragment.TAG)
            true
        }

        findPreference<ListPreference>("units")?.setOnPreferenceChangeListener { _, v ->
            vm.setUnits(v as String); true
        }
        findPreference<ListPreference>("theme")?.setOnPreferenceChangeListener { _, v ->
            vm.setTheme(v as String)
            ThemeUtils.apply(v, requireContext())
            true
        }
        findPreference<ListPreference>("sort_default")?.setOnPreferenceChangeListener { _, v ->
            vm.setSort(v as String); true
        }
        findPreference<SwitchPreferenceCompat>("notifications_enabled")?.apply {
            setOnPreferenceChangeListener { _, newValue ->
                val isEnabled = newValue as Boolean
                // Update summary text immediately
                updateNotificationSummary(this, isEnabled)
                // Save to Firebase
                vm.setNotif(isEnabled)
                // Update notification channel status
                NotificationHelper.updateNotificationStatus(requireContext(), isEnabled)
                true
            }
        }
        
        findPreference<EditTextPreference>("warn_days_before_expiry")
            ?.setOnPreferenceChangeListener { _, v ->
                try {
                    val days = (v as String).toInt()
                    if (days > 0) {
                        vm.setWarnDays(days)
                        true
                    } else {
                        false
                    }
                } catch (e: NumberFormatException) {
                    false
                }
            }
        
        findPreference<EditTextPreference>("low_stock_threshold")
            ?.setOnPreferenceChangeListener { _, v ->
                try {
                    val threshold = (v as String).toInt()
                    if (threshold >= 0) {
                        vm.setLowStock(threshold)
                        true
                    } else {
                        false
                    }
                } catch (e: NumberFormatException) {
                    false
                }
            }
        
        findPreference<Preference>("app_version")?.apply {
            isSelectable = false
            summary = "My Smart Pantry v1.0"
        }
    }
    
    private fun customizePreferences() {
        // Tint all preference icons with primary color
        val primaryColor = requireContext().getColor(R.color.sp_primary)
        listOf(
            findPreference<Preference>("open_profile"),
            findPreference<Preference>("edit_dietary"),
            findPreference<ListPreference>("units"),
            findPreference<ListPreference>("theme"),
            findPreference<ListPreference>("sort_default"),
            findPreference<EditTextPreference>("warn_days_before_expiry"),
            findPreference<EditTextPreference>("low_stock_threshold"),
            findPreference<SwitchPreferenceCompat>("notifications_enabled"),
            findPreference<Preference>("app_version")
        ).forEach { preference ->
            preference?.icon?.let { icon ->
                val wrappedIcon = DrawableCompat.wrap(icon.mutate())
                DrawableCompat.setTint(wrappedIcon, primaryColor)
                preference.icon = wrappedIcon
            }
        }
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Enhanced styling for the settings list
        listView?.apply {
            setBackgroundResource(R.drawable.bg_gradient_teal_orange)
            setPadding(0, 16.dp, 0, 24.dp)
            clipToPadding = false
            // Remove dividers since we're using custom card layouts
            setDivider(null)
            setDividerHeight(0)
            // Add spacing between preference items
            setPaddingRelative(16.dp, 16.dp, 16.dp, 24.dp)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.prefs.collect { p ->
                        findPreference<ListPreference>("units")?.value = p.units
                        findPreference<ListPreference>("theme")?.value = p.theme
                        findPreference<ListPreference>("sort_default")?.value = p.sortDefault
                        // Update notification preference from Firestore
                        findPreference<SwitchPreferenceCompat>("notifications_enabled")?.apply {
                            if (isChecked != p.notificationsEnabled) {
                                isChecked = p.notificationsEnabled
                            }
                            // Update summary text based on current state
                            updateNotificationSummary(this, p.notificationsEnabled)
                        }
                        findPreference<EditTextPreference>("warn_days_before_expiry")?.text =
                            p.warnDaysBeforeExpiry.toString()
                        findPreference<EditTextPreference>("warn_days_before_expiry")?.summary =
                            "Days before expiry to show warning (current: ${p.warnDaysBeforeExpiry})"
                        findPreference<EditTextPreference>("low_stock_threshold")?.text =
                            p.lowStockThreshold.toString()
                        findPreference<EditTextPreference>("low_stock_threshold")?.summary =
                            "Minimum quantity before low stock warning (current: ${p.lowStockThreshold})"

                        ThemeUtils.apply(p.theme)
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
