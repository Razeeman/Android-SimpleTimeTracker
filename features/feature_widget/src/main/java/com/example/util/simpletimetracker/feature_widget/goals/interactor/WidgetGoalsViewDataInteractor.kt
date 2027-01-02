package com.example.util.simpletimetracker.feature_widget.goals.interactor

import com.example.util.simpletimetracker.core.mapper.TimeMapper
import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.domain.recordType.extension.toRangeLength
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.domain.statistics.model.RangeLength
import com.example.util.simpletimetracker.feature_goals.api.GoalsRangeInteractor
import com.example.util.simpletimetracker.feature_goals.api.GoalsRangeInteractor.GoalItem
import com.example.util.simpletimetracker.feature_goals.api.GoalsRangeInteractor.TotalRangeProgress
import com.example.util.simpletimetracker.feature_widget.R
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext

class WidgetGoalsViewDataInteractor @Inject constructor(
    private val goalsRangeInteractor: GoalsRangeInteractor,
    private val resourceRepo: ResourceRepo,
    private val timeMapper: TimeMapper,
) {

    suspend fun getGoalsData(): WidgetGoalsData = withContext(Dispatchers.Default) {
        val setup = goalsRangeInteractor.getSetupData()
        val ranges = listOf(
            RecordTypeGoal.Range.Daily,
            RecordTypeGoal.Range.Weekly,
            RecordTypeGoal.Range.Monthly,
            RecordTypeGoal.Range.Yearly,
            RecordTypeGoal.Range.Overall,
        ).mapNotNull { range ->
            val rangeLength = range.toRangeLength() ?: return@mapNotNull null
            async {
                goalsRangeInteractor.loadRange(
                    goalRange = range,
                    rangeLength = rangeLength,
                    shiftForRange = 0,
                    setup = setup,
                    sortByOwner = true,
                )
            }
        }.awaitAll()
        val message = if (ranges.any { it.hasHiddenFinishedGoals }) {
            resourceRepo.getString(R.string.all_goals_finished)
        } else {
            resourceRepo.getString(R.string.no_goals_exist) +
                "\n" +
                resourceRepo.getString(R.string.goal_add_hint)
        }
        val date = timeMapper.formatDayDate(
            timeMapper.toDayDateTimestamp(
                daysFromToday = 0,
                startOfDayShift = setup.startOfDayShift,
            ),
        )

        WidgetGoalsData(
            items = ranges.flatMap { it.items },
            dailyProgress = ranges
                .firstOrNull { it.rangeLength == RangeLength.Day }
                ?.progress?.takeIf { it.total > 0 },
            emptyMessage = message,
            date = date,
        )
    }

    data class WidgetGoalsData(
        val items: List<GoalItem>,
        val dailyProgress: TotalRangeProgress?,
        val emptyMessage: String,
        val date: String,
    )
}
