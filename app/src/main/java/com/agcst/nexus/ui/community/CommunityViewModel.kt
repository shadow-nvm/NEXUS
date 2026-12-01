package com.agcst.nexus.ui.community

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcst.nexus.R
import com.agcst.nexus.core.DataResult
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.connectivityFlow
import com.agcst.nexus.core.firestoreErrorRes
import com.agcst.nexus.data.model.EmergencyModule
import com.agcst.nexus.data.model.RequestPriority
import com.agcst.nexus.data.model.RequestStatus
import com.agcst.nexus.data.model.SupportRequest
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CommunityViewModel : ViewModel() {

    data class State(
        val loading: Boolean = true,
        val error: String? = null,
        val online: Boolean = true,
        val alerts: List<SupportRequest> = emptyList(),
        val filter: RequestStatus? = null,
        val currentUid: String? = ServiceLocator.authRepository.currentUser?.uid,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val messages: SharedFlow<Int> = _messages.asSharedFlow()

    private var allAlerts: List<SupportRequest> = emptyList()

    init {
        viewModelScope.launch {
            ServiceLocator.requestRepository.requestsFlow().collect { result ->
                when (result) {
                    is DataResult.Success -> {
                        allAlerts = result.data
                        _state.update {
                            it.copy(
                                loading = false,
                                error = null,
                                alerts = applyFilter(result.data, it.filter),
                            )
                        }
                    }

                    is DataResult.Failure -> _state.update {
                        it.copy(
                            loading = false,
                            error = ServiceLocator.context.getString(
                                firestoreErrorRes(result.cause),
                            ),
                        )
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

    fun setFilter(filter: RequestStatus?) {
        _state.update {
            it.copy(filter = filter, alerts = applyFilter(allAlerts, filter))
        }
    }

    fun refresh() {
        _state.update { it.copy(alerts = applyFilter(allAlerts, it.filter)) }
    }

    fun report(alert: SupportRequest) {
        val uid = ServiceLocator.authRepository.currentUser?.uid ?: return
        viewModelScope.launch {
            when (val result = ServiceLocator.requestRepository.report(alert.id, uid)) {
                is DataResult.Success -> _messages.tryEmit(
                    if (result.data) R.string.alert_reported else R.string.already_reported,
                )

                is DataResult.Failure -> _messages.tryEmit(R.string.alert_report_failed)
            }
        }
    }

    fun delete(alert: SupportRequest) {
        if (alert.createdByUid != ServiceLocator.authRepository.currentUser?.uid) return
        viewModelScope.launch {
            when (ServiceLocator.requestRepository.delete(alert.id)) {
                is DataResult.Success -> _messages.tryEmit(R.string.alert_deleted)
                is DataResult.Failure -> _messages.tryEmit(R.string.alert_delete_failed)
            }
        }
    }

    fun advance(alert: SupportRequest) {
        if (alert.createdByUid != ServiceLocator.authRepository.currentUser?.uid) return
        if (alert.status == RequestStatus.RESOLVED) return
        val next = if (alert.status == RequestStatus.OPEN) RequestStatus.IN_PROGRESS
        else RequestStatus.RESOLVED
        viewModelScope.launch {
            when (ServiceLocator.requestRepository.updateStatus(alert.id, next)) {
                is DataResult.Success -> _messages.tryEmit(R.string.saved)
                is DataResult.Failure -> _messages.tryEmit(R.string.error_generic)
            }
        }
    }

    fun postAlert(
        title: String,
        details: String,
        location: String,
        contact: String,
        priority: RequestPriority,
        module: EmergencyModule,
        onResult: (Boolean) -> Unit,
    ) {
        val user = ServiceLocator.authRepository.currentUser
        if (user == null) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val profile = ServiceLocator.userRepository.getProfile(user.uid).getOrNull()
            val name = profile?.displayName
                ?: user.displayName
                ?: user.email?.substringBefore("@")
                ?: ""
            val request = SupportRequest(
                id = ServiceLocator.requestRepository.newRequestId(),
                title = title,
                details = details,
                module = module,
                priority = priority,
                status = RequestStatus.OPEN,
                location = location,
                contact = contact,
                createdByUid = user.uid,
                createdByName = name,
                createdAt = System.currentTimeMillis(),
                reportCount = 0,
                reportedBy = emptyList(),
            )
            when (ServiceLocator.requestRepository.create(request)) {
                is DataResult.Success -> {
                    _messages.tryEmit(R.string.alert_posted)
                    onResult(true)
                }

                is DataResult.Failure -> {
                    _messages.tryEmit(R.string.alert_post_failed)
                    onResult(false)
                }
            }
        }
    }

    private fun applyFilter(
        alerts: List<SupportRequest>,
        filter: RequestStatus?,
    ): List<SupportRequest> = if (filter == null) alerts else alerts.filter { it.status == filter }
}
