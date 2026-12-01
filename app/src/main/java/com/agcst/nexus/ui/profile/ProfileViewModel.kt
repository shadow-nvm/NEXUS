package com.agcst.nexus.ui.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcst.nexus.R
import com.agcst.nexus.core.DataResult
import com.agcst.nexus.core.HazardNotifications
import com.agcst.nexus.core.HazardScheduler
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.firestoreErrorRes
import com.agcst.nexus.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfileViewModel : ViewModel() {

    data class State(
        val loading: Boolean = true,
        val error: String? = null,
        val profile: UserProfile? = null,
        val ownAlerts: Int = 0,
        val reportsReceived: Int = 0,
        val guidesRead: Int = ServiceLocator.prefs.readGuides().size,
        val totalGuides: Int = ServiceLocator.guideRepository.total,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val messages: SharedFlow<Int> = _messages.asSharedFlow()

    private var repairAttempted = false

    init {
        val uid = ServiceLocator.authRepository.currentUser?.uid
        if (uid == null) {
            _state.update { it.copy(loading = false) }
        } else {
            viewModelScope.launch {
                ServiceLocator.userRepository.profileFlow(uid).collect { result ->
                    when (result) {
                        is DataResult.Success -> {
                            val profile = result.data
                            if (profile != null) {
                                _state.update {
                                    it.copy(profile = profile, loading = false, error = null)
                                }
                            } else {
                                repair()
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
                ServiceLocator.requestRepository.requestsFlow().collect { result ->
                    if (result is DataResult.Success) {
                        val own = result.data.filter { it.createdByUid == uid }
                        _state.update {
                            it.copy(
                                ownAlerts = own.size,
                                reportsReceived = own.sumOf { alert -> alert.reportCount },
                            )
                        }
                    }
                }
            }
        }
    }

    private fun repair() {
        if (repairAttempted) return
        repairAttempted = true
        val user = ServiceLocator.authRepository.currentUser ?: return
        viewModelScope.launch {
            when (val result = ServiceLocator.userRepository.ensureProfile(user)) {
                is DataResult.Success -> _state.update {
                    it.copy(profile = result.data, loading = false)
                }

                is DataResult.Failure -> _state.update {
                    it.copy(
                        loading = false,
                        error = ServiceLocator.context.getString(R.string.profile_load_failed),
                    )
                }
            }
        }
    }

    fun refreshGuideProgress() {
        _state.update {
            it.copy(
                guidesRead = ServiceLocator.prefs.readGuides().size,
                totalGuides = ServiceLocator.guideRepository.total,
            )
        }
    }

    fun saveProfile(profile: UserProfile, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            when (ServiceLocator.userRepository.saveProfile(profile)) {
                is DataResult.Success -> {
                    _messages.tryEmit(R.string.profile_saved)
                    onResult(true)
                }

                is DataResult.Failure -> {
                    _messages.tryEmit(R.string.profile_save_failed)
                    onResult(false)
                }
            }
        }
    }

    fun onPhotoPicked(uri: Uri) {
        val profile = _state.value.profile ?: return
        viewModelScope.launch {
            // Decode, scale and write the picked photo off the main thread.
            val path = withContext(Dispatchers.IO) {
                ServiceLocator.avatarStore.save(profile.uid, uri)
            }
            if (path == null) {
                _messages.tryEmit(R.string.photo_failed)
                return@launch
            }
            val updated = profile.copy(profilePhotoUri = path)
            when (ServiceLocator.userRepository.saveProfile(updated)) {
                is DataResult.Success -> _state.update { it.copy(profile = updated) }
                is DataResult.Failure -> _messages.tryEmit(R.string.photo_failed)
            }
        }
    }

    fun removePhoto() {
        val profile = _state.value.profile ?: return
        ServiceLocator.avatarStore.delete(profile.uid)
        val updated = profile.copy(profilePhotoUri = "")
        _state.update { it.copy(profile = updated) }
        viewModelScope.launch {
            ServiceLocator.userRepository.saveProfile(updated)
        }
    }

    fun signOut() {
        ServiceLocator.authRepository.signOut()
        ServiceLocator.prefs.clearSessionPreferences()
        HazardScheduler.cancel(ServiceLocator.context)
        HazardNotifications.cancel(ServiceLocator.context)
    }
}
