package com.example.util.simpletimetracker.feature_change_goals.mapper

import com.example.util.simpletimetracker.core.extension.toModel
import com.example.util.simpletimetracker.core.extension.toParams
import com.example.util.simpletimetracker.feature_change_goals.api.GoalEditorData
import com.example.util.simpletimetracker.navigation.params.screen.RecordTypeGoalParams

internal fun RecordTypeGoalParams.toModel(): GoalEditorData {
    return GoalEditorData(
        range = range.toModel(),
        type = type.toModel(),
        subtype = subtype.toModel(),
        daysOfWeek = daysOfWeek,
    )
}

internal fun GoalEditorData.toParams(): RecordTypeGoalParams {
    return RecordTypeGoalParams(
        range = range.toParams(),
        type = type.toParams(),
        subtype = subtype.toParams(),
        daysOfWeek = daysOfWeek,
    )
}
