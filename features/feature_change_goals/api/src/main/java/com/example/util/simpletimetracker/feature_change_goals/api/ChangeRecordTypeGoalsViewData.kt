package com.example.util.simpletimetracker.feature_change_goals.api

import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType

data class ChangeRecordTypeGoalsViewData(
    val selectedCount: Int,
    val viewData: List<ViewHolderType>,
) {

    data class GoalViewData(
        val key: Long,
        val summary: CharSequence,
    ) : ViewHolderType {

        override fun getUniqueId(): Long = key

        override fun isValidType(other: ViewHolderType): Boolean = other is GoalViewData
    }
}