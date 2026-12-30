package com.example.util.simpletimetracker.feature_statistics_detail.viewModel.delegate

import androidx.lifecycle.LiveData
import com.example.util.simpletimetracker.core.base.ViewModelDelegate
import com.example.util.simpletimetracker.core.extension.lazySuspend
import com.example.util.simpletimetracker.core.extension.set
import com.example.util.simpletimetracker.feature_statistics_detail.interactor.StatisticsDetailStatsInteractor
import com.example.util.simpletimetracker.feature_statistics_detail.interactor.StatisticsDetailStatsInteractor.StatsViewData
import com.example.util.simpletimetracker.feature_statistics_detail.mapper.mapItem
import com.example.util.simpletimetracker.feature_statistics_detail.mapper.mapItems
import com.example.util.simpletimetracker.feature_statistics_detail.mapper.mapToViewData
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailViewData
import kotlinx.coroutines.launch
import javax.inject.Inject

class StatisticsDetailStatsViewModelDelegate @Inject constructor(
    private val statsInteractor: StatisticsDetailStatsInteractor,
) : StatisticsDetailViewModelDelegate, ViewModelDelegate() {

    private val viewData: LiveData<StatsViewData?> by lazySuspend {
        loadEmptyViewData().also { parent?.updateContent() }
    }

    private var parent: StatisticsDetailViewModelDelegate.Parent? = null

    override fun attach(parent: StatisticsDetailViewModelDelegate.Parent) {
        this.parent = parent
    }

    override fun getViewDataBlocks(): List<StatisticsDetailViewData> {
        val data = viewData.value ?: return emptyList()
        return listOf(
            Total.mapToViewData(listOf(data.total.mapItem())),
            Details.mapToViewData(data.details.mapItems()),
        )
    }

    override fun updateViewData(animate: Boolean) {
        delegateScope.launch {
            viewData.set(loadViewData())
            parent?.updateContent()
        }
    }

    private fun loadEmptyViewData(): StatsViewData {
        return statsInteractor.getEmptyStatsViewData()
    }

    private suspend fun loadViewData(): StatsViewData? {
        val parent = parent ?: return null

        return statsInteractor.getStatsViewData(
            records = parent.records,
            compareRecords = parent.compareRecords,
            showComparison = parent.comparisonFilter.isNotEmpty(),
            rangeLength = parent.rangeLength,
            rangePosition = parent.rangePosition,
        )
    }

    object Total : StatisticsDetailViewData.Key

    object Details : StatisticsDetailViewData.Key
}