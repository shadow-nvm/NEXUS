package com.agcst.nexus.ui.splash

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.agcst.nexus.R
import com.agcst.nexus.core.HazardNotifications
import com.agcst.nexus.core.HazardScheduler
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.animationsEnabled
import com.agcst.nexus.core.applySystemBars
import com.agcst.nexus.databinding.FragmentSplashBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class SplashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!
    private var routed = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySystemBars(binding.root, lightStatusBar = false)
        animateEntrance()

        viewLifecycleOwner.lifecycleScope.launch {
            if (context?.animationsEnabled() != false) delay(850)
            route()
        }
    }

    private fun animateEntrance() {
        if (context?.animationsEnabled() == false) {
            binding.logoBlock.alpha = 1f
            return
        }
        binding.logoBlock.alpha = 0f
        binding.logoBlock.translationY = 28f
        binding.logoBlock.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(620L)
            .setStartDelay(80L)
            .start()
        binding.progress.alpha = 0f
        binding.progress.animate().alpha(1f).setDuration(500L).setStartDelay(360L).start()
    }

    private fun route() {
        if (routed || !isAdded || _binding == null) return
        val auth = ServiceLocator.authRepository
        val prefs = ServiceLocator.prefs
        // Honour "Keep me signed in": a session restored after the app was closed must not
        // bypass the sign-in screen when the person turned that option off.
        if (!prefs.rememberMe && auth.currentUser != null) {
            auth.signOut()
            prefs.clearSessionPreferences()
            HazardScheduler.cancel(requireContext())
            HazardNotifications.cancel(requireContext())
        }
        val user = auth.currentUser
        if (!auth.isAvailable || user == null) {
            finishRoute(verified = false)
            return
        }
        if (user.isEmailVerified) {
            finishRoute(verified = true)
            return
        }
        // A verification link may have been opened in a browser after the cached token was
        // issued. Reload once so a verified account does not get stuck on the verify screen.
        viewLifecycleOwner.lifecycleScope.launch {
            val verified = withTimeoutOrNull(5_000L) { auth.refreshVerification() } ?: false
            finishRoute(verified)
        }
    }

    private fun finishRoute(verified: Boolean) {
        if (routed || !isAdded || _binding == null) return
        routed = true
        val auth = ServiceLocator.authRepository
        val user = auth.currentUser
        val destination = when {
            !auth.isAvailable -> R.id.action_splash_login
            user == null -> R.id.action_splash_login
            !verified -> R.id.action_splash_verify
            else -> R.id.action_splash_home
        }
        binding.progress.isVisible = false
        findNavController().navigate(destination)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
