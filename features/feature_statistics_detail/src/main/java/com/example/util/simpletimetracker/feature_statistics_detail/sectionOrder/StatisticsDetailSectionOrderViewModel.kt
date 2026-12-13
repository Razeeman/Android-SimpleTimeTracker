package com.example.util.simpletimetracker.feature_statistics_detail.sectionOrder

import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.example.util.simpletimetracker.core.base.BaseViewModel
import com.example.util.simpletimetracker.core.extension.lazySuspend
import com.example.util.simpletimetracker.core.extension.set
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.domain.statistics.model.StatisticsDetailSection
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_statistics_detail.interactor.StatisticsDetailSectionOrderInteractor
import com.example.util.simpletimetracker.feature_statistics_detail.mapper.StatisticsDetailViewDataMapper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StatisticsDetailSectionOrderViewModel @Inject constructor(
    private val prefsInteractor: PrefsInteractor,
    private val sectionOrderInteractor: StatisticsDetailSectionOrderInteractor,
    private val viewDataMapper: StatisticsDetailViewDataMapper,
) : BaseViewModel() {

    val viewData: LiveData<List<ViewHolderType>> by lazySuspend { loadViewData() }

    private var lastSavedOrder: List<StatisticsDetailSection>? = null
    private var newOrder: List<StatisticsDetailSection>? = null

    fun onItemsMoved(items: List<ViewHolderType>) {
        newOrder = items.mapNotNull { (it as? StatisticsDetailSectionOrderViewData)?.section }
        updateViewData()
    }

    fun onDefaultClick() {
        newOrder = StatisticsDetailSection.defaultOrder
        updateViewData()
    }

    fun onDismiss() {
        val order = newOrder ?: return

        MainScope().launch {
            if (order == lastSavedOrder) return@launch

            // An empty saved order makes preferences fall back to the default section order.
            val storedOrder = order.takeUnless { it == StatisticsDetailSection.defaultOrder }.orEmpty()
            prefsInteractor.setStatisticsDetailSectionOrder(storedOrder)
            lastSavedOrder = order
            sectionOrderInteractor.sendUpdate()
        }
    }

    private fun updateViewData() = viewModelScope.launch {
        viewData.set(loadViewData())
    }

    private suspend fun loadViewData(): List<ViewHolderType> {
        if (newOrder == null) {
            newOrder = prefsInteractor.getStatisticsDetailSectionOrder()
            lastSavedOrder = newOrder
        }

        return newOrder?.map { section ->
            StatisticsDetailSectionOrderViewData(
                section = section,
                titleRes = viewDataMapper.mapSectionTitleRes(section),
            )
        }.orEmpty()
    }
}
