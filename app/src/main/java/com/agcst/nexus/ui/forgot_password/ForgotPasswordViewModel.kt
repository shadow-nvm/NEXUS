package com.agcst.nexus.ui.forgot_password

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcst.nexus.R
import com.agcst.nexus.core.DataResult
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.authErrorRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ForgotPasswordViewModel : ViewModel() {

    data class State(
        val sending: Boolean = false,
        val sent: Boolean = false,
        val error: String? = null,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    fun send(email: String) {
        if (_state.value.sending) return
        viewModelScope.launch {
            _state.value = State(sending = true)
            when (val result = ServiceLocator.authRepository.resetPassword(email)) {
                is DataResult.Success -> _state.value = State(sent = true)
                is DataResult.Failure -> _state.value = State(
                    error = ServiceLocator.context.getString(authErrorRes(result.cause)),
                )
            }
        }
    }

    fun message(): String = ServiceLocator.context.getString(R.string.reset_sent)
}
