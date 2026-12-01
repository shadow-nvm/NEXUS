package com.agcst.nexus.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcst.nexus.core.DataResult
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.authErrorRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {

    data class State(
        val loading: Boolean = false,
        val error: String? = null,
        val signedIn: Boolean = false,
        val needsVerification: Boolean = false,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    fun signIn(email: String, password: String, remember: Boolean) {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.value = State(loading = true)
            when (val result = ServiceLocator.authRepository.signIn(email, password)) {
                is DataResult.Success -> {
                    ServiceLocator.prefs.rememberMe = remember
                    val verified = ServiceLocator.authRepository.currentUser?.isEmailVerified == true
                    _state.value = State(signedIn = verified, needsVerification = !verified)
                }

                is DataResult.Failure -> {
                    val message = ServiceLocator.context.getString(authErrorRes(result.cause))
                    _state.value = State(error = message)
                }
            }
        }
    }

    fun clearError() {
        if (_state.value.error != null) _state.value = _state.value.copy(error = null)
    }
}
