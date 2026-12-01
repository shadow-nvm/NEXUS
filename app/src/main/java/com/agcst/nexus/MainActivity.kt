package com.agcst.nexus

import android.content.Intent
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHost = supportFragmentManager
            .findFragmentById(R.id.navHost) as NavHostFragment
        navController = navHost.navController

        setupTabNavigation(navController)
        binding.fabSos.setOnClickListener {
            if (navController.currentDestination?.id != R.id.sos) {
                navController.navigate(R.id.sos)
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomNav) { view, insets ->
            val bottom = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
            view.setPadding(view.paddingLeft, view.paddingTop, view.paddingRight, bottom)
            insets
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // A hazard notification brings the person back to Home, keeping the selected tab in
        // sync even if the app was already open on another screen. Stale notifications from
        // a signed-out session must not jump past the login screen.
        if (ServiceLocator.authRepository.currentUser == null) return
        binding.bottomNav.menu.findItem(R.id.home)?.isChecked = true
        if (navController.currentDestination?.id != R.id.home) {
            runCatching {
                navController.navigate(
                    R.id.home,
                    null,
                    NavOptions.Builder()
                        .setLaunchSingleTop(true)
                        .setPopUpTo(R.id.home, false)
                        .setEnterAnim(R.anim.nav_fade_enter)
                        .setExitAnim(R.anim.nav_fade_exit)
                        .build(),
                )
            }
        }
    }

    private fun setupTabNavigation(navController: NavController) {
        binding.bottomNav.setOnItemSelectedListener { item ->
            if (navController.currentDestination?.id == item.itemId) {
                return@setOnItemSelectedListener false
            }
            binding.bottomNav.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)

            val options = NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setRestoreState(true)
                .setPopUpTo(R.id.home, false, true)
                .setEnterAnim(R.anim.nav_fade_enter)
                .setExitAnim(R.anim.nav_fade_exit)
                .setPopEnterAnim(R.anim.nav_fade_enter)
                .setPopExitAnim(R.anim.nav_fade_exit)
                .build()

            runCatching {
                navController.navigate(item.itemId, null, options)
            }.isSuccess
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            val topLevel = TOP_LEVEL.contains(destination.id)
            if (topLevel) {
                binding.bottomNav.menu.findItem(destination.id)?.isChecked = true
            }
            binding.bottomNav.isVisible = topLevel
            binding.fabSos.isVisible = topLevel
        }
    }

    private companion object {
        val TOP_LEVEL = setOf(R.id.home, R.id.guide, R.id.alerts, R.id.shelters, R.id.profile)
    }
}
