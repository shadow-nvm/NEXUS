package com.agcst.nexus.ui.home

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcst.nexus.R
import com.agcst.nexus.core.DataResult
import com.agcst.nexus.core.HazardScheduler
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.connectivityFlow
import com.agcst.nexus.core.firestoreErrorRes
import com.agcst.nexus.core.isOnline
import com.agcst.nexus.data.model.EmergencyModule
import com.agcst.nexus.data.model.HazardAlert
import com.agcst.nexus.data.model.RequestStatus
import com.agcst.nexus.data.model.UserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel : ViewModel() {

    enum class NextAction(
        @StringRes val titleRes: Int,
        @StringRes val descriptionRes: Int,
        @StringRes val actionRes: Int,
    ) {
        PROFILE(
            R.string.next_profile_title,
            R.string.next_profile_desc,
            R.string.next_profile_action,
        ),
        CONTACTS(
            R.string.next_contact_title,
            R.string.next_contact_desc,
            R.string.next_contact_action,
        ),
        GUIDES(
            R.string.next_guide_title,
            R.string.next_guide_desc,
            R.string.next_guide_action,
        ),
        HAZARDS(
            R.string.next_hazard_title,
            R.string.next_hazard_desc,
            R.string.next_hazard_action,
        ),
    }

    data class State(
        val loading: Boolean = true,
        val error: String? = null,
        val online: Boolean = true,
        val profile: UserProfile? = null,
        val modules: List<EmergencyModule> = EmergencyModule.dashboardModules,
        val nextAction: NextAction? = NextAction.PROFILE,
        val liveAlerts: List<com.agcst.nexus.data.model.SupportRequest> = emptyList(),
        val openCount: Int = 0,
        val criticalCount: Int = 0,
        val sheltersCount: Int = 0,
        val readGuides: Int = 0,
        val totalGuides: Int = 0,
        val hazards: List<HazardAlert> = emptyList(),
        val hazardsLoading: Boolean = false,
        val hazardNotice: String? = null,
        val hazardLocation: String? = ServiceLocator.prefs.lastLocationLabel,
        val hazardUpdatedAt: Long = ServiceLocator.prefs.hazardCacheAt,
        val hazardRadiusKm: Int = ServiceLocator.prefs.emergencyRadiusKm,
        val hazardSetupNeeded: Boolean = ServiceLocator.prefs.lastLatitude == null ||
            ServiceLocator.prefs.lastLongitude == null,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val jobs = mutableListOf<Job>()
    private var profileRepairAttempted = false
    private var hazardRequestVersion = 0

    init {
        startCollectors()
        refreshGuideProgress()
        loadCachedHazards()
        refreshHazards(force = false)
    }

    fun startCollectors() {
        jobs.forEach { it.cancel() }
        jobs.clear()

        val uid = ServiceLocator.authRepository.currentUser?.uid
        if (uid == null) {
            _state.update { it.copy(loading = false, error = "No signed-in account.") }
            return
        }

        jobs += viewModelScope.launch {
            ServiceLocator.userRepository.profileFlow(uid).collect { result ->
                when (result) {
                    is DataResult.Success -> {
                        val profile = result.data
                        if (profile != null) {
                            _state.update { current ->
                                current.copy(
                                    profile = profile,
                                    loading = false,
                                    error = null,
                                    modules = EmergencyModule.forRole(profile.role),
                                    nextAction = nextActionFor(profile, current.readGuides),
                                )
                            }
                        } else {
                            repairProfile()
                            _state.update {
                                it.copy(
                                    loading = false,
                                    modules = EmergencyModule.dashboardModules,
                                    nextAction = NextAction.PROFILE,
                                )
                            }
                        }
                    }

                    is DataResult.Failure -> {
                        _state.update {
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
        }

        jobs += viewModelScope.launch {
            ServiceLocator.requestRepository.requestsFlow().collect { result ->
                when (result) {
                    is DataResult.Success -> {
                        val alerts = result.data
                        _state.update {
                            it.copy(
                                loading = false,
                                error = null,
                                liveAlerts = alerts
                                    .filter { alert -> alert.status != RequestStatus.RESOLVED }
                                    .take(3),
                                openCount = alerts.count { alert -> alert.status == RequestStatus.OPEN },
                                criticalCount = alerts.count { alert ->
                                    alert.priority == com.agcst.nexus.data.model.RequestPriority.CRITICAL &&
                                        alert.status != RequestStatus.RESOLVED
                                },
                                sheltersCount = ServiceLocator.shelterRepository.places.size,
                                totalGuides = ServiceLocator.guideRepository.total,
                                nextAction = nextActionFor(it.profile, it.readGuides),
                            )
                        }
                    }

                    is DataResult.Failure -> {
                        _state.update {
                            it.copy(
                                loading = false,
                                error = it.error ?: ServiceLocator.context.getString(
                                    firestoreErrorRes(result.cause),
                                ),
                            )
                        }
                    }
                }
            }
        }

        jobs += viewModelScope.launch {
            ServiceLocator.context.connectivityFlow().collect { online ->
                _state.update { current ->
                    val offlineNotice = current.hazardNotice ==
                        ServiceLocator.context.getString(R.string.hazard_offline_cache) ||
                        current.hazardNotice ==
                        ServiceLocator.context.getString(R.string.hazard_offline_empty)
                    current.copy(
                        online = online,
                        hazardNotice = when {
                            !online || !offlineNotice -> current.hazardNotice
                            current.hazards.isEmpty() ->
                                ServiceLocator.context.getString(R.string.hazard_none_nearby)
                            else -> null
                        },
                    )
                }
                if (online) refreshHazards(force = false)
            }
        }
    }

    private fun repairProfile() {
        if (profileRepairAttempted) return
        profileRepairAttempted = true
        val user = ServiceLocator.authRepository.currentUser ?: return
        viewModelScope.launch {
            when (val result = ServiceLocator.userRepository.ensureProfile(user)) {
                is DataResult.Success -> _state.update {
                    it.copy(
                        profile = result.data,
                        modules = EmergencyModule.forRole(result.data.role),
                        nextAction = nextActionFor(result.data, it.readGuides),
                    )
                }

                is DataResult.Failure -> {
                    _state.update {
                        it.copy(
                            error = ServiceLocator.context.getString(R.string.profile_missing_hint),
                        )
                    }
                }
            }
        }
    }

    fun refreshGuideProgress() {
        _state.update {
            val read = ServiceLocator.prefs.readGuides().size
            it.copy(
                readGuides = read,
                totalGuides = ServiceLocator.guideRepository.total,
                nextAction = nextActionFor(it.profile, read),
            )
        }
    }

    /** Re-reads location, radius and notification choices after returning from Settings. */
    fun refreshLocalSettings() {
        val prefs = ServiceLocator.prefs
        val hasArea = prefs.lastLatitude != null && prefs.lastLongitude != null
        val cached = HazardAlert.decode(prefs.hazardCacheJson)
        _state.update { current ->
            val cacheAdvanced = hasArea &&
                prefs.hazardCacheAt > 0L &&
                prefs.hazardCacheAt > current.hazardUpdatedAt &&
                !current.hazardsLoading
            current.copy(
                hazards = when {
                    !hasArea || prefs.hazardCacheAt == 0L -> emptyList()
                    cacheAdvanced -> cached
                    else -> current.hazards
                },
                hazardLocation = prefs.lastLocationLabel,
                hazardUpdatedAt = when {
                    cacheAdvanced -> prefs.hazardCacheAt
                    prefs.hazardCacheAt == 0L -> 0L
                    else -> current.hazardUpdatedAt
                },
                hazardRadiusKm = prefs.emergencyRadiusKm,
                hazardSetupNeeded = !hasArea,
                hazardNotice = when {
                    !hasArea -> null
                    cacheAdvanced && cached.isEmpty() ->
                        ServiceLocator.context.getString(R.string.hazard_none_nearby)
                    cacheAdvanced -> null
                    else -> current.hazardNotice
                },
                nextAction = nextActionFor(current.profile, current.readGuides),
            )
        }
        refreshHazards(force = false)
    }

    fun refreshHazards(force: Boolean = false) {
        val prefs = ServiceLocator.prefs
        val latitude = prefs.lastLatitude
        val longitude = prefs.lastLongitude
        if (latitude == null || longitude == null) {
            hazardRequestVersion++
            _state.update {
                it.copy(
                    hazards = emptyList(),
                    hazardsLoading = false,
                    hazardNotice = null,
                    hazardSetupNeeded = true,
                    hazardLocation = prefs.lastLocationLabel,
                    hazardRadiusKm = prefs.emergencyRadiusKm,
                )
            }
            return
        }
        if (_state.value.hazardsLoading) return

        val cacheAt = prefs.hazardCacheAt
        if (!force && cacheAt > 0L && System.currentTimeMillis() - cacheAt < CACHE_TTL_MS) return

        if (!ServiceLocator.context.isOnline()) {
            _state.update {
                it.copy(
                    hazardSetupNeeded = false,
                    hazardLocation = prefs.lastLocationLabel,
                    hazardRadiusKm = prefs.emergencyRadiusKm,
                    hazardNotice = if (it.hazards.isNotEmpty()) {
                        ServiceLocator.context.getString(R.string.hazard_offline_cache)
                    } else {
                        ServiceLocator.context.getString(R.string.hazard_offline_empty)
                    },
                )
            }
            return
        }

        val radiusKm = prefs.emergencyRadiusKm
        val requestVersion = ++hazardRequestVersion
        viewModelScope.launch {
            _state.update {
                it.copy(
                    hazardsLoading = true,
                    hazardNotice = null,
                    hazardSetupNeeded = false,
                    hazardLocation = prefs.lastLocationLabel,
                    hazardRadiusKm = radiusKm,
                )
            }
            val alerts = runCatching {
                ServiceLocator.hazardRepository.fetchNearby(
                    latitude = latitude.toDouble(),
                    longitude = longitude.toDouble(),
                    radiusKm = radiusKm,
                )
            }.getOrNull()
            // A newer area/radius request superseded this one.
            if (requestVersion != hazardRequestVersion) return@launch
            // Settings can change the radius while this request is in flight.
            if (prefs.lastLatitude != latitude ||
                prefs.lastLongitude != longitude ||
                prefs.emergencyRadiusKm != radiusKm
            ) {
                _state.update { it.copy(hazardsLoading = false) }
                refreshHazards(force = true)
                return@launch
            }

            if (alerts == null) {
                _state.update {
                    it.copy(
                        hazardsLoading = false,
                        hazardNotice = ServiceLocator.context.getString(
                            if (it.hazards.isEmpty()) {
                                R.string.hazard_fetch_failed_empty
                            } else {
                                R.string.hazard_fetch_failed
                            },
                        ),
                    )
                }
            } else {
                val now = System.currentTimeMillis()
                prefs.hazardCacheJson = HazardAlert.encode(alerts)
                prefs.hazardCacheAt = now
                _state.update {
                    it.copy(
                        hazards = alerts,
                        hazardsLoading = false,
                        hazardUpdatedAt = now,
                        hazardNotice = if (alerts.isEmpty()) {
                            ServiceLocator.context.getString(R.string.hazard_none_nearby)
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }

    /**
     * Reads one foreground location fix, stores it for background checks and turns on
     * notifications for the saved area.
     */
    fun enableHazardWatch(onResult: (Boolean) -> Unit) {
        if (_state.value.hazardsLoading) return
        viewModelScope.launch {
            _state.update { it.copy(hazardsLoading = true) }
            val fix = runCatching {
                ServiceLocator.locationRepository.currentPlace()
            }.getOrNull()
            if (fix == null) {
                _state.update { it.copy(hazardsLoading = false) }
                onResult(false)
                return@launch
            }

            val prefs = ServiceLocator.prefs
            // The saved list belongs to the old area until the new fetch completes.
            prefs.saveArea(fix.label, fix.latitude, fix.longitude)
            prefs.notificationsEnabled = true
            HazardScheduler.schedule(ServiceLocator.context, runNow = true)

            _state.update {
                it.copy(
                    hazards = emptyList(),
                    hazardsLoading = false,
                    hazardUpdatedAt = 0L,
                    hazardNotice = null,
                    hazardLocation = fix.label,
                    hazardSetupNeeded = false,
                    hazardRadiusKm = prefs.emergencyRadiusKm,
                    nextAction = nextActionFor(it.profile, it.readGuides),
                )
            }
            refreshHazards(force = true)
            onResult(true)
        }
    }

    private fun loadCachedHazards() {
        val prefs = ServiceLocator.prefs
        val hasArea = prefs.lastLatitude != null && prefs.lastLongitude != null
        val hasCache = hasArea && prefs.hazardCacheAt > 0L
        val cached = HazardAlert.decode(prefs.hazardCacheJson)
        _state.update {
            it.copy(
                hazards = when {
                    !hasCache -> emptyList()
                    it.hazards.isEmpty() -> cached
                    else -> it.hazards
                },
                hazardUpdatedAt = prefs.hazardCacheAt,
                hazardLocation = prefs.lastLocationLabel,
                hazardRadiusKm = prefs.emergencyRadiusKm,
                hazardSetupNeeded = !hasArea,
                hazardNotice = if (hasCache && cached.isEmpty()) {
                    ServiceLocator.context.getString(R.string.hazard_none_nearby)
                } else {
                    it.hazardNotice
                },
            )
        }
    }

    private fun nextActionFor(profile: UserProfile?, readGuides: Int): NextAction? {
        if (profile == null) return NextAction.PROFILE
        if (profile.phone.isBlank() ||
            profile.city.isBlank() ||
            profile.emergencyContactPhone.isBlank()
        ) {
            return NextAction.PROFILE
        }
        if (profile.personalContacts.isEmpty()) return NextAction.CONTACTS
        if (readGuides < ServiceLocator.guideRepository.total) return NextAction.GUIDES
        // Only suggest setup before an area has ever been saved. If someone deliberately
        // turns notifications off in Settings, do not keep nagging them on Home.
        if (ServiceLocator.prefs.lastLatitude == null ||
            ServiceLocator.prefs.lastLongitude == null
        ) {
            return NextAction.HAZARDS
        }
        return null
    }

    fun retry() {
        _state.update { it.copy(loading = true, error = null) }
        // Allow the profile repair to run again after a transient failure.
        profileRepairAttempted = false
        startCollectors()
        refreshHazards(force = true)
    }

    private companion object {
        const val CACHE_TTL_MS = 15 * 60 * 1000L
    }
}
