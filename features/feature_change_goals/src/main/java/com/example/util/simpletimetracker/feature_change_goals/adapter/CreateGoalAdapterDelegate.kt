package com.example.util.simpletimetracker.feature_change_goals.adapter

import com.example.util.simpletimetracker.feature_base_adapter.createRecyclerBindingAdapterDelegate
import com.example.util.simpletimetracker.feature_views.extension.setOnClickWith
import com.example.util.simpletimetracker.feature_change_goals.api.ChangeRecordTypeGoalsViewData.GoalViewData as ViewData
import com.example.util.simpletimetracker.feature_change_goals.databinding.ChangeGoalLayoutBinding as Binding

fun createGoalAdapterDelegate(
    onClick: (ViewData) -> Unit,
) = createRecyclerBindingAdapterDelegate<ViewData, Binding>(
    Binding::inflate,
) { binding, item, _ ->
    item as ViewData
    binding.tvChangeRecordTypeGoalSummary.text = item.summary
    binding.root.setCardBackgroundColor(item.color)
    binding.root.setOnClickWith(item, onClick)
}
