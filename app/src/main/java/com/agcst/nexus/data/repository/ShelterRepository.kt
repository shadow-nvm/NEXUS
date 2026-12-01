package com.agcst.nexus.data.repository

import com.agcst.nexus.data.model.ShelterCatalog
import com.agcst.nexus.data.model.ShelterPlace

class ShelterRepository {

    val places: List<ShelterPlace> = ShelterCatalog.places

    fun search(query: String): List<ShelterPlace> {
        val needle = query.trim().lowercase()
        if (needle.isBlank()) return places
        return places.filter {
            it.title.lowercase().contains(needle) ||
                it.description.lowercase().contains(needle) ||
                it.category.name.lowercase().contains(needle)
        }
    }
}
