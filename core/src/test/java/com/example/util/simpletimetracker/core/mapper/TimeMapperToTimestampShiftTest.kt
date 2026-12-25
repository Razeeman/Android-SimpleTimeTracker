package com.example.util.simpletimetracker.core.mapper

import com.example.util.simpletimetracker.core.provider.LocaleProvider
import com.example.util.simpletimetracker.core.provider.MutableCalendarTypeProvider
import com.example.util.simpletimetracker.core.provider.TimeZoneProvider
import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.domain.base.CurrentTimestampProvider
import com.example.util.simpletimetracker.domain.daysOfWeek.model.DayOfWeek
import com.example.util.simpletimetracker.domain.statistics.model.RangeLength
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito
import org.mockito.Mockito.`when`
import org.robolectric.ParameterizedRobolectricTestRunner
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import java.util.TimeZone

@RunWith(ParameterizedRobolectricTestRunner::class)
class TimeMapperToTimestampShiftTest(
    private val input: List<Any>,
    private val output: Long,
) {

    private val localeDefault: Locale = Locale.getDefault()
    private val timeZoneProvider: TimeZoneProvider = Mockito.mock(TimeZoneProvider::class.java).apply {
        `when`(get()).thenReturn(TimeZone.getTimeZone("UTC"))
    }

    @Before
    fun before() {
        Locale.setDefault(input[0] as Locale)
    }

    @After
    fun after() {
        Locale.setDefault(localeDefault)
    }

    @Test
    fun test() {
        val subject = TimeMapper(
            localeProvider = Mockito.mock(LocaleProvider::class.java),
            resourceRepo = Mockito.mock(ResourceRepo::class.java),
            currentTimestampProvider = Mockito.mock(CurrentTimestampProvider::class.java),
            calendarTypeProvider = MutableCalendarTypeProvider(),
            timeZoneProvider = timeZoneProvider,
        )

        assertEquals(
            "Test failed for params $input",
            output,
            subject.toTimestampShift(
                fromTime = (input[3] as String).toTimestamp(),
                toTime = (input[4] as String).toTimestamp(),
                range = input[1] as RangeLength,
                firstDayOfWeek = input[2] as DayOfWeek,
            ),
        )
    }

    private fun String.toTimestamp(): Long {
        return LocalDate.parse(this).atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters
        fun data() = listOf(
            // First week of the year has at least 1 day in US and at least 4 days in Germany.
            Locale.US,
            Locale.GERMANY,
        ).flatMap { locale ->
            listOf(
                // locale, range length, first day of week, from, to

                arrayOf(listOf(locale, RangeLength.Day, DayOfWeek.MONDAY, "2026-12-31", "2027-01-01"), 1L),
                arrayOf(listOf(locale, RangeLength.Day, DayOfWeek.MONDAY, "2027-01-01", "2026-01-01"), -365L),

                // Same week.
                arrayOf(listOf(locale, RangeLength.Week, DayOfWeek.MONDAY, "2026-12-28", "2027-01-03"), 0L),
                arrayOf(listOf(locale, RangeLength.Week, DayOfWeek.MONDAY, "2027-01-03", "2026-12-28"), 0L),
                arrayOf(listOf(locale, RangeLength.Week, DayOfWeek.MONDAY, "2025-12-29", "2026-01-04"), 0L),

                // From the first days of January.
                arrayOf(listOf(locale, RangeLength.Week, DayOfWeek.MONDAY, "2027-01-01", "2027-01-04"), 1L),
                arrayOf(listOf(locale, RangeLength.Week, DayOfWeek.MONDAY, "2027-01-01", "2026-12-27"), -1L),
                arrayOf(listOf(locale, RangeLength.Week, DayOfWeek.MONDAY, "2027-01-02", "2026-12-14"), -2L),

                // To the first days of January.
                arrayOf(listOf(locale, RangeLength.Week, DayOfWeek.MONDAY, "2026-12-25", "2027-01-01"), 1L),
                arrayOf(listOf(locale, RangeLength.Week, DayOfWeek.MONDAY, "2027-01-13", "2027-01-01"), -2L),
                arrayOf(listOf(locale, RangeLength.Week, DayOfWeek.MONDAY, "2026-12-25", "2023-01-01"), -208L),

                // Other first day of week.
                arrayOf(listOf(locale, RangeLength.Week, DayOfWeek.SUNDAY, "2026-01-01", "2026-01-04"), 1L),
                arrayOf(listOf(locale, RangeLength.Week, DayOfWeek.SUNDAY, "2026-01-01", "2025-12-28"), 0L),
                arrayOf(listOf(locale, RangeLength.Week, DayOfWeek.SATURDAY, "2027-01-01", "2027-01-02"), 1L),
            )
        }
    }
}
