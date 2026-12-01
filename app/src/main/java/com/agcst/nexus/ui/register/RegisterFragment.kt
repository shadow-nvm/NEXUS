package com.agcst.nexus.ui.register

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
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
import com.agcst.nexus.core.isValidPhone
import com.agcst.nexus.core.snack
import com.agcst.nexus.data.model.UserRole
import com.agcst.nexus.databinding.FragmentRegisterBinding
import kotlinx.coroutines.launch

class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RegisterViewModel by viewModels()
    private var selectedRole: UserRole = UserRole.CITIZEN
    private var shownError: String? = null
    private var navigated = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySystemBars(binding.root)

        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.inputRole.setSimpleItems(UserRole.labels(requireContext()).toTypedArray())
        binding.inputRole.setText(selectedRole.label(requireContext()), false)
        binding.inputRole.setOnItemClickListener { _, _, position, _ ->
            selectedRole = UserRole.entries[position]
        }

        binding.buttonRegister.setOnClickListener { submit() }
        binding.buttonSignIn.setOnClickListener { findNavController().navigateUp() }

        binding.inputName.doAfterTextChanged { binding.layoutName.error = null }
        binding.inputEmail.doAfterTextChanged { binding.layoutEmail.error = null }
        binding.inputPhone.doAfterTextChanged { binding.layoutPhone.error = null }
        binding.inputCity.doAfterTextChanged { binding.layoutCity.error = null }
        binding.inputContactName.doAfterTextChanged { binding.layoutContactName.error = null }
        binding.inputContactPhone.doAfterTextChanged { binding.layoutContactPhone.error = null }
        binding.inputPassword.doAfterTextChanged { binding.layoutPassword.error = null }
        binding.inputConfirmPassword.doAfterTextChanged {
            binding.layoutConfirmPassword.error = null
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect(::render)
            }
        }
    }

    private fun submit() {
        val name = binding.inputName.text?.toString()?.trim().orEmpty()
        val email = binding.inputEmail.text?.toString()?.trim().orEmpty()
        val phone = binding.inputPhone.text?.toString()?.trim().orEmpty()
        val city = binding.inputCity.text?.toString()?.trim().orEmpty()
        val contactName = binding.inputContactName.text?.toString()?.trim().orEmpty()
        val contactPhone = binding.inputContactPhone.text?.toString()?.trim().orEmpty()
        val contactRelation = binding.inputContactRelation.text?.toString()?.trim().orEmpty()
        val password = binding.inputPassword.text?.toString().orEmpty()
        val confirm = binding.inputConfirmPassword.text?.toString().orEmpty()

        listOf(
            binding.layoutName,
            binding.layoutEmail,
            binding.layoutPhone,
            binding.layoutCity,
            binding.layoutContactName,
            binding.layoutContactPhone,
            binding.layoutPassword,
            binding.layoutConfirmPassword,
        ).forEach { it.error = null }

        var valid = true
        if (name.length < 2) {
            binding.layoutName.error = getString(R.string.name_required)
            valid = false
        }
        if (!email.isValidEmail()) {
            binding.layoutEmail.error = getString(R.string.email_invalid)
            valid = false
        }
        if (!phone.isValidPhone()) {
            binding.layoutPhone.error = getString(R.string.phone_invalid)
            valid = false
        }
        if (city.length < 2) {
            binding.layoutCity.error = getString(R.string.city_required)
            valid = false
        }
        if (contactName.length < 2) {
            binding.layoutContactName.error = getString(R.string.contact_required)
            valid = false
        }
        if (!contactPhone.isValidPhone()) {
            binding.layoutContactPhone.error = getString(R.string.phone_invalid)
            valid = false
        }
        if (password.length < 8) {
            binding.layoutPassword.error = getString(R.string.password_short)
            valid = false
        }
        if (password != confirm) {
            binding.layoutConfirmPassword.error = getString(R.string.password_mismatch)
            valid = false
        }
        if (!valid) return

        requireActivity().hideKeyboard()
        viewModel.register(
            name = name,
            email = email,
            phone = phone,
            city = city,
            contactName = contactName,
            contactPhone = contactPhone,
            contactRelation = contactRelation,
            password = password,
            role = selectedRole,
        )
    }

    private fun render(state: RegisterViewModel.State) {
        binding.progress.isVisible = state.loading
        binding.buttonRegister.isEnabled = !state.loading
        binding.buttonSignIn.isEnabled = !state.loading

        if (state.error != null && state.error != shownError) {
            shownError = state.error
            snack(state.error)
        }
        if (state.registered && !navigated) {
            navigated = true
            snack(getString(R.string.verification_sent))
            findNavController().navigate(R.id.action_register_verify)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
