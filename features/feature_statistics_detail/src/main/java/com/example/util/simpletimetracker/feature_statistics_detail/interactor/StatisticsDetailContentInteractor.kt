package com.example.util.simpletimetracker.feature_statistics_detail.interactor

import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.domain.extension.addBetweenEach
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.divider.DividerViewData
import com.example.util.simpletimetracker.feature_statistics_detail.R
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailHeaderViewData
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailPreviewCompositeViewData
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailViewData
import com.example.util.simpletimetracker.feature_statistics_detail.viewModel.delegate.StatisticsDetailChartViewModelDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.viewModel.delegate.StatisticsDetailDailyCalendarViewModelDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.viewModel.delegate.StatisticsDetailDataDistributionViewModelDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.viewModel.delegate.StatisticsDetailDurationSplitViewModelDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.viewModel.delegate.StatisticsDetailGoalsViewModelDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.viewModel.delegate.StatisticsDetailNextActivitiesViewModelDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.viewModel.delegate.StatisticsDetailPreviewViewModelDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.viewModel.delegate.StatisticsDetailSplitChartViewModelDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.viewModel.delegate.StatisticsDetailStatsViewModelDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.viewModel.delegate.StatisticsDetailStreaksViewModelDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.viewModel.delegate.StatisticsDetailTagValueViewModelDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.viewModel.delegate.StatisticsDetailViewModelDelegate
import javax.inject.Inject

class StatisticsDetailContentInteractor @Inject constructor(
    private val resourceRepo: ResourceRepo,
) {

    fun getContent(
        previewViewData: StatisticsDetailPreviewCompositeViewData.Preview?,
        delegates: List<StatisticsDetailViewModelDelegate>,
    ): List<ViewHolderType> {
        val viewData = delegates
            .flatMap { it.getViewDataBlocks() }
            .associateBy { it.key }

        fun getItems(key: StatisticsDetailViewData.Key): List<ViewHolderType> {
            return viewData[key]?.data.orEmpty()
                .map { item -> item.itemProducer?.invoke(previewViewData) ?: item.item }
        }

        val previews = getItems(StatisticsDetailPreviewViewModelDelegate)

        val sections = getBlockOrder().mapNotNull { (section, blocks) ->
            val items = blocks.flatMap(::getItems)
            if (items.isEmpty()) null else section to items
        }.addBetweenEach(
            map = { (section, items) -> section.mapToHeaderViewData() + items },
            spacingProducer = { _, _, next -> next?.first?.mapToDividerViewData() },
        ).flatten()

        return previews + sections
    }

    private fun getBlockOrder(): List<Pair<Section, List<StatisticsDetailViewData.Key>>> {
        return listOf(
            Section.Overview to listOf(
                StatisticsDetailStatsViewModelDelegate.Total,
                StatisticsDetailChartViewModelDelegate,
                StatisticsDetailDailyCalendarViewModelDelegate,
            ),
            Section.Records to listOf(
                StatisticsDetailStatsViewModelDelegate.Details,
                StatisticsDetailDurationSplitViewModelDelegate,
            ),
            Section.Consistency to listOf(
                StatisticsDetailStreaksViewModelDelegate,
            ),
            Section.TimePatterns to listOf(
                StatisticsDetailSplitChartViewModelDelegate,
            ),
            Section.RelatedActivities to listOf(
                StatisticsDetailNextActivitiesViewModelDelegate,
            ),
            Section.Goals to listOf(
                StatisticsDetailGoalsViewModelDelegate,
            ),
            Section.TagValues to listOf(
                StatisticsDetailTagValueViewModelDelegate,
            ),
            Section.Breakdown to listOf(
                StatisticsDetailDataDistributionViewModelDelegate,
            ),
        )
    }

    private fun mapSectionTitle(section: Section): String {
        val titleRes = when (section) {
            is Section.Overview -> R.string.statistics_detail_section_overview
            is Section.Records -> R.string.statistics_detail_section_records
            is Section.Consistency -> R.string.statistics_detail_section_consistency
            is Section.TimePatterns -> R.string.statistics_detail_section_time_patterns
            is Section.RelatedActivities -> R.string.statistics_detail_section_related_activities
            is Section.Goals -> R.string.statistics_detail_section_goals
            is Section.TagValues -> R.string.statistics_detail_tag_values_hint
            is Section.Breakdown -> R.string.statistics_detail_section_breakdown
        }
        return resourceRepo.getString(titleRes)
    }

    private fun Section.mapToHeaderViewData(): List<StatisticsDetailHeaderViewData> {
        return StatisticsDetailHeaderViewData(
            sectionId = hashCode().toLong(),
            text = mapSectionTitle(this),
        ).let(::listOf)
    }

    private fun Section.mapToDividerViewData(): List<DividerViewData> {
        return listOf(DividerViewData(id = this.hashCode().toLong()))
    }

    private sealed interface Section {
        data object Overview : Section
        data object Records : Section
        data object Consistency : Section
        data object TimePatterns : Section
        data object RelatedActivities : Section
        data object Goals : Section
        data object TagValues : Section
        data object Breakdown : Section
    }
}