package com.example.util.simpletimetracker.feature_statistics_detail.model

import com.example.util.simpletimetracker.domain.record.model.Range

class ChartBarDataRange(
    val legend: String,
    val rangeStart: Long,
    val rangeEnd: Long,
    // Period boundaries before the configured start-of-day shift, used for date labels.
    val calendarRange: Range,
)