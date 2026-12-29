package com.example.util.simpletimetracker.domain.mapper

import com.example.util.simpletimetracker.domain.record.mapper.UnCoveredRangesMapper
import com.example.util.simpletimetracker.domain.record.mapper.UntrackedRecordMapper
import com.example.util.simpletimetracker.domain.record.model.Range
import org.junit.Assert.assertEquals
import org.junit.Test

class UntrackedRecordMapperTest {

    @Test
    fun recordsOutsideTheWindowDoNotCreateUntrackedTime() {
        val subject = UntrackedRecordMapper(UnCoveredRangesMapper())

        val result = subject.calculateUntrackedRanges(
            records = listOf(Range(2L, 5L), Range(12L, 14L), Range(25L, 30L)),
            range = Range(10L, 20L),
            minStart = 2L,
            maxEnd = 30L,
            durationCutoff = 0L,
        )

        assertEquals(listOf(Range(10L, 12L), Range(14L, 20L)), result)
    }
}
