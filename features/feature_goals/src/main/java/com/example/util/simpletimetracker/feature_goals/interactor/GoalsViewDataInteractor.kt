package com.example.util.simpletimetracker.feature_goals.interactor

import com.example.util.simpletimetracker.feature_base_adapter.statisticsGoal.StatisticsGoalViewData
import com.example.util.simpletimetracker.domain.statistics.model.Statistics
import android.text.SpannableStringBuilder
import com.example.util.simpletimetracker.core.interactor.GetGoalCompletionEstimateInteractor
import com.example.util.simpletimetracker.core.interactor.FilterGoalsByDayOfWeekInteractor
import com.example.util.simpletimetracker.core.interactor.StatisticsMediator
import com.example.util.simpletimetracker.core.mapper.GoalViewDataMapper
import com.example.util.simpletimetracker.core.mapper.RangeViewDataMapper
import com.example.util.simpletimetracker.core.mapper.TimeMapper
import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.domain.extension.orZero
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.domain.recordType.interactor.RecordTypeGoalInteractor
import com.example.util.simpletimetracker.domain.recordType.interactor.FilterActiveGoalsInteractor
import com.example.util.simpletimetracker.domain.recordType.interactor.RecordTypeInteractor
import com.example.util.simpletimetracker.domain.statistics.model.ChartFilterType
import com.example.util.simpletimetracker.domain.record.model.Range
import com.example.util.simpletimetracker.domain.statistics.model.RangeLength
import com.example.util.simpletimetracker.domain.recordType.model.RecordType
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.domain.recordType.extension.toRangeLength
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.hint.HintViewData
import com.example.util.simpletimetracker.feature_base_adapter.hintBig.HintBigViewData
import com.example.util.simpletimetracker.feature_base_adapter.loader.LoaderViewData
import com.example.util.simpletimetracker.feature_goals.R
import com.example.util.simpletimetracker.feature_goals.model.RangeViewData
import com.example.util.simpletimetracker.feature_goals.model.GoalsSetupData
import com.example.util.simpletimetracker.feature_views.GoalCheckmarkView
import com.example.util.simpletimetracker.feature_views.extension.setForegroundSpan
import com.example.util.simpletimetracker.feature_views.extension.toSpannableString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.collections.emptyList

