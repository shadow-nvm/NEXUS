package com.agcst.nexus.ui.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.data.model.GuideCategory
import com.agcst.nexus.data.model.GuideTopic
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class GuideViewModel : ViewModel() {

    data class State(
        val query: String = "",
        val category: GuideCategory? = null,
        val topics: List<GuideTopic> = emptyList(),
        val readIds: Set<String> = emptySet(),
    )

    private val query = MutableStateFlow("")
    private val category = MutableStateFlow<GuideCategory?>(null)
    private val readIds = MutableStateFlow(ServiceLocator.prefs.readGuides())

    val state: StateFlow<State> = combine(query, category, readIds) { q, c, read ->
        State(
            query = q,
            category = c,
            topics = ServiceLocator.guideRepository.search(q, c),
            readIds = read,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = State(topics = ServiceLocator.guideRepository.topics),
    )

    fun setQuery(value: String) {
        query.value = value
    }

    fun setCategory(value: GuideCategory?) {
        category.value = value
    }

    fun markRead(id: String) {
        ServiceLocator.prefs.markGuideRead(id)
        readIds.value = ServiceLocator.prefs.readGuides()
    }

    fun readCount(): Int = readIds.value.size
}
