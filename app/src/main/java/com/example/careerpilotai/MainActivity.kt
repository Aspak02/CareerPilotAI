package com.example.careerpilotai

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.careerpilotai.databinding.ActivityMainBinding
import com.example.careerpilotai.ui.auth.AuthActivity
import com.example.careerpilotai.ui.onboarding.OnboardingActivity

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val topLevelDestinations = setOf(
        R.id.dashboardFragment,
        R.id.exploreJobsFragment,
        R.id.activityTrackerFragment,
        R.id.profileFragment
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val app = application as CareerPilotApp
        val prefs = app.appPreferences
        val firebaseSession = app.authGateway.currentSession()

        if (!prefs.isOnboardingCompleted) {
            startActivity(Intent(this, OnboardingActivity::class.java))
            finish()
            return
        }

        if (firebaseSession != null && !prefs.isPreviewSignedIn) {
            prefs.signInPreview(
                name = firebaseSession.displayName.ifBlank {
                    firebaseSession.email.substringBefore("@")
                },
                email = firebaseSession.email
            )
        } else if (firebaseSession == null && !prefs.isPreviewSignedIn) {
            startActivity(Intent(this, AuthActivity::class.java))
            finish()
            return
        }

        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyInsets()
        setupNavigation()
    }

    private fun applyInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.main.setPadding(bars.left, bars.top, bars.right, 0)
            binding.bottomNavigation.setPadding(0, 0, 0, bars.bottom)
            insets
        }
    }

    private fun setupNavigation() {
        val navHost = supportFragmentManager
            .findFragmentById(R.id.navHostFragment) as NavHostFragment
        val navController = navHost.navController

        binding.bottomNavigation.setupWithNavController(navController)
        binding.topToolbar.setNavigationOnClickListener {
            navController.navigateUp()
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            val isTopLevel = destination.id in topLevelDestinations
            binding.bottomNavigation.isVisible = isTopLevel
            binding.bottomNavDivider.isVisible = isTopLevel
            binding.topToolbar.isVisible = !isTopLevel
            if (!isTopLevel) {
                binding.topToolbar.title = destination.label
            }
        }
    }
}
