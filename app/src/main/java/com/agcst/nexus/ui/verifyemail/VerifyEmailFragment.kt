package com.agcst.nexus.ui.verifyemail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import com.agcst.nexus.databinding.FragmentVerifyEmailBinding
import kotlinx.coroutines.launch

class VerifyEmailFragment : Fragment() {

    private var _binding: FragmentVerifyEmailBinding? = null
    private val binding get() = _binding!!
    private val viewModel: VerifyEmailViewModel by viewModels()
    private var navigated = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentVerifyEmailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySystemBars(binding.root)

        if (ServiceLocator.authRepository.currentUser == null) {
            navigateToLogin()
            return
        }

        binding.textMessage.text = getString(R.string.verify_message, viewModel.email)
        binding.toolbar.setNavigationOnClickListener { signOutAndLeave() }
        binding.buttonSignOut.setOnClickListener { signOutAndLeave() }
        binding.buttonCheck.setOnClickListener { viewModel.checkVerification() }
        binding.buttonResend.setOnClickListener { viewModel.resend() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    binding.progress.isVisible = state.busy
                    binding.buttonCheck.isEnabled = !state.busy
                    binding.buttonResend.isEnabled = !state.busy
                    binding.buttonSignOut.isEnabled = !state.busy
                    binding.textStatus.isVisible = state.message != null
                    if (state.message != null) {
                        binding.textStatus.text = state.message
                        binding.textStatus.setTextColor(
                            requireContext().getColor(
                                if (state.isError) R.color.nexus_error else R.color.nexus_green,
                            ),
                        )
                    }
                    if (state.verified && !navigated) {
                        navigated = true
                        findNavController().navigate(R.id.action_verify_home)
                    }
                }
            }
        }
    }

    private fun signOutAndLeave() {
        viewModel.signOut()
        navigateToLogin()
    }

    private fun navigateToLogin() {
        if (!isAdded) return
        val destination = findNavController().currentDestination
        if (destination?.id == R.id.verify_email) {
            findNavController().navigate(R.id.action_verify_login)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
