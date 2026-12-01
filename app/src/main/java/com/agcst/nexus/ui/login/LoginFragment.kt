package com.agcst.nexus.ui.login

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.agcst.nexus.R
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.applySystemBars
import com.agcst.nexus.core.hideKeyboard
import com.agcst.nexus.core.isValidEmail
import com.agcst.nexus.core.snack
import com.agcst.nexus.databinding.FragmentLoginBinding
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val viewModel: LoginViewModel by viewModels()
    private var shownError: String? = null
    private var navigated = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySystemBars(binding.root)

        binding.buttonSignIn.setOnClickListener { submit() }
        binding.buttonRegister.setOnClickListener {
            findNavController().navigate(R.id.action_login_register)
        }
        binding.buttonForgot.setOnClickListener {
            if (!binding.inputEmail.text.isNullOrBlank()) {
                findNavController().navigate(R.id.action_login_forgot)
            } else {
                binding.layoutEmail.error = getString(R.string.email_invalid)
            }
        }
        binding.inputEmail.doAfterTextChanged { binding.layoutEmail.error = null }
        binding.inputPassword.doAfterTextChanged { binding.layoutPassword.error = null }
        binding.inputPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit()
                true
            } else {
                false
            }
        }
        binding.textConfigWarning.isVisible = !ServiceLocator.authRepository.isAvailable
        binding.switchRemember.isChecked = ServiceLocator.prefs.rememberMe

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect(::render)
            }
        }
    }

    private fun submit() {
        val email = binding.inputEmail.text?.toString()?.trim().orEmpty()
        val password = binding.inputPassword.text?.toString().orEmpty()
        binding.layoutEmail.error = null
        binding.layoutPassword.error = null

        var valid = true
        if (!email.isValidEmail()) {
            binding.layoutEmail.error = getString(R.string.email_invalid)
            valid = false
        }
        if (password.isEmpty()) {
            binding.layoutPassword.error = getString(R.string.password_short)
            valid = false
        }
        if (!valid) return

        requireActivity().hideKeyboard()
        viewModel.signIn(email, password, binding.switchRemember.isChecked)
    }

    private fun render(state: LoginViewModel.State) {
        binding.progress.isVisible = state.loading
        binding.buttonSignIn.isEnabled = !state.loading
        binding.buttonRegister.isEnabled = !state.loading

        if (state.error != null && state.error != shownError) {
            shownError = state.error
            snack(state.error)
        }
        if (state.signedIn && !navigated) {
            navigated = true
            findNavController().navigate(R.id.action_login_home)
        } else if (state.needsVerification && !navigated) {
            navigated = true
            findNavController().navigate(R.id.action_login_verify)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
