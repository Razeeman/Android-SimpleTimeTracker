package com.example.util.simpletimetracker.feature_widget.goals.viewData

import com.example.util.simpletimetracker.core.mapper.GoalViewDataMapper
import com.example.util.simpletimetracker.feature_goals.api.GoalsRangeInteractor.GoalItem

data class WidgetGoalViewData(
    val owner: GoalViewDataMapper.Owner,
    val target: String,
    val progress: GoalItem?,
)