package com.agcst.nexus.ui.verifyemail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcst.nexus.R
import com.agcst.nexus.core.DataResult
import com.agcst.nexus.core.HazardNotifications
import com.agcst.nexus.core.HazardScheduler
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.authErrorRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class VerifyEmailViewModel : ViewModel() {

    data class State(
        val busy: Boolean = false,
        val verified: Boolean = false,
        val message: String? = null,
        val isError: Boolean = false,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    val email: String
        get() = ServiceLocator.authRepository.currentUser?.email.orEmpty()

    fun checkVerification() {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.value = State(busy = true)
            val verified = ServiceLocator.authRepository.refreshVerification()
            _state.value = if (verified) {
                State(verified = true)
            } else {
                State(
                    message = ServiceLocator.context.getString(R.string.verification_not_yet),
                    isError = true,
                )
            }
        }
    }

    fun resend() {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.value = State(busy = true)
            when (val result = ServiceLocator.authRepository.sendVerificationEmail()) {
                is DataResult.Success -> _state.value = State(
                    message = ServiceLocator.context.getString(R.string.verification_sent),
                )

                is DataResult.Failure -> _state.value = State(
                    message = ServiceLocator.context.getString(authErrorRes(result.cause)),
                    isError = true,
                )
            }
        }
    }

    fun signOut() {
        ServiceLocator.authRepository.signOut()
        ServiceLocator.prefs.clearSessionPreferences()
        HazardScheduler.cancel(ServiceLocator.context)
        HazardNotifications.cancel(ServiceLocator.context)
    }
}
