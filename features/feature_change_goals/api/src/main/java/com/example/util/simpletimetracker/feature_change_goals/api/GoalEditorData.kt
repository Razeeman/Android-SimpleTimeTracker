package com.example.util.simpletimetracker.feature_change_goals.api

import com.example.util.simpletimetracker.domain.daysOfWeek.model.DayOfWeek
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal

data class GoalEditorData(
    val range: RecordTypeGoal.Range,
    val type: RecordTypeGoal.Type,
    val subtype: RecordTypeGoal.Subtype,
    val daysOfWeek: Set<DayOfWeek>,
)
