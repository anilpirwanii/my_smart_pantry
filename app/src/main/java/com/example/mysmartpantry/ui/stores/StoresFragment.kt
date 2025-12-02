package com.example.mysmartpantry.ui.stores

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.mysmartpantry.R
import com.example.mysmartpantry.databinding.FragmentStoresBinding
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.widget.Autocomplete
import com.google.android.libraries.places.widget.model.AutocompleteActivityMode
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class StoresFragment : Fragment(), OnMapReadyCallback, GoogleMap.OnMarkerClickListener {

    private var _binding: FragmentStoresBinding? = null
    private val binding get() = _binding!!

    private lateinit var map: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val stores = mutableListOf<SavedStore>()
    private var currentSearchMarker: Marker? = null
    
    // Firebase instances
    private val firebaseAuth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    
    // Constants
    private companion object {
        const val TAG = "StoresFragment"
        const val MAX_RECENT_STORES: Int = 10
        const val DEFAULT_ZOOM_LEVEL = 9f
        const val SELECTED_ZOOM_LEVEL = 15f
        const val DEFAULT_LAT = 37.7749
        const val DEFAULT_LNG = -122.4194
    }
    
    private data class SavedStore(
        val name: String,
        val address: String,
        val latitude: Double,
        val longitude: Double
    )

    private val autocompleteLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val place = Autocomplete.getPlaceFromIntent(result.data ?: return@registerForActivityResult)
            addStoreFromPlace(place)
        }
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            enableMyLocation()
        } else {
            Toast.makeText(requireContext(), "Location permission is required to show your location", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStoresBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initializePlacesAPI()
        setupMapFragment()
        setupClickListeners()
        loadSavedStores()
    }
    
    private fun initializePlacesAPI() {
        val apiKey = getString(R.string.google_maps_key)
        if (apiKey.isEmpty() || apiKey == "YOUR_API_KEY_HERE" || apiKey.contains("Replace")) {
            Log.e(TAG, "Google Maps API key is missing or not set!")
            Toast.makeText(requireContext(), 
                "Google Maps API key is not properly configured. Please check strings.xml and ensure:\n" +
                "1. Maps SDK for Android is enabled in Google Cloud Console\n" +
                "2. API key restrictions match your app's package name and SHA-1", 
                Toast.LENGTH_LONG).show()
            return
        }
        
        if (!Places.isInitialized()) {
            Places.initialize(requireContext(), apiKey)
            Log.d(TAG, "Places API initialized")
        }
    }
    
    private fun setupMapFragment() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireContext())
        
        val mapFragment = childFragmentManager.findFragmentById(R.id.map) as? SupportMapFragment
        if (mapFragment == null) {
            Log.e(TAG, "Map fragment not found!")
            Toast.makeText(requireContext(), "Map fragment not found. Please check your layout.", Toast.LENGTH_LONG).show()
            return
        }
        
        mapFragment.getMapAsync(this)
    }
    
    private fun setupClickListeners() {
        binding.fabMyLocation.setOnClickListener {
            if (checkLocationPermission()) {
                moveToMyLocation()
            } else {
                requestLocationPermission()
            }
        }

        binding.btnSearch.setOnClickListener {
            openPlacesSearch()
        }

        binding.fabSavedStores.setOnClickListener {
            showRecentlyViewedDialog()
        }

        binding.etSearch.setOnClickListener {
            openPlacesSearch()
        }
    }
    
    private fun openPlacesSearch() {
        val fields = listOf(Place.Field.ID, Place.Field.NAME, Place.Field.ADDRESS, Place.Field.LAT_LNG)
        val intent = Autocomplete.IntentBuilder(AutocompleteActivityMode.OVERLAY, fields)
            .build(requireContext())
        autocompleteLauncher.launch(intent)
    }
    
    private fun addStoreFromPlace(place: Place) {
        val latLng = place.latLng ?: run {
            Toast.makeText(requireContext(), "Location not available", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                val store = SavedStore(
                    name = place.name ?: "Unknown Place",
                    address = place.address ?: "",
                    latitude = latLng.latitude,
                    longitude = latLng.longitude
                )
                
                saveStoreToFirebase(store)
                cleanupOldStores()
                
                binding.etSearch.setText(store.name)
                showMarkerAtLocation(store.latitude, store.longitude, store.name, store.address)
                loadSavedStores()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save store", e)
                Toast.makeText(requireContext(), "Failed to save store: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private suspend fun saveStoreToFirebase(store: SavedStore) {
        val uid = firebaseAuth.currentUser?.uid ?: return
        val savedStoresRef = firestore.collection("users")
            .document(uid)
            .collection("savedStores")
        
        val timestamp = System.currentTimeMillis()
        
        // Check if this exact store already exists
        val existingStore = savedStoresRef
            .whereEqualTo("name", store.name)
            .whereEqualTo("latitude", store.latitude)
            .whereEqualTo("longitude", store.longitude)
            .limit(1)
            .get()
            .await()
        
        if (existingStore.isEmpty) {
            // Store doesn't exist, create new with unique ID
            val docId = "${store.name}_${timestamp}"
            savedStoresRef.document(docId).set(mapOf(
                "name" to store.name,
                "address" to store.address,
                "latitude" to store.latitude,
                "longitude" to store.longitude,
                "timestamp" to timestamp
            )).await()
            Log.d(TAG, "Saved new store: ${store.name}")
        } else {
            // Store already exists, update its timestamp
            existingStore.documents.first().reference.update("timestamp", timestamp).await()
            Log.d(TAG, "Updated existing store timestamp: ${store.name}")
        }
    }
    
    private suspend fun cleanupOldStores() {
        val uid = firebaseAuth.currentUser?.uid ?: return
        val savedStoresRef = firestore.collection("users")
            .document(uid)
            .collection("savedStores")
        
        val allStores = savedStoresRef.get().await()
        
        if (allStores.documents.size > MAX_RECENT_STORES) {
            val sortedStores = allStores.documents
                .sortedByDescending { (it.data?.get("timestamp") as? Number)?.toLong() ?: 0L }
            
            val toDelete = sortedStores.drop(MAX_RECENT_STORES)
            toDelete.forEach { doc ->
                doc.reference.delete().await()
            }
            Log.d(TAG, "Deleted ${toDelete.size} old stores")
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        Log.d(TAG, "Map is ready!")
        map = googleMap
        
        try {
            configureMap()
            setDefaultLocation()
            
            if (checkLocationPermission()) {
                enableMyLocation()
            }
            
            loadSavedStores()
            Log.d(TAG, "Map configured successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error configuring map", e)
            Toast.makeText(requireContext(), 
                "Error configuring map. Please check:\n" +
                "1. Maps SDK for Android is enabled in Google Cloud Console\n" +
                "2. API key restrictions match your app\n" +
                "3. Billing is enabled for your project", 
                Toast.LENGTH_LONG).show()
        }
    }
    
    private fun configureMap() {
        map.mapType = GoogleMap.MAP_TYPE_NORMAL
        map.uiSettings.isZoomControlsEnabled = true
        map.uiSettings.isMyLocationButtonEnabled = false
        map.setOnMarkerClickListener(this)
        map.clear()
        currentSearchMarker = null
        
        map.setOnMapLoadedCallback {
            Log.d(TAG, "Map tiles loaded successfully!")
        }
    }
    
    private fun setDefaultLocation() {
        val defaultLocation = LatLng(DEFAULT_LAT, DEFAULT_LNG)
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultLocation, DEFAULT_ZOOM_LEVEL))
    }

    private fun loadSavedStores() {
        lifecycleScope.launch {
            try {
                val uid = firebaseAuth.currentUser?.uid ?: return@launch
                val savedStoresRef = firestore.collection("users")
                    .document(uid)
                    .collection("savedStores")
                
                val snapshot = try {
                    savedStoresRef
                        .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                        .limit(MAX_RECENT_STORES.toLong())
                        .get()
                        .await()
                } catch (e: Exception) {
                    // If index is missing, get all and sort in memory
                    Log.w(TAG, "Index missing, loading all and sorting: ${e.message}")
                    savedStoresRef.get().await()
                }
                
                stores.clear()
                val storesList = mutableListOf<Pair<SavedStore, Long>>()
                
                snapshot.documents.forEach { doc ->
                    val data = doc.data ?: return@forEach
                    val timestamp = (data["timestamp"] as? Number)?.toLong() ?: 0L
                    val store = SavedStore(
                        name = data["name"] as? String ?: doc.id,
                        address = data["address"] as? String ?: "",
                        latitude = (data["latitude"] as? Number)?.toDouble() ?: 0.0,
                        longitude = (data["longitude"] as? Number)?.toDouble() ?: 0.0
                    )
                    
                    if (store.latitude != 0.0 && store.longitude != 0.0) {
                        storesList.add(Pair(store, timestamp))
                    }
                }
                
                stores.addAll(
                    storesList
                        .sortedByDescending { it.second }
                        .take(MAX_RECENT_STORES)
                        .map { it.first }
                )
                
                Log.d(TAG, "Loaded ${stores.size} stores from Firebase")
            } catch (e: Exception) {
                Log.e(TAG, "Error loading stores", e)
                Toast.makeText(requireContext(), "Error loading stores: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showMarkerAtLocation(lat: Double, lng: Double, title: String, snippet: String) {
        if (!::map.isInitialized) return
        
        currentSearchMarker?.remove()
        currentSearchMarker = null
        
        val position = LatLng(lat, lng)
        currentSearchMarker = map.addMarker(
            MarkerOptions()
                .position(position)
                .title(title)
                .snippet(snippet)
        )
        
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(position, SELECTED_ZOOM_LEVEL))
    }

    private fun checkLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestLocationPermission() {
        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    private fun enableMyLocation() {
        if (checkLocationPermission()) {
            try {
                map.isMyLocationEnabled = true
            } catch (e: SecurityException) {
                // Permission was granted but something went wrong
            }
        }
    }

    private fun moveToMyLocation() {
        if (checkLocationPermission()) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                location?.let {
                    val myLocation = LatLng(it.latitude, it.longitude)
                    map.animateCamera(CameraUpdateFactory.newLatLngZoom(myLocation, SELECTED_ZOOM_LEVEL))
                } ?: run {
                    Toast.makeText(requireContext(), "Unable to get your location", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onMarkerClick(marker: Marker): Boolean {
        // If it's the current marker, just show info
        if (marker == currentSearchMarker) {
            marker.showInfoWindow()
            return true
        }
        
        return true
    }

    private fun showRecentlyViewedDialog() {
        if (stores.isEmpty()) {
            Toast.makeText(requireContext(), "No recently viewed stores", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Stores are already sorted by timestamp (newest first) from loadSavedStores
        val items = stores.map { "${it.name}\n${it.address}" }.toTypedArray()
        
        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Recently Viewed (${stores.size})")
            .setItems(items) { _, which ->
                val store = stores[which]
                // Show only this one marker
                showMarkerAtLocation(store.latitude, store.longitude, store.name, store.address)
            }
            .setNegativeButton("Close", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}