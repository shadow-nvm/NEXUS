package com.agcst.nexus.ui.shelters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcst.nexus.R
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.data.model.ShelterCategory
import com.agcst.nexus.data.model.ShelterPlace
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SheltersViewModel : ViewModel() {

    data class State(
        val query: String = "",
        val category: ShelterCategory? = null,
        val places: List<ShelterPlace> = ServiceLocator.shelterRepository.places,
        val locationLabel: String? = null,
        val latitude: Double? = null,
        val longitude: Double? = null,
        val locating: Boolean = false,
    )

    private val _state = MutableStateFlow(
        State(
            locationLabel = ServiceLocator.prefs.lastLocationLabel,
            latitude = ServiceLocator.prefs.lastLatitude?.toDouble(),
            longitude = ServiceLocator.prefs.lastLongitude?.toDouble(),
        ),
    )
    val state: StateFlow<State> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 2)
    val messages: SharedFlow<Int> = _messages.asSharedFlow()

    fun setQuery(value: String) {
        _state.update { current ->
            current.copy(query = value, places = filter(value, current.category))
        }
    }

    fun setCategory(value: ShelterCategory?) {
        _state.update { current ->
            current.copy(category = value, places = filter(current.query, value))
        }
    }

    fun locate() {
        if (_state.value.locating) return
        if (!ServiceLocator.locationRepository.hasPermission()) {
            _messages.tryEmit(R.string.location_permission_needed)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(locating = true) }
            val fix = ServiceLocator.locationRepository.currentPlace()
            if (fix == null) {
                _state.update { it.copy(locating = false) }
                _messages.tryEmit(R.string.location_unavailable)
            } else {
                ServiceLocator.prefs.saveArea(fix.label, fix.latitude, fix.longitude)
                _state.update {
                    it.copy(
                        locating = false,
                        locationLabel = fix.label,
                        latitude = fix.latitude,
                        longitude = fix.longitude,
                    )
                }
            }
        }
    }

    fun refresh() {
        _state.update { it.copy(places = filter(it.query, it.category)) }
    }

    private fun filter(query: String, category: ShelterCategory?): List<ShelterPlace> =
        ServiceLocator.shelterRepository.search(query).filter {
            category == null || it.category == category
        }
}
