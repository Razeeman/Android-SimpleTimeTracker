package com.example.util.simpletimetracker.feature_change_goals.api

import androidx.annotation.ColorInt
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType

data class ChangeRecordTypeGoalsViewData(
    val selectedCount: Int,
    val viewData: List<ViewHolderType>,
) {

    data class GoalViewData(
        val key: Long,
        val summary: CharSequence,
        @ColorInt val color: Int,
    ) : ViewHolderType {

        override fun getUniqueId(): Long = key

        override fun isValidType(other: ViewHolderType): Boolean = other is GoalViewData
    }
}