package com.example.util.simpletimetracker.domain.record.mapper

import com.example.util.simpletimetracker.domain.record.model.Range
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

class UntrackedRecordMapper @Inject constructor(
    private val unCoveredRangesMapper: UnCoveredRangesMapper,
) {

    fun calculateUntrackedRanges(
        records: List<Range>,
        range: Range,
        minStart: Long,
        maxEnd: Long,
        durationCutoff: Long,
    ): List<Range> {
        val untrackedTimeStart = max(minStart, range.timeStarted)
        if (range.timeEnded < untrackedTimeStart) return emptyList()
        val untrackedTimeEndRange = min(maxEnd, range.timeEnded)
        if (range.timeStarted > untrackedTimeEndRange) return emptyList()

        return unCoveredRangesMapper
            .map(untrackedTimeStart, untrackedTimeEndRange, records)
            .filter { filter(it.duration, durationCutoff) }
    }

    fun filter(
        duration: Long,
        durationCutoff: Long,
    ): Boolean {
        return if (durationCutoff > 0) {
            // Filter only untracked records that are longer than a cutoff
            duration > durationCutoff * 1000
        } else {
            true
        }
    }
}