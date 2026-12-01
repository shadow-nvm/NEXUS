package com.agcst.nexus.ui.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.agcst.nexus.BuildConfig
import com.agcst.nexus.R
import com.agcst.nexus.core.HazardNotifications
import com.agcst.nexus.core.HazardScheduler
import com.agcst.nexus.core.Prefs
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.applySystemBars
import com.agcst.nexus.core.isValidPhone
import com.agcst.nexus.core.dial
import com.agcst.nexus.core.loadAvatar
import com.agcst.nexus.core.snack
import com.agcst.nexus.data.model.UserProfile
import com.agcst.nexus.databinding.DialogEditProfileBinding
import com.agcst.nexus.databinding.DialogSettingsBinding
import com.agcst.nexus.databinding.FragmentProfileBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProfileViewModel by viewModels()

    private val photoLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) viewModel.onPhotoPicked(uri)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!isAdded) return@registerForActivityResult
        if (granted) {
            HazardScheduler.schedule(requireContext(), runNow = true)
        } else {
            snack(getString(R.string.notification_permission_denied))
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySystemBars(binding.root, applyBottomInset = false, lightStatusBar = true)

        binding.toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_settings) {
                showSettings()
                true
            } else {
                false
            }
        }
        binding.buttonEdit.setOnClickListener { showEditDialog() }
        binding.fabEditPhoto.setOnClickListener { photoLauncher.launch("image/*") }
        binding.imageAvatar.setOnClickListener { photoLauncher.launch("image/*") }
        binding.rowContacts.setOnClickListener {
            findNavController().navigate(R.id.action_profile_contacts)
        }
        binding.rowAssistant.setOnClickListener {
            findNavController().navigate(R.id.action_profile_assistant)
        }
        binding.rowSettings.setOnClickListener { showSettings() }
        binding.buttonSignOut.setOnClickListener { confirmSignOut() }
        binding.rowAddContact.setOnClickListener { showAddContactDialog() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.messages.collect { snack(getString(it)) }
                }
                viewModel.state.collect(::render)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshGuideProgress()
    }

    private fun render(state: ProfileViewModel.State) {
        binding.progress.isVisible = state.loading
        val profile = state.profile ?: return

        binding.imageAvatar.loadAvatar(profile.profilePhotoUri)
        binding.textName.text = profile.displayName
        binding.textEmail.text = profile.email
        binding.textRoleBadge.text = profile.role.label(requireContext())

        val score = profile.completeness()
        binding.gauge.setScore(score)
        binding.textReadinessHint.text = getString(
            when {
                score >= 80 -> R.string.readiness_high
                score >= 45 -> R.string.readiness_medium
                else -> R.string.readiness_low
            },
        )
        binding.statAlerts.setValue(state.ownAlerts)
        binding.statReports.setValue(state.reportsReceived)
        binding.statGuides.text = "${state.guidesRead}/${state.totalGuides}"
        binding.textEmergencyValue.text = profile.emergencyContactLine.ifBlank {
            getString(R.string.profile_missing_hint)
        }
        binding.textVersion.text = getString(R.string.version_label, BuildConfig.VERSION_NAME)
        binding.buttonSignOut.isEnabled = true

        val contacts = profile.personalContacts
        binding.cardPersonalContacts.isVisible = contacts.isNotEmpty()
        if (contacts.isNotEmpty()) {
            if (_personalAdapter == null) {
                _personalAdapter = PersonalContactAdapter(
                    onCall = { number ->
                        if (!requireContext().dial(number)) snack(getString(R.string.call_failed))
                    },
                    onDelete = { contact ->
                        viewModel.state.value.profile?.let { current ->
                            val updated = current.copy(
                                personalContacts = current.personalContacts - contact,
                            )
                            viewModel.saveProfile(updated) { success ->
                                if (success && isAdded && _binding != null) {
                                    render(viewModel.state.value)
                                }
                            }
                        }
                    },
                )
                binding.recyclerPersonalContacts.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
                binding.recyclerPersonalContacts.adapter = _personalAdapter
            }
            _personalAdapter?.submitList(contacts)
        }
    }

    private var _personalAdapter: PersonalContactAdapter? = null

    private fun showEditDialog() {
        val profile = viewModel.state.value.profile ?: return
        val dialogBinding = DialogEditProfileBinding.inflate(layoutInflater)
        dialogBinding.imageAvatar.loadAvatar(profile.profilePhotoUri)
        dialogBinding.inputName.setText(profile.name)
        dialogBinding.inputPhone.setText(profile.phone)
        dialogBinding.inputCity.setText(profile.city)
        dialogBinding.inputContactName.setText(profile.emergencyContactName)
        dialogBinding.inputContactPhone.setText(profile.emergencyContactPhone)
        dialogBinding.inputContactRelation.setText(profile.emergencyContactRelation)
        dialogBinding.buttonChangePhoto.isVisible = false
        dialogBinding.buttonRemovePhoto.isVisible = profile.profilePhotoUri.isNotBlank()
        dialogBinding.buttonRemovePhoto.setOnClickListener {
            viewModel.removePhoto()
            dialogBinding.buttonRemovePhoto.isVisible = false
            dialogBinding.imageAvatar.loadAvatar(null)
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.buttonCancel.setOnClickListener { dialog.dismiss() }
        dialogBinding.buttonSave.setOnClickListener {
            val name = dialogBinding.inputName.text?.toString()?.trim().orEmpty()
            val phone = dialogBinding.inputPhone.text?.toString()?.trim().orEmpty()
            val city = dialogBinding.inputCity.text?.toString()?.trim().orEmpty()
            val contactName = dialogBinding.inputContactName.text?.toString()?.trim().orEmpty()
            val contactPhone = dialogBinding.inputContactPhone.text?.toString()?.trim().orEmpty()
            val relation = dialogBinding.inputContactRelation.text?.toString()?.trim().orEmpty()

            dialogBinding.layoutName.error = null
            dialogBinding.layoutPhone.error = null
            dialogBinding.layoutContactPhone.error = null
            var valid = true
            if (name.length < 2) {
                dialogBinding.layoutName.error = getString(R.string.name_required)
                valid = false
            }
            if (phone.isNotBlank() && !phone.isValidPhone()) {
                dialogBinding.layoutPhone.error = getString(R.string.phone_invalid)
                valid = false
            }
            if (contactPhone.isNotBlank() && !contactPhone.isValidPhone()) {
                dialogBinding.layoutContactPhone.error = getString(R.string.phone_invalid)
                valid = false
            }
            if (!valid) return@setOnClickListener

            val updated = (viewModel.state.value.profile ?: profile).copy(
                name = name,
                phone = phone,
                city = city,
                emergencyContactName = contactName,
                emergencyContactPhone = contactPhone,
                emergencyContactRelation = relation,
            )
            dialogBinding.progress.isVisible = true
            dialogBinding.buttonSave.isEnabled = false
            viewModel.saveProfile(updated) { success ->
                if (!isAdded) return@saveProfile
                dialogBinding.progress.isVisible = false
                dialogBinding.buttonSave.isEnabled = true
                if (success) dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun showAddContactDialog() {
        val profile = viewModel.state.value.profile ?: return
        val dialogBinding = com.agcst.nexus.databinding.DialogAddContactBinding.inflate(layoutInflater)
        dialogBinding.inputName.setText("")
        dialogBinding.inputPhone.setText("")
        dialogBinding.inputRelation.setText("")

        dialogBinding.layoutPhone.error = null
        var valid = true

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.buttonCancel.setOnClickListener { dialog.dismiss() }
        dialogBinding.buttonSave.setOnClickListener {
            val name = dialogBinding.inputName.text?.toString()?.trim().orEmpty()
            val phone = dialogBinding.inputPhone.text?.toString()?.trim().orEmpty()
            val relation = dialogBinding.inputRelation.text?.toString()?.trim().orEmpty()

            dialogBinding.layoutPhone.error = null
            valid = true
            if (name.length < 2) {
                dialogBinding.layoutName.error = getString(R.string.name_required)
                valid = false
            }
            if (phone.isBlank() || !phone.isValidPhone()) {
                dialogBinding.layoutPhone.error = getString(R.string.phone_invalid)
                valid = false
            }
            if (!valid) return@setOnClickListener

            val current = viewModel.state.value.profile ?: return@setOnClickListener
            val existing = current.personalContacts.any { it.phone == phone }
            if (existing) {
                dialogBinding.layoutPhone.error = getString(R.string.personal_contact_duplicate)
                return@setOnClickListener
            }
            val updated = current.copy(
                personalContacts = current.personalContacts + UserProfile.PersonalContact(
                    name = name,
                    phone = phone,
                    relation = relation,
                ),
            )
            dialog.dismiss()
            viewModel.saveProfile(updated) { success ->
                if (success && isAdded && _binding != null) {
                    snack(getString(R.string.personal_contact_added))
                    render(viewModel.state.value)
                }
            }
        }
        dialog.show()
    }

    private fun showSettings() {
        val dialogBinding = DialogSettingsBinding.inflate(layoutInflater)
        val prefs = ServiceLocator.prefs
        when (prefs.themeMode) {
            Prefs.THEME_LIGHT -> dialogBinding.radioLight.isChecked = true
            Prefs.THEME_DARK -> dialogBinding.radioDark.isChecked = true
            else -> dialogBinding.radioSystem.isChecked = true
        }
        dialogBinding.inputRadius.setText(prefs.emergencyRadiusKm.toString())
        dialogBinding.switchHazardAlerts.isChecked = prefs.notificationsEnabled
        dialogBinding.textVersion.text = getString(R.string.version_label, BuildConfig.VERSION_NAME)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()
        dialogBinding.buttonCancel.setOnClickListener { dialog.dismiss() }
        dialogBinding.buttonSave.setOnClickListener {
            val theme = when {
                dialogBinding.radioLight.isChecked -> Prefs.THEME_LIGHT
                dialogBinding.radioDark.isChecked -> Prefs.THEME_DARK
                else -> Prefs.THEME_SYSTEM
            }
            val radius = dialogBinding.inputRadius.text?.toString()?.toIntOrNull() ?: 10
            val oldTheme = prefs.themeMode
            val oldRadius = prefs.emergencyRadiusKm
            val hazardAlerts = dialogBinding.switchHazardAlerts.isChecked
            prefs.themeMode = theme
            prefs.emergencyRadiusKm = radius
            prefs.notificationsEnabled = hazardAlerts
            if (oldRadius != prefs.emergencyRadiusKm) {
                // Force the next Home visit to recompute the nearby hazard list.
                prefs.hazardCacheAt = 0L
            }
            if (hazardAlerts) {
                HazardScheduler.schedule(requireContext(), runNow = true)
                if (prefs.lastLatitude == null) {
                    snack(getString(R.string.hazard_set_location_hint))
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(
                        Manifest.permission.POST_NOTIFICATIONS,
                    )
                }
            } else {
                HazardScheduler.cancel(requireContext())
                HazardNotifications.cancel(requireContext())
            }
            dialog.dismiss()
            if (oldTheme != theme) {
                AppCompatDelegate.setDefaultNightMode(
                    when (theme) {
                        Prefs.THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                        Prefs.THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
                        else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    },
                )
            }
        }
        dialog.show()
    }

    private fun confirmSignOut() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.logout_confirm)
            .setMessage(R.string.logout_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.sign_out) { _, _ ->
                viewModel.signOut()
                val options = NavOptions.Builder()
                    .setPopUpTo(R.id.nav_graph, true)
                    .build()
                findNavController().navigate(R.id.login, null, options)
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        // The adapter holds item views; never reuse it with a new view hierarchy.
        _personalAdapter = null
    }
}
