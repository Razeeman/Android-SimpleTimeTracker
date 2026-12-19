package com.example.util.simpletimetracker.feature_statistics_detail.interactor

import com.example.util.simpletimetracker.core.extension.setToStartOfDay
import com.example.util.simpletimetracker.core.extension.shift
import com.example.util.simpletimetracker.core.extension.shiftTimeStamp
import com.example.util.simpletimetracker.core.mapper.TimeMapper
import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.domain.base.OneShotValue
import com.example.util.simpletimetracker.domain.extension.orZero
import com.example.util.simpletimetracker.domain.extension.rotateLeft
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.domain.record.mapper.RangeMapper
import com.example.util.simpletimetracker.domain.daysOfWeek.model.DayOfWeek
import com.example.util.simpletimetracker.domain.extension.plusAssign
import com.example.util.simpletimetracker.domain.record.model.Range
import com.example.util.simpletimetracker.domain.statistics.model.RangeLength
import com.example.util.simpletimetracker.domain.record.model.RecordBase
import com.example.util.simpletimetracker.domain.recordType.extension.adjustedValue
import com.example.util.simpletimetracker.domain.recordType.extension.isSuccessful
import com.example.util.simpletimetracker.domain.recordType.extension.getLongest
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_statistics_detail.R
import com.example.util.simpletimetracker.feature_statistics_detail.customView.SeriesCalendarView
import com.example.util.simpletimetracker.feature_statistics_detail.customView.SeriesView
import com.example.util.simpletimetracker.feature_statistics_detail.mapper.StatisticsDetailViewDataMapper
import com.example.util.simpletimetracker.feature_statistics_detail.model.StreaksGoal
import com.example.util.simpletimetracker.domain.statistics.model.StatisticsStreaksType
import com.example.util.simpletimetracker.feature_base_adapter.buttonsRow.ButtonsRowItemViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailBlock
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailButtonViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailCardViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailExpandButtonViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailHintViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailProgressBarViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailSeriesCalendarViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailSeriesChartViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailValueRowViewData
import com.example.util.simpletimetracker.feature_statistics_detail.mapper.StatisticsDetailGoalsViewDataMapper
import com.example.util.simpletimetracker.feature_statistics_detail.mapper.mapItem
import com.example.util.simpletimetracker.feature_statistics_detail.mapper.mapItems
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailCardInternalViewData
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailStreaksGoalViewData
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailStreaksTypeViewData
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailStreaksViewData
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailViewData
import com.example.util.simpletimetracker.feature_views.extension.setImageSpan
import com.example.util.simpletimetracker.feature_views.extension.toSpannableString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Calendar
import javax.inject.Inject
import kotlin.math.abs

