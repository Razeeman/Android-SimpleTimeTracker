package com.example.util.simpletimetracker.core.mapper

import com.example.util.simpletimetracker.core.R
import com.example.util.simpletimetracker.core.interactor.GetCurrentRecordsDurationInteractor
import com.example.util.simpletimetracker.core.interactor.GetGoalCompletionEstimateInteractor.Estimate
import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.core.viewData.StatisticsDataHolder
import com.example.util.simpletimetracker.domain.base.DurationFormat
import com.example.util.simpletimetracker.domain.extension.orZero
import com.example.util.simpletimetracker.domain.recordType.extension.adjustedValue
import com.example.util.simpletimetracker.domain.recordType.extension.getCounts
import com.example.util.simpletimetracker.domain.recordType.extension.getDurations
import com.example.util.simpletimetracker.domain.recordType.extension.isReached
import com.example.util.simpletimetracker.domain.recordType.extension.value
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.domain.statistics.model.ChartFilterType
import com.example.util.simpletimetracker.domain.statistics.model.RangeLength
import com.example.util.simpletimetracker.domain.statistics.model.Statistics
import com.example.util.simpletimetracker.feature_base_adapter.runningRecord.GoalTimeViewData
import com.example.util.simpletimetracker.feature_base_adapter.statisticsGoal.StatisticsGoalViewData
import com.example.util.simpletimetracker.feature_views.GoalCheckmarkView
import com.example.util.simpletimetracker.feature_views.viewData.RecordTypeIcon
import javax.inject.Inject
import kotlin.math.roundToLong

