package com.example.util.simpletimetracker.feature_statistics_detail.interactor

import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.domain.extension.addBetweenEach
import com.example.util.simpletimetracker.domain.statistics.model.StatisticsDetailSection
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.divider.DividerViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailHeaderViewData
import com.example.util.simpletimetracker.feature_statistics_detail.mapper.StatisticsDetailViewDataMapper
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
    private val viewDataMapper: StatisticsDetailViewDataMapper,
) {

    fun getContent(
        previewViewData: StatisticsDetailPreviewCompositeViewData.Preview?,
        delegates: List<StatisticsDetailViewModelDelegate>,
        sectionOrder: List<StatisticsDetailSection>,
    ): List<ViewHolderType> {
        val viewData = delegates
            .flatMap { it.getViewDataBlocks() }
            .associateBy { it.key }

        fun getItems(key: StatisticsDetailViewData.Key): List<ViewHolderType> {
            return viewData[key]?.data.orEmpty()
                .map { item -> item.itemProducer?.invoke(previewViewData) ?: item.item }
        }

        val previews = getItems(StatisticsDetailPreviewViewModelDelegate)

        val sections = sectionOrder.mapNotNull { section ->
            val items = getSectionBlocks(section).flatMap(::getItems)
            if (items.isEmpty()) null else section to items
        }.addBetweenEach(
            map = { (section, items) -> section.mapToHeaderViewData() + items },
            spacingProducer = { _, _, next -> next?.first?.mapToDividerViewData() },
        ).flatten()

        return previews + sections
    }

    private fun getSectionBlocks(section: StatisticsDetailSection): List<StatisticsDetailViewData.Key> {
        return when (section) {
            is StatisticsDetailSection.Overview -> listOf(
                StatisticsDetailStatsViewModelDelegate.Total,
                StatisticsDetailChartViewModelDelegate,
                StatisticsDetailDailyCalendarViewModelDelegate,
            )
            is StatisticsDetailSection.Records -> listOf(
                StatisticsDetailStatsViewModelDelegate.Details,
                StatisticsDetailDurationSplitViewModelDelegate,
            )
            is StatisticsDetailSection.Consistency -> listOf(
                StatisticsDetailStreaksViewModelDelegate,
            )
            is StatisticsDetailSection.TimePatterns -> listOf(
                StatisticsDetailSplitChartViewModelDelegate,
            )
            is StatisticsDetailSection.RelatedActivities -> listOf(
                StatisticsDetailNextActivitiesViewModelDelegate,
            )
            is StatisticsDetailSection.Goals -> listOf(
                StatisticsDetailGoalsViewModelDelegate,
            )
            is StatisticsDetailSection.TagValues -> listOf(
                StatisticsDetailTagValueViewModelDelegate,
            )
            is StatisticsDetailSection.Breakdown -> listOf(
                StatisticsDetailDataDistributionViewModelDelegate,
            )
        }
    }

    private fun StatisticsDetailSection.mapToHeaderViewData(): List<StatisticsDetailHeaderViewData> {
        val textResId = viewDataMapper.mapSectionTitleRes(this)
        return StatisticsDetailHeaderViewData(
            section = this,
            text = resourceRepo.getString(textResId),
        ).let(::listOf)
    }

    private fun StatisticsDetailSection.mapToDividerViewData(): List<DividerViewData> {
        return listOf(DividerViewData(id = this.hashCode().toLong()))
    }
}