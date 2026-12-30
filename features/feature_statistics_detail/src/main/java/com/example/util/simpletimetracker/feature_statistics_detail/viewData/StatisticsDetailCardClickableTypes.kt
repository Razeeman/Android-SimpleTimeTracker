package com.example.util.simpletimetracker.feature_statistics_detail.viewData

import com.example.util.simpletimetracker.domain.record.model.Range

object StatisticsDetailClickableTracked : StatisticsDetailCardInternalViewData.ClickableType

data class StatisticsDetailClickablePeriod(
    val range: Range,
) : StatisticsDetailCardInternalViewData.ClickableType

data class StatisticsDetailClickablePopup(
    val message: String,
    val dayTimestamp: Long? = null,
) : StatisticsDetailCardInternalViewData.ClickableType
