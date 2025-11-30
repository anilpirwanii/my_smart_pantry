package com.example.mysmartpantry.ui.main.recipes

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.BuildConfig
import com.example.mysmartpantry.R
import com.example.mysmartpantry.data.remote.FirestoreSettingsRepository
import com.example.mysmartpantry.data.remote.FirestoreUserRepository
import com.example.mysmartpantry.database.PantryDatabase
import com.example.mysmartpantry.database.PantryItem
import com.example.mysmartpantry.domain.DietaryPrefs
import com.example.mysmartpantry.domain.SavedRecipe
import com.example.mysmartpantry.ui.settings.SettingsViewModel
import com.example.mysmartpantry.ui.settings.SettingsVmFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class RecipesFragment : Fragment(R.layout.fragment_recipes) {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: RecipesAdapter
    private lateinit var progressBar: ProgressBar
    private lateinit var btnGenerate: Button
    private lateinit var btnSelectIngredients: Button
    private lateinit var btnViewSaved: Button

    // 1. Settings ViewModel (For Dietary Preferences)
    private val settingsVm by activityViewModels<SettingsViewModel> {
        SettingsVmFactory(FirestoreUserRepository(), FirestoreSettingsRepository())
    }

    // 2. Recipes ViewModel (For Saving to Firestore)
    private val recipesViewModel by activityViewModels<RecipesViewModel>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize UI Elements
        recyclerView = view.findViewById(R.id.rvRecipes)
        progressBar = view.findViewById(R.id.progressBar)
        btnGenerate = view.findViewById(R.id.btnGenerateRecipes)
        btnSelectIngredients = view.findViewById(R.id.btnSelectIngredients)

        // Make sure you added this ID to your XML, or comment this line out for now
        btnViewSaved = view.findViewById(R.id.btnViewSaved)

        // Initialize Adapter
        // isSavedList = false because we are in "Generation Mode" (Show Save Icon)
        adapter = RecipesAdapter(isSavedList = false) { recipeToSave ->
            recipesViewModel.saveRecipe(recipeToSave)
        }

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        // --- Button Listeners ---

        // 1. Generate from All Pantry Items
        btnGenerate.setOnClickListener {
            fetchGeminiRecipes(selectedItems = null)
        }

        // 2. Select Specific Ingredients
        btnSelectIngredients.setOnClickListener {
            lifecycleScope.launch(Dispatchers.IO) {
                val db = PantryDatabase.getInstance(requireContext())
                val allPantryItems = db.pantryDao.getAllPantryItemsOnce()

                withContext(Dispatchers.Main) {
                    showIngredientSelector(allPantryItems)
                }
            }
        }

        // 3. View Saved Recipes (My Cookbook)
        btnViewSaved.setOnClickListener {
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(android.R.id.content, SavedRecipesFragment())
                .addToBackStack(null)
                .commit()
        }

        // --- ViewModel Observers ---

        // Listen for "Recipe Saved!" messages
        recipesViewModel.statusMessage.observe(viewLifecycleOwner) { message ->
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Shows a dialog to let the user pick specific ingredients.
     */
    private fun showIngredientSelector(allItems: List<PantryItem>) {
        val ingredientNames = allItems.map { it.name }.toTypedArray()
        val selected = BooleanArray(allItems.size) { false }

        AlertDialog.Builder(requireContext())
            .setTitle("Choose Ingredients")
            .setMultiChoiceItems(ingredientNames, selected) { _, index, isChecked ->
                selected[index] = isChecked
            }
            .setPositiveButton("Confirm") { _, _ ->
                val chosen = allItems.filterIndexed { index, _ -> selected[index] }
                fetchGeminiRecipes(chosen)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    /**
     * Main Logic: Calls Gemini API to generate recipes
     */
    private fun fetchGeminiRecipes(selectedItems: List<PantryItem>?) {
        progressBar.visibility = View.VISIBLE
        btnGenerate.isEnabled = false

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // 1) Get Pantry Items (Local Room DB)
                val db = PantryDatabase.getInstance(requireContext())
                val pantryItems = selectedItems ?: db.pantryDao.getAllPantryItemsOnce()

                // 2) Get Dietary Preferences (Firestore)
                // Note: We use .value safely. If null, use default empty prefs.
                val prefs: DietaryPrefs = settingsVm.profile.value?.dietary ?: DietaryPrefs()

                // 3) Build Prompt
                val prompt = buildPantryPrompt(pantryItems, prefs)
                // Escape quotes for JSON safety
                val safePrompt = JSONObject.quote(prompt).drop(1).dropLast(1)

                // 4) Network Request
                val apiKey = BuildConfig.GEMINI_API_KEY
                val apiUrl = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"

                val conn = URL(apiUrl).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.connectTimeout = 60000
                conn.readTimeout = 60000
                conn.doOutput = true

                // Construct JSON Body using JSONObject for safety
                val jsonBody = JSONObject().apply {
                    put("contents", JSONArray().put(
                        JSONObject().put("parts", JSONArray().put(
                            JSONObject().put("text", prompt)
                        ))
                    ))
                }

                conn.outputStream.use { it.write(jsonBody.toString().toByteArray()) }

                val responseCode = conn.responseCode
                val responseText = if (responseCode in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else {
                    val errorMsg = conn.errorStream?.bufferedReader()?.use { it.readText() }
                    throw java.io.IOException("Server returned $responseCode: $errorMsg")
                }

                // 5) Parse Response
                val recipes = parseGeminiResponse(responseText)

                withContext(Dispatchers.Main) {
                    if (recipes.isEmpty()) {
                        adapter.submitList(getFriendlyErrorItem("PARSING", "No recipes found."))
                    } else {
                        adapter.submitList(recipes)
                    }
                    progressBar.visibility = View.GONE
                    btnGenerate.isEnabled = true
                }

            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    val errorList = when (e) {
                        is java.net.UnknownHostException -> getFriendlyErrorItem("NO_INTERNET", e.message)
                        is java.net.SocketTimeoutException -> getFriendlyErrorItem("TIMEOUT", e.message)
                        is java.io.IOException -> getFriendlyErrorItem("API_ERROR", e.message)
                        else -> getFriendlyErrorItem("GENERIC", e.message)
                    }
                    adapter.submitList(errorList)
                    progressBar.visibility = View.GONE
                    btnGenerate.isEnabled = true
                }
            }
        }
    }

    private fun parseGeminiResponse(response: String): List<SavedRecipe> {
        return try {
            val json = JSONObject(response)

            if (json.has("error")) {
                val msg = json.getJSONObject("error").optString("message", "Unknown API Error")
                return getFriendlyErrorItem("API_ERROR", msg)
            }

            val candidates = json.optJSONArray("candidates")
            if (candidates == null || candidates.length() == 0) {
                return getFriendlyErrorItem("PARSING", "No candidates returned")
            }

            val text = candidates.getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            // 1. Split by "Recipe Name:"
            val recipesRaw = text.split("Recipe Name:")
                .filter { it.isNotBlank() }
                // 🚀 NEW FIX: Ignore chunks that don't look like recipes (removes the "Here are..." intro)
                .filter { it.contains("Ingredients", ignoreCase = true) }

            val parsedList = recipesRaw.map {
                val lines = it.trim().lines()
                val name = lines.firstOrNull()?.trim() ?: "Unnamed Recipe"

                val ingredients = lines
                    .dropWhile { line -> !line.startsWith("Ingredients", ignoreCase = true) }
                    .takeWhile { line -> !line.startsWith("Instructions", ignoreCase = true) }
                    .joinToString("\n")

                val instructions = lines
                    .dropWhile { line -> !line.startsWith("Instructions", ignoreCase = true) }
                    .joinToString("\n")

                SavedRecipe(id = "", name = name, ingredients = ingredients, instructions = instructions)
            }

            if (parsedList.isEmpty()) {
                return getFriendlyErrorItem("PARSING", "Text format invalid")
            }

            parsedList

        } catch (e: Exception) {
            e.printStackTrace()
            getFriendlyErrorItem("PARSING", e.message)
        }
    }

    /**
     * Helper to show error cards in the RecyclerView instead of crashing/Toast
     */
    private fun getFriendlyErrorItem(type: String, technicalMessage: String?): List<SavedRecipe> {
        val title: String
        val description: String

        when (type) {
            "NO_INTERNET" -> {
                title = "⚠️ No Connection"
                description = "We couldn't reach the kitchen. Please check your internet connection."
            }
            "TIMEOUT" -> {
                title = "⏱️ Chef is Busy"
                description = "The AI took too long to respond. Please try again."
            }
            "API_ERROR" -> {
                title = "⚠️ Service Unavailable"
                description = "The recipe service is having trouble."
            }
            "PARSING" -> {
                title = "🤔 Confusion"
                description = "The AI wrote the recipe in a strange format."
            }
            else -> {
                title = "⚠️ Error"
                description = "Something went wrong: ${technicalMessage ?: "Unknown"}"
            }
        }
        return listOf(SavedRecipe(id = "error", name = title, ingredients = "", instructions = description))
    }

    private fun buildPantryPrompt(items: List<PantryItem>, prefs: DietaryPrefs): String {
        val activePrefs = buildList {
            if (prefs.vegetarian) add("vegetarian")
            if (prefs.vegan) add("vegan")
            if (prefs.glutenFree) add("gluten-free")
            if (prefs.nutAllergy) add("nut-free")
            if (prefs.halal) add("halal")
            if (prefs.kosher) add("kosher")
            if (prefs.lowCarb) add("low-carb")
        }

        val prefsText = if (activePrefs.isEmpty())
            "The user has no dietary restrictions."
        else
            "The user follows these dietary restrictions: ${activePrefs.joinToString(", ")}. You must NOT violate these."

        val inventoryList = if (items.isEmpty()) {
            "The pantry is empty."
        } else {
            items.joinToString("\n") { "- ${it.name} (${it.quantity})" }
        }

        return """
            You are a professional chef.
            $prefsText

            User's Pantry:
            $inventoryList

            Generate 5 recipes:
            1. First 3 must use ONLY pantry ingredients (plus basic staples like salt/oil).
            2. Last 2 can use 1-2 extra ingredients. Mark them as "(need to buy)".

            Return ONLY this format:
            Recipe Name: <name>
            Ingredients:
            - <ingredient>
            Instructions:
            1. <step>
        """.trimIndent()
    }
}