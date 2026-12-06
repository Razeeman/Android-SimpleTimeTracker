package com.example.util.simpletimetracker.core.utils

object CalendarIntersectionCalculator {

    fun <T> execute(
        res: List<Data<T>>,
    ): List<Data<T>> {
        val hasRanking = res.any { it.activityRank != null }

        // Calculate intersections.
        val points: MutableList<Triple<Long, Boolean, Data<T>>> = mutableListOf()
        res.forEach { item ->
            // Start of range marked with true.
            points.add(Triple(item.start, true, item))
            points.add(Triple(item.end, false, item))
        }

        // Process ends before starts at the same time so touching ranges do not overlap.
        points.sortWith(compareBy({ it.first }, { it.second }))
        var currentCounter = 0
        var currentColumnCount = 1
        val freeColumns = mutableListOf(1)
        val overlapGroup = if (hasRanking) mutableListOf<Data<T>>() else null

        fun calculateColumns(
            point: Pair<Int, Triple<Long, Boolean, Data<T>>>,
        ): Pair<Int, Triple<Long, Boolean, Data<T>>> {
            val (counter, triple) = point

            // New separate column.
            if (counter == 0) {
                currentColumnCount = 1
            } else if (counter > currentColumnCount) {
                currentColumnCount = counter
            }
            if (currentColumnCount > triple.third.columnCount) {
                triple.third.columnCount = currentColumnCount
            }

            return counter to triple
        }

        points.map { (time, isStart, item) ->
            if (isStart) {
                currentCounter++
                overlapGroup?.add(item)
                val columnNumber = freeColumns.minOrNull()!!
                item.columnNumber = columnNumber
                freeColumns.remove(columnNumber)
                if (freeColumns.isEmpty()) freeColumns.add(columnNumber + 1)
            } else {
                currentCounter--
                freeColumns.add(item.columnNumber)
                if (currentCounter == 0 && overlapGroup != null) {
                    orderColumns(overlapGroup)
                    overlapGroup.clear()
                }
            }
            currentCounter to Triple(time, isStart, item)
        }
            // Find max column count and pass it further and back down the list.
            .map(::calculateColumns)
            .reversed()
            .map(::calculateColumns)

        return res
    }

    // Reorder whole lanes by their highest-priority activity to preserve lane reuse and widths.
    // Reused lanes can reverse activity order in overlap chains. This keeps the layout compact
    // when strict ordering would require an extra lane.
    // With activity order A, B, C, suppose A runs 09:00–10:00, B runs 09:30–10:30,
    // and C runs 10:00–11:00. C reuses A's lane to the left of B, keeping the group at two lanes.
    private fun <T> orderColumns(group: List<Data<T>>) {
        if (group.size <= 1) return

        val columns = group.groupBy { it.columnNumber }
        val highestPriorityRanks = columns.mapValues { (_, records) ->
            records.minOfOrNull { it.activityRank ?: Int.MAX_VALUE } ?: Int.MAX_VALUE
        }

        val orderedColumns = columns.keys.sortedWith(
            compareBy(
                { column -> highestPriorityRanks.getValue(column) },
                // Keep the original lane order when priorities tie.
                { column -> column },
            ),
        )
        orderedColumns.forEachIndexed { index, column ->
            columns.getValue(column).forEach { it.columnNumber = index + 1 }
        }
    }

    data class Data<T>(
        val start: Long,
        val end: Long,
        val point: T,
        val activityRank: Int? = null,
        // Set after the fact.
        var columnCount: Int = 1,
        var columnNumber: Int = 1,
    )
}