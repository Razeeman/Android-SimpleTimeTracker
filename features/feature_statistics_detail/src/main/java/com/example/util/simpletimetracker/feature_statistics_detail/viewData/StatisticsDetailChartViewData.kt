package com.example.util.simpletimetracker.feature_statistics_detail.viewData

import com.example.util.simpletimetracker.domain.base.OneShotValue
import com.example.util.simpletimetracker.feature_views.barChart.BarChartView

data class StatisticsDetailChartViewData(
    val data: List<BarChartView.ViewData>,
    val legendSuffix: String,
    val addLegendToSelectedBar: Boolean,
    val shouldDrawHorizontalLegends: Boolean,
    val showSelectedBarOnStart: Boolean,
    val selectedBarPosition: Int?,
    val goalValues: List<Float>,
    val yAxisZoomed: Boolean,
    // TODO: Remove this flag. Assign singleColor only to charts that need a preview color
    // and use null to keep each bar's own color.
    val useSingleColor: Boolean,
    val drawRoundCaps: Boolean,
    val animate: OneShotValue<Boolean>,
)