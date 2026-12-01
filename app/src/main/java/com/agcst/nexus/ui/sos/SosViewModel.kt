package com.agcst.nexus.ui.sos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcst.nexus.R
import com.agcst.nexus.core.DataResult
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.connectivityFlow
import com.agcst.nexus.data.model.EmergencyModule
import com.agcst.nexus.data.model.RequestPriority
import com.agcst.nexus.data.model.RequestStatus
import com.agcst.nexus.data.model.SupportRequest
import com.agcst.nexus.data.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class SosViewModel : ViewModel() {

    enum class Outcome { SENT, QUEUED, FAILED }

    data class State(
        val sending: Boolean = false,
        val online: Boolean = true,
        val profile: UserProfile? = null,
        val lastLocation: String? = ServiceLocator.prefs.lastLocationLabel,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        val uid = ServiceLocator.authRepository.currentUser?.uid
        if (uid != null) {
            viewModelScope.launch {
                ServiceLocator.userRepository.profileFlow(uid).collect { result ->
                    if (result is DataResult.Success && result.data != null) {
                        _state.update { it.copy(profile = result.data) }
                    }
                }
            }
        }
        viewModelScope.launch {
            ServiceLocator.context.connectivityFlow().collect { online ->
                _state.update { it.copy(online = online) }
            }
        }
    }

    fun sendAlert(
        details: String,
        location: String,
        contact: String,
        priority: RequestPriority = RequestPriority.CRITICAL,
        module: EmergencyModule = EmergencyModule.SOS,
        onResult: (Outcome) -> Unit,
    ) {
        if (_state.value.sending) return
        val user = ServiceLocator.authRepository.currentUser
        if (user == null) {
            onResult(Outcome.FAILED)
            return
        }
        _state.update { it.copy(sending = true) }
        viewModelScope.launch {
            val profile = _state.value.profile
                ?: ServiceLocator.userRepository.getProfile(user.uid).getOrNull()
            val name = profile?.displayName
                ?: user.displayName
                ?: user.email?.substringBefore("@")
                ?: ""
            val effectiveLocation = location.ifBlank {
                _state.value.lastLocation
            }.orEmpty()
            val request = SupportRequest(
                id = ServiceLocator.requestRepository.newRequestId(),
                title = ServiceLocator.context.getString(R.string.sos_alert_default_title),
                details = details.ifBlank {
                    ServiceLocator.context.getString(R.string.sos_alert_details)
                },
                module = module,
                priority = priority,
                status = RequestStatus.OPEN,
                location = effectiveLocation,
                contact = contact.ifBlank { profile?.emergencyContactPhone.orEmpty() },
                createdByUid = user.uid,
                createdByName = name,
                createdAt = System.currentTimeMillis(),
                reportCount = 0,
                reportedBy = emptyList(),
            )

            val result = withTimeoutOrNull(8_000) {
                ServiceLocator.requestRepository.create(request)
            }
            _state.update { it.copy(sending = false) }
            when (result) {
                null -> onResult(Outcome.QUEUED)
                is DataResult.Success -> onResult(Outcome.SENT)
                is DataResult.Failure -> onResult(Outcome.FAILED)
            }
        }
    }
}
