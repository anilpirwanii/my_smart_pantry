package com.example.mysmartpantry.ui.main.recipes

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
//import com.example.mysmartpantry.BuildConfig
import com.example.mysmartpantry.R
//import com.example.mysmartpantry.data.remote.FirestoreSettingsRepository
//import com.example.mysmartpantry.data.remote.FirestoreUserRepository
//import com.example.mysmartpantry.database.PantryDatabase
//import com.example.mysmartpantry.database.PantryItem
//import com.example.mysmartpantry.domain.DietaryPrefs
//import com.example.mysmartpantry.ui.settings.SettingsViewModel
//import com.example.mysmartpantry.ui.settings.SettingsVmFactory
//import kotlinx.coroutines.CoroutineScope
//import kotlinx.coroutines.Dispatchers
//import kotlinx.coroutines.launch
//import kotlinx.coroutines.withContext
//import org.json.JSONObject
//import java.net.HttpURLConnection
//import java.net.URL
//import androidx.appcompat.app.AlertDialog
//
//
//
class RecipesFragment : Fragment(R.layout.fragment_recipes) {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: RecipesAdapter
    private lateinit var progressBar: ProgressBar
    private lateinit var btnGenerate: Button
    private lateinit var btnSelectIngredients: Button

//
//    // 🚀 Pull LIVE dietary preferences from Firestore (same ViewModel used in Settings)
//    private val settingsVm by activityViewModels<SettingsViewModel> {
//        SettingsVmFactory(FirestoreUserRepository(), FirestoreSettingsRepository())
//    }
//
//    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
//        recyclerView = view.findViewById(R.id.rvRecipes)
//        progressBar = view.findViewById(R.id.progressBar)
//        btnGenerate = view.findViewById(R.id.btnGenerateRecipes)
//
//        // NEW: find the select ingredients button
//        btnSelectIngredients = view.findViewById(R.id.btnSelectIngredients)
//
//        adapter = RecipesAdapter()
//        recyclerView.layoutManager = LinearLayoutManager(requireContext())
//        recyclerView.adapter = adapter
//
//        btnSelectIngredients.setOnClickListener {
//            CoroutineScope(Dispatchers.IO).launch {
//                val db = PantryDatabase.getInstance(requireContext())
//                val allPantryItems = db.pantryDao.getAllPantryItemsOnce()
//
//                withContext(Dispatchers.Main) {
//                    showIngredientSelector(allPantryItems)
//                }
//            }
//        }
//
//        btnGenerate.setOnClickListener {
//            fetchGeminiRecipes()
//        }
//    }
//
//
//    private fun fetchGeminiRecipes(selectedItems: List<PantryItem>? = null) {
//        progressBar.visibility = View.VISIBLE
//        btnGenerate.isEnabled = false
//
//        CoroutineScope(Dispatchers.IO).launch {
//            try {
//                // 1) Read pantry items from Room
//                val db = PantryDatabase.getInstance(requireContext())
//                val pantryItems = selectedItems ?: db.pantryDao.getAllPantryItemsOnce()
//
//                // 2) Read dietary preferences from Firestore (via SettingsViewModel)
//                val prefs: DietaryPrefs = settingsVm.profile.value.dietary
//
//                // 3) Build prompt including pantry & dietary rules
//                val prompt = buildPantryPrompt(pantryItems, prefs)
//                val safePrompt = prompt.replace("\"", "\\\"")
//
//                // 4) Call Gemini API
//                val apiKey = BuildConfig.GEMINI_API_KEY
//                val apiUrl =
//                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
//
//                val conn = URL(apiUrl).openConnection() as HttpURLConnection
//                conn.requestMethod = "POST"
//                conn.setRequestProperty("Content-Type", "application/json")
//                conn.doOutput = true
//
//                val body = """
//                {
//                  "contents": [
//                    { "parts": [ { "text": "$safePrompt" } ] }
//                  ]
//                }
//                """.trimIndent()
//
//                conn.outputStream.use { it.write(body.toByteArray()) }
//
//                val responseCode = conn.responseCode
//                val response = if (responseCode in 200..299) {
//                    conn.inputStream.bufferedReader().use { it.readText() }
//                } else {
//                    conn.errorStream?.bufferedReader()?.use { it.readText() }
//                        ?: "Error $responseCode"
//                }
//
//                // 5) Parse and show recipes
//                val recipes = parseGeminiResponse(response)
//
//                withContext(Dispatchers.Main) {
//                    adapter.submitList(recipes)
//                    progressBar.visibility = View.GONE
//                    btnGenerate.isEnabled = true
//                }
//            } catch (e: Exception) {
//                e.printStackTrace()
//                withContext(Dispatchers.Main) {
//                    adapter.submitList(
//                        listOf(
//                            RecipeItem(
//                                "⚠️ Error",
//                                "",
//                                e.message ?: "Unknown error"
//                            )
//                        )
//                    )
//                    progressBar.visibility = View.GONE
//                    btnGenerate.isEnabled = true
//                }
//            }
//        }
//    }
//
//    /**
//     * Build AI prompt using pantry + dietary preferences.
//     */
//    private fun buildPantryPrompt(
//        items: List<PantryItem>,
//        prefs: DietaryPrefs
//    ): String {
//
//        val activePrefs = buildList {
//            if (prefs.vegetarian) add("vegetarian")
//            if (prefs.vegan) add("vegan")
//            if (prefs.glutenFree) add("gluten-free")
//            if (prefs.nutAllergy) add("nut-free (strictly no nuts)")
//            if (prefs.halal) add("halal")
//            if (prefs.kosher) add("kosher")
//            if (prefs.lowCarb) add("low-carb")
//        }
//
//        val prefsText = if (activePrefs.isEmpty())
//            "The user has no dietary restrictions."
//        else
//            "The user follows these dietary restrictions: " +
//                    activePrefs.joinToString(", ") +
//                    ". You must not violate any of these."
//
//        val inventoryList = if (items.isEmpty()) {
//            "The pantry is empty."
//        } else {
//            items.joinToString("\n") { item ->
//                "- ${item.name} | qty: ${item.quantity} | category: ${item.category} | brand: ${item.brand} | notes: ${item.notes}"
//            }
//        }
//
//        // Build list of pantry ingredient names for Gemini to compare
//        val namesOnly = items.joinToString(",") { it.name.lowercase() }
//
//        return """
//        You are a professional chef.
//
//        $prefsText
//
//        The user's current pantry:
//        $inventoryList
//
//        Generate a total of **5 recipes**:
//
//        1. **FIRST 3 recipes** must use ONLY pantry ingredients (assuming basic ingredients like salt, pepper,.. we have), doesn't have to include every items in pantry
//        2. **LAST 2 recipes** may include **1–2 additional ingredients NOT found in the pantry**.
//           - For every ingredient not in the pantry, append **"(need to buy)"** to that line.
//
//        Pantry ingredient names for reference:
//        [$namesOnly]
//
//        When suggesting recipes with missing items:
//        - Use ONLY 1–2 new ingredients max
//        - Mark them clearly as: "<ingredient>: <amount> (need to buy)"
//        - All other ingredients MUST come from the pantry list above
//
//        All recipes must still follow dietary restrictions.
//
//        Return results in this exact format (do NOT include extra text):
//
//        Recipe Name: <name>
//        Ingredients:
//        - <ingredient>: <amount>
//        - <ingredient>: <amount>
//        Instructions:
//        1. step one
//        2. step two
//        3. step three
//
//        Make sure the last two recipes include "(need to buy)" in the ingredient list
//        for NEW ingredients only.
//    """.trimIndent()
//    }
//
//    private fun parseGeminiResponse(response: String): List<RecipeItem> {
//        return try {
//            val json = JSONObject(response)
//
//            if (json.has("error")) {
//                val message = json.getJSONObject("error").getString("message")
//                return listOf(RecipeItem("API Error", "", message))
//            }
//
//            val text = json.getJSONArray("candidates")
//                .getJSONObject(0)
//                .getJSONObject("content")
//                .getJSONArray("parts")
//                .getJSONObject(0)
//                .getString("text")
//
//            val recipes = text.split("Recipe Name:").filter { it.isNotBlank() }
//
//            recipes.map {
//                val lines = it.trim().lines()
//                val name = lines.firstOrNull()?.trim() ?: "Unnamed Recipe"
//
//                val ingredients = lines
//                    .dropWhile { line -> !line.startsWith("Ingredients", ignoreCase = true) }
//                    .takeWhile { line ->
//                        !line.startsWith("Instructions", ignoreCase = true)
//                    }
//                    .joinToString("\n")
//
//                val instructions = lines
//                    .dropWhile { line -> !line.startsWith("Instructions", ignoreCase = true) }
//                    .joinToString("\n")
//
//                RecipeItem(name, ingredients, instructions)
//            }
//        } catch (e: Exception) {
//            e.printStackTrace()
//            listOf(
//                RecipeItem(
//                    "Could not parse Gemini response",
//                    "",
//                    response.take(500)
//                )
//            )
//        }
//    }
//    private fun showIngredientSelector(allItems: List<PantryItem>) {
//        val ingredientNames = allItems.map { it.name }.toTypedArray()
//        val selected = BooleanArray(allItems.size) { false }
//
//        AlertDialog.Builder(requireContext())
//            .setTitle("Choose Ingredients")
//            .setMultiChoiceItems(ingredientNames, selected) { _, index: Int, isChecked: Boolean ->
//                selected[index] = isChecked
//            }
//            .setPositiveButton("Confirm") { _, _ ->
//                val chosen = allItems.filterIndexed { index, _ -> selected[index] }
//                fetchGeminiRecipes(chosen)
//            }
//            .setNegativeButton("Cancel", null)
//            .show()
//    }
}
