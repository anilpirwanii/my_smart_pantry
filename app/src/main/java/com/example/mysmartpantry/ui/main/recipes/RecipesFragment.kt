package com.example.mysmartpantry.ui.main.recipes

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmartpantry.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class RecipesFragment : Fragment(R.layout.fragment_recipes) {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: RecipesAdapter
    private lateinit var progressBar: ProgressBar
    private lateinit var btnGenerate: Button

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        recyclerView = view.findViewById(R.id.rvRecipes)
        progressBar = view.findViewById(R.id.progressBar)
        btnGenerate = view.findViewById(R.id.btnGenerateRecipes)

        adapter = RecipesAdapter()
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        btnGenerate.setOnClickListener {
            fetchGeminiRecipes()
        }
    }

    private fun fetchGeminiRecipes() {
        progressBar.visibility = View.VISIBLE

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val ingredients = listOf("eggs", "milk", "flour")

                val prompt = """
                    You are a professional chef. Using ${ingredients.joinToString(", ")}, suggest 3 short recipes. 
                    Each recipe must have:
                    1. A clear name
                    2. Ingredients with quantities (grams or mL)
                    3. A concise cooking instruction (2–3 steps only)
                    
                    Format exactly as:
                    Recipe Name: Pancakes
                    Ingredients:
                    - Flour: 200 g
                    - Milk: 250 mL
                    - Eggs: 2
                    Instructions:
                    1. Mix ingredients.
                    2. Cook on pan until golden.
                """.trimIndent()

                val apiKey = "AIzaSyDfSunoK4zxmJEcSYwEntG9tO4dtqxnPf8"
                val apiUrl =
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"

                val conn = URL(apiUrl).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true

                val body = """
                    {
                      "contents": [
                        {"parts": [{"text": "$prompt"}]}
                      ]
                    }
                """.trimIndent()

                conn.outputStream.write(body.toByteArray())

                val responseCode = conn.responseCode
                val response = if (responseCode in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else {
                    conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "Error $responseCode"
                }

                println("🥘 Gemini Response: $response")

                val recipes = parseGeminiResponse(response)

                withContext(Dispatchers.Main) {
                    adapter.submitList(recipes)
                    progressBar.visibility = View.GONE
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    adapter.submitList(listOf(RecipeItem("⚠️ Error", "", e.message ?: "Unknown error")))
                    progressBar.visibility = View.GONE
                }
            }
        }
    }

    private fun parseGeminiResponse(response: String): List<RecipeItem> {
        return try {
            val json = JSONObject(response)

            if (json.has("error")) {
                val message = json.getJSONObject("error").getString("message")
                return listOf(RecipeItem("API Error", "", message))
            }

            val text = json.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            val recipes = text.split("Recipe Name:").filter { it.isNotBlank() }

            recipes.map {
                val lines = it.trim().lines()
                val name = lines.firstOrNull()?.trim() ?: "Unnamed Recipe"
                val ingredients = lines.dropWhile { !it.startsWith("Ingredients", true) }
                    .takeWhile { !it.startsWith("Instructions", true) }
                    .joinToString("\n")
                val instructions = lines.dropWhile { !it.startsWith("Instructions", true) }
                    .joinToString("\n")
                RecipeItem(name, ingredients, instructions)
            }

        } catch (e: Exception) {
            e.printStackTrace()
            listOf(RecipeItem("Could not parse Gemini response", "", response.take(500)))
        }
    }
}
