package com.example.mysmartpantry

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.drawerlayout.widget.DrawerLayout
import androidx.navigation.NavController
import androidx.navigation.findNavController
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.onNavDestinationSelected
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.ViewModelProvider
import com.example.mysmartpantry.data.remote.EventBootstrap
import com.example.mysmartpantry.data.remote.FirestoreSettingsRepository
import com.example.mysmartpantry.data.remote.FirestoreUserRepository
import com.example.mysmartpantry.databinding.ActivityMainBinding
import com.example.mysmartpantry.ui.settings.ProfileActivity
import com.example.mysmartpantry.ui.settings.SettingsVmFactory
import com.example.mysmartpantry.ui.settings.SettingsViewModel
import com.example.mysmartpantry.utils.ThemeUtils
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.ExistingPeriodicWorkPolicy
import java.util.concurrent.TimeUnit
import com.example.mysmartpantry.utils.ExpiryWorker

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityMainBinding
    private val TAG = "MainActivity"
    private var listenersStarted = false

    private fun scheduleExpiryCheck() {
        val expiryWorkRequest = PeriodicWorkRequestBuilder<ExpiryWorker>(
            24, TimeUnit.HOURS
        ).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "ExpiryCheckWork",
            ExistingPeriodicWorkPolicy.KEEP,
            expiryWorkRequest
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply theme before setContentView
        applyThemeFromPreferences()
        scheduleExpiryCheck()
        
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.appBarMain.toolbar)
        binding.appBarMain.toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.sp_on_primary))

        auth = Firebase.auth

        if (!listenersStarted) {
            FirebaseAuth.getInstance().currentUser?.uid?.let { uid ->
                EventBootstrap.startListeners(uid)
                listenersStarted = true
            }
        }

        // Initialize GoogleSignInClient
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        val drawerLayout: DrawerLayout = binding.drawerLayout
        val navView = binding.navView
        val navController = findNavController(R.id.nav_host_fragment_content_main)

        appBarConfiguration = AppBarConfiguration(
            setOf(R.id.nav_home, R.id.nav_gallery, R.id.nav_slideshow),
            drawerLayout
        )
        setupActionBarWithNavController(navController, appBarConfiguration)
        
        // Override automatic title updates for nav_home - let MainFragment control it
        navController.addOnDestinationChangedListener { _, destination, _ ->
            if (destination.id == R.id.nav_home) {
                // Don't update title - MainFragment will handle it based on ViewPager position
                // This prevents Navigation from setting "Home" as the title
            }
        }
        
        // Listen for back stack changes to restore toolbar when returning to MainFragment
        supportFragmentManager.addOnBackStackChangedListener {
            // Check if we're back to MainFragment by checking the nav host fragment
            val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment_content_main)
            val mainFragment = navHostFragment?.childFragmentManager?.fragments?.firstOrNull { 
                it is com.example.mysmartpantry.ui.main.MainFragment 
            } as? com.example.mysmartpantry.ui.main.MainFragment
            
            // Also check if there's no fragment replacing android.R.id.content (meaning we're back to normal)
            val replacedFragment = supportFragmentManager.findFragmentById(android.R.id.content)
            if (replacedFragment == null && mainFragment != null) {
                // Restore MainActivity's toolbar and navigation
                setSupportActionBar(binding.appBarMain.toolbar)
                setupActionBarWithNavController(navController, appBarConfiguration)
                // MainFragment will update the title in onResume
            }
        }
        
        setupNavigationView(navView, navController)
        updateNavigationHeader(navView)
        setupNavigationViewInsets(navView)

        scheduleExpiryCheck()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        // Inflate the menu; this adds items to the action bar if it is present.
        menuInflater.inflate(R.menu.main, menu)

        // Primary reliable handler
        val logoutItem = menu.findItem(R.id.action_logout)
        logoutItem?.setOnMenuItemClickListener {
            performSignOut()
            true
        }

        val actionView: View? = logoutItem?.actionView
        actionView?.setOnClickListener {
            performSignOut()
        }

        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        // fallback: handle clicks here too
        return when (item.itemId) {
            R.id.action_logout -> {
                performSignOut()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }

    private fun performSignOut() {
        val userBefore = FirebaseAuth.getInstance().currentUser

        listenersStarted = false
        FirebaseAuth.getInstance().signOut()

        // Also sign out Google (if used).
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .build()
        val googleClient = GoogleSignIn.getClient(this, gso)
        googleClient.signOut().addOnCompleteListener {
            // Verify Firebase current user after signOut
            val userAfter = FirebaseAuth.getInstance().currentUser
            Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show()

            // Navigate to LoginActivity
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }.addOnFailureListener { e ->
            Toast.makeText(this, "Logout Failed", Toast.LENGTH_SHORT).show()
            // Still navigate away even if google sign out fails
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }
    }
    
    private fun applyThemeFromPreferences() {
        // First, apply cached theme immediately for fast startup
        val cachedTheme = ThemeUtils.getCachedTheme(this)
        ThemeUtils.apply(cachedTheme, this)
        
        // Then, check if user is logged in and update from Firestore
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            // Load theme from Firestore and apply it synchronously with timeout
            runBlocking {
                val theme = withTimeoutOrNull(2000) { // 2 second timeout
                    try {
                        val settingsRepo = FirestoreSettingsRepository()
                        settingsRepo.getThemeOnce()
                    } catch (e: Exception) {
                        null
                    }
                } ?: cachedTheme // Use cached if timeout or error
                
                // Only apply if different from cached
                if (theme != cachedTheme) {
                    ThemeUtils.apply(theme, this@MainActivity)
                }
            }
        }
    }
    
    private fun setupNavigationView(navView: NavigationView, navController: NavController) {
        navView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_about -> {
                    showAboutDialog()
                    binding.drawerLayout.closeDrawers()
                    true
                }
                else -> {
                    // Use NavigationUI helper to handle navigation properly
                    val handled = menuItem.onNavDestinationSelected(navController)
                    if (handled) {
                        binding.drawerLayout.closeDrawers()
                    }
                    handled
                }
            }
        }
    }
    
    private fun updateNavigationHeader(navView: NavigationView) {
        val headerView = navView.getHeaderView(0)

        val currentUser = auth.currentUser

        // Update email when user profile changes
        lifecycleScope.launch {
            val settingsVm = ViewModelProvider(
                this@MainActivity,
                SettingsVmFactory(FirestoreUserRepository(), FirestoreSettingsRepository())
            )[SettingsViewModel::class.java]
            

        }
    }
    
    private fun setupNavigationViewInsets(navView: NavigationView) {
        // Apply window insets to NavigationView to respect status bar
        ViewCompat.setOnApplyWindowInsetsListener(navView) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            // Add padding to the NavigationView's content
            val headerView = navView.getHeaderView(0)
            headerView?.updatePadding(top = systemBars.top)
            // Also add padding to the menu container if possible
            view.updatePadding(top = systemBars.top)
            insets
        }
    }
    
    private fun showAboutDialog() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("About My Smart Pantry")
            .setMessage("My Smart Pantry v1.0\n\nA smart pantry management app to help you track your food inventory, manage your budget, and discover recipes based on what you have.")
            .setPositiveButton("OK", null)
            .show()
    }
}