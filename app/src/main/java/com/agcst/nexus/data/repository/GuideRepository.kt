package com.agcst.nexus.data.repository

import com.agcst.nexus.data.model.GuideCatalog
import com.agcst.nexus.data.model.GuideCategory
import com.agcst.nexus.data.model.GuideTopic

class GuideRepository {

    val topics: List<GuideTopic> = GuideCatalog.topics

    val total: Int
        get() = topics.size

    fun topic(id: String?): GuideTopic? = GuideCatalog.topic(id)

    fun search(query: String, category: GuideCategory?): List<GuideTopic> {
        val needle = query.trim().lowercase()
        return topics.filter { topic ->
            val categoryMatches = category == null || topic.category == category
            val queryMatches = needle.isBlank() || topic.searchableText.contains(needle)
            categoryMatches && queryMatches
        }
    }
}
