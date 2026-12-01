package com.agcst.nexus.ui.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcst.nexus.R
import com.agcst.nexus.core.DataResult
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.authErrorRes
import com.agcst.nexus.data.model.RegistrationForm
import com.agcst.nexus.data.model.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RegisterViewModel : ViewModel() {

    data class State(
        val loading: Boolean = false,
        val error: String? = null,
        val registered: Boolean = false,
        val verificationSent: Boolean = false,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    fun register(
        name: String,
        email: String,
        phone: String,
        city: String,
        contactName: String,
        contactPhone: String,
        contactRelation: String,
        password: String,
        role: UserRole,
    ) {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.value = State(loading = true)
            val form = RegistrationForm(
                name = name,
                email = email,
                phone = phone,
                city = city,
                emergencyContactName = contactName,
                emergencyContactPhone = contactPhone,
                emergencyContactRelation = contactRelation,
                password = password,
                role = role,
            )
            when (val result = ServiceLocator.authRepository.register(form)) {
                is DataResult.Success -> {
                    _state.value = State(registered = true, verificationSent = true)
                }

                is DataResult.Failure -> {
                    val fallback = ServiceLocator.context.getString(authErrorRes(result.cause))
                    val message = when {
                        result.message.contains("already in use", ignoreCase = true) ->
                            ServiceLocator.context.getString(R.string.error_email_in_use)
                        result.message.contains("password", ignoreCase = true) &&
                            result.message.contains("6", ignoreCase = true) ->
                            ServiceLocator.context.getString(R.string.password_short)
                        else -> fallback
                    }
                    _state.value = State(error = message)
                }
            }
        }
    }

    fun clearError() {
        if (_state.value.error != null) _state.value = _state.value.copy(error = null)
    }
}
