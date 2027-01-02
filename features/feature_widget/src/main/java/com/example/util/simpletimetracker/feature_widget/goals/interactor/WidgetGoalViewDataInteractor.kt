package com.example.util.simpletimetracker.feature_widget.goals.interactor

import com.example.util.simpletimetracker.core.interactor.StatisticsMediator
import com.example.util.simpletimetracker.core.mapper.GoalViewDataMapper
import com.example.util.simpletimetracker.core.mapper.TimeMapper
import com.example.util.simpletimetracker.domain.recordType.extension.filterType
import com.example.util.simpletimetracker.domain.recordType.extension.toRangeLength
import com.example.util.simpletimetracker.domain.recordType.model.RecordType
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.feature_goals.api.GoalsRangeInteractor
import com.example.util.simpletimetracker.feature_widget.goals.mapper.WidgetGoalMapper
import com.example.util.simpletimetracker.feature_widget.goals.settings.WidgetSingleGoalViewData
import com.example.util.simpletimetracker.feature_widget.goals.viewData.WidgetGoalViewData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import javax.inject.Inject

class WidgetGoalViewDataInteractor @Inject constructor(
    private val goalsRangeInteractor: GoalsRangeInteractor,
    private val statisticsMediator: StatisticsMediator,
    private val goalViewDataMapper: GoalViewDataMapper,
    private val widgetGoalMapper: WidgetGoalMapper,
    private val timeMapper: TimeMapper,
) {

    suspend fun getSelectionViewData(): List<WidgetSingleGoalViewData> = withContext(Dispatchers.Default) {
        val setup = goalsRangeInteractor.getSetupData()
        loadGoalDetails(
            goals = setup.goals,
            types = setup.types,
            isDarkTheme = setup.isDarkTheme,
        ).map { details ->
            val goal = details.goal
            // Show the selected days to distinguish daily goals for the same activity.
            val schedule = if (goal.range == RecordTypeGoal.Range.Daily) {
                timeMapper.formatDays(
                    firstDayOfWeek = setup.firstDayOfWeek,
                    selectedDaysOfWeek = goal.daysOfWeek,
                )
            } else {
                ""
            }
            WidgetSingleGoalViewData(
                goalId = goal.id,
                owner = details.owner,
                target = mapTarget(goal),
                schedule = schedule,
            )
        }
    }

    suspend fun getGoalData(
        goalIds: Set<Long>,
    ): Map<Long, WidgetGoalViewData> = withContext(Dispatchers.Default) {
        if (goalIds.isEmpty()) return@withContext emptyMap()
        val setup = goalsRangeInteractor.getSetupData().let { data ->
            // Load progress only for the goals selected in the widget, even if they've been reached.
            data.copy(
                hideFinishedGoals = false,
                goals = data.goals.filter { it.id in goalIds },
            )
        }
        val details = loadGoalDetails(
            goals = setup.goals,
            types = setup.types,
            isDarkTheme = setup.isDarkTheme,
        )
        val progress = details.map { it.goal.range }.distinct().mapNotNull { range ->
            val rangeLength = range.toRangeLength() ?: return@mapNotNull null
            async {
                goalsRangeInteractor.loadRange(
                    goalRange = range,
                    rangeLength = rangeLength,
                    shiftForRange = 0,
                    setup = setup,
                    sortByOwner = false,
                ).items
            }
        }.awaitAll().flatten().associateBy { it.goal.id }
        details.associate { item ->
            item.goal.id to WidgetGoalViewData(
                owner = item.owner,
                target = mapTarget(item.goal),
                progress = progress[item.goal.id],
            )
        }
    }

    private suspend fun loadGoalDetails(
        goals: List<RecordTypeGoal>,
        types: Map<Long, RecordType>,
        isDarkTheme: Boolean,
    ): List<GoalDetails> {
        // Filters session goals.
        val rangeGoals = goals.filter { it.range.toRangeLength() != null }
        val holders = rangeGoals.map {
            it.filterType
        }.distinct().associateWith {
            statisticsMediator.getDataHolders(filterType = it, types = types)
        }
        return rangeGoals.mapNotNull { goal ->
            val holder = holders[goal.filterType]?.get(goal.idData.value)
                ?: return@mapNotNull null
            GoalDetails(
                goal = goal,
                owner = goalViewDataMapper.mapOwner(
                    data = holder,
                    isDarkTheme = isDarkTheme,
                ),
            )
        }
    }

    private fun mapTarget(goal: RecordTypeGoal): String {
        return "${widgetGoalMapper.rangeLabel(goal.range)} · ${goalViewDataMapper.mapTarget(goal)}"
    }

    private data class GoalDetails(
        val goal: RecordTypeGoal,
        val owner: GoalViewDataMapper.Owner,
    )
}
