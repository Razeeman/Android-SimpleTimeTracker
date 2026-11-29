package com.example.util.simpletimetracker.feature_change_goals.api

import androidx.lifecycle.LiveData
import com.example.util.simpletimetracker.domain.color.model.AppColor
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal

interface GoalsViewModelDelegate {
    val goalsViewData: LiveData<ChangeRecordTypeGoalsViewData>

    suspend fun initialize(id: RecordTypeGoal.IdData)
    fun updateGoalColor(color: AppColor)
    fun onGoalsVisible()
    fun onNotificationsHintClick()
    fun onGoalAdd()
    fun onGoalEdit(item: ChangeRecordTypeGoalsViewData.GoalViewData)
    fun onGoalApply(key: Long?, goal: GoalEditorData, anchor: Any)
    fun onGoalRemove(key: Long)
    suspend fun saveGoals(id: RecordTypeGoal.IdData): List<Long>
}