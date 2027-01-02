package com.example.util.simpletimetracker.feature_goals.interactor

import com.example.util.simpletimetracker.core.interactor.FilterGoalsByDayOfWeekInteractor
import com.example.util.simpletimetracker.core.interactor.GetGoalCompletionEstimateInteractor
import com.example.util.simpletimetracker.core.interactor.StatisticsMediator
import com.example.util.simpletimetracker.core.mapper.GoalViewDataMapper
import com.example.util.simpletimetracker.core.mapper.TimeMapper
import com.example.util.simpletimetracker.domain.extension.orZero
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.domain.record.model.Range
import com.example.util.simpletimetracker.domain.recordType.interactor.FilterActiveGoalsInteractor
import com.example.util.simpletimetracker.domain.recordType.interactor.RecordTypeGoalInteractor
import com.example.util.simpletimetracker.domain.recordType.interactor.RecordTypeInteractor
import com.example.util.simpletimetracker.domain.recordType.model.RecordType
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.domain.statistics.model.ChartFilterType
import com.example.util.simpletimetracker.domain.statistics.model.RangeLength
import com.example.util.simpletimetracker.domain.statistics.model.Statistics
import com.example.util.simpletimetracker.feature_goals.api.GoalsRangeInteractor
import com.example.util.simpletimetracker.feature_goals.api.GoalsRangeInteractor.GoalItem
import com.example.util.simpletimetracker.feature_goals.api.GoalsRangeInteractor.RangeResult
import com.example.util.simpletimetracker.feature_goals.api.GoalsRangeInteractor.TotalRangeProgress
import com.example.util.simpletimetracker.feature_goals.api.GoalsSetupData
import com.example.util.simpletimetracker.feature_views.GoalCheckmarkView
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GoalsRangeInteractorImpl @Inject constructor(
    private val recordTypeInteractor: RecordTypeInteractor,
    private val recordTypeGoalInteractor: RecordTypeGoalInteractor,
    private val filterActiveGoalsInteractor: FilterActiveGoalsInteractor,
    private val statisticsMediator: StatisticsMediator,
    private val prefsInteractor: PrefsInteractor,
    private val goalViewDataMapper: GoalViewDataMapper,
    private val timeMapper: TimeMapper,
    private val filterGoalsByDayOfWeekInteractor: FilterGoalsByDayOfWeekInteractor,
    private val getGoalCompletionEstimateInteractor: GetGoalCompletionEstimateInteractor,
) : GoalsRangeInteractor {

    override suspend fun getSetupData(): GoalsSetupData = withContext(Dispatchers.Default) {
        GoalsSetupData(
            isDarkTheme = prefsInteractor.getDarkMode(),
            durationFormat = prefsInteractor.getDurationFormat(),
            showSeconds = prefsInteractor.getShowSeconds(),
            useMilitaryTime = prefsInteractor.getUseMilitaryTimeFormat(),
            firstDayOfWeek = prefsInteractor.getFirstDayOfWeek(),
            startOfDayShift = prefsInteractor.getStartOfDayShift(),
            hideFinishedGoals = prefsInteractor.getHideFinishedGoals(),
            types = recordTypeInteractor.getAll().associateBy(RecordType::id),
            goals = filterActiveGoalsInteractor.execute(recordTypeGoalInteractor.getAll()),
        )
    }

    override suspend fun loadRange(
        goalRange: RecordTypeGoal.Range,
        rangeLength: RangeLength,
        shiftForRange: Int,
        setup: GoalsSetupData,
        sortByOwner: Boolean,
    ): RangeResult {
        val goalsForRange = setup.goals.filter { it.range == goalRange }
        if (goalsForRange.isEmpty()) {
            return RangeResult(
                rangeLength = rangeLength,
                items = emptyList(),
                progress = TotalRangeProgress(checked = 0, total = 0),
                hasHiddenFinishedGoals = false,
            )
        }
        val range = timeMapper.getRangeStartAndEnd(
            rangeLength = rangeLength,
            shift = shiftForRange,
            firstDayOfWeek = setup.firstDayOfWeek,
            startOfDayShift = setup.startOfDayShift,
        )
        val goals = filterGoalsByDayOfWeekInteractor.execute(
            goals = goalsForRange,
            range = range,
            startOfDayShift = setup.startOfDayShift,
        )
        return getViewDataForRange(
            goals = goals,
            rangeLength = rangeLength,
            range = range,
            setup = setup,
            sortByOwner = sortByOwner,
        )
    }

    private suspend fun getViewDataForRange(
        goals: List<RecordTypeGoal>,
        rangeLength: RangeLength,
        range: Range,
        setup: GoalsSetupData,
        sortByOwner: Boolean,
    ): RangeResult {
        val goalsById = goals.associateBy { it.id }
        val allItems = listOf(
            ChartFilterType.ACTIVITY,
            ChartFilterType.CATEGORY,
            ChartFilterType.RECORD_TAG,
        ).flatMap { filterType ->
            val hasGoals = goals.any { goal ->
                when (filterType) {
                    ChartFilterType.ACTIVITY -> goal.idData is RecordTypeGoal.IdData.Type
                    ChartFilterType.CATEGORY -> goal.idData is RecordTypeGoal.IdData.Category
                    ChartFilterType.RECORD_TAG -> goal.idData is RecordTypeGoal.IdData.Tag
                }
            }
            if (!hasGoals) return@flatMap emptyList()
            val statistics = statisticsMediator.getStatistics(
                filterType = filterType,
                filteredIds = emptyList(),
                range = range,
                forceSeconds = true,
            )
            val estimates = getGoalCompletionEstimateInteractor.get(
                goals = goals,
                statistics = statistics,
                filterType = filterType,
                rangeLength = rangeLength,
                range = range,
            )
            val holders = statisticsMediator.getDataHolders(
                filterType = filterType,
                types = setup.types,
            )
            val cards = goalViewDataMapper.mapStatisticsList(
                goals = goals,
                filterType = filterType,
                filteredIds = emptyList(),
                rangeLength = rangeLength,
                statistics = statistics,
                data = holders,
                isDarkTheme = setup.isDarkTheme,
                durationFormat = setup.durationFormat,
                showSeconds = setup.showSeconds,
                estimates = estimates,
                useMilitaryTime = setup.useMilitaryTime,
            )
            val totals = statistics.associateBy(Statistics::id)
            val mapped = cards.mapNotNull { card ->
                val goal = goalsById[card.id] ?: return@mapNotNull null
                val total = totals[goal.idData.value]?.data
                GoalItem(
                    card = card,
                    goal = goal,
                    tracked = if (goal.type is RecordTypeGoal.Type.Count) {
                        total?.count.orZero()
                    } else {
                        total?.duration.orZero()
                    },
                    runningCount = total?.runningCount.orZero(),
                    estimate = estimates[goal.id],
                )
            }
            if (!sortByOwner) {
                mapped
            } else {
                val byOwner = mapped.groupBy { it.goal.idData.value }
                holders.keys.flatMap { id -> byOwner[id].orEmpty().sortedBy { it.goal.id } }
            }
        }
        val progress = TotalRangeProgress(
            checked = allItems.count { it.card.goal.goalState.isChecked },
            total = allItems.size,
        )
        val items = if (setup.hideFinishedGoals) {
            allItems.filterNot {
                it.card.goal.goalState == GoalCheckmarkView.CheckState.GOAL_REACHED
            }
        } else {
            allItems
        }
        return RangeResult(
            rangeLength = rangeLength,
            items = items,
            progress = progress,
            hasHiddenFinishedGoals = items.size < allItems.size,
        )
    }
}
