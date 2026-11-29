package com.example.util.simpletimetracker.feature_change_goals.mapper

import android.graphics.Typeface.BOLD
import android.text.style.StyleSpan
import com.example.util.simpletimetracker.core.mapper.ColorMapper
import com.example.util.simpletimetracker.core.mapper.DayOfWeekViewDataMapper
import com.example.util.simpletimetracker.core.mapper.GoalViewDataMapper
import com.example.util.simpletimetracker.core.mapper.TimeMapper
import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.domain.color.model.AppColor
import com.example.util.simpletimetracker.domain.daysOfWeek.model.DayOfWeek
import com.example.util.simpletimetracker.domain.extension.orZero
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.dayOfWeek.DayOfWeekViewData
import com.example.util.simpletimetracker.feature_change_goals.R
import com.example.util.simpletimetracker.feature_change_goals.adapter.GoalsFooterViewData
import com.example.util.simpletimetracker.feature_change_goals.adapter.GoalsHeaderViewData
import com.example.util.simpletimetracker.feature_change_goals.api.ChangeRecordTypeGoalsViewData
import com.example.util.simpletimetracker.feature_change_goals.api.GoalEditorData
import com.example.util.simpletimetracker.feature_change_goals.viewData.ChangeRecordTypeGoalSubtypeViewData
import com.example.util.simpletimetracker.feature_change_goals.viewData.GoalEditorViewData
import com.example.util.simpletimetracker.feature_change_goals.viewData.GoalListItem
import com.example.util.simpletimetracker.feature_views.extension.joinToSpannable
import com.example.util.simpletimetracker.feature_views.extension.setSpan
import com.example.util.simpletimetracker.feature_views.extension.toSpannableString
import com.example.util.simpletimetracker.feature_views.spinner.CustomSpinner
import javax.inject.Inject

