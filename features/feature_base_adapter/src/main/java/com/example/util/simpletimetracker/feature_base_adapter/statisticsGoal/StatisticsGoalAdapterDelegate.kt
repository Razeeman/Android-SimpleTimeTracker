package com.example.util.simpletimetracker.feature_base_adapter.statisticsGoal

import com.example.util.simpletimetracker.feature_base_adapter.createRecyclerBindingAdapterDelegate
import com.example.util.simpletimetracker.feature_views.StatisticsGoalView
import com.example.util.simpletimetracker.feature_views.extension.setOnClickWith
import com.example.util.simpletimetracker.feature_base_adapter.databinding.ItemStatisticsGoalLayoutBinding as Binding
import com.example.util.simpletimetracker.feature_base_adapter.statisticsGoal.StatisticsGoalViewData as ViewData

fun createStatisticsGoalAdapterDelegate(
    onItemClick: (ViewData) -> Unit,
) = createRecyclerBindingAdapterDelegate<ViewData, Binding>(
    Binding::inflate,
) { binding, item, _ ->

    binding.viewStatisticsGoalItem.apply {
        item as ViewData
        bindGoal(item)
        setOnClickWith(item, onItemClick)
    }
}

fun StatisticsGoalView.bindGoal(item: ViewData) {
    itemColor = item.color
    itemName = item.name
    itemRemaining = item.goal.remaining
    itemProgress = item.goal.percent.coerceIn(0L, 100L).toInt()
    setCurrentValue(item.goal.goalCurrent, item.goal.goalPercent)
    setGoalTarget(item.goal.goal, item.goal.estimate)
    itemGoalState = item.goal.goalState

    if (item.icon != null) {
        itemIconVisible = true
        itemIcon = item.icon
    } else {
        itemIconVisible = false
    }
}
