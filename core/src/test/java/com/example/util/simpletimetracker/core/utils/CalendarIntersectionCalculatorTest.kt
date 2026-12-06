package com.example.util.simpletimetracker.core.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarIntersectionCalculatorTest {

    @Test
    fun activityOrderWinsWhenStartOrderReverses() {
        assertLayout(listOf(record(0, 3, 0), record(1, 4, 1)), listOf(1, 2), 2)
        assertLayout(listOf(record(1, 4, 0), record(0, 3, 1)), listOf(1, 2), 2)
        assertLayout(listOf(record(1, 4, 1), record(0, 3, 0)), listOf(2, 1), 2)
    }

    @Test
    fun overlappingChainReusesLanes() {
        assertLayout(
            listOf(record(0, 2, 1), record(1, 3, 0), record(2, 4, 2)),
            listOf(2, 1, 2),
            2,
        )
    }

    @Test
    fun overlapChainStaysCompactWhenLaneReuseReversesActivityOrder() {
        assertLayout(
            listOf(record(0, 60, 0), record(30, 90, 1), record(60, 120, 2)),
            listOf(1, 2, 1),
            2,
        )
    }

    @Test
    fun equalStartsUseActivityOrderThenOriginalLane() {
        assertLayout(
            listOf(record(0, 3), record(0, 3), record(0, 3, 0)),
            listOf(2, 3, 1),
            3,
        )
    }

    @Test
    fun touchingRecordsEachUseTheFullWidth() {
        assertLayout(listOf(record(0, 2, 1), record(2, 4, 0)), listOf(1, 1), 1)
    }

    @Test
    fun recordsWithoutRanksKeepStartOrder() {
        assertLayout(listOf(record(1, 4), record(0, 3)), listOf(2, 1), 2)
    }

    private fun record(start: Long, end: Long, rank: Int? = null) =
        CalendarIntersectionCalculator.Data(start, end, Unit, activityRank = rank)

    private fun assertLayout(
        records: List<CalendarIntersectionCalculator.Data<Unit>>,
        columns: List<Int>,
        width: Int,
    ) {
        val layout = CalendarIntersectionCalculator.execute(records)
        assertEquals(columns, layout.map { it.columnNumber })
        assertEquals(List(records.size) { width }, layout.map { it.columnCount })
    }
}
