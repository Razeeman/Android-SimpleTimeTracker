package com.example.util.simpletimetracker.feature_widget.goals.settings

import androidx.core.view.isVisible
import com.example.util.simpletimetracker.core.mapper.GoalViewDataMapper
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.createRecyclerBindingAdapterDelegate
import com.example.util.simpletimetracker.feature_views.extension.setOnClickWith
import com.example.util.simpletimetracker.feature_views.viewData.RecordTypeIcon
import com.example.util.simpletimetracker.feature_widget.databinding.ItemWidgetSingleGoalBinding as Binding
import com.example.util.simpletimetracker.feature_widget.goals.settings.WidgetSingleGoalViewData as ViewData

fun createWidgetSingleGoalAdapterDelegate(
    onItemClick: (ViewData) -> Unit,
) = createRecyclerBindingAdapterDelegate<ViewData, Binding>(
    Binding::inflate,
) { binding, item, _ ->
    with(binding) {
        item as ViewData

        ownerIcon.background.setTint(item.owner.color)
        ownerIcon.itemIcon = item.owner.icon ?: RecordTypeIcon.Image(0)
        ownerName.text = item.owner.name
        target.text = item.target
        schedule.isVisible = item.schedule.isNotEmpty()
        schedule.text = item.schedule
        root.setOnClickWith(item, onItemClick)
    }
}

data class WidgetSingleGoalViewData(
    val goalId: Long,
    val owner: GoalViewDataMapper.Owner,
    val target: String,
    val schedule: String,
) : ViewHolderType {

    override fun getUniqueId(): Long = goalId

    override fun isValidType(other: ViewHolderType): Boolean = other is ViewData
}
