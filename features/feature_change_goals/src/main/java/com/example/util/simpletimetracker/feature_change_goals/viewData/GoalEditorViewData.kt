package com.example.util.simpletimetracker.feature_change_goals.viewData

import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.buttonsRow.view.ButtonsRowViewData
import com.example.util.simpletimetracker.feature_views.spinner.CustomSpinner

data class GoalEditorViewData(
    val rangeItems: List<CustomSpinner.CustomSpinnerItem>,
    val rangeSelectedPosition: Int,
    val typeItems: List<CustomSpinner.CustomSpinnerItem>,
    val typeSelectedPosition: Int,
    val type: Type,
    val subtypeItems: List<ButtonsRowViewData>,
    val duration: String,
    val daysOfWeek: List<ViewHolderType>,
) {
    sealed interface Type {
        data object Duration : Type
        data object Count : Type
    }
}