class GoalViewDataMapper @Inject constructor(
    private val colorMapper: ColorMapper,
    private val iconMapper: IconMapper,
    private val timeMapper: TimeMapper,
    private val resourceRepo: ResourceRepo,
) {

    fun mapType(goalRange: RecordTypeGoal.Range): String {
        return when (goalRange) {
            is RecordTypeGoal.Range.Session -> R.string.change_record_type_session_goal_time
            is RecordTypeGoal.Range.Daily -> R.string.change_record_type_daily_goal_time
            is RecordTypeGoal.Range.Weekly -> R.string.change_record_type_weekly_goal_time
            is RecordTypeGoal.Range.Monthly -> R.string.change_record_type_monthly_goal_time
            is RecordTypeGoal.Range.Yearly -> R.string.change_record_type_yealy_goal_time
            is RecordTypeGoal.Range.Overall -> R.string.change_record_type_overall_goal_time
        }.let(resourceRepo::getString)
    }

    fun mapSubtype(goalSubtype: RecordTypeGoal.Subtype): String {
        return when (goalSubtype) {
            is RecordTypeGoal.Subtype.Goal -> R.string.change_record_type_goal_time_hint
            is RecordTypeGoal.Subtype.Limit -> R.string.change_record_type_limit_time_hint
        }.let(resourceRepo::getString)
    }

    fun mapReachedDescription(subtype: RecordTypeGoal.Subtype): String {
        return when (subtype) {
            is RecordTypeGoal.Subtype.Goal -> R.string.notification_goal_time_description
            is RecordTypeGoal.Subtype.Limit -> R.string.notification_limit_time_description
        }.let(resourceRepo::getString)
    }

    fun mapForTimer(
        goals: List<RecordTypeGoal>,
        currentDuration: Long,
        dailyCurrent: GetCurrentRecordsDurationInteractor.Result?,
        goalsVisible: Boolean,
        durationFormat: DurationFormat,
    ): List<GoalTimeViewData> {
        if (!goalsVisible) return emptyList()

        val supportedGoals = goals.filter { goal ->
            goal.value > 0L && when (goal.range) {
                is RecordTypeGoal.Range.Daily -> true
                is RecordTypeGoal.Range.Session -> goal.type is RecordTypeGoal.Type.Duration
                is RecordTypeGoal.Range.Weekly,
                is RecordTypeGoal.Range.Monthly,
                is RecordTypeGoal.Range.Yearly,
                is RecordTypeGoal.Range.Overall,
                -> false
            }
        }
        val applicableGoals = supportedGoals
            .filter { it.range is RecordTypeGoal.Range.Daily }
            .ifEmpty { supportedGoals.filter { it.range is RecordTypeGoal.Range.Session } }

        return listOf(
            RecordTypeGoal.Subtype.Goal,
            RecordTypeGoal.Subtype.Limit,
        ).mapNotNull { subtype ->
            val subtypeGoals = applicableGoals.filter { it.subtype == subtype }
            mapTimerRow(
                goals = subtypeGoals,
                subtype = subtype,
                currentDuration = currentDuration,
                dailyCurrent = dailyCurrent,
                durationFormat = durationFormat,
            )
        }
    }

    private fun mapTimerRow(
        goals: List<RecordTypeGoal>,
        subtype: RecordTypeGoal.Subtype,
        currentDuration: Long,
        dailyCurrent: GetCurrentRecordsDurationInteractor.Result?,
        durationFormat: DurationFormat,
    ): GoalTimeViewData? {
        if (goals.isEmpty()) return null
        val range = goals.firstOrNull()?.range ?: return null

        fun getCurrent(goal: RecordTypeGoal): Long {
            return when (goal.type) {
                is RecordTypeGoal.Type.Duration -> when (goal.range) {
                    is RecordTypeGoal.Range.Session -> currentDuration
                    is RecordTypeGoal.Range.Daily -> dailyCurrent?.duration.orZero()
                    is RecordTypeGoal.Range.Weekly,
                    is RecordTypeGoal.Range.Monthly,
                    is RecordTypeGoal.Range.Yearly,
                    is RecordTypeGoal.Range.Overall,
                    -> 0L
                }
                is RecordTypeGoal.Type.Count -> dailyCurrent?.count.orZero()
            }
        }

        fun isReached(goal: RecordTypeGoal): Boolean {
            return subtype.isReached(
                current = getCurrent(goal),
                goalValue = goal.adjustedValue,
            )
        }

        fun List<RecordTypeGoal>.getNext(): RecordTypeGoal? {
            return this.filterNot(::isReached).minByOrNull(RecordTypeGoal::value)
        }

        // TODO GOAL show "goal 1/5" or "limit 1/5" instead of type?
        val nextGoal = goals.getDurations().getNext() ?: goals.getCounts().getNext()
        val rangeString = mapType(range).lowercase()
        val subtypeString = mapSubtype(subtype).lowercase()
        val text = if (nextGoal == null) {
            "$subtypeString · $rangeString"
        } else {
            val valueLeft = nextGoal.adjustedValue - getCurrent(nextGoal)
            val formatted = when (nextGoal.type) {
                is RecordTypeGoal.Type.Duration -> mapDuration(
                    goalValue = valueLeft,
                    showSeconds = true,
                    durationFormat = durationFormat,
                )
                is RecordTypeGoal.Type.Count -> mapCount(
                    goalValue = valueLeft,
                )
            }
            "$subtypeString · $rangeString $formatted"
        }
        val state = when {
            subtype is RecordTypeGoal.Subtype.Goal && goals.all(::isReached) -> {
                RecordTypeGoal.Subtype.Goal
            }
            subtype is RecordTypeGoal.Subtype.Limit && goals.any(::isReached) -> {
                RecordTypeGoal.Subtype.Limit
            }
            else -> null
        }

        return GoalTimeViewData(text = text, state = state)
    }

    fun mapStatisticsList(
        goals: List<RecordTypeGoal>,
        filterType: ChartFilterType,
        filteredIds: List<Long>,
        rangeLength: RangeLength,
        statistics: List<Statistics>,
        data: Map<Long, StatisticsDataHolder>,
        isDarkTheme: Boolean,
        durationFormat: DurationFormat,
        showSeconds: Boolean,
        estimates: Map<Long, Estimate>,
        useMilitaryTime: Boolean,
    ): List<StatisticsGoalViewData> {
        val currentGoals: List<RecordTypeGoal> = when (filterType) {
            ChartFilterType.ACTIVITY -> {
                goals.filter { it.idData is RecordTypeGoal.IdData.Type }
            }
            ChartFilterType.CATEGORY -> {
                goals.filter { it.idData is RecordTypeGoal.IdData.Category }
            }
            ChartFilterType.RECORD_TAG -> {
                goals.filter { it.idData is RecordTypeGoal.IdData.Tag }
            }
        }
        val allowedRangesWithGoals = listOf(
            RangeLength.Day,
            RangeLength.Week,
            RangeLength.Month,
            RangeLength.Year,
            RangeLength.All,
        )
        if (rangeLength !in allowedRangesWithGoals) {
            return emptyList()
        }

        return currentGoals
            .filter {
                when {
                    it.idData.value in filteredIds -> false
                    rangeLength is RangeLength.Day -> it.range is RecordTypeGoal.Range.Daily
                    rangeLength is RangeLength.Week -> it.range is RecordTypeGoal.Range.Weekly
                    rangeLength is RangeLength.Month -> it.range is RecordTypeGoal.Range.Monthly
                    rangeLength is RangeLength.Year -> it.range is RecordTypeGoal.Range.Yearly
                    rangeLength is RangeLength.All -> it.range is RecordTypeGoal.Range.Overall
                    else -> false
                }
            }
            .mapNotNull { goal ->
                val id = goal.idData.value
                mapItem(
                    goal = goal,
                    statistics = statistics.firstOrNull { it.id == id },
                    dataHolder = data[id] ?: return@mapNotNull null,
                    isDarkTheme = isDarkTheme,
                    durationFormat = durationFormat,
                    showSeconds = showSeconds,
                    estimate = estimates[goal.id],
                    useMilitaryTime = useMilitaryTime,
                )
            }
            .sortedBy { it.goal.percent }
    }

    fun mapOwner(
        data: StatisticsDataHolder,
        isDarkTheme: Boolean,
    ): Owner {
        return Owner(
            name = data.name,
            color = data.color
                .let { colorMapper.mapToColorInt(it, isDarkTheme) },
            icon = data.icon
                ?.let(iconMapper::mapIcon),
        )
    }

    fun mapTarget(goal: RecordTypeGoal): String {
        val target = when (val type = goal.type) {
            is RecordTypeGoal.Type.Duration -> timeMapper.formatDuration(type.value)
            is RecordTypeGoal.Type.Count -> mapCount(type.value)
        }
        return "${mapSubtype(goal.subtype)} · $target"
    }

    private fun mapItem(
        goal: RecordTypeGoal,
        statistics: Statistics?,
        dataHolder: StatisticsDataHolder,
        isDarkTheme: Boolean,
        durationFormat: DurationFormat,
        showSeconds: Boolean,
        estimate: Estimate?,
        useMilitaryTime: Boolean,
    ): StatisticsGoalViewData {
        val owner = mapOwner(dataHolder, isDarkTheme)
        return StatisticsGoalViewData(
            id = goal.id,
            name = owner.name,
            icon = owner.icon,
            color = owner.color,
            goal = mapGoal(
                goal = goal,
                statistics = statistics,
                durationFormat = durationFormat,
                showSeconds = showSeconds,
                estimate = estimate,
                useMilitaryTime = useMilitaryTime,
            ),
        )
    }

    private fun mapGoal(
        goal: RecordTypeGoal,
        statistics: Statistics?,
        durationFormat: DurationFormat,
        showSeconds: Boolean,
        estimate: Estimate?,
        useMilitaryTime: Boolean,
    ): StatisticsGoalViewData.Goal {
        val goalValue = goal.adjustedValue
        val current = when (goal.type) {
            is RecordTypeGoal.Type.Duration -> statistics?.data?.duration.orZero()
            is RecordTypeGoal.Type.Count -> statistics?.data?.count.orZero()
        }
        val goalSubtype = goal.subtype
        val isReached = goalSubtype.isReached(current = current, goalValue = goalValue)

        val goalState = if (isReached) {
            when (goalSubtype) {
                is RecordTypeGoal.Subtype.Goal -> GoalCheckmarkView.CheckState.GOAL_REACHED
                is RecordTypeGoal.Subtype.Limit -> GoalCheckmarkView.CheckState.LIMIT_REACHED
            }
        } else {
            when (goalSubtype) {
                is RecordTypeGoal.Subtype.Goal -> GoalCheckmarkView.CheckState.GOAL_NOT_REACHED
                is RecordTypeGoal.Subtype.Limit -> GoalCheckmarkView.CheckState.LIMIT_NOT_REACHED
            }
        }
        fun formatValue(value: Long, showSeconds: Boolean): String {
            return when (goal.type) {
                is RecordTypeGoal.Type.Duration -> mapDuration(value, showSeconds, durationFormat)
                is RecordTypeGoal.Type.Count -> mapCount(value)
            }
        }

        val difference = goalValue - current
        val remaining = when {
            isReached -> resourceRepo.getString(R.string.goal_card_reached)
            difference == 0L -> resourceRepo.getString(R.string.goal_card_at_limit)
            else -> formatValue(difference, showSeconds || difference < 60_000L)
        }
        val goalPercent = if (goalValue == 0L) {
            0
        } else {
            (current * 100f / goalValue).roundToLong()
        }

        return StatisticsGoalViewData.Goal(
            remaining = remaining,
            goalCurrent = formatValue(current, showSeconds),
            goal = mapTarget(goal),
            goalPercent = formatGoalPercent(goalPercent),
            goalState = goalState,
            percent = goalPercent,
            estimate = mapEstimate(
                estimate = estimate,
                useMilitaryTime = useMilitaryTime,
            ),
        )
    }

    private fun mapEstimate(
        estimate: Estimate?,
        useMilitaryTime: Boolean,
    ): String? {
        return when (estimate) {
            null -> null
            is Estimate.NotReached -> {
                resourceRepo.getString(R.string.goal_estimate_not_reached)
            }
            is Estimate.Completion -> {
                val time = timeMapper.formatCompletionTime(
                    time = estimate.completionTimestamp,
                    currentTimestamp = estimate.currentTimestamp,
                    useMilitaryTime = useMilitaryTime,
                )
                resourceRepo.getString(R.string.goal_card_estimate, time)
            }
        }
    }

    private fun mapDuration(
        goalValue: Long,
        showSeconds: Boolean,
        durationFormat: DurationFormat,
    ): String {
        return timeMapper.formatInterval(
            interval = goalValue,
            forceSeconds = showSeconds,
            durationFormat = durationFormat,
        )
    }

    private fun mapCount(
        goalValue: Long,
    ): String {
        return "$goalValue " + resourceRepo.getQuantityString(
            stringResId = R.plurals.statistics_detail_times_tracked,
            quantity = goalValue.toInt(),
        )
    }

    data class Owner(
        val name: String,
        val color: Int,
        val icon: RecordTypeIcon?,
    )

    private fun formatGoalPercent(goalPercent: Long): String {
        val text = when {
            goalPercent >= 100_000f -> "∞"
            goalPercent >= 1_000 -> "${goalPercent / 1000}K"
            else -> goalPercent.toString()
        }
        return "$text%"
    }
}