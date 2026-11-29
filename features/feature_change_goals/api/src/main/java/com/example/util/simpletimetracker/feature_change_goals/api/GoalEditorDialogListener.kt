package com.example.util.simpletimetracker.feature_change_goals.api

interface GoalEditorDialogListener {
    fun onGoalApplied(key: Long?, goal: GoalEditorData)
    fun onGoalDeleted(key: Long)
}
