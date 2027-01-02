package com.example.util.simpletimetracker.feature_goals.api

import com.example.util.simpletimetracker.core.interactor.GetGoalCompletionEstimateInteractor
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.domain.statistics.model.RangeLength
import com.example.util.simpletimetracker.feature_base_adapter.statisticsGoal.StatisticsGoalViewData

interface GoalsRangeInteractor {

    suspend fun getSetupData(): GoalsSetupData

    suspend fun loadRange(
        goalRange: RecordTypeGoal.Range,
        rangeLength: RangeLength,
        shiftForRange: Int,
        setup: GoalsSetupData,
        sortByOwner: Boolean,
    ): RangeResult

    data class TotalRangeProgress(
        val checked: Int,
        val total: Int,
    )

    data class GoalItem(
        val card: StatisticsGoalViewData,
        val goal: RecordTypeGoal,
        val tracked: Long,
        val runningCount: Long,
        val estimate: GetGoalCompletionEstimateInteractor.Estimate?,
    )

    data class RangeResult(
        val rangeLength: RangeLength,
        val items: List<GoalItem>,
        val progress: TotalRangeProgress,
        val hasHiddenFinishedGoals: Boolean,
    )
}