class StatisticsDetailStreaksInteractor @Inject constructor(
    private val prefsInteractor: PrefsInteractor,
    private val timeMapper: TimeMapper,
    private val rangeMapper: RangeMapper,
    private val resourceRepo: ResourceRepo,
    private val statisticsDetailGoalsViewDataMapper: StatisticsDetailGoalsViewDataMapper,
    private val statisticsDetailViewDataMapper: StatisticsDetailViewDataMapper,
) {

    private val emptyValue by lazy { resourceRepo.getString(R.string.statistics_detail_empty) }

    fun getEmptyStreaksViewData(): StatisticsDetailStreaksViewData {
        return StatisticsDetailStreaksViewData(
            viewData = listOf(
                mapToStatsViewData(
                    longestStreak = "",
                    compareLongestStreak = "",
                    currentStreak = "",
                    compareCurrentStreak = "",
                    hasCurrentStreak = false,
                ).mapItem(),
            ),
        )
    }

    fun getSelectedGoal(
        goals: List<RecordTypeGoal>,
        dailyGoalPosition: Int?,
    ): RecordTypeGoal? {
        return dailyGoalPosition?.let { goals.getOrNull(it) } ?: goals.getLongest()
    }

    suspend fun getStreaksViewData(
        records: List<RecordBase>,
        compareRecords: List<RecordBase>,
        showComparison: Boolean,
        rangeLength: RangeLength,
        rangePosition: Int,
        streaksType: StatisticsStreaksType,
        streaksGoal: StreaksGoal,
        goals: List<RecordTypeGoal>,
        goal: RecordTypeGoal?,
        compareGoal: RecordTypeGoal?,
        isHistoryExpanded: Boolean,
    ): StatisticsDetailStreaksViewData = withContext(Dispatchers.Default) {
        val calendar = Calendar.getInstance()
        val firstDayOfWeek = prefsInteractor.getFirstDayOfWeek()
        val startOfDayShift = prefsInteractor.getStartOfDayShift()

        val range = timeMapper.getRangeStartAndEnd(
            rangeLength = rangeLength,
            shift = rangePosition,
            firstDayOfWeek = firstDayOfWeek,
            startOfDayShift = 0, // ignore start of day shift, add later.
        )

        val statsData = mapStatsData(
            range = range,
            records = records,
            rangeLength = rangeLength,
            firstDayOfWeek = firstDayOfWeek,
            startOfDayShift = startOfDayShift,
            streaksType = streaksType,
            streaksGoal = streaksGoal,
            goal = goal,
        )
        val compareStatsData = if (showComparison) {
            mapStatsData(
                range = range,
                records = compareRecords,
                rangeLength = rangeLength,
                firstDayOfWeek = firstDayOfWeek,
                startOfDayShift = startOfDayShift,
                streaksType = streaksType,
                streaksGoal = streaksGoal,
                goal = compareGoal,
            )
        } else {
            null
        }

        val streaksCanBeShown = rangeLength !is RangeLength.Day // No point count streak of one day.

        val hasDataToShow = streaksCanBeShown &&
            statsData.rangeCurrentData.size > 1 // one data point would be the same as Longest streak card.

        val hasComparisonDataToShow = streaksCanBeShown &&
            compareStatsData?.rangeCurrentData.orEmpty().size > 1

        val hasData = hasDataToShow || hasComparisonDataToShow
        val visibleStreaksCount = if (isHistoryExpanded) MAX_STREAKS_IN_CHART else DEFAULT_STREAKS_IN_CHART
        val showHistoryToggle = statsData.rangeCurrentData.size > DEFAULT_STREAKS_IN_CHART ||
            compareStatsData?.rangeCurrentData.orEmpty().size > DEFAULT_STREAKS_IN_CHART

        val streaksListData = if (hasData) {
            statsData.rangeCurrentData.take(visibleStreaksCount).map {
                mapStreaksListViewData(
                    data = it,
                    startOfDayShift = startOfDayShift,
                    calendar = calendar,
                )
            }
        } else {
            emptyList()
        }
        val streaksListCompareData = if (showComparison && hasData) {
            compareStatsData?.rangeCurrentData.orEmpty().take(visibleStreaksCount).map {
                mapStreaksListViewData(
                    data = it,
                    startOfDayShift = startOfDayShift,
                    calendar = calendar,
                )
            }
        } else {
            emptyList()
        }

        val streaksCalendarCanBeShown = statsData.calendarData.size > 1
        val isCalendarShownInOneRow = isCalendarShownInOneRow(
            dataSize = statsData.calendarData.size,
            rangeLength = rangeLength,
        )
        val calendarRowsCount = if (isCalendarShownInOneRow) 1 else 7

        val streaks = mapToStreaks(
            statsData = statsData,
            compareStatsData = compareStatsData,
            rangeLength = rangeLength,
            isDarkTheme = prefsInteractor.getDarkMode(),
        )

        val streakGoalTypeData = mapToStreaksGoalViewData(
            streaksGoal = streaksGoal,
            dailyGoal = goal,
            compareGoalType = compareGoal,
            rangeLength = rangeLength,
        )
        val streakGoalSelectData = mapToStreaksGoalSelectViewData(
            streaksGoal = streaksGoal,
            goals = goals,
            selectedGoal = goal,
            rangeLength = rangeLength,
        )

        val streakTypeData = if (hasData) {
            ButtonsRowItemViewData(
                block = StatisticsDetailBlock.SeriesType,
                marginTopDp = 0,
                data = mapToStreaksTypeViewData(streaksType),
            )
        } else {
            null
        }

        val calendarData = if (streaksCalendarCanBeShown) {
            statsData.calendarData
        } else {
            emptyList()
        }

        val compareCalendarData = if (showComparison && streaksCalendarCanBeShown) {
            compareStatsData?.calendarData.orEmpty()
        } else {
            emptyList()
        }

        val streaksListViewData = mutableListOf<StatisticsDetailViewData.Item<*>>()
        streaksListViewData += streaksListData.takeIf { it.isNotEmpty() }?.let {
            StatisticsDetailSeriesChartViewData(
                block = StatisticsDetailBlock.SeriesChart,
                color = null, // Replaced later.
                data = it,
                animate = OneShotValue(true),
            )
        }?.mapItem(forComparison = false)
        streaksListViewData += streaksListCompareData.takeIf { it.isNotEmpty() }?.let {
            StatisticsDetailSeriesChartViewData(
                block = StatisticsDetailBlock.SeriesChartComparison,
                color = null, // Replaced later.
                data = it,
                animate = OneShotValue(true),
            )
        }?.mapItem(forComparison = true)
        if (hasData && showHistoryToggle) {
            streaksListViewData += StatisticsDetailExpandButtonViewData(
                block = StatisticsDetailBlock.SeriesHistoryToggle,
                isExpanded = isHistoryExpanded,
            ).mapItem()
        }
        streaksListViewData += listOfNotNull(streakTypeData).mapItems()
        if (streaksListViewData.isNotEmpty()) {
            val hint = StatisticsDetailHintViewData(
                block = StatisticsDetailBlock.SeriesHistoryHint,
                text = resourceRepo.getString(R.string.statistics_detail_streaks_history),
                compact = false,
            ).mapItem()
            streaksListViewData.add(0, hint)
        }

        val calendarViewData = mutableListOf<StatisticsDetailViewData.Item<*>>()
        calendarViewData += calendarData.takeIf { it.isNotEmpty() }?.let {
            StatisticsDetailSeriesCalendarViewData(
                block = StatisticsDetailBlock.SeriesCalendar,
                color = null, // Replaced later.
                data = it,
                rowsCount = calendarRowsCount,
            )
        }?.mapItem(forComparison = false)
        calendarViewData += compareCalendarData.takeIf { it.isNotEmpty() }?.let {
            StatisticsDetailSeriesCalendarViewData(
                block = StatisticsDetailBlock.SeriesCalendarComparison,
                color = null, // Replaced later.
                data = it,
                rowsCount = calendarRowsCount,
            )
        }?.mapItem(forComparison = true)
        if (calendarViewData.isNotEmpty()) {
            val hint = StatisticsDetailHintViewData(
                block = StatisticsDetailBlock.SeriesCalendarHint,
                text = resourceRepo.getString(R.string.statistics_detail_activity_calendar),
                compact = true,
            ).mapItem()
            calendarViewData.add(0, hint)
        }

        val completionViewData = if (streaksCalendarCanBeShown) {
            mapCalendarCompletion(
                calendarData = calendarData,
                compareCalendarData = compareStatsData?.calendarData,
            )
        } else {
            emptyList()
        }

        val viewData = mutableListOf<StatisticsDetailViewData.Item<*>>()
        viewData += streakGoalTypeData.mapItems()
        viewData += streakGoalSelectData.mapItems()
        viewData += streaks.mapItem()
        viewData += completionViewData.mapItems()
        viewData += calendarViewData
        viewData += streaksListViewData

        return@withContext StatisticsDetailStreaksViewData(
            viewData = viewData,
        )
    }

    private fun mapToStreaksTypeViewData(
        streaksType: StatisticsStreaksType,
    ): List<ViewHolderType> {
        val types = listOf(
            StatisticsStreaksType.LONGEST,
            StatisticsStreaksType.LATEST,
        )

        return types.map {
            StatisticsDetailStreaksTypeViewData(
                type = it,
                name = mapToStreakTypeName(it),
                isSelected = it == streaksType,
            )
        }
    }

    private fun mapToStreaksGoalViewData(
        streaksGoal: StreaksGoal,
        dailyGoal: RecordTypeGoal?,
        compareGoalType: RecordTypeGoal?,
        rangeLength: RangeLength,
    ): List<ViewHolderType> {
        if (dailyGoal == null && compareGoalType == null) {
            return emptyList()
        }
        if (rangeLength is RangeLength.Day) {
            return emptyList()
        }

        val types = listOf(
            StreaksGoal.ANY,
            StreaksGoal.GOAL,
        )

        return types.map {
            StatisticsDetailStreaksGoalViewData(
                type = it,
                name = mapToStreakGoalName(it),
                isSelected = it == streaksGoal,
            )
        }.let {
            ButtonsRowItemViewData(
                block = StatisticsDetailBlock.SeriesGoal,
                marginTopDp = 0,
                data = it,
            )
        }.let(::listOf)
    }

    private fun mapToStreaksGoalSelectViewData(
        streaksGoal: StreaksGoal,
        goals: List<RecordTypeGoal>,
        selectedGoal: RecordTypeGoal?,
        rangeLength: RangeLength,
    ): List<ViewHolderType> {
        if (streaksGoal != StreaksGoal.GOAL || goals.size <= 1) return emptyList()
        if (rangeLength is RangeLength.Day) return emptyList()
        selectedGoal ?: return emptyList()

        return StatisticsDetailButtonViewData(
            marginTopDp = -10,
            data = StatisticsDetailButtonViewData.Button(
                block = StatisticsDetailBlock.SeriesGoalSelect,
                text = statisticsDetailGoalsViewDataMapper.mapGoalName(selectedGoal),
                isSelected = false,
                hasIcon = true,
            ),
            dataSecond = null,
        ).let(::listOf)
    }

    private fun mapToStreakTypeName(streaksType: StatisticsStreaksType): String {
        return when (streaksType) {
            StatisticsStreaksType.LONGEST -> R.string.statistics_detail_streaks_history_longest
            StatisticsStreaksType.LATEST -> R.string.statistics_detail_streaks_latest
        }.let(resourceRepo::getString)
    }

    private fun mapToStreakGoalName(streaksGoal: StreaksGoal): String {
        return when (streaksGoal) {
            StreaksGoal.ANY -> R.string.statistics_detail_streaks_any
            StreaksGoal.GOAL -> R.string.statistics_detail_streaks_goal
        }.let(resourceRepo::getString)
    }

    private fun mapStatsData(
        range: Range,
        records: List<RecordBase>,
        rangeLength: RangeLength,
        firstDayOfWeek: DayOfWeek,
        startOfDayShift: Long,
        streaksType: StatisticsStreaksType,
        streaksGoal: StreaksGoal,
        goal: RecordTypeGoal?,
    ): IntermediateData {
        val stats = calculate(
            range = range,
            records = records,
            firstDayOfWeek = firstDayOfWeek,
            startOfDayShift = startOfDayShift,
            streaksType = streaksType,
            streaksGoal = streaksGoal,
            goal = goal,
            rangeLength = rangeLength,
            calculateCalendar = true,
        )

        // If range is not all data - calculate current streak on all data.
        val statsWithCurrentStreak = if (rangeLength is RangeLength.All) {
            stats
        } else {
            val currentStreak = calculate(
                range = Range(timeStarted = 0, timeEnded = 0),
                records = records,
                firstDayOfWeek = firstDayOfWeek,
                startOfDayShift = startOfDayShift,
                streaksType = streaksType,
                streaksGoal = streaksGoal,
                goal = goal,
                rangeLength = rangeLength,
                calculateCalendar = false,
            ).currentStreak
            stats.copy(currentStreak = currentStreak)
        }

        // Find current streak in streaks list and highlight it.
        // Streak is found by start or end date, because no streak can have equal start or end.
        val currentStreak = statsWithCurrentStreak.currentStreak
        val rangeCurrentData = stats.rangeCurrentData
            .map { streak ->
                val isCurrent = streak.streakStart == currentStreak.streakStart ||
                    streak.streakEnd == currentStreak.streakEnd
                if (isCurrent) streak.copy(highlighted = true) else streak
            }

        return statsWithCurrentStreak.copy(rangeCurrentData = rangeCurrentData)
    }

    private fun calculate(
        range: Range,
        records: List<RecordBase>,
        firstDayOfWeek: DayOfWeek,
        startOfDayShift: Long,
        streaksType: StatisticsStreaksType,
        streaksGoal: StreaksGoal,
        goal: RecordTypeGoal?,
        rangeLength: RangeLength,
        calculateCalendar: Boolean,
    ): IntermediateData {
        // If it doesn't have a goal - count any duration.
        val defaultGoalType = RecordTypeGoal.Type.Duration(1)
        val defaultGoalSubtype = RecordTypeGoal.Subtype.Goal

        val goalType = if (streaksGoal == StreaksGoal.GOAL) {
            goal?.type ?: defaultGoalType
        } else {
            defaultGoalType
        }
        val goalSubtype = if (streaksGoal == StreaksGoal.GOAL) {
            goal?.subtype ?: defaultGoalSubtype
        } else {
            defaultGoalSubtype
        }
        // Pair of day start to data on this day (duration or count).
        val durations: List<Pair<Long, Long>> = getRanges(
            range = if (range.isUndefined) {
                Range(
                    timeStarted = records.minByOrNull { it.timeStarted }
                        ?.timeStarted
                        ?: System.currentTimeMillis(),
                    timeEnded = System.currentTimeMillis(),
                )
            } else {
                range
            },
            firstDayOfWeek = firstDayOfWeek,
            startOfDayShift = startOfDayShift,
        ).map { day ->
            day.timeStarted to rangeMapper.getRecordsFromRange(
                records = records,
                range = Range(day.timeStarted, day.timeEnded),
            ).map {
                rangeMapper.clampToRange(
                    record = it,
                    range = Range(
                        timeStarted = day.timeStarted,
                        timeEnded = day.timeEnded,
                    ),
                )
            }.run {
                when (goalType) {
                    is RecordTypeGoal.Type.Count -> count().toLong()
                    is RecordTypeGoal.Type.Duration -> sumOf(Range::duration)
                }
            }
        }
        val goalValue = goalType.adjustedValue
        val todayRange = timeMapper.getRangeStartAndEnd(
            rangeLength = RangeLength.Day,
            shift = 0,
            firstDayOfWeek = firstDayOfWeek,
            startOfDayShift = startOfDayShift,
        )

        val data: MutableList<IntermediateData.Streak> = mutableListOf()
        var longestStreak: Long = 0
        var counter: Long = 0
        var streakStart: Long = 0
        var streakEnd: Long = 0
        durations.forEachIndexed { index, duration ->
            val isInPast = duration.first < todayRange.timeEnded
            val isSuccessful = goalSubtype.isSuccessful(
                current = duration.second,
                goalValue = goalValue,
            ) && isInPast
            val isLast = index == durations.size - 1
            if (isSuccessful) {
                counter++
                if (streakStart == 0L) streakStart = duration.first
                streakEnd = duration.first
            }
            if (!isSuccessful || isLast) {
                // Series of one day makes no sense.
                if (counter > 1) {
                    data += IntermediateData.Streak(
                        value = counter,
                        streakStart = streakStart,
                        streakEnd = streakEnd,
                        highlighted = false,
                    )
                }
                if (counter > longestStreak) longestStreak = counter
            }
            if (!isSuccessful && !isLast) {
                counter = 0
                streakStart = 0
                streakEnd = 0
            }
        }

        val rangeCurrentData = if (calculateCalendar) {
            when (streaksType) {
                StatisticsStreaksType.LONGEST -> data.sortByDescending { it.value }
                StatisticsStreaksType.LATEST -> data.sortByDescending { it.streakEnd }
            }
            data.take(MAX_STREAKS_IN_CHART)
        } else {
            emptyList()
        }

        val calendarData = if (calculateCalendar) {
            mapDurationsToCalendarData(
                data = durations,
                firstDayOfWeek = firstDayOfWeek,
                startOfDayShift = startOfDayShift,
                goalValue = goalValue,
                goalSubtype = goalSubtype,
                rangeLength = rangeLength,
            )
        } else {
            emptyList()
        }

        return IntermediateData(
            longestStreak = longestStreak.takeIf { it > 1 }.orZero(), // Series of one day makes no sense.
            currentStreak = IntermediateData.Streak(
                value = counter,
                streakStart = streakStart,
                streakEnd = streakEnd,
                highlighted = false,
            ),
            rangeCurrentData = rangeCurrentData,
            calendarData = calendarData,
        )
    }

    private fun getRanges(
        range: Range,
        firstDayOfWeek: DayOfWeek,
        startOfDayShift: Long,
    ): List<Range> {
        val start = range.timeStarted
        val end = range.timeEnded - 1 // end of day is beginning on next one, shift back.

        val numberOfDays = calculateCustomRangeGropings(
            rangeStart = start,
            rangeEnd = end,
            firstDayOfWeek = firstDayOfWeek,
        )

        return getDailyGroupings(
            startDate = end,
            numberOfDays = numberOfDays,
            startOfDayShift = startOfDayShift,
        )
    }

    private fun calculateCustomRangeGropings(
        rangeStart: Long,
        rangeEnd: Long,
        firstDayOfWeek: DayOfWeek,
    ): Int {
        val shift = timeMapper.toTimestampShift(
            fromTime = rangeStart,
            toTime = rangeEnd,
            range = RangeLength.Day,
            firstDayOfWeek = firstDayOfWeek,
        )

        return when {
            shift != 0L -> abs(shift).toInt() + 1 // compensate one shift.
            else -> 1
        }
    }

    private fun getDailyGroupings(
        startDate: Long,
        numberOfDays: Int,
        startOfDayShift: Long,
    ): List<Range> {
        val calendar = Calendar.getInstance()

        return (numberOfDays - 1 downTo 0).map { shift ->
            calendar.apply {
                timeInMillis = startDate
                setToStartOfDay()
            }
            calendar.add(Calendar.DATE, -shift)

            val rangeStart = calendar.timeInMillis
            val rangeEnd = calendar.apply { add(Calendar.DATE, 1) }.timeInMillis

            Range(
                timeStarted = calendar.shiftTimeStamp(rangeStart, startOfDayShift),
                timeEnded = calendar.shiftTimeStamp(rangeEnd, startOfDayShift),
            )
        }
    }

    // Data pairs each day's start time with its duration or count.
    private fun mapDurationsToCalendarData(
        data: List<Pair<Long, Long>>,
        firstDayOfWeek: DayOfWeek,
        startOfDayShift: Long,
        goalValue: Long,
        goalSubtype: RecordTypeGoal.Subtype,
        rangeLength: RangeLength,
    ): List<SeriesCalendarView.ViewData> {
        val days = listOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY,
            DayOfWeek.SUNDAY,
        ).let { list ->
            list.indexOf(firstDayOfWeek)
                .takeUnless { it == -1 }.orZero()
                .let(list::rotateLeft)
        }.reversed()

        val todayRange = timeMapper.getRangeStartAndEnd(
            rangeLength = RangeLength.Day,
            shift = 0,
            firstDayOfWeek = firstDayOfWeek,
            startOfDayShift = startOfDayShift,
        )
        val calendar = Calendar.getInstance()
        // Take last because data is from range start to range end.
        val endDayOfWeek: DayOfWeek? = data.lastOrNull()?.first?.let {
            calendar
                .apply {
                    timeInMillis = it
                    shift(-startOfDayShift)
                }
                .get(Calendar.DAY_OF_WEEK)
                .let(timeMapper::toDayOfWeek)
        }
        // If for example today is wednesday - need to add 4 dummy days to show correct position on view.
        val isCalendarShownInOneRow = isCalendarShownInOneRow(data.size, rangeLength)
        val daysToAdd = if (!isCalendarShownInOneRow) {
            days.indexOfFirst { it == endDayOfWeek }.takeUnless { it == -1 }.orZero()
        } else {
            0
        }
        val dummyDays = List(daysToAdd) { SeriesCalendarView.ViewData.Dummy }
        var minDataValue: Long? = null
        var maxDataValue: Long? = null
        data.forEach { (_, value) ->
            if (value > 0 && minDataValue == null) minDataValue = value
            if (value > 0 && value > maxDataValue.orZero()) maxDataValue = value
            if (value > 0 && value < minDataValue.orZero()) minDataValue = value
        }
        val dataValueRange = maxDataValue.orZero() - minDataValue.orZero()
        val dataValueRangeStep = dataValueRange / SeriesCalendarView.ViewData.ColorLevel.entries.size

        return dummyDays + data
            .map {
                val isInPast = it.first < todayRange.timeEnded
                val isSuccessful = goalSubtype.isSuccessful(
                    current = it.second,
                    goalValue = goalValue,
                ) && isInPast
                val rangeStart = calendar.shiftTimeStamp(it.first, -startOfDayShift)
                val monthLegend = if (!isCalendarShownInOneRow) {
                    timeMapper.formatShortMonth(rangeStart)
                } else {
                    ""
                }
                if (isSuccessful) {
                    val colorLevel = mapColorLevel(
                        dataValueRangeStep = dataValueRangeStep,
                        value = it.second,
                        minDataValue = minDataValue,
                    )
                    SeriesCalendarView.ViewData.Present(
                        rangeStart = rangeStart,
                        monthLegend = monthLegend,
                        value = it.second,
                        colorLevel = colorLevel,
                    )
                } else {
                    SeriesCalendarView.ViewData.NotPresent(
                        rangeStart = rangeStart,
                        monthLegend = monthLegend,
                        value = it.second,
                    )
                }
            }
            .reversed()
    }

    private fun mapToStreaks(
        statsData: IntermediateData,
        compareStatsData: IntermediateData?,
        rangeLength: RangeLength,
        isDarkTheme: Boolean,
    ): ViewHolderType {
        fun processLongestStreak(value: Long): String {
            // No point count streak of one day.
            return value.takeUnless { rangeLength is RangeLength.Day }
                ?.toString()
                ?: emptyValue
        }

        fun processComparisonString(value: String?): String {
            return value
                ?.let { "($it)" }
                .orEmpty()
        }

        return mapToStatsViewData(
            longestStreak = statsData.longestStreak
                .let(::processLongestStreak),
            compareLongestStreak = compareStatsData?.longestStreak
                ?.let(::processLongestStreak)
                .let(::processComparisonString),
            currentStreak = formatCurrentStreak(
                streak = statsData.currentStreak.value,
                isDarkTheme = isDarkTheme,
            ),
            compareCurrentStreak = compareStatsData?.currentStreak?.value
                ?.toString()
                .let(::processComparisonString),
            hasCurrentStreak = statsData.currentStreak.value > 0,
        )
    }

    private fun formatCurrentStreak(
        streak: Long,
        isDarkTheme: Boolean,
    ): CharSequence {
        val value = streak.toString()
        val icon = resourceRepo.getDrawable(R.drawable.streak_fire)
            ?.mutate() ?: return value
        val tintAttr = if (streak > 0) R.attr.colorSecondary else R.attr.appTextPrimaryColor
        icon.setTint(resourceRepo.getThemedAttr(tintAttr, isDarkTheme))

        // Use whitespace for both the gap and the span so the number is the only spoken text.
        val valueWithIcon = "$value\u00A0\u00A0".toSpannableString()
        return valueWithIcon.setImageSpan(
            start = valueWithIcon.lastIndex,
            length = 1,
            drawable = icon,
            sizeDp = 18,
            isCentered = true,
        )
    }

    private fun mapToStatsViewData(
        longestStreak: String,
        compareLongestStreak: String,
        currentStreak: CharSequence,
        compareCurrentStreak: String,
        hasCurrentStreak: Boolean,
    ): StatisticsDetailCardViewData {
        val cardItems = listOf(
            StatisticsDetailCardInternalViewData(
                value = currentStreak,
                valueChange = StatisticsDetailCardInternalViewData.ValueChange.None,
                secondValue = compareCurrentStreak,
                description = resourceRepo.getString(R.string.statistics_detail_streaks_current),
                accented = hasCurrentStreak,
                titleTextSizeSp = 22,
            ),
            StatisticsDetailCardInternalViewData(
                value = longestStreak,
                valueChange = StatisticsDetailCardInternalViewData.ValueChange.None,
                secondValue = compareLongestStreak,
                description = resourceRepo.getString(R.string.statistics_detail_streaks_longest),
                titleTextSizeSp = 22,
            ),
        )
        return StatisticsDetailCardViewData(
            block = StatisticsDetailBlock.Series,
            title = "",
            marginTopDp = 4,
            data = cardItems,
            isElevated = true,
        )
    }

    private fun mapCalendarCompletion(
        calendarData: List<SeriesCalendarView.ViewData>,
        compareCalendarData: List<SeriesCalendarView.ViewData>?,
    ): List<ViewHolderType> {
        fun processComparisonString(value: String?): String {
            return value
                ?.let { "($it)" }
                .orEmpty()
        }

        fun getPercentage(total: Int, completed: Int): Float? {
            return if (total != 0) completed * 100f / total else null
        }

        fun formatPercentage(percentage: Float?): String {
            return percentage?.let(statisticsDetailViewDataMapper::processPercentageString) ?: emptyValue
        }

        fun getCompletionData(
            data: List<SeriesCalendarView.ViewData>,
        ): CompletionData {
            val total = data.count { it !is SeriesCalendarView.ViewData.Dummy }
            val completed = data.count { it is SeriesCalendarView.ViewData.Present }
            val percentage = getPercentage(total, completed)

            return CompletionData(
                trackedDays = completed,
                totalDays = total,
                percentage = percentage,
            )
        }

        fun getTotal(data: CompletionData): String {
            val numberFormat = NumberFormat.getIntegerInstance()
            val totalFormatted = numberFormat.format(data.totalDays)
            val completedFormatted = numberFormat.format(data.trackedDays)
            val percentageFormatted = data.percentage.let(::formatPercentage)
            return "$completedFormatted / $totalFormatted · $percentageFormatted"
        }

        val completionData = calendarData.let(::getCompletionData)
        val comparisonCompletionData = compareCalendarData?.let(::getCompletionData)

        return listOf(
            StatisticsDetailValueRowViewData(
                block = StatisticsDetailBlock.SeriesCompletion,
                label = resourceRepo.getString(R.string.statistics_detail_streaks_days_tracked),
                value = completionData.let(::getTotal),
                comparison = comparisonCompletionData?.let(::getTotal)
                    .let(::processComparisonString),
                usePrimaryLabelColor = true,
            ),
            StatisticsDetailProgressBarViewData(
                block = StatisticsDetailBlock.SeriesCompletionProgress,
                progress = completionData.percentage.orZero(),
                animate = OneShotValue(true),
            ),
        )
    }

    private fun mapStreaksListViewData(
        data: IntermediateData.Streak,
        startOfDayShift: Long,
        calendar: Calendar,
    ): SeriesView.ViewData {
        return SeriesView.ViewData(
            value = data.value,
            legendStart = calendar.shiftTimeStamp(data.streakStart, -startOfDayShift)
                .let(timeMapper::formatDateYear),
            legendEnd = calendar.shiftTimeStamp(data.streakEnd, -startOfDayShift)
                .let(timeMapper::formatDateYear),
            highlighted = data.highlighted,
        )
    }

    private fun isCalendarShownInOneRow(
        dataSize: Int,
        rangeLength: RangeLength,
    ): Boolean {
        return when (rangeLength) {
            is RangeLength.Day,
            is RangeLength.Week,
            -> true
            is RangeLength.Month,
            is RangeLength.Year,
            -> false
            is RangeLength.All,
            is RangeLength.Last,
            is RangeLength.Custom,
            -> dataSize <= RANGE_ALL_STREAKS_CALENDAR_CUTOFF
        }
    }

    private fun mapColorLevel(
        dataValueRangeStep: Long,
        value: Long,
        minDataValue: Long?,
    ): SeriesCalendarView.ViewData.ColorLevel {
        return if (dataValueRangeStep == 0L) {
            SeriesCalendarView.ViewData.ColorLevel.entries.last()
        } else {
            ((value - minDataValue.orZero()) / dataValueRangeStep).let {
                SeriesCalendarView.ViewData.ColorLevel.entries
                    .firstOrNull { level -> level.value == it.toInt() }
                    ?: SeriesCalendarView.ViewData.ColorLevel.entries.last()
            }
        }
    }

    private data class IntermediateData(
        val longestStreak: Long,
        val currentStreak: Streak,
        val rangeCurrentData: List<Streak>,
        val calendarData: List<SeriesCalendarView.ViewData>,
    ) {

        data class Streak(
            val value: Long,
            val streakStart: Long,
            val streakEnd: Long,
            val highlighted: Boolean,
        )
    }

    private data class CompletionData(
        val trackedDays: Int,
        val totalDays: Int,
        val percentage: Float?,
    )

    companion object {
        private const val DEFAULT_STREAKS_IN_CHART = 5
        private const val MAX_STREAKS_IN_CHART = 10
        private const val RANGE_ALL_STREAKS_CALENDAR_CUTOFF = 21
    }
}