class GoalsViewDataInteractor @Inject constructor(
    private val recordTypeInteractor: RecordTypeInteractor,
    private val recordTypeGoalInteractor: RecordTypeGoalInteractor,
    private val filterActiveGoalsInteractor: FilterActiveGoalsInteractor,
    private val statisticsMediator: StatisticsMediator,
    private val prefsInteractor: PrefsInteractor,
    private val goalViewDataMapper: GoalViewDataMapper,
    private val resourceRepo: ResourceRepo,
    private val timeMapper: TimeMapper,
    private val filterGoalsByDayOfWeekInteractor: FilterGoalsByDayOfWeekInteractor,
    private val rangeViewDataMapper: RangeViewDataMapper,
    private val getGoalCompletionEstimateInteractor: GetGoalCompletionEstimateInteractor,
) {

    suspend fun getRangeShift(
        dayShift: Int,
        goalRange: RecordTypeGoal.Range,
    ): Int {
        return when (goalRange) {
            is RecordTypeGoal.Range.Session -> 0 // Not possible here.
            is RecordTypeGoal.Range.Overall -> 0 // No shift for overall range.
            is RecordTypeGoal.Range.Daily -> dayShift
            is RecordTypeGoal.Range.Weekly,
            is RecordTypeGoal.Range.Monthly,
            is RecordTypeGoal.Range.Yearly,
            -> {
                val startOfDayShift = prefsInteractor.getStartOfDayShift()
                val firstDayOfWeek = prefsInteractor.getFirstDayOfWeek()
                timeMapper.toTimestampShift(
                    toTime = timeMapper.toDayDateTimestamp(
                        daysFromToday = dayShift,
                        startOfDayShift = startOfDayShift,
                    ),
                    range = goalRange.toRangeLength() ?: return 0,
                    firstDayOfWeek = firstDayOfWeek,
                ).toInt()
            }
        }
    }

    suspend fun getSetupData(): GoalsSetupData = withContext(Dispatchers.Default) {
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

    suspend fun getViewDataForRange(
        dayShift: Int,
        goalRange: RecordTypeGoal.Range,
        setup: GoalsSetupData,
    ): RangeViewData = withContext(Dispatchers.Default) {
        val empty = RangeViewData(
            items = emptyList(),
            hasHiddenFinishedGoals = false,
        )
        val rangeLength = goalRange.toRangeLength() ?: return@withContext empty
        val shiftForRange = getRangeShift(
            dayShift = dayShift,
            goalRange = goalRange,
        )
        val data = loadRange(
            goalRange = goalRange,
            rangeLength = rangeLength,
            shiftForRange = shiftForRange,
            setup = setup,
            sortForWidget = false,
        )
        val cards = data.items.sortedBy { it.card.goal.percent }.map { it.card }
        val items = if (cards.isEmpty()) {
            emptyList()
        } else {
            val title = rangeViewDataMapper.mapToShareTitle(
                rangeLength = rangeLength,
                position = shiftForRange,
                startOfDayShift = setup.startOfDayShift,
                firstDayOfWeek = setup.firstDayOfWeek,
            )
            val count = resourceRepo.getString(
                R.string.goals_completed_count,
                data.progress.checked,
                data.progress.total,
            )
            val hint = HintViewData(
                text = "$title · $count".uppercase(),
                gravity = HintViewData.Gravity.START,
            )
            listOf(hint) + cards
        }
        RangeViewData(
            items = items,
            hasHiddenFinishedGoals = data.hasHiddenFinishedGoals,
        )
    }

    private suspend fun loadRange(
        goalRange: RecordTypeGoal.Range,
        rangeLength: RangeLength,
        shiftForRange: Int,
        setup: GoalsSetupData,
        sortForWidget: Boolean,
    ): RangeResult {
        val goalsForRange = setup.goals.filter { it.range == goalRange }
        if (goalsForRange.isEmpty()) {
            return RangeResult(
                rangeLength = rangeLength,
                items = emptyList(),
                progress = WidgetData.Progress(checked = 0, total = 0),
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
            sortForWidget = sortForWidget,
        )
    }

    fun combineRanges(
        items: List<RangeViewData?>,
    ): List<ViewHolderType> {
        val visibleItems = items.filterNotNull().flatMap(RangeViewData::items)
        return when {
            // Have items to show - show them.
            visibleItems.isNotEmpty() -> visibleItems
            // No visible items, null means load in progress - show loader.
            items.any { it == null } -> listOf(LoaderViewData())
            // No visible items and not loading but some are hidden - show message.
            items.filterNotNull().any(RangeViewData::hasHiddenFinishedGoals) -> mapToAllFinished()
            // Empty.
            else -> mapToEmpty()
        }
    }

    suspend fun getWidgetData(): WidgetData = withContext(Dispatchers.Default) {
        val setup = getSetupData()
        val ranges = listOf(
            RecordTypeGoal.Range.Daily,
            RecordTypeGoal.Range.Weekly,
            RecordTypeGoal.Range.Monthly,
            RecordTypeGoal.Range.Yearly,
            RecordTypeGoal.Range.Overall,
        ).mapNotNull { range ->
            val rangeLength = range.toRangeLength() ?: return@mapNotNull null
            async {
                loadRange(
                    goalRange = range,
                    rangeLength = rangeLength,
                    shiftForRange = 0,
                    setup = setup,
                    sortForWidget = true,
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

        WidgetData(
            items = ranges.flatMap { it.items },
            dailyProgress = ranges
                .firstOrNull { it.rangeLength == RangeLength.Day }
                ?.progress?.takeIf { it.total > 0 },
            emptyMessage = message,
            date = date,
        )
    }

    private suspend fun getViewDataForRange(
        goals: List<RecordTypeGoal>,
        rangeLength: RangeLength,
        range: Range,
        setup: GoalsSetupData,
        sortForWidget: Boolean,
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
                WidgetData.Item(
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
            if (!sortForWidget) {
                mapped
            } else {
                val byOwner = mapped.groupBy { it.goal.idData.value }
                holders.keys.flatMap { id -> byOwner[id].orEmpty().sortedBy { it.goal.id } }
            }
        }
        val progress = WidgetData.Progress(
            checked = allItems.count {
                it.card.goal.goalState == GoalCheckmarkView.CheckState.GOAL_REACHED ||
                    it.card.goal.goalState == GoalCheckmarkView.CheckState.LIMIT_NOT_REACHED
            },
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

    private fun mapToEmpty(): List<ViewHolderType> {
        val emptyHint = resourceRepo.getString(R.string.no_goals_exist)
        val addHint = resourceRepo.getString(R.string.goal_add_hint)
            .toSpannableString()
            .apply {
                setForegroundSpan(color = resourceRepo.getColor(R.color.textHintCommon))
            }

        return HintBigViewData(
            text = SpannableStringBuilder()
                .append(emptyHint)
                .append("\n")
                .append(addHint),
            infoIconVisible = true,
            closeIconVisible = false,
        ).let(::listOf)
    }

    private fun mapToAllFinished(): List<ViewHolderType> {
        return HintBigViewData(
            text = resourceRepo.getString(R.string.all_goals_finished),
            infoIconVisible = false,
            closeIconVisible = false,
        ).let(::listOf)
    }

    data class WidgetData(
        val items: List<Item>,
        val dailyProgress: Progress?,
        val emptyMessage: String,
        val date: String,
    ) {

        data class Progress(
            val checked: Int,
            val total: Int,
        )

        data class Item(
            val card: StatisticsGoalViewData,
            val goal: RecordTypeGoal,
            val tracked: Long,
            val runningCount: Long,
            val estimate: GetGoalCompletionEstimateInteractor.Estimate?,
        )
    }

    private data class RangeResult(
        val rangeLength: RangeLength,
        val items: List<WidgetData.Item>,
        val progress: WidgetData.Progress,
        val hasHiddenFinishedGoals: Boolean,
    )
}