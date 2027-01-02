package com.example.util.simpletimetracker.feature_widget.goals.viewData

import com.example.util.simpletimetracker.feature_goals.api.GoalsRangeInteractor.GoalItem
import com.example.util.simpletimetracker.feature_goals.api.GoalsRangeInteractor.TotalRangeProgress

data class WidgetGoalsViewData(
    val items: List<GoalItem>,
    val dailyProgress: TotalRangeProgress?,
    val emptyMessage: String,
    val date: String,
)