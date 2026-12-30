package com.example.util.simpletimetracker.feature_statistics_detail.mapper

import android.graphics.Color
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailBarChartViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailProgressBarViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailSeriesCalendarViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailSeriesChartViewData
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailViewData

fun StatisticsDetailViewData.Key.mapToViewData(
    items: List<StatisticsDetailViewData.Item<*>>,
): StatisticsDetailViewData {
    return StatisticsDetailViewData(
        key = this,
        data = items,
    )
}

fun ViewHolderType.mapItem(): StatisticsDetailViewData.Item<*> =
    StatisticsDetailViewData.Item(item = this)

fun List<ViewHolderType>.mapItems(): List<StatisticsDetailViewData.Item<*>> = this.map {
    when (it) {
        is StatisticsDetailBarChartViewData -> it.mapItem(forComparison = false)
        is StatisticsDetailSeriesChartViewData -> it.mapItem(forComparison = false)
        is StatisticsDetailSeriesCalendarViewData -> it.mapItem(forComparison = false)
        is StatisticsDetailProgressBarViewData -> it.mapItem()
        else -> it.mapItem()
    }
}

fun StatisticsDetailBarChartViewData.mapItem(
    forComparison: Boolean,
): StatisticsDetailViewData.Item<*> = this.mapItemInternal(forComparison) { copy(singleColor = it) }

fun StatisticsDetailSeriesChartViewData.mapItem(
    forComparison: Boolean,
): StatisticsDetailViewData.Item<*> = this.mapItemInternal(forComparison) { copy(color = it) }

fun StatisticsDetailSeriesCalendarViewData.mapItem(
    forComparison: Boolean,
): StatisticsDetailViewData.Item<*> = this.mapItemInternal(forComparison) { copy(color = it) }

fun StatisticsDetailProgressBarViewData.mapItem(): StatisticsDetailViewData.Item<*> =
    this.mapItemInternal(forComparison = false) { copy(color = it) }

private fun <T : ViewHolderType> T.mapItemInternal(
    forComparison: Boolean,
    itemProducer: T.(color: Int) -> T,
): StatisticsDetailViewData.Item<*> {
    return StatisticsDetailViewData.Item(
        item = this,
        itemProducer = { preview ->
            val color = if (forComparison) preview?.comparisonPreviewColor else preview?.previewColor
            this.itemProducer(color ?: Color.BLACK)
        },
    )
}
