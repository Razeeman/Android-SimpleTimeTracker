package com.example.util.simpletimetracker.domain.statistics.model

sealed interface StatisticsDetailSection {
    data object Overview : StatisticsDetailSection
    data object Records : StatisticsDetailSection
    data object Consistency : StatisticsDetailSection
    data object TimePatterns : StatisticsDetailSection
    data object RelatedActivities : StatisticsDetailSection
    data object Goals : StatisticsDetailSection
    data object TagValues : StatisticsDetailSection
    data object Breakdown : StatisticsDetailSection

    companion object {
        val defaultOrder: List<StatisticsDetailSection> by lazy {
            listOf(
                Overview,
                Records,
                Consistency,
                TimePatterns,
                RelatedActivities,
                Goals,
                TagValues,
                Breakdown,
            )
        }
    }
}