class GoalsViewDataMapper @Inject constructor(
    private val resourceRepo: ResourceRepo,
    private val timeMapper: TimeMapper,
    private val dayOfWeekViewDataMapper: DayOfWeekViewDataMapper,
    private val goalViewDataMapper: GoalViewDataMapper,
    private val colorMapper: ColorMapper,
) {

    private val goalTypeList: List<GoalEditorViewData.Type> = listOf(
        GoalEditorViewData.Type.Duration,
        GoalEditorViewData.Type.Count,
    )

    fun toGoalType(position: Int): RecordTypeGoal.Type {
        return when (goalTypeList.getOrNull(position) ?: goalTypeList.first()) {
            is GoalEditorViewData.Type.Duration -> {
                RecordTypeGoal.Type.Duration(0)
            }
            is GoalEditorViewData.Type.Count -> {
                RecordTypeGoal.Type.Count(0)
            }
        }
    }

    fun toGoalRange(position: Int): RecordTypeGoal.Range {
        return goalRangeOrder.getOrNull(position) ?: goalRangeOrder.first()
    }

    fun mapGoalsState(
        goalsState: List<GoalListItem>,
        notificationsHintVisible: Boolean,
        goalColor: AppColor?,
        firstDayOfWeek: DayOfWeek,
        isDarkTheme: Boolean,
    ): ChangeRecordTypeGoalsViewData {
        val cardColor = goalColor
            ?.let { colorMapper.mapToColorInt(it, isDarkTheme) }
            ?: colorMapper.toActiveColor(isDarkTheme)
        val viewData = mutableListOf<ViewHolderType>()
        viewData += GoalsHeaderViewData(notificationsHintVisible)
        viewData += goalsState.map { item ->
            ChangeRecordTypeGoalsViewData.GoalViewData(
                key = item.key,
                summary = mapSummary(item.goal, firstDayOfWeek),
                color = cardColor,
            )
        }
        viewData += GoalsFooterViewData
        return ChangeRecordTypeGoalsViewData(
            selectedCount = goalsState.count { it.goal.type.value > 0L },
            viewData = viewData,
        )
    }

    fun mapGoalEditorViewData(
        state: GoalEditorData,
        countText: String,
        isDarkTheme: Boolean,
        firstDayOfWeek: DayOfWeek,
    ): GoalEditorViewData {
        val goal = state.type

        val goalViewData = when (goal) {
            is RecordTypeGoal.Type.Duration -> GoalEditorViewData.Type.Duration
            is RecordTypeGoal.Type.Count -> GoalEditorViewData.Type.Count
        }

        // Type Duration / Count
        val availableGoalTypes = if (state.range !is RecordTypeGoal.Range.Session) {
            goalTypeList
        } else {
            // No count goal for session.
            listOf(GoalEditorViewData.Type.Duration)
        }
        val typeSelectedPosition = availableGoalTypes.indexOf(goalViewData)
            .takeUnless { it == -1 }.orZero()
        val value = when (goal) {
            is RecordTypeGoal.Type.Duration -> goal.value.takeIf { it > 0L }
                ?.let { timeMapper.formatDuration(it) }.orEmpty()
            is RecordTypeGoal.Type.Count -> countText
        }
        val typeItems = availableGoalTypes.map {
            when (it) {
                is GoalEditorViewData.Type.Duration -> R.string.change_record_type_goal_duration
                is GoalEditorViewData.Type.Count -> R.string.change_record_type_goal_count
            }.let(resourceRepo::getString)
        }.map(CustomSpinner::CustomSpinnerTextItem)

        // Subtype Goal / Limit
        val subtypeItems = listOf(
            RecordTypeGoal.Subtype.Goal,
            RecordTypeGoal.Subtype.Limit,
        ).map {
            val name = goalViewDataMapper.mapSubtype(it)
            ChangeRecordTypeGoalSubtypeViewData(
                subtype = it,
                name = name,
                isSelected = it == state.subtype,
                textSizeSp = null,
            )
        }

        // Range
        val rangeItems = goalRangeOrder.map {
            val name = goalViewDataMapper.mapType(it)
            CustomSpinner.CustomSpinnerTextItem(name)
        }
        val rangeSelectedPosition = goalRangeOrder
            .indexOf(state.range)
            .takeUnless { it == -1 }.orZero()

        // Days
        val daysOfWeek = if (state.range is RecordTypeGoal.Range.Daily) {
            dayOfWeekViewDataMapper.mapViewData(
                selectedDaysOfWeek = state.daysOfWeek,
                isDarkTheme = isDarkTheme,
                firstDayOfWeek = firstDayOfWeek,
                width = DayOfWeekViewData.Width.MatchParent,
                paddingHorizontalDp = 2,
            )
        } else {
            emptyList()
        }

        return GoalEditorViewData(
            rangeItems = rangeItems,
            rangeSelectedPosition = rangeSelectedPosition,
            typeItems = typeItems,
            typeSelectedPosition = typeSelectedPosition,
            type = goalViewData,
            subtypeItems = subtypeItems,
            value = value,
            daysOfWeek = daysOfWeek,
        )
    }

    private fun mapSummary(
        state: GoalEditorData,
        firstDayOfWeek: DayOfWeek,
    ): CharSequence {
        val subtype = goalViewDataMapper.mapSubtype(state.subtype)
        val range = goalViewDataMapper.mapType(state.range)
        val value = when {
            state.type.value <= 0L -> {
                resourceRepo.getString(R.string.change_record_type_goal_not_set)
            }
            state.type is RecordTypeGoal.Type.Duration -> {
                timeMapper.formatDuration(state.type.value)
            }
            else -> {
                val count = state.type.value
                "$count " + resourceRepo.getQuantityString(
                    stringResId = R.plurals.statistics_detail_times_tracked,
                    quantity = count.toInt(),
                )
            }
        }.toSpannableString().setSpan(span = StyleSpan(BOLD))
        val days = if (state.range is RecordTypeGoal.Range.Daily) {
            timeMapper.formatDays(
                firstDayOfWeek = firstDayOfWeek,
                selectedDaysOfWeek = state.daysOfWeek,
            ).takeIf(String::isNotEmpty)
        } else {
            null
        }

        return listOfNotNull(
            subtype,
            range,
            days,
            value,
        ).joinToSpannable(separator = " · ")
    }

    companion object {
        val goalRangeOrder = listOf(
            RecordTypeGoal.Range.Session,
            RecordTypeGoal.Range.Daily,
            RecordTypeGoal.Range.Weekly,
            RecordTypeGoal.Range.Monthly,
            RecordTypeGoal.Range.Yearly,
            RecordTypeGoal.Range.Overall,
        )
    }
}
