package com.agcst.nexus.ui.sos

import android.Manifest
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.agcst.nexus.R
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.applySystemBars
import com.agcst.nexus.core.dial
import com.agcst.nexus.core.ShakeDetector
import com.agcst.nexus.core.snack
import com.agcst.nexus.core.vibrate
import com.agcst.nexus.databinding.FragmentSosBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SosFragment : Fragment() {

    private var _binding: FragmentSosBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SosViewModel by viewModels()

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var shakeRegistered = false
    private val shakeDetector = ShakeDetector { onShakePattern() }

    private var lastShakeSosAt = 0L
    private var shakeDialog: AlertDialog? = null
    private var shakeConfirmJob: Job? = null

    private var cameraManager: CameraManager? = null
    private var torchCameraId: String? = null
    private var torchOn = false

    private val locationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (!isAdded || _binding == null) return@registerForActivityResult
        if (grants.values.any { it }) fillLocation() else {
            snack(getString(R.string.location_permission_needed))
        }
    }

    private val torchListener = CompoundButton.OnCheckedChangeListener { _, checked ->
        if (checked) {
            if (!setTorch(true)) {
                resetTorchSwitch()
                snack(getString(R.string.torch_unavailable))
            }
        } else {
            setTorch(false)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySystemBars(binding.root, lightStatusBar = false)

        binding.toolbar.setNavigationOnClickListener {
            if (binding.sosHold.isEnabled) findNavController().navigateUp()
        }
        binding.sosHold.onTriggered = { sendAlert() }
        binding.sosHold.onHoldStarted = {
            binding.textStatus.setText(R.string.sos_sending)
        }
        binding.sosHold.onCancelled = {
            binding.textStatus.setText(R.string.sos_hold_instruction)
        }
        binding.buttonCall112.setOnClickListener { dial("112") }
        binding.buttonCall108.setOnClickListener { dial("108") }
        binding.buttonCall100.setOnClickListener { dial("100") }
        binding.buttonSendAlert.setOnClickListener { sendAlert() }

        sensorManager = requireContext().getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        setupTools()

        binding.layoutLocation.setEndIconOnClickListener {
            if (viewModel.state.value.lastLocation.isNullOrBlank()) {
                locationLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            } else {
                binding.inputLocation.setText(viewModel.state.value.lastLocation)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    binding.progress.isVisible = state.sending
                    binding.sosHold.isEnabled = !state.sending
                    binding.buttonSendAlert.isEnabled = !state.sending
                    binding.textConfigWarning.isVisible = state.profile?.hasEmergencyContact != true
                    if (binding.inputContact.text.isNullOrBlank()) {
                        val contact = state.profile?.emergencyContactPhone.orEmpty()
                        if (contact.isNotBlank()) binding.inputContact.setText(contact)
                    }
                    if (binding.inputLocation.text.isNullOrBlank() && !state.lastLocation.isNullOrBlank()) {
                        binding.inputLocation.setText(state.lastLocation)
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (ServiceLocator.prefs.shakeToSosEnabled) registerShake()
    }

    override fun onStop() {
        unregisterShake()
        shakeConfirmJob?.cancel()
        shakeDialog?.dismiss()
        shakeDialog = null
        releaseTorch()
        super.onStop()
    }

    private fun setupTools() {
        cameraManager = requireContext().getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        torchCameraId = runCatching {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                cameraManager?.getCameraCharacteristics(id)
                    ?.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
        binding.switchTorch.isEnabled = torchCameraId != null
        binding.switchTorch.setOnCheckedChangeListener(torchListener)

        binding.switchShake.isChecked = ServiceLocator.prefs.shakeToSosEnabled
        binding.switchShake.setOnCheckedChangeListener { _, checked ->
            ServiceLocator.prefs.shakeToSosEnabled = checked
            if (checked && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                registerShake()
            } else if (!checked) {
                unregisterShake()
            }
        }
    }

    private fun registerShake() {
        if (shakeRegistered) return
        val manager = sensorManager ?: return
        val sensor = accelerometer ?: return
        shakeRegistered = manager.registerListener(
            shakeDetector,
            sensor,
            SensorManager.SENSOR_DELAY_GAME,
        )
    }

    private fun unregisterShake() {
        if (!shakeRegistered) return
        sensorManager?.unregisterListener(shakeDetector)
        shakeRegistered = false
        // Do not let peaks from an earlier visit combine with new ones.
        shakeDetector.reset()
    }

    private fun onShakePattern() {
        if (!isResumed || _binding == null) return
        if (!ServiceLocator.prefs.shakeToSosEnabled) return
        val b = _binding ?: return
        if (!b.sosHold.isEnabled || viewModel.state.value.sending) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastShakeSosAt < SHAKE_SOS_COOLDOWN_MS) return
        lastShakeSosAt = now
        requireContext().vibrate(longArrayOf(0, 60, 40, 60, 40, 160))
        showShakeConfirmation()
    }

    private fun showShakeConfirmation() {
        if (shakeDialog?.isShowing == true) return
        shakeConfirmJob?.cancel()
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.shake_detected_title)
            .setMessage(getString(R.string.shake_detected_message))
            .setNegativeButton(R.string.cancel) { _, _ ->
                shakeConfirmJob?.cancel()
            }
            .setPositiveButton(R.string.shake_send_now) { _, _ ->
                shakeConfirmJob?.cancel()
                binding.textStatus.setText(R.string.sos_sending)
                sendAlert()
            }
            .setOnDismissListener {
                shakeConfirmJob?.cancel()
                shakeDialog = null
            }
            .create()
        shakeDialog = dialog
        dialog.show()

        shakeConfirmJob = viewLifecycleOwner.lifecycleScope.launch {
            for (remaining in 5 downTo 1) {
                if (!dialog.isShowing) return@launch
                dialog.setMessage(getString(R.string.shake_detected_countdown, remaining))
                delay(1_000L)
            }
            if (dialog.isShowing) {
                dialog.dismiss()
                binding.textStatus.setText(R.string.sos_sending)
                sendAlert()
            }
        }
    }

    private fun setTorch(on: Boolean): Boolean {
        val id = torchCameraId ?: return false
        return runCatching {
            cameraManager?.setTorchMode(id, on)
            torchOn = on
            true
        }.getOrDefault(false)
    }

    private fun releaseTorch() {
        if (torchOn) setTorch(false)
        resetTorchSwitch()
    }

    private fun resetTorchSwitch() {
        val b = _binding ?: return
        b.switchTorch.setOnCheckedChangeListener(null)
        b.switchTorch.isChecked = false
        b.switchTorch.setOnCheckedChangeListener(torchListener)
    }

    private fun fillLocation() {
        viewLifecycleOwner.lifecycleScope.launch {
            val fix = runCatching {
                ServiceLocator.locationRepository.currentPlace()
            }.getOrNull()
            if (fix == null) {
                snack(getString(R.string.location_unavailable))
            } else {
                ServiceLocator.prefs.lastLocationLabel = fix.label
                binding.inputLocation.setText(fix.label)
            }
        }
    }

    private fun sendAlert() {
        // A queued shake callback must never touch a destroyed view hierarchy.
        if (!isAdded || _binding == null) return
        val details = binding.inputDetails.text?.toString()?.trim().orEmpty()
        val location = binding.inputLocation.text?.toString()?.trim().orEmpty()
        val contact = binding.inputContact.text?.toString()?.trim().orEmpty()
        binding.textStatus.setText(R.string.sos_sending)
        viewModel.sendAlert(details, location, contact) { outcome ->
            if (!isAdded || _binding == null) return@sendAlert
            binding.sosHold.reset()
            binding.textStatus.setText(R.string.sos_hold_instruction)
            when (outcome) {
                SosViewModel.Outcome.SENT -> showSentDialog(R.string.sos_sent_message)
                SosViewModel.Outcome.QUEUED -> showSentDialog(R.string.sos_offline_saved)
                SosViewModel.Outcome.FAILED -> {
                    snack(getString(R.string.sos_send_failed))
                    binding.textStatus.setText(R.string.sos_hold_instruction)
                }
            }
        }
    }

    private fun showSentDialog(messageRes: Int) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.sos_sent_title)
            .setMessage(messageRes)
            .setNegativeButton(R.string.close, null)
            .setPositiveButton(R.string.national_emergency) { _, _ -> dial("112") }
            .show()
        binding.inputDetails.setText("")
    }

    private fun dial(number: String) {
        if (!requireContext().dial(number)) snack(getString(R.string.call_failed))
    }

    override fun onDestroyView() {
        unregisterShake()
        shakeConfirmJob?.cancel()
        shakeDialog?.dismiss()
        shakeDialog = null
        releaseTorch()
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val SHAKE_SOS_COOLDOWN_MS = 30_000L
    }
}
