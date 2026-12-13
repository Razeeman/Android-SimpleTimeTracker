package com.example.util.simpletimetracker.feature_statistics_detail.interactor

import com.example.util.simpletimetracker.core.mapper.TimeMapper
import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.domain.base.DurationFormat
import com.example.util.simpletimetracker.domain.base.UNTRACKED_ITEM_ID
import com.example.util.simpletimetracker.domain.extension.orZero
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.domain.record.mapper.RangeMapper
import com.example.util.simpletimetracker.domain.record.model.RecordBase
import com.example.util.simpletimetracker.domain.recordType.interactor.RecordTypeInteractor
import com.example.util.simpletimetracker.domain.recordType.model.RecordType
import com.example.util.simpletimetracker.domain.statistics.mapper.StatisticsDurationWithoutOverlapsMapper
import com.example.util.simpletimetracker.domain.statistics.model.RangeLength
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_statistics_detail.R
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailBlock
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailCardViewData
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailCardInternalViewData
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailClickablePopup
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailClickableTracked
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class StatisticsDetailStatsInteractor @Inject constructor(
    private val prefsInteractor: PrefsInteractor,
    private val recordTypeInteractor: RecordTypeInteractor,
    private val timeMapper: TimeMapper,
    private val rangeMapper: RangeMapper,
    private val resourceRepo: ResourceRepo,
    private val durationWithoutOverlapsMapper: StatisticsDurationWithoutOverlapsMapper,
) {

    suspend fun getStatsViewData(
        records: List<RecordBase>,
        compareRecords: List<RecordBase>,
        showComparison: Boolean,
        rangeLength: RangeLength,
        rangePosition: Int,
    ): StatsViewData = withContext(Dispatchers.Default) {
        val isDarkTheme = prefsInteractor.getDarkMode()
        val firstDayOfWeek = prefsInteractor.getFirstDayOfWeek()
        val startOfDayShift = prefsInteractor.getStartOfDayShift()
        val useMilitaryTime = prefsInteractor.getUseMilitaryTimeFormat()
        val durationFormat = prefsInteractor.getDurationFormat()
        val showSeconds = prefsInteractor.getShowSeconds()
        val types = recordTypeInteractor.getAll()

        val range = timeMapper.getRangeStartAndEnd(
            rangeLength = rangeLength,
            shift = rangePosition,
            firstDayOfWeek = firstDayOfWeek,
            startOfDayShift = startOfDayShift,
        )

        return@withContext mapStatsData(
            records = if (range.isUndefined) {
                records
            } else {
                rangeMapper.getRecordsFromRange(records, range)
                    .map { rangeMapper.clampRecordToRange(it, range) }
            },
            compareRecords = if (range.isUndefined) {
                compareRecords
            } else {
                rangeMapper.getRecordsFromRange(compareRecords, range)
                    .map { rangeMapper.clampRecordToRange(it, range) }
            },
            showComparison = showComparison,
            types = types,
            isDarkTheme = isDarkTheme,
            useMilitaryTime = useMilitaryTime,
            durationFormat = durationFormat,
            showSeconds = showSeconds,
        )
    }

    fun getEmptyStatsViewData(): StatsViewData {
        return mapToStatsViewData(
            totalDuration = "",
            compareTotalDuration = "",
            totalDurationClickMessage = null,
            timesTracked = null,
            compareTimesTracked = "",
            timesTrackedIcon = null,
            shortestRecord = "",
            compareShortestRecord = "",
            shortestRecordDate = null,
            averageRecord = "",
            compareAverageRecord = "",
            longestRecord = "",
            compareLongestRecord = "",
            longestRecordDate = null,
            recordDates = mapRecordDates(
                records = emptyList(),
                compareRecords = emptyList(),
                typesMap = emptyMap(),
                showComparison = false,
                useMilitaryTime = false,
                durationFormat = DurationFormat.HOURS,
                showSeconds = false,
            ),
        )
    }

    private fun mapStatsData(
        records: List<RecordBase>,
        compareRecords: List<RecordBase>,
        showComparison: Boolean,
        types: List<RecordType>,
        isDarkTheme: Boolean,
        useMilitaryTime: Boolean,
        durationFormat: DurationFormat,
        showSeconds: Boolean,
    ): StatsViewData {
        val typesMap = types.associateBy { it.id }
        val durations = records.map(RecordBase::duration)
        val compareDurations = compareRecords.map(RecordBase::duration)

        val shortestRecord = records.minByOrNull(RecordBase::duration)
        val longestRecord = records.maxByOrNull(RecordBase::duration)

        val emptyValue by lazy {
            resourceRepo.getString(R.string.statistics_detail_empty)
        }
        val recordsAllIcon = StatisticsDetailCardInternalViewData.Icon(
            iconDrawable = R.drawable.arrow_right,
            iconColor = resourceRepo.getThemedAttr(R.attr.appInactiveColor, isDarkTheme),
        )

        fun formatInterval(value: Long?): String {
            value ?: return emptyValue
            return timeMapper.formatInterval(
                interval = value,
                forceSeconds = showSeconds,
                durationFormat = durationFormat,
            )
        }

        fun getAverage(values: List<Long>): Long? {
            return if (values.isNotEmpty()) {
                values.sum() / values.size
            } else {
                null
            }
        }

        fun processComparisonString(value: String): String {
            return value
                .takeIf { showComparison }
                ?.let { "($it)" }
                .orEmpty()
        }

        fun formatRecordDetails(record: RecordBase): String {
            val names = formatRecordActivityNames(record, typesMap)
            val date = timeMapper.formatDateTimeYear(record.timeStarted, useMilitaryTime)
            return if (names == null) date else "$names\n$date"
        }

        fun getTotalDurationClickMessage(): String? {
            return if (records.any { UNTRACKED_ITEM_ID !in it.typeIds }) {
                val result = StringBuilder()
                result.append(resourceRepo.getString(R.string.statistics_detail_total_without_overlaps))
                result.append("\n")
                // Records are already clamped. Match the detailed total's exact durations
                // before applying the selected display precision.
                val total = durationWithoutOverlapsMapper.map(records.asSequence())
                result.append(formatInterval(total))
                result.toString()
            } else {
                null
            }
        }

        return mapToStatsViewData(
            totalDuration = durations.sum()
                .let(::formatInterval),
            compareTotalDuration = compareDurations.sum()
                .let(::formatInterval)
                .let(::processComparisonString),
            totalDurationClickMessage = getTotalDurationClickMessage(),
            timesTracked = records.size,
            compareTimesTracked = compareRecords.size.toString()
                .let(::processComparisonString),
            timesTrackedIcon = recordsAllIcon,
            shortestRecord = shortestRecord?.duration
                .let(::formatInterval),
            compareShortestRecord = compareDurations.minOrNull()
                .let(::formatInterval)
                .let(::processComparisonString),
            shortestRecordDate = shortestRecord
                ?.let(::formatRecordDetails),
            averageRecord = getAverage(durations)
                .let(::formatInterval),
            compareAverageRecord = getAverage(compareDurations)
                .let(::formatInterval)
                .let(::processComparisonString),
            longestRecord = longestRecord?.duration
                .let(::formatInterval),
            compareLongestRecord = compareDurations.maxOrNull()
                .let(::formatInterval)
                .let(::processComparisonString),
            longestRecordDate = longestRecord
                ?.let(::formatRecordDetails),
            recordDates = mapRecordDates(
                records = records,
                compareRecords = compareRecords,
                typesMap = typesMap,
                showComparison = showComparison,
                useMilitaryTime = useMilitaryTime,
                durationFormat = durationFormat,
                showSeconds = showSeconds,
            ),
        )
    }

    private fun formatRecordActivityNames(record: RecordBase, typesMap: Map<Long, RecordType>): String? {
        return record.typeIds
            .mapNotNull(typesMap::get)
            .map(RecordType::name)
            .takeUnless { it.isEmpty() }
            ?.joinToString()
    }

    private fun mapRecordDates(
        records: List<RecordBase>,
        compareRecords: List<RecordBase>,
        typesMap: Map<Long, RecordType>,
        showComparison: Boolean,
        useMilitaryTime: Boolean,
        durationFormat: DurationFormat,
        showSeconds: Boolean,
    ): StatisticsDetailCardViewData {
        val first = records.minByOrNull(RecordBase::timeStarted)
        val last = records.maxByOrNull(RecordBase::timeEnded)
        val compareFirst = compareRecords.minOfOrNull { it.timeStarted }
        val compareLast = compareRecords.maxOfOrNull { it.timeEnded }
        val spanLabel = resourceRepo.getString(R.string.statistics_detail_record_span)
        val timeSinceLabel = resourceRepo.getString(R.string.statistics_detail_time_since)
        val emptyValue = resourceRepo.getString(R.string.statistics_detail_empty)
        val now = System.currentTimeMillis()

        fun formatDate(value: Long?): String {
            return value?.let { timeMapper.formatDateTimeYear(it, useMilitaryTime) } ?: emptyValue
        }

        fun formatDuration(value: Long, format: DurationFormat = durationFormat): String {
            return timeMapper.formatInterval(value, showSeconds, format)
        }

        fun comparison(value: String): String {
            return if (showComparison) "($value)" else ""
        }

        fun formatPopupDuration(label: String, duration: Long): String {
            val value = formatDuration(duration)
            val days = formatDuration(duration, DurationFormat.DAYS)
            return if (value == days) "$label\n$value" else "$label\n$value\n($days)"
        }

        val spanMessage = if (first != null && last != null) {
            formatPopupDuration(spanLabel, last.timeEnded - first.timeStarted)
        } else {
            null
        }

        fun recordPopup(record: RecordBase, timestamp: Long): StatisticsDetailClickablePopup {
            val activityNames = formatRecordActivityNames(record, typesMap)
            val timeSince = formatPopupDuration(timeSinceLabel, now - timestamp)
            val message = listOfNotNull(activityNames, timeSince, spanMessage).joinToString("\n\n")
            return StatisticsDetailClickablePopup(message)
        }

        return StatisticsDetailCardViewData(
            block = StatisticsDetailBlock.Dates,
            title = "",
            marginTopDp = 0,
            data = listOf(
                StatisticsDetailCardInternalViewData(
                    value = formatDate(first?.timeStarted),
                    valueChange = StatisticsDetailCardInternalViewData.ValueChange.None,
                    secondValue = comparison(formatDate(compareFirst)),
                    description = resourceRepo.getString(R.string.statistics_detail_first_record),
                    clickable = first?.let { recordPopup(it, it.timeStarted) },
                ),
                StatisticsDetailCardInternalViewData(
                    value = formatDate(last?.timeEnded),
                    valueChange = StatisticsDetailCardInternalViewData.ValueChange.None,
                    secondValue = comparison(formatDate(compareLast)),
                    description = resourceRepo.getString(R.string.statistics_detail_last_record),
                    clickable = last?.let { recordPopup(it, it.timeEnded) },
                ),
            ),
            isElevated = true,
        )
    }

    private fun mapToStatsViewData(
        totalDuration: String,
        compareTotalDuration: String,
        totalDurationClickMessage: String?,
        timesTracked: Int?,
        compareTimesTracked: String,
        timesTrackedIcon: StatisticsDetailCardInternalViewData.Icon?,
        shortestRecord: String,
        compareShortestRecord: String,
        shortestRecordDate: String?,
        averageRecord: String,
        compareAverageRecord: String,
        longestRecord: String,
        compareLongestRecord: String,
        longestRecordDate: String?,
        recordDates: StatisticsDetailCardViewData,
    ): StatsViewData {
        val total = listOf(
            StatisticsDetailCardInternalViewData(
                value = totalDuration,
                valueChange = StatisticsDetailCardInternalViewData.ValueChange.None,
                secondValue = compareTotalDuration,
                description = resourceRepo.getString(R.string.statistics_detail_total_duration),
                clickable = totalDurationClickMessage?.let { StatisticsDetailClickablePopup(it) },
                accented = true,
                increasedVerticalPadding = true,
                titleTextSizeSp = 22,
            ),
            StatisticsDetailCardInternalViewData(
                value = timesTracked?.toString() ?: "",
                valueChange = StatisticsDetailCardInternalViewData.ValueChange.None,
                secondValue = compareTimesTracked,
                description = resourceRepo.getQuantityString(
                    R.plurals.statistics_detail_times_tracked, timesTracked.orZero(),
                ),
                icon = timesTrackedIcon,
                clickable = StatisticsDetailClickableTracked,
                accented = true,
                increasedVerticalPadding = true,
                titleTextSizeSp = 22,
            ),
        )
        val averageRecord = listOf(
            StatisticsDetailCardInternalViewData(
                value = shortestRecord,
                valueChange = StatisticsDetailCardInternalViewData.ValueChange.None,
                secondValue = compareShortestRecord,
                description = resourceRepo.getString(R.string.statistics_detail_shortest_record),
                clickable = shortestRecordDate?.let { StatisticsDetailClickablePopup(it) },
            ),
            StatisticsDetailCardInternalViewData(
                value = averageRecord,
                valueChange = StatisticsDetailCardInternalViewData.ValueChange.None,
                secondValue = compareAverageRecord,
                description = resourceRepo.getString(R.string.statistics_detail_average_record),
            ),
            StatisticsDetailCardInternalViewData(
                value = longestRecord,
                valueChange = StatisticsDetailCardInternalViewData.ValueChange.None,
                secondValue = compareLongestRecord,
                description = resourceRepo.getString(R.string.statistics_detail_longest_record),
                clickable = longestRecordDate?.let { StatisticsDetailClickablePopup(it) },
            ),
        )

        return StatsViewData(
            total = StatisticsDetailCardViewData(
                block = StatisticsDetailBlock.Total,
                title = "",
                marginTopDp = 8,
                data = total,
                isElevated = true,
            ),
            details = listOf(
                StatisticsDetailCardViewData(
                    block = StatisticsDetailBlock.Average,
                    title = "",
                    marginTopDp = 4,
                    data = averageRecord,
                    isElevated = true,
                ),
                recordDates,
            ),
        )
    }

    data class StatsViewData(
        val total: StatisticsDetailCardViewData,
        val details: List<ViewHolderType>,
    )
}
