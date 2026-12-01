package com.agcst.nexus.ui.home

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.agcst.nexus.R
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.animationsEnabled
import com.agcst.nexus.core.applyPressScale
import com.agcst.nexus.core.applySystemBars
import com.agcst.nexus.core.greetingRes
import com.agcst.nexus.core.loadAvatar
import com.agcst.nexus.core.openUrl
import com.agcst.nexus.core.relativeTime
import com.agcst.nexus.core.snack
import com.agcst.nexus.core.tuneItemAnimations
import com.agcst.nexus.data.model.EmergencyModule
import com.agcst.nexus.databinding.FragmentHomeBinding
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels()
    private lateinit var moduleAdapter: HomeModuleAdapter
    private lateinit var alertAdapter: AlertCompactAdapter
    private lateinit var hazardAdapter: HazardAdapter
    private var contentAnimated = false
    private var shownError: String? = null

    private val hazardLocationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (!isAdded || _binding == null) return@registerForActivityResult
        if (grants.values.any { it }) {
            requestNotificationThenEnable()
        } else {
            snack(getString(R.string.location_permission_needed))
        }
    }

    private val hazardNotificationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!isAdded || _binding == null) return@registerForActivityResult
        enableHazardWatch()
        if (!granted) snack(getString(R.string.notification_permission_denied))
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySystemBars(binding.root, applyBottomInset = false, lightStatusBar = true)

        moduleAdapter = HomeModuleAdapter(::openModule)
        alertAdapter = AlertCompactAdapter { findNavController().navigate(R.id.alerts) }
        hazardAdapter = HazardAdapter { alert ->
            if (alert.url.isBlank() || !requireContext().openUrl(alert.url)) {
                snack(getString(R.string.hazard_open_failed))
            }
        }
        binding.recyclerModules.apply {
            layoutManager = GridLayoutManager(requireContext(), 3)
            adapter = moduleAdapter
            tuneItemAnimations()
        }
        binding.recyclerAlerts.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = alertAdapter
            tuneItemAnimations()
        }
        binding.recyclerHazards.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = hazardAdapter
            tuneItemAnimations()
        }

        // Hide the two animated cards before the first frame. Waiting for the profile to
        // arrive used to make already-visible content blink when the entrance ran late.
        if (requireContext().animationsEnabled()) {
            binding.cardHeader.alpha = 0f
            binding.cardHazard.alpha = 0f
        }

        binding.cardSos.applyPressScale()
        binding.cardSos.setOnClickListener { findNavController().navigate(R.id.action_home_sos) }
        binding.buttonOpenSos.setOnClickListener {
            findNavController().navigate(R.id.action_home_sos)
        }
        binding.buttonViewAlerts.setOnClickListener { findNavController().navigate(R.id.alerts) }
        binding.imageAvatar.setOnClickListener { findNavController().navigate(R.id.profile) }
        binding.cardComplete.applyPressScale()
        binding.cardComplete.setOnClickListener { openNextAction() }
        binding.buttonNextAction.setOnClickListener { openNextAction() }
        binding.buttonRetry.setOnClickListener { viewModel.retry() }
        binding.buttonHazardRefresh.setOnClickListener {
            viewModel.refreshHazards(force = true)
        }
        binding.buttonHazardSetup.setOnClickListener { beginHazardSetup() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect(::render)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshGuideProgress()
        viewModel.refreshLocalSettings()
    }

    private fun render(state: HomeViewModel.State) {
        binding.progress.isVisible = state.loading
        binding.offlineBanner.root.isVisible = !state.online
        binding.errorState.isVisible = state.error != null && !state.loading
        binding.textError.text = state.error
        if (state.error != null && state.error != shownError && !state.loading) {
            shownError = state.error
            snack(state.error)
        }

        val profile = state.profile
        val name = profile?.displayName.orEmpty().ifBlank {
            ServiceLocator.authRepository.currentUser?.email?.substringBefore("@").orEmpty()
        }
        binding.textGreeting.text = getString(requireContext().greetingRes())
        binding.textTitle.text = name
        binding.textRole.text = listOfNotNull(
            profile?.role?.label(requireContext()),
            profile?.city?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        binding.imageAvatar.loadAvatar(profile?.profilePhotoUri)

        renderNextAction(state.nextAction)

        val score = profile?.completeness() ?: 0
        binding.gauge.setScore(score)
        binding.textReadiness.text = getString(R.string.readiness_label)
        binding.textReadinessHint.text = getString(
            when {
                score >= 80 -> R.string.readiness_high
                score >= 45 -> R.string.readiness_medium
                else -> R.string.readiness_low
            },
        )

        val read = state.readGuides.coerceAtMost(state.totalGuides)
        binding.progressGuides.max = state.totalGuides.coerceAtLeast(1)
        binding.progressGuides.setProgressCompat(read, true)
        binding.textGuideProgress.text = getString(
            R.string.guide_read_progress,
            read,
            state.totalGuides,
        )

        binding.statOpen.setValue(state.openCount)
        binding.statCritical.setValue(state.criticalCount)
        binding.statShelters.setValue(state.sheltersCount)
        binding.statGuides.text = getString(R.string.stat_guides_value, read, state.totalGuides)

        moduleAdapter.submitList(state.modules)
        alertAdapter.submitList(state.liveAlerts)
        binding.textEmptyAlerts.isVisible = state.liveAlerts.isEmpty() && !state.loading

        renderHazards(state)

        if (!contentAnimated) {
            contentAnimated = true
            animateEntrance()
        }
    }

    private fun renderNextAction(nextAction: HomeViewModel.NextAction?) {
        binding.cardComplete.isVisible = nextAction != null
        if (nextAction == null) return

        binding.textNextTitle.setText(nextAction.titleRes)
        binding.textNextDesc.setText(nextAction.descriptionRes)
        binding.buttonNextAction.setText(nextAction.actionRes)
        val icon = when (nextAction) {
            HomeViewModel.NextAction.PROFILE -> R.drawable.ic_profile
            HomeViewModel.NextAction.CONTACTS -> R.drawable.ic_phone
            HomeViewModel.NextAction.GUIDES -> R.drawable.ic_guide
            HomeViewModel.NextAction.HAZARDS -> R.drawable.ic_alerts
        }
        binding.imageNextIcon.setImageResource(icon)
        binding.imageNextIcon.imageTintList = ColorStateList.valueOf(
            ContextCompat.getColor(requireContext(), R.color.nexus_on_tertiary_container),
        )
    }

    private fun renderHazards(state: HomeViewModel.State) {
        hazardAdapter.submitList(state.hazards)
        binding.recyclerHazards.isVisible = state.hazards.isNotEmpty()
        binding.progressHazards.isVisible = state.hazardsLoading
        binding.buttonHazardRefresh.isEnabled = !state.hazardsLoading && !state.hazardSetupNeeded
        binding.buttonHazardSetup.isEnabled = !state.hazardsLoading
        binding.buttonHazardSetup.setText(
            if (state.hazardSetupNeeded) R.string.hazard_setup_action
            else R.string.hazard_change_area_action,
        )

        if (state.hazardSetupNeeded) {
            binding.textHazardHeadline.setText(R.string.hazard_headline_setup)
            binding.textHazardMeta.text = getString(
                R.string.hazard_meta_setup,
                state.hazardRadiusKm,
            )
        } else {
            binding.textHazardHeadline.text = getString(
                R.string.hazard_headline_watching,
                state.hazardLocation ?: getString(R.string.your_area),
            )
            binding.textHazardMeta.text = if (state.hazardUpdatedAt > 0L) {
                getString(
                    R.string.hazard_meta_watching,
                    state.hazardRadiusKm,
                    state.hazardUpdatedAt.relativeTime(requireContext()),
                )
            } else {
                getString(R.string.hazard_meta_radius, state.hazardRadiusKm)
            }
        }

        val notice = if (state.hazardsLoading) {
            getString(R.string.hazard_busy)
        } else {
            state.hazardNotice
        }
        binding.textHazardNotice.text = notice
        binding.textHazardNotice.isVisible = !notice.isNullOrBlank()
    }

    private fun animateEntrance() {
        if (!requireContext().animationsEnabled()) {
            binding.cardHeader.alpha = 1f
            binding.cardHeader.translationY = 0f
            binding.cardHeader.scaleX = 1f
            binding.cardHeader.scaleY = 1f
            binding.cardHazard.alpha = 1f
            binding.cardHazard.translationY = 0f
            return
        }
        binding.cardHeader.alpha = 0f
        binding.cardHeader.translationY = 24f
        binding.cardHeader.scaleX = 0.97f
        binding.cardHeader.scaleY = 0.97f
        binding.cardHeader.animate()
            .alpha(1f)
            .translationY(0f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(460L)
            .setInterpolator(android.view.animation.DecelerateInterpolator(2.2f))
            .start()

        binding.cardHazard.alpha = 0f
        binding.cardHazard.translationY = 18f
        binding.cardHazard.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(140L)
            .setDuration(420L)
            .setInterpolator(android.view.animation.DecelerateInterpolator(1.6f))
            .start()
    }

    private fun openNextAction() {
        when (viewModel.state.value.nextAction) {
            HomeViewModel.NextAction.PROFILE -> findNavController().navigate(R.id.profile)
            HomeViewModel.NextAction.CONTACTS ->
                findNavController().navigate(R.id.action_home_contacts)
            HomeViewModel.NextAction.GUIDES -> findNavController().navigate(R.id.guide)
            HomeViewModel.NextAction.HAZARDS -> beginHazardSetup()
            null -> Unit
        }
    }

    private fun beginHazardSetup() {
        if (viewModel.state.value.hazardsLoading) return
        val fine = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            requestNotificationThenEnable()
        } else {
            hazardLocationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    private fun requestNotificationThenEnable() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            hazardNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            enableHazardWatch()
        }
    }

    private fun enableHazardWatch() {
        viewModel.enableHazardWatch { success ->
            if (!isAdded || _binding == null) return@enableHazardWatch
            snack(
                getString(
                    if (success) R.string.hazard_setup_success
                    else R.string.hazard_setup_failed,
                ),
            )
        }
    }

    private fun openModule(module: EmergencyModule) {
        when (module) {
            EmergencyModule.SOS -> findNavController().navigate(R.id.action_home_sos)
            EmergencyModule.FIRST_AID_GUIDE,
            EmergencyModule.DISASTER_TIPS,
            EmergencyModule.OFFLINE_GUIDE,
            -> findNavController().navigate(R.id.guide)

            EmergencyModule.COMMUNITY_ALERTS -> findNavController().navigate(R.id.alerts)
            EmergencyModule.NEARBY_SHELTERS -> findNavController().navigate(R.id.shelters)
            EmergencyModule.EMERGENCY_CONTACTS ->
                findNavController().navigate(R.id.action_home_contacts)
            EmergencyModule.AI_ASSISTANT ->
                findNavController().navigate(R.id.action_home_assistant)
            EmergencyModule.PROFILE -> findNavController().navigate(R.id.profile)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // The fragment instance is reused when returning from another tab. The new view
        // starts hidden, so the entrance must be allowed to run again for that view.
        contentAnimated = false
        _binding = null
    }
}
