package com.example.util.simpletimetracker.feature_change_goals.viewData

import com.example.util.simpletimetracker.feature_change_goals.api.GoalEditorData

data class GoalListItem(
    val key: Long,
    val id: Long,
    val goal: GoalEditorData,
)
