package com.agcst.nexus.ui.forgot_password

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.agcst.nexus.R
import com.agcst.nexus.core.applySystemBars
import com.agcst.nexus.core.hideKeyboard
import com.agcst.nexus.core.isValidEmail
import com.agcst.nexus.core.snack
import com.agcst.nexus.databinding.FragmentForgotPasswordBinding
import kotlinx.coroutines.launch

class ForgotPasswordFragment : Fragment() {

    private var _binding: FragmentForgotPasswordBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ForgotPasswordViewModel by viewModels()
    private var shownError: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentForgotPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySystemBars(binding.root)

        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.buttonBack.setOnClickListener { findNavController().navigateUp() }
        binding.buttonReset.setOnClickListener { submit() }
        binding.inputEmail.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                submit()
                true
            } else {
                false
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    binding.progress.isVisible = state.sending
                    binding.buttonReset.isEnabled = !state.sending
                    binding.textStatus.isVisible = state.sent
                    if (state.sent) binding.textStatus.text = viewModel.message()
                    if (state.error != null && state.error != shownError) {
                        shownError = state.error
                        snack(state.error)
                    }
                }
            }
        }
    }

    private fun submit() {
        val email = binding.inputEmail.text?.toString()?.trim().orEmpty()
        binding.layoutEmail.error = null
        if (!email.isValidEmail()) {
            binding.layoutEmail.error = getString(R.string.email_invalid)
            return
        }
        requireActivity().hideKeyboard()
        viewModel.send(email)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
