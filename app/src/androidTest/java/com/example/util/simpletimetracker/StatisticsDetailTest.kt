package com.example.util.simpletimetracker

import android.text.Spanned
import android.text.style.ImageSpan
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.View.MeasureSpec
import android.widget.TextView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.GeneralClickAction
import androidx.test.espresso.action.GeneralLocation
import androidx.test.espresso.action.Press
import androidx.test.espresso.action.Tap
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.RootMatchers.isPlatformPopup
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.hasSibling
import androidx.test.espresso.matcher.ViewMatchers.isCompletelyDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.util.simpletimetracker.core.extension.setToStartOfDay
import com.example.util.simpletimetracker.core.mapper.ColorMapper
import com.example.util.simpletimetracker.domain.base.DurationFormat
import com.example.util.simpletimetracker.domain.statistics.model.RangeLength
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailBlock
import com.example.util.simpletimetracker.feature_views.ColorUtils
import com.example.util.simpletimetracker.utils.BaseUiTest
import com.example.util.simpletimetracker.utils.NavUtils
import com.example.util.simpletimetracker.utils.checkViewDoesNotExist
import com.example.util.simpletimetracker.utils.checkViewIsDisplayed
import com.example.util.simpletimetracker.utils.checkViewIsNotDisplayed
import com.example.util.simpletimetracker.utils.clickOnCurrentDate
import com.example.util.simpletimetracker.utils.clickOnCurrentSelectedDate
import com.example.util.simpletimetracker.utils.clickOnNextDate
import com.example.util.simpletimetracker.utils.clickOnPrevDate
import com.example.util.simpletimetracker.utils.clickOnView
import com.example.util.simpletimetracker.utils.clickOnViewWithText
import com.example.util.simpletimetracker.utils.dateSelectorMatcher
import com.example.util.simpletimetracker.utils.recyclerItemCount
import com.example.util.simpletimetracker.utils.tryAction
import com.example.util.simpletimetracker.utils.withCardColor
import com.example.util.simpletimetracker.utils.withPluralText
import com.example.util.simpletimetracker.utils.withTag
import com.google.android.material.progressindicator.LinearProgressIndicator
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.hamcrest.CoreMatchers.allOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar
import java.util.concurrent.TimeUnit
import com.example.util.simpletimetracker.core.R as coreR
import com.example.util.simpletimetracker.feature_base_adapter.R as baseR
import com.example.util.simpletimetracker.feature_records_all.R as recordsAllR
import com.example.util.simpletimetracker.feature_statistics_detail.R as statisticsDetailR
import com.example.util.simpletimetracker.feature_views.R as viewsR

@Suppress("SameParameterValue")
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class StatisticsDetailTest : BaseUiTest() {

    @Test
    fun sectionsWithComparison() {
        val activity = "Activity"
        val comparison = "Comparison activity"
        val hour = TimeUnit.HOURS.toMillis(1)
        val start = Calendar.getInstance().apply {
            setToStartOfDay()
            add(Calendar.DATE, -1)
            add(Calendar.HOUR_OF_DAY, 12)
        }.timeInMillis

        testUtils.addActivity(
            name = activity,
            goals = listOf(GoalsTestUtils.getDailyDurationGoal(TimeUnit.HOURS.toSeconds(2))),
        )
        testUtils.addActivity(comparison)
        testUtils.addRecord(activity, timeStarted = start, timeEnded = start + 2 * hour)
        testUtils.addRecord(comparison, timeStarted = start + hour, timeEnded = start + 3 * hour)
        testUtils.addRecord(comparison, timeStarted = start + 3 * hour, timeEnded = start + 4 * hour)

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)
        tryAction { clickOnView(allOf(withText(activity), isCompletelyDisplayed())) }
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)

        NavUtils.openOptionsList()
        clickOnViewWithText(coreR.string.types_compare_hint)
        clickOnViewWithText(coreR.string.activity_hint)
        clickOnView(allOf(isDescendantOfA(withId(baseR.id.viewRecordTypeItem)), withText(comparison)))
        pressBack()

        checkStatDetailSections(
            coreR.string.statistics_detail_section_overview,
            coreR.string.statistics_detail_section_records,
            coreR.string.statistics_detail_section_consistency,
            coreR.string.statistics_detail_section_time_patterns,
            coreR.string.statistics_detail_section_related_activities,
            coreR.string.statistics_detail_section_goals,
            coreR.string.statistics_detail_section_breakdown,
        )
        tryAction { scrollStatDetailRecyclerToTag(StatisticsDetailBlock.ChartDataComparison) }
        checkViewIsDisplayed(withTag(StatisticsDetailBlock.ChartDataComparison))
    }

    @Test
    fun statisticsDetailKeepsPreviousRangeByDefault() {
        val name = "Test"
        val previousComment = "Previous period"
        val currentComment = "Current period"
        val previousRange = runBlocking {
            timeMapper.getRangeStartAndEnd(
                rangeLength = RangeLength.Week,
                shift = -1,
                firstDayOfWeek = prefsInteractor.getFirstDayOfWeek(),
                startOfDayShift = prefsInteractor.getStartOfDayShift(),
            )
        }
        val previousStart = previousRange.timeStarted + TimeUnit.HOURS.toMillis(12)
        val currentStart = Calendar.getInstance().apply {
            setToStartOfDay()
            add(Calendar.HOUR_OF_DAY, 12)
        }.timeInMillis
        testUtils.addActivity(name)
        testUtils.addRecord(
            typeName = name,
            timeStarted = previousStart,
            timeEnded = previousStart + TimeUnit.HOURS.toMillis(1),
            comment = previousComment,
        )
        testUtils.addRecord(
            typeName = name,
            timeStarted = currentStart,
            timeEnded = currentStart + TimeUnit.HOURS.toMillis(2),
            comment = currentComment,
        )

        NavUtils.openStatisticsScreen()
        clickOnCurrentSelectedDate()
        clickOnViewWithText(coreR.string.range_week)
        clickOnCurrentDate(-1)
        checkViewIsDisplayed(
            allOf(
                withId(baseR.id.viewStatisticsItem),
                hasDescendant(withText(name)),
                hasDescendant(withText("1$hourString 0$minuteString")),
                isCompletelyDisplayed(),
            ),
        )
        clickOnView(allOf(withText(name), isCompletelyDisplayed()))
        checkViewIsDisplayed(
            allOf(dateSelectorMatcher(-1), withId(R.id.containerDateSelectorRange)),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        checkCard(coreR.string.statistics_detail_total_duration, "1$hourString 0$minuteString")
        checkRecordsCard(1)

        clickOnStatDetailRecycler(withPluralText(coreR.plurals.statistics_detail_times_tracked, 1))
        checkViewIsDisplayed(
            allOf(
                withId(baseR.id.viewRecordItem),
                hasDescendant(withText(name)),
                hasDescendant(withText(previousComment)),
                isCompletelyDisplayed(),
            ),
        )
        checkViewDoesNotExist(withText(currentComment))
    }

    @Test
    fun statisticsDetailCustomRange() {
        val name = "TypeName"
        val color = firstColor
        val icon = firstIcon

        // Add activity
        testUtils.addActivity(name = name, color = color, icon = icon)

        // Add records
        val calendarToday = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2021)
            set(Calendar.MONTH, 6) // middle of a year
            set(Calendar.DAY_OF_MONTH, 14) // middle of a week and month
            set(Calendar.HOUR_OF_DAY, 12)
        }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendarToday.timeInMillis,
            timeEnded = calendarToday.timeInMillis + TimeUnit.HOURS.toMillis(1),
        )
        val calendarYesterday = Calendar.getInstance()
            .apply { timeInMillis = calendarToday.timeInMillis }
            .apply { add(Calendar.DATE, -1) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendarYesterday.timeInMillis,
            timeEnded = calendarYesterday.timeInMillis + TimeUnit.HOURS.toMillis(2),
        )
        val calendarPrevWeek = Calendar.getInstance()
            .apply { timeInMillis = calendarToday.timeInMillis }
            .apply { add(Calendar.DATE, -7) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendarPrevWeek.timeInMillis,
            timeEnded = calendarPrevWeek.timeInMillis + TimeUnit.HOURS.toMillis(3),
        )
        val calendarPrevMonth = Calendar.getInstance()
            .apply { timeInMillis = calendarToday.timeInMillis }
            .apply { add(Calendar.MONTH, -1) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendarPrevMonth.timeInMillis,
            timeEnded = calendarPrevMonth.timeInMillis + TimeUnit.HOURS.toMillis(4),
        )
        val calendarPrevYear = Calendar.getInstance()
            .apply { timeInMillis = calendarToday.timeInMillis }
            .apply { add(Calendar.YEAR, -1) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendarPrevYear.timeInMillis,
            timeEnded = calendarPrevYear.timeInMillis + TimeUnit.HOURS.toMillis(5),
        )

        // Check detailed statistics
        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)
        tryAction { clickOnView(allOf(withText(name), isCompletelyDisplayed())) }

        // Check one day
        clickOnCurrentSelectedDate()
        clickOnViewWithText(coreR.string.range_custom)
        NavUtils.setCustomRange(
            yearStarted = calendarToday.get(Calendar.YEAR),
            monthStarted = calendarToday.get(Calendar.MONTH),
            dayStarted = calendarToday.get(Calendar.DAY_OF_MONTH),
            yearEnded = calendarToday.get(Calendar.YEAR),
            monthEnded = calendarToday.get(Calendar.MONTH),
            dayEnded = calendarToday.get(Calendar.DAY_OF_MONTH),
        )
        checkViewIsDisplayed(dateSelectorMatcher(-1))
        checkViewIsDisplayed(dateSelectorMatcher(1))
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.DailyCalendarHint), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartData), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartGrouping), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartLength), isCompletelyDisplayed()),
        )
        checkNoStatisticsValueRows(StatisticsDetailBlock.RangeAverages, StatisticsDetailBlock.RangeAveragesNonEmpty)
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        checkCard(coreR.string.statistics_detail_total_duration, "1$hourString 0$minuteString")
        checkRecordsCard(1)

        // Check two days
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_custom)
        NavUtils.setCustomRange(
            yearStarted = calendarYesterday.get(Calendar.YEAR),
            monthStarted = calendarYesterday.get(Calendar.MONTH),
            dayStarted = calendarYesterday.get(Calendar.DAY_OF_MONTH),
            yearEnded = calendarToday.get(Calendar.YEAR),
            monthEnded = calendarToday.get(Calendar.MONTH),
            dayEnded = calendarToday.get(Calendar.DAY_OF_MONTH),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.ChartData)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.ChartData), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartGrouping), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartLength), isCompletelyDisplayed()),
        )
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_daily,
            average = "1$hourString 30$minuteString",
            averageNonEmpty = "1$hourString 30$minuteString",
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        checkCard(coreR.string.statistics_detail_total_duration, "3$hourString 0$minuteString")
        checkRecordsCard(2)

        // Check weeks
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_custom)
        NavUtils.setCustomRange(
            yearStarted = calendarPrevWeek.get(Calendar.YEAR),
            monthStarted = calendarPrevWeek.get(Calendar.MONTH),
            dayStarted = calendarPrevWeek.get(Calendar.DAY_OF_MONTH),
            yearEnded = calendarToday.get(Calendar.YEAR),
            monthEnded = calendarToday.get(Calendar.MONTH),
            dayEnded = calendarToday.get(Calendar.DAY_OF_MONTH),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.ChartData)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.ChartData), isCompletelyDisplayed()),
        )
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.ChartGrouping), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartLength), isCompletelyDisplayed()),
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_daily)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_daily,
            average = "45$minuteString",
            averageNonEmpty = "2$hourString 0$minuteString",
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_weekly)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_weekly,
            average = "3$hourString 0$minuteString",
            averageNonEmpty = "3$hourString 0$minuteString",
            showNonEmpty = true,
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        checkCard(coreR.string.statistics_detail_total_duration, "6$hourString 0$minuteString")
        checkRecordsCard(3)

        // Check months
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_custom)
        NavUtils.setCustomRange(
            yearStarted = calendarPrevMonth.get(Calendar.YEAR),
            monthStarted = calendarPrevMonth.get(Calendar.MONTH),
            dayStarted = calendarPrevMonth.get(Calendar.DAY_OF_MONTH),
            yearEnded = calendarToday.get(Calendar.YEAR),
            monthEnded = calendarToday.get(Calendar.MONTH),
            dayEnded = calendarToday.get(Calendar.DAY_OF_MONTH),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.ChartData)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.ChartData), isCompletelyDisplayed()),
        )
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.ChartGrouping), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartLength), isCompletelyDisplayed()),
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_daily)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_daily,
            average = "19$minuteString",
            averageNonEmpty = "2$hourString 30$minuteString",
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_weekly)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_weekly,
            average = "2$hourString 0$minuteString",
            averageNonEmpty = "3$hourString 20$minuteString",
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_monthly)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_monthly,
            average = "5$hourString 0$minuteString",
            averageNonEmpty = "5$hourString 0$minuteString",
            showNonEmpty = true,
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        checkCard(coreR.string.statistics_detail_total_duration, "10$hourString 0$minuteString")
        checkRecordsCard(4)

        // Check years
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_custom)
        NavUtils.setCustomRange(
            yearStarted = calendarPrevYear.get(Calendar.YEAR),
            monthStarted = calendarPrevYear.get(Calendar.MONTH),
            dayStarted = calendarPrevYear.get(Calendar.DAY_OF_MONTH),
            yearEnded = calendarToday.get(Calendar.YEAR),
            monthEnded = calendarToday.get(Calendar.MONTH),
            dayEnded = calendarToday.get(Calendar.DAY_OF_MONTH),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.ChartData)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.ChartData), isCompletelyDisplayed()),
        )
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.ChartGrouping), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartLength), isCompletelyDisplayed()),
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_daily)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_daily,
            average = "2$minuteString",
            averageNonEmpty = "3$hourString 0$minuteString",
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_weekly)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_weekly,
            average = "16$minuteString",
            averageNonEmpty = "3$hourString 45$minuteString",
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_monthly)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_monthly,
            average = "1$hourString 9$minuteString",
            averageNonEmpty = "5$hourString 0$minuteString",
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_yearly)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_yearly,
            average = "7$hourString 30$minuteString",
            averageNonEmpty = "7$hourString 30$minuteString",
            showNonEmpty = true,
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        checkCard(coreR.string.statistics_detail_total_duration, "15$hourString 0$minuteString")
        checkRecordsCard(5)
    }

    @Test
    fun statisticsDetailOverall() {
        val name = "TypeName"
        val tag = "TagName"
        val color = firstColor
        val icon = firstIcon

        // Add activity
        testUtils.addActivity(name = name, color = color, icon = icon)
        testUtils.addRecordTag(tag, name)

        // Add records
        var calendar = Calendar.getInstance()
            .apply { set(Calendar.HOUR_OF_DAY, 15) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(1),
        )
        calendar = Calendar.getInstance()
            .apply { add(Calendar.YEAR, -10) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(2),
            tagNames = listOf(tag),
        )

        // Check detailed statistics
        NavUtils.openStatisticsScreen()
        tryAction { clickOnView(allOf(withText(name), isCompletelyDisplayed())) }

        checkPreview(color, icon, name)

        // Switch range
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)

        // Check buttons
        checkViewDoesNotExist(dateSelectorMatcher(-1))
        checkViewDoesNotExist(dateSelectorMatcher(1))

        // Daily calendar
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.DailyCalendarHint), isCompletelyDisplayed()),
        )

        // Bar chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.ChartData)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.ChartData), isCompletelyDisplayed()),
        )

        clickOnChartGrouping(coreR.string.statistics_detail_chart_daily)
        clickOnViewWithText(coreR.string.statistics_detail_length_ten)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_daily,
            average = "6$minuteString",
            averageNonEmpty = "1$hourString 0$minuteString",
        )
        clickOnViewWithText(coreR.string.statistics_detail_length_fifty)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_daily,
            average = "1$minuteString",
            averageNonEmpty = "1$hourString 0$minuteString",
        )
        clickOnViewWithText(coreR.string.statistics_detail_length_hundred)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_daily,
            average = "0$minuteString",
            averageNonEmpty = "1$hourString 0$minuteString",
        )

        clickOnChartGrouping(coreR.string.statistics_detail_chart_weekly)
        clickOnViewWithText(coreR.string.statistics_detail_length_ten)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_weekly,
            average = "6$minuteString",
            averageNonEmpty = "1$hourString 0$minuteString",
        )
        clickOnViewWithText(coreR.string.statistics_detail_length_fifty)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_weekly,
            average = "1$minuteString",
            averageNonEmpty = "1$hourString 0$minuteString",
        )
        clickOnViewWithText(coreR.string.statistics_detail_length_hundred)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_weekly,
            average = "0$minuteString",
            averageNonEmpty = "1$hourString 0$minuteString",
        )

        clickOnChartGrouping(coreR.string.statistics_detail_chart_monthly)
        clickOnViewWithText(coreR.string.statistics_detail_length_ten)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_monthly,
            average = "6$minuteString",
            averageNonEmpty = "1$hourString 0$minuteString",
        )
        clickOnViewWithText(coreR.string.statistics_detail_length_fifty)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_monthly,
            average = "1$minuteString",
            averageNonEmpty = "1$hourString 0$minuteString",
        )
        clickOnViewWithText(coreR.string.statistics_detail_length_hundred)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_monthly,
            average = "0$minuteString",
            averageNonEmpty = "1$hourString 0$minuteString",
        )

        clickOnChartGrouping(coreR.string.statistics_detail_chart_yearly)
        clickOnViewWithText(coreR.string.statistics_detail_length_ten)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_yearly,
            average = "6$minuteString",
            averageNonEmpty = "1$hourString 0$minuteString",
        )
        clickOnViewWithText(coreR.string.statistics_detail_length_fifty)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_yearly,
            average = "3$minuteString",
            averageNonEmpty = "1$hourString 30$minuteString",
        )
        clickOnViewWithText(coreR.string.statistics_detail_length_hundred)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_yearly,
            average = "1$minuteString",
            averageNonEmpty = "1$hourString 30$minuteString",
        )
        clickOnViewWithText(coreR.string.statistics_detail_length_ten)

        // Cards
        checkCards()

        // Split chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.SplitChart)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.SplitChart), isCompletelyDisplayed()),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.SplitChartGrouping)
        clickOnSplitChartGrouping(coreR.string.statistics_detail_chart_hourly)
        clickOnSplitChartGrouping(coreR.string.statistics_detail_chart_daily)

        // Duration chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DurationSplitChart)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DurationSplitChart), isCompletelyDisplayed()),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DurationSplitHint)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DurationSplitHint), isCompletelyDisplayed()),
        )

        // Tag split
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionMode)
        clickOnView(withText(R.string.record_tag_hint_short))
        checkTagItem(color, tag, "2$hourString 0$minuteString", "67%")
        checkTagItem(
            viewsR.color.colorUntracked,
            getString(coreR.string.change_record_untagged),
            "1$hourString 0$minuteString",
            "33%",
        )

        // All records
        checkAllRecords(count = 4, viewCount = 5)
    }

    @Test
    fun statisticsDetailDay() {
        val name = "TypeName"
        val tag = "TagName"
        val color = firstColor
        val icon = firstIcon

        // Add activity
        testUtils.addActivity(name = name, color = color, icon = icon)
        testUtils.addRecordTag(tag, name)

        // Add records
        var calendar = Calendar.getInstance()
            .apply { set(Calendar.HOUR_OF_DAY, 15) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(1),
        )
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(2),
        )
        calendar = Calendar.getInstance()
            .apply { add(Calendar.DATE, -1) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(1),
            tagNames = listOf(tag),
        )

        // Check detailed statistics
        NavUtils.openStatisticsScreen()
        tryAction { clickOnView(allOf(withText(name), isCompletelyDisplayed())) }

        checkPreview(color, icon, name)

        // Switch range
        NavUtils.fixToCurrentDate()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_day)

        // Daily calendar
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DailyCalendarHint), isCompletelyDisplayed()),
        )

        // Bar chart
        checkViewDoesNotExist(withTag(StatisticsDetailBlock.ChartData))
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartGrouping), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartLength), isCompletelyDisplayed()),
        )
        checkNoStatisticsValueRows(StatisticsDetailBlock.RangeAverages, StatisticsDetailBlock.RangeAveragesNonEmpty)

        // Cards
        checkCards()

        // Split chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.SplitChart)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.SplitChart), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.SplitChartGrouping), isCompletelyDisplayed()),
        )

        // Duration chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DurationSplitChart)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DurationSplitChart), isCompletelyDisplayed()),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DurationSplitHint)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DurationSplitHint), isCompletelyDisplayed()),
        )

        // All records
        checkAllRecords(count = 3, viewCount = 3)

        // Tag split
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionMode)
        clickOnView(withText(R.string.record_tag_hint_short))
        checkNoTagItem(tag)
        checkTagItem(
            viewsR.color.colorUntracked,
            getString(coreR.string.change_record_untagged),
            "3$hourString 0$minuteString",
            "100%",
        )

        // Next day
        clickOnNextDate()
        checkEmptyStatistics()
        checkStatDetailSections(
            coreR.string.statistics_detail_section_overview,
            coreR.string.statistics_detail_section_records,
            coreR.string.statistics_detail_section_consistency,
            coreR.string.statistics_detail_section_time_patterns,
        )
    }

    @Test
    fun rangeAveragesWithComparison() {
        val activity = "Activity"
        val comparison = "Comparison activity"
        val hour = TimeUnit.HOURS.toMillis(1)
        val secondDay = Calendar.getInstance().apply {
            clear()
            set(2021, Calendar.JULY, 14, 12, 0)
        }
        val firstDay = (secondDay.clone() as Calendar).apply { add(Calendar.DATE, -1) }
        val previousDay = (firstDay.clone() as Calendar).apply { add(Calendar.DATE, -1) }

        testUtils.addActivity(activity)
        testUtils.addActivity(comparison)
        listOf(previousDay, firstDay, secondDay).forEach { day ->
            testUtils.addRecord(activity, timeStarted = day.timeInMillis, timeEnded = day.timeInMillis + hour)
        }
        val comparisonStart = secondDay.timeInMillis
        val comparisonEnd = comparisonStart + TimeUnit.MINUTES.toMillis(45)
        testUtils.addRecord(comparison, timeStarted = comparisonStart, timeEnded = comparisonEnd)
        testUtils.addRecord(
            comparison,
            timeStarted = comparisonStart + TimeUnit.MINUTES.toMillis(15),
            timeEnded = comparisonStart + TimeUnit.MINUTES.toMillis(30),
        )

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)
        tryAction { clickOnView(allOf(withText(activity), isCompletelyDisplayed())) }
        clickOnCurrentSelectedDate()
        clickOnViewWithText(coreR.string.range_custom)
        NavUtils.setCustomRange(
            yearStarted = firstDay.get(Calendar.YEAR),
            monthStarted = firstDay.get(Calendar.MONTH),
            dayStarted = firstDay.get(Calendar.DAY_OF_MONTH),
            yearEnded = secondDay.get(Calendar.YEAR),
            monthEnded = secondDay.get(Calendar.MONTH),
            dayEnded = secondDay.get(Calendar.DAY_OF_MONTH),
        )

        val dailyLabel = getString(
            coreR.string.statistics_detail_range_averages_title,
            getString(coreR.string.statistics_detail_chart_daily),
        )
        val primaryAverage = "1$hourString 0$minuteString"
        val nonEmptyLabel = getString(coreR.string.statistics_detail_range_averages_non_empty)
        checkStatisticsValueRow(
            block = StatisticsDetailBlock.RangeAverages,
            label = dailyLabel,
            value = primaryAverage,
            change = "+100%",
        )
        checkStatisticsValueRow(
            block = StatisticsDetailBlock.RangeAveragesNonEmpty,
            label = nonEmptyLabel,
            value = primaryAverage,
            change = "+0%",
        )

        NavUtils.openOptionsList()
        clickOnViewWithText(coreR.string.types_compare_hint)
        clickOnViewWithText(coreR.string.activity_hint)
        clickOnView(allOf(isDescendantOfA(withId(baseR.id.viewRecordTypeItem)), withText(comparison)))
        pressBack()

        checkStatisticsValueRow(
            block = StatisticsDetailBlock.RangeAverages,
            label = dailyLabel,
            value = primaryAverage,
            change = "+100%",
            comparisonBelow = "(30$minuteString)",
        )
        checkStatisticsValueRow(
            block = StatisticsDetailBlock.RangeAveragesNonEmpty,
            label = nonEmptyLabel,
            value = primaryAverage,
            change = "+0%",
            comparisonBelow = "($primaryAverage)",
        )

        checkRecordCard(
            label = coreR.string.statistics_detail_first_record,
            value = firstDay.timeInMillis.formatDateTimeYear(),
            comparison = "(${comparisonStart.formatDateTimeYear()})",
            clickable = true,
        )
        val lastEnd = secondDay.timeInMillis + hour
        checkRecordCard(
            label = coreR.string.statistics_detail_last_record,
            value = lastEnd.formatDateTimeYear(),
            comparison = "(${comparisonEnd.formatDateTimeYear()})",
            clickable = true,
        )
    }

    @Test
    fun valueRowWrapsAtNarrowWidths() {
        activityScenarioRule.scenario.onActivity { activity ->
            val row = activity.layoutInflater.inflate(statisticsDetailR.layout.statistics_detail_value_row_item, null)
            val label = row.findViewById<TextView>(statisticsDetailR.id.tvValueRowLabel)
            val value = row.findViewById<TextView>(statisticsDetailR.id.tvValueRowValue)
            val change = row.findViewById<TextView>(statisticsDetailR.id.tvValueRowChange)
            val comparison = row.findViewById<TextView>(statisticsDetailR.id.tvValueRowComparisonBelow)

            label.text = "Average for period: daily"
            label.textSize = 28f
            value.text = "12345678h 59m 59s"
            value.textSize = 28f
            change.text = "+100%"
            change.textSize = 24f
            comparison.text = "(12345678h 59m 59s)"
            comparison.textSize = 24f
            comparison.visibility = View.VISIBLE

            val width = (200 * activity.resources.displayMetrics.density).toInt()
            fun layoutRow() {
                row.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED)
                row.layout(0, 0, width, row.measuredHeight)
            }
            layoutRow()

            assertTrue(value.lineCount > 1)
            assertTrue(comparison.lineCount > 1)
            assertTrue(comparison.top >= maxOf(label.bottom, value.bottom, change.bottom))
            listOf(label, value, change, comparison).forEach { textView ->
                assertTrue(textView.width > 0)
                val layout = textView.layout
                assertEquals(textView.text.length, layout.getLineEnd(layout.lineCount - 1))
                assertTrue((0 until layout.lineCount).all { layout.getEllipsisCount(it) == 0 })
            }

            val longValueWidth = value.width
            val initialLabelWidth = label.width
            value.text = "1h"
            layoutRow()

            assertEquals(1, value.lineCount)
            assertTrue(value.width < longValueWidth)
            assertTrue(label.width > initialLabelWidth)
        }
    }

    @Test
    fun recordDatePopups() {
        val firstActivity = "First activity"
        val lastActivity = "Last activity"
        val firstStart = Calendar.getInstance().apply {
            clear()
            set(2021, Calendar.JULY, 14, 12, 0)
        }.timeInMillis
        val span = TimeUnit.HOURS.toMillis(25) + TimeUnit.SECONDS.toMillis(42)
        val lastStart = firstStart + TimeUnit.DAYS.toMillis(1)
        val lastEnd = firstStart + span
        runBlocking {
            prefsInteractor.setUseMilitaryTimeFormat(false)
            prefsInteractor.setDurationFormat(DurationFormat.HOURS)
            prefsInteractor.setShowSeconds(true)
        }
        testUtils.addActivity(firstActivity)
        testUtils.addActivity(lastActivity)
        testUtils.addRecord(
            typeName = firstActivity,
            timeStarted = firstStart,
            timeEnded = firstStart + TimeUnit.HOURS.toMillis(2),
        )
        testUtils.addRecord(lastActivity, timeStarted = lastStart, timeEnded = lastEnd)
        testUtils.addRecord(
            firstActivity,
            timeStarted = lastStart + TimeUnit.MINUTES.toMillis(15),
            timeEnded = lastStart + TimeUnit.MINUTES.toMillis(30),
        )

        val beforeDetail = System.currentTimeMillis()
        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)
        tryAction { clickOnView(allOf(withText(R.string.statistics_total_tracked), isCompletelyDisplayed())) }

        checkRecordCard(
            label = coreR.string.statistics_detail_first_record,
            value = timeMapper.formatDateTimeYear(firstStart, useMilitaryTime = false),
            clickable = true,
        )
        checkRecordCard(
            label = coreR.string.statistics_detail_last_record,
            value = timeMapper.formatDateTimeYear(lastEnd, useMilitaryTime = false),
            clickable = true,
        )
        val spanLabel = getString(coreR.string.statistics_detail_record_span)
        val spanValue = "1$dayString 1$hourString 0$minuteString 42$secondString"

        fun checkPopup(cardLabel: Int, timestamp: Long, activity: String) {
            val label = getString(coreR.string.statistics_detail_time_since)
            val earliest = TimeUnit.MILLISECONDS.toSeconds(beforeDetail - timestamp)
            checkRecordPopup(cardLabel) { message ->
                val latest = TimeUnit.MILLISECONDS.toSeconds(System.currentTimeMillis() - timestamp)
                assertTrue(
                    message,
                    (earliest..latest).any { seconds ->
                        val interval = TimeUnit.SECONDS.toMillis(seconds)
                        val days = timeMapper.formatInterval(interval, true, DurationFormat.DAYS)
                        message == "$activity\n\n$label - $days\n$spanLabel - $spanValue"
                    },
                )
            }
        }

        checkPopup(coreR.string.statistics_detail_first_record, firstStart, firstActivity)
        checkPopup(coreR.string.statistics_detail_last_record, lastEnd, lastActivity)
    }

    @Test
    fun statisticsDetailWeek() {
        val name = "TypeName"
        val comparison = "Comparison activity"
        val tag = "TagName"
        val color = firstColor
        val icon = firstIcon

        // Add activity
        testUtils.addActivity(name = name, color = color, icon = icon)
        testUtils.addActivity(
            name = comparison,
            goals = listOf(GoalsTestUtils.getDailyDurationGoal(TimeUnit.HOURS.toSeconds(2))),
        )
        testUtils.addRecordTag(tag, name)

        // Add records
        var calendar = Calendar.getInstance()
            .apply { set(Calendar.HOUR_OF_DAY, 15) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(1),
            tagNames = listOf(tag),
        )
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(2),
            tagNames = listOf(tag),
        )
        calendar = Calendar.getInstance()
            .apply { add(Calendar.DATE, -7) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(1),
        )

        // Check detailed statistics
        NavUtils.openStatisticsScreen()
        tryAction { clickOnView(allOf(withText(name), isCompletelyDisplayed())) }

        checkPreview(color, icon, name)

        // Switch range
        clickOnCurrentSelectedDate()
        clickOnViewWithText(coreR.string.range_week)

        // Daily calendar
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.DailyCalendarHint), isCompletelyDisplayed()),
        )

        // Bar chart
        checkOverviewChart(StatisticsDetailBlock.ChartData, isEmpty = false)
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartGrouping), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartLength), isCompletelyDisplayed()),
        )
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_daily,
            average = "25$minuteString",
            averageNonEmpty = "3$hourString 0$minuteString",
        )
        clickOnCurrentDate(-1)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_daily,
            average = "8$minuteString",
            averageNonEmpty = "1$hourString 0$minuteString",
        )
        clickOnCurrentDate()

        // Cards
        checkCards()

        // Split chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.SplitChart)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.SplitChart), isCompletelyDisplayed()),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.SplitChartGrouping)
        clickOnSplitChartGrouping(coreR.string.statistics_detail_chart_hourly)
        clickOnSplitChartGrouping(coreR.string.statistics_detail_chart_daily)

        // Duration chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DurationSplitChart)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DurationSplitChart), isCompletelyDisplayed()),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DurationSplitHint)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DurationSplitHint), isCompletelyDisplayed()),
        )

        // All records
        checkAllRecords(count = 3, viewCount = 3)

        // Tag split
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionMode)
        clickOnView(withText(R.string.record_tag_hint_short))
        checkTagItem(color, tag, "3$hourString 0$minuteString", "100%")
        checkNoTagItem(getString(coreR.string.change_record_untagged))

        // Next week
        clickOnNextDate()
        checkOverviewChart(StatisticsDetailBlock.ChartData, isEmpty = true)
        checkEmptyStatistics()
        clickOnCurrentDate()
        checkOverviewChart(StatisticsDetailBlock.ChartData, isEmpty = false)

        NavUtils.openOptionsList()
        clickOnViewWithText(coreR.string.types_compare_hint)
        clickOnViewWithText(coreR.string.activity_hint)
        clickOnView(allOf(isDescendantOfA(withId(baseR.id.viewRecordTypeItem)), withText(comparison)))
        pressBack()

        checkOverviewChart(StatisticsDetailBlock.ChartData, isEmpty = false)
        checkOverviewChart(StatisticsDetailBlock.ChartDataComparison, isEmpty = true)
    }

    @Test
    fun statisticsDetailMonth() {
        val name = "TypeName"
        val tag1 = "TagName1"
        val tag2 = "TagName2"
        val color = firstColor
        val lastColor = lastColor
        val icon = firstIcon

        // Add activity
        testUtils.addActivity(name = name, color = color, icon = icon)
        testUtils.addRecordTag(tag1, name)
        testUtils.addRecordTag(tag2, color = lastColor)

        // Add records
        var calendar = Calendar.getInstance()
            .apply { set(Calendar.HOUR_OF_DAY, 15) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(1),
            tagNames = listOf(tag1),
        )
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(2),
            tagNames = listOf(tag2),
        )
        calendar = Calendar.getInstance().apply {
            add(Calendar.MONTH, -1)
            set(Calendar.DAY_OF_MONTH, 15)
        }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(1),
        )

        // Check detailed statistics
        NavUtils.openStatisticsScreen()
        tryAction { clickOnView(allOf(withText(name), isCompletelyDisplayed())) }

        checkPreview(color, icon, name)

        // Switch range
        clickOnCurrentSelectedDate()
        clickOnViewWithText(coreR.string.range_month)

        // Daily calendar
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.DailyCalendarHint), isCompletelyDisplayed()),
        )

        // Bar chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.ChartData)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.ChartData), isCompletelyDisplayed()),
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_daily)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_daily,
            checkAverage = false,
            averageNonEmpty = "3$hourString 0$minuteString",
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_weekly)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_weekly,
            checkAverage = false,
            averageNonEmpty = "3$hourString 0$minuteString",
        )
        clickOnCurrentDate(-1)
        clickOnChartGrouping(coreR.string.statistics_detail_chart_daily)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_daily,
            checkAverage = false,
            averageNonEmpty = "1$hourString 0$minuteString",
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_weekly)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_weekly,
            checkAverage = false,
            averageNonEmpty = "1$hourString 0$minuteString",
        )
        clickOnCurrentDate()
        clickOnChartGrouping(coreR.string.statistics_detail_chart_daily)
        checkViewDoesNotExist(
            allOf(withText(coreR.string.statistics_detail_chart_monthly), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withText(coreR.string.statistics_detail_chart_yearly), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartLength), isCompletelyDisplayed()),
        )

        // Cards
        checkCards()

        // Split chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.SplitChart)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.SplitChart), isCompletelyDisplayed()),
        )
        checkViewIsDisplayed(
            allOf(withText(R.string.statistics_detail_section_time_patterns), isCompletelyDisplayed()),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.SplitChartGrouping)
        clickOnSplitChartGrouping(coreR.string.statistics_detail_chart_hourly)
        clickOnSplitChartGrouping(coreR.string.statistics_detail_chart_daily)

        // Duration chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DurationSplitChart)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DurationSplitChart), isCompletelyDisplayed()),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DurationSplitHint)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DurationSplitHint), isCompletelyDisplayed()),
        )

        // All records
        checkAllRecords(count = 3, viewCount = 3)

        // Tag split
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionMode)
        clickOnView(withText(R.string.record_tag_hint_short))
        checkTagItem(color, tag1, "1$hourString 0$minuteString", "33%")
        checkTagItem(lastColor, tag2, "2$hourString 0$minuteString", "67%")
        checkNoTagItem("Untagged")

        // Next month
        clickOnNextDate()
        checkEmptyStatistics()
    }

    @Test
    fun statisticsDetailYear() {
        val name = "TypeName"
        val color = firstColor
        val icon = firstIcon

        // Add activity
        testUtils.addActivity(name = name, color = color, icon = icon)

        // Add records
        var calendar = Calendar.getInstance()
            .apply { set(Calendar.HOUR_OF_DAY, 15) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(1),
        )
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(2),
        )
        calendar = Calendar.getInstance()
            .apply { add(Calendar.YEAR, -1) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(1),
        )

        // Check detailed statistics
        NavUtils.openStatisticsScreen()
        tryAction { clickOnView(allOf(withText(name), isCompletelyDisplayed())) }

        checkPreview(color, icon, name)

        // Switch range
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_year)

        // Daily calendar
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.DailyCalendarHint), isCompletelyDisplayed()),
        )

        // Bar chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.ChartData)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.ChartData), isCompletelyDisplayed()),
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_daily)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_daily,
            checkAverage = false,
            averageNonEmpty = "3$hourString 0$minuteString",
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_weekly)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_weekly,
            checkAverage = false,
            averageNonEmpty = "3$hourString 0$minuteString",
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_monthly)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_monthly,
            average = "15$minuteString",
            averageNonEmpty = "3$hourString 0$minuteString",
        )
        clickOnCurrentDate(-1)
        clickOnChartGrouping(coreR.string.statistics_detail_chart_daily)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_daily,
            checkAverage = false,
            averageNonEmpty = "1$hourString 0$minuteString",
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_weekly)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_weekly,
            checkAverage = false,
            averageNonEmpty = "1$hourString 0$minuteString",
        )
        clickOnChartGrouping(coreR.string.statistics_detail_chart_monthly)
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_monthly,
            average = "5$minuteString",
            averageNonEmpty = "1$hourString 0$minuteString",
        )
        clickOnCurrentDate()
        clickOnChartGrouping(coreR.string.statistics_detail_chart_daily)
        checkViewDoesNotExist(
            allOf(withText(coreR.string.statistics_detail_chart_yearly), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartLength), isCompletelyDisplayed()),
        )

        // Cards
        checkCards()

        // Split chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.SplitChart)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.SplitChart), isCompletelyDisplayed()),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.SplitChartGrouping)
        clickOnSplitChartGrouping(coreR.string.statistics_detail_chart_hourly)
        clickOnSplitChartGrouping(coreR.string.statistics_detail_chart_daily)

        // Duration chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DurationSplitChart)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DurationSplitChart), isCompletelyDisplayed()),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DurationSplitHint)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DurationSplitHint), isCompletelyDisplayed()),
        )

        // All records
        checkAllRecords(count = 3, viewCount = 3)

        // Next year
        clickOnCurrentDate(1)
        checkEmptyStatistics()
    }

    @Test
    fun statisticsDetailLastDays() {
        val name = "TypeName"
        val tag = "TagName"
        val color = firstColor
        val icon = firstIcon

        // Add activity
        testUtils.addActivity(name = name, color = color, icon = icon)
        testUtils.addRecordTag(tag, name)

        // Add records
        var calendar = Calendar.getInstance()
            .apply { set(Calendar.HOUR_OF_DAY, 15) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(1),
            tagNames = listOf(tag),
        )
        calendar = Calendar.getInstance()
            .apply { add(Calendar.DATE, -6) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(2),
            tagNames = listOf(tag),
        )
        calendar = Calendar.getInstance()
            .apply { add(Calendar.DATE, -7) }
        testUtils.addRecord(
            typeName = name,
            timeStarted = calendar.timeInMillis,
            timeEnded = calendar.timeInMillis + TimeUnit.HOURS.toMillis(1),
        )

        // Check detailed statistics
        NavUtils.openStatisticsScreen()
        tryAction { clickOnView(allOf(withText(name), isCompletelyDisplayed())) }

        checkPreview(color, icon, name)

        // Switch range
        clickOnCurrentSelectedDate()
        clickOnView(withPluralText(coreR.plurals.range_last, 7, 7))
        clickOnViewWithText(coreR.string.duration_dialog_save)

        // Daily calendar
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.DailyCalendarHint), isCompletelyDisplayed()),
        )

        // Bar chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.ChartData)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.ChartData), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartGrouping), isCompletelyDisplayed()),
        )
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartLength), isCompletelyDisplayed()),
        )
        checkRangeAverages(
            rangeId = coreR.string.statistics_detail_chart_daily,
            average = "25$minuteString",
            averageNonEmpty = "1$hourString 30$minuteString",
        )

        // Cards
        checkCards()

        // Split chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.SplitChart)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.SplitChart), isCompletelyDisplayed()),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.SplitChartGrouping)
        clickOnSplitChartGrouping(coreR.string.statistics_detail_chart_hourly)
        clickOnSplitChartGrouping(coreR.string.statistics_detail_chart_daily)

        // Duration chart
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DurationSplitChart)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DurationSplitChart), isCompletelyDisplayed()),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DurationSplitHint)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DurationSplitHint), isCompletelyDisplayed()),
        )

        // All records
        checkAllRecords(count = 4, viewCount = 5)

        // Tag split
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionMode)
        clickOnView(withText(R.string.record_tag_hint_short))
        checkTagItem(color, tag, "3$hourString 0$minuteString", "100%")
        checkNoTagItem(getString(coreR.string.change_record_untagged))
    }

    @Test
    fun rangeSaving() {
        val name = "Test"

        runBlocking { prefsInteractor.setKeepStatisticsRange(false) }

        // Add activity
        testUtils.addActivity(name = name)
        testUtils.addRecord(name)

        // Open stat detail
        NavUtils.openStatisticsScreen()
        clickOnView(allOf(withText(name), isCompletelyDisplayed()))
        checkViewIsDisplayed(
            allOf(
                dateSelectorMatcher(0),
                withId(R.id.containerDateSelectorDay),
            ),
        )

        // Change range
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_week)
        checkViewIsDisplayed(
            allOf(
                dateSelectorMatcher(0),
                withId(R.id.containerDateSelectorRange),
            ),
        )
        pressBack()

        // Range saved
        clickOnView(allOf(withText(name), isCompletelyDisplayed()))
        checkViewIsDisplayed(
            allOf(
                dateSelectorMatcher(0),
                withId(R.id.containerDateSelectorRange),
            ),
        )
    }

    @Test
    fun streaks() {
        val name = "name"
        val activityColor = coreR.color.palette_red

        // Add activity
        testUtils.addActivity(name, color = activityColor)
        val expectedColor = getColor(activityColor).let { color ->
            if (runBlocking { prefsInteractor.getDarkMode() }) ColorUtils.darkenColorByFactor(color) else color
        }

        // Add records
        val difference = TimeUnit.HOURS.toMillis(1)
        val calendar = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 15) }

        fun addRecord(daysBefore: Int) {
            calendar.apply { add(Calendar.DATE, daysBefore) }
            testUtils.addRecord(
                typeName = name,
                timeStarted = calendar.timeInMillis,
                timeEnded = calendar.timeInMillis + difference,
            )
        }

        addRecord(0)
        addRecord(-1)
        addRecord(-1)

        addRecord(-2)
        addRecord(-1)
        addRecord(-1)
        addRecord(-1)
        addRecord(-1)

        // Check detailed statistics
        NavUtils.openStatisticsScreen()
        tryAction { clickOnView(allOf(withText(name), isCompletelyDisplayed())) }
        NavUtils.fixToCurrentDate()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)

        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Series)
        checkCard(coreR.string.statistics_detail_streaks_longest, "5")
        onView(
            allOf(
                withId(statisticsDetailR.id.tvStatisticsDetailCardValue),
                hasSibling(withText(coreR.string.statistics_detail_streaks_current)),
                isCompletelyDisplayed(),
            ),
        ).check { view, exception ->
            if (exception != null) throw exception
            val text = (view as TextView).text as Spanned
            val icons = text.getSpans(0, text.length, ImageSpan::class.java)
            assertEquals(1, icons.size)
            val icon = icons[0]
            val iconStart = text.getSpanStart(icon)
            assertEquals("3", text.subSequence(0, iconStart).trim().toString())
            assertEquals(text.length, text.getSpanEnd(icon))
        }

        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.SeriesCompletion)
        checkViewIsDisplayed(
            allOf(
                withTag(StatisticsDetailBlock.SeriesCompletion),
                hasDescendant(withText(coreR.string.statistics_detail_streaks_days_tracked)),
                hasDescendant(withText("8 / 9 · 88%")),
            ),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.SeriesCompletionProgress)
        onView(withId(statisticsDetailR.id.progressStatisticsDetail)).check { view, exception ->
            if (exception != null) throw exception
            val progressBar = view as LinearProgressIndicator
            assertEquals(889, progressBar.progress)
            assertEquals(1, progressBar.indicatorColor.size)
            assertEquals(expectedColor, progressBar.indicatorColor[0])
        }

        // Streak type
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.SeriesType)
        clickOnView(
            allOf(
                withText(coreR.string.statistics_detail_streaks_history_longest),
                isDescendantOfA(withTag(StatisticsDetailBlock.SeriesType)),
            ),
        )
        clickOnView(
            allOf(
                withText(coreR.string.statistics_detail_streaks_latest),
                isDescendantOfA(withTag(StatisticsDetailBlock.SeriesType)),
            ),
        )
    }

    @Test
    fun untracked() {
        val name = "name"

        // Add data
        testUtils.addActivity(name)
        val before = Calendar.getInstance().apply {
            setToStartOfDay()
            add(Calendar.DATE, -2)
            set(Calendar.HOUR_OF_DAY, 21)
        }.timeInMillis

        testUtils.addRecord(
            typeName = name,
            timeStarted = before - TimeUnit.DAYS.toMillis(1),
            timeEnded = before,
        )

        // Check
        NavUtils.openStatisticsScreen()
        tryAction { clickOnView(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }

        tryAction { clickOnCurrentDate(-1) }
        checkCard(coreR.string.statistics_detail_total_duration, "24$hourString 0$minuteString")
        checkRecordsCard(1)
        checkCard(coreR.string.statistics_detail_average_record, "24$hourString 0$minuteString")

        clickOnCurrentDate(-2)
        checkCard(coreR.string.statistics_detail_total_duration, "3$hourString 0$minuteString")
        checkRecordsCard(1)
        checkCard(coreR.string.statistics_detail_average_record, "3$hourString 0$minuteString")
    }

    @Test
    fun multitask() {
        val name1 = "name1"
        val name2 = "name2"

        // Add data
        testUtils.addActivity(name1)
        testUtils.addActivity(name2)
        val time = calendar.apply {
            timeInMillis = System.currentTimeMillis()
            setToStartOfDay()
            set(Calendar.HOUR_OF_DAY, 12)
        }.timeInMillis

        testUtils.addRecord(
            typeName = name1,
            timeStarted = time,
            timeEnded = time + TimeUnit.HOURS.toMillis(2),
        )
        testUtils.addRecord(
            typeName = name2,
            timeStarted = time + TimeUnit.HOURS.toMillis(1),
            timeEnded = time + TimeUnit.HOURS.toMillis(3),
        )

        // Check
        NavUtils.openStatisticsScreen()
        tryAction { clickOnView(allOf(withText(name1), isCompletelyDisplayed())) }
        NavUtils.openFilter()
        clickOnView(withText(coreR.string.multitask_time_name))
        pressBack()

        checkRecordsCard(1)
        checkCard(coreR.string.statistics_detail_total_duration, "1$hourString 0$minuteString")

        // Check record
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        clickOnStatDetailRecycler(withPluralText(R.plurals.statistics_detail_times_tracked, 1))
        val started = timeMapper.formatTime(
            time = time + TimeUnit.HOURS.toMillis(1),
            useMilitaryTime = true,
            showSeconds = false,
        )
        val ended = timeMapper.formatTime(
            time = time + TimeUnit.HOURS.toMillis(2),
            useMilitaryTime = true,
            showSeconds = false,
        )
        checkViewIsDisplayed(
            allOf(
                withId(baseR.id.viewMultitaskRecordItem),
                hasDescendant(withText(name1)),
                hasDescendant(withText(name2)),
                hasDescendant(withText("1$hourString 0$minuteString")),
                hasDescendant(withText(started)),
                hasDescendant(withText(ended)),
                isCompletelyDisplayed(),
            ),
        )
    }

    @Test
    fun runningRecord() {
        val name = "name"

        // Add data
        testUtils.addActivity(name)
        val time = calendar.apply {
            timeInMillis = System.currentTimeMillis()
            setToStartOfDay()
            set(Calendar.HOUR_OF_DAY, 12)
        }.timeInMillis
        testUtils.addRecord(
            typeName = name,
            timeStarted = time,
            timeEnded = time + TimeUnit.HOURS.toMillis(1),
        )
        testUtils.addRunningRecord(
            typeName = name,
            timeStarted = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(1),
        )

        // Check statistics
        NavUtils.openStatisticsScreen()
        checkViewIsDisplayed(
            allOf(
                withId(baseR.id.viewStatisticsItem),
                hasDescendant(withText(name)),
                hasDescendant(withText("2$hourString 0$minuteString")),
                isCompletelyDisplayed(),
            ),
        )

        // Check detailed statistics
        tryAction { clickOnView(allOf(withText(name), isCompletelyDisplayed())) }
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        checkCard(coreR.string.statistics_detail_total_duration, "2$hourString 0$minuteString")
        checkRecordsCard(2)
    }

    @Test
    fun splitByActivity() {
        val name1 = "name1"
        val name2 = "name2"

        // Add data
        testUtils.addActivity(name1)
        testUtils.addActivity(name2)
        testUtils.addRecord(name1)
        testUtils.addRecord(name2)

        // Check on one record
        NavUtils.openStatisticsScreen()
        tryAction { clickOnView(allOf(withText(name1), isCompletelyDisplayed())) }
        clickOnCurrentSelectedDate()
        clickOnViewWithText(coreR.string.range_overall)
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartSplitByActivity), isCompletelyDisplayed()),
        )

        // Check several records
        pressBack()
        clickOnView(withText(R.string.statistics_total_tracked))
        clickOnCurrentSelectedDate()
        clickOnViewWithText(coreR.string.range_overall)
        tryAction { clickOnView(withText(R.string.statistics_detail_chart_split)) }
        clickOnView(withText(R.string.settings_sort_activity))
        clickOnView(withText(R.string.records_all_sort_duration))

        // Not visible for days
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_day)
        checkViewDoesNotExist(
            allOf(withTag(StatisticsDetailBlock.ChartSplitByActivity), isCompletelyDisplayed()),
        )
    }

    @Test
    fun dataSplit() {
        val color1 = ColorMapper.getAvailableColors()[0]
        val color2 = ColorMapper.getAvailableColors()[1]
        val color3 = ColorMapper.getAvailableColors()[2]
        val name1 = "name1"
        val name2 = "name2"
        val name3 = "name3"
        val tag1 = "tag1"
        val tag2 = "tag2"
        val category1 = "category1"
        val category2 = "category2"
        val uncategorized = getString(coreR.string.uncategorized_time_name)
        val untagged = getString(coreR.string.change_record_untagged)
        val hour = TimeUnit.HOURS.toMillis(1)
        val today = Calendar.getInstance().apply {
            setToStartOfDay()
            add(Calendar.HOUR_OF_DAY, 12)
        }
        val todayStart = today.timeInMillis
        val yesterdayStart = today.apply { add(Calendar.DATE, -1) }.timeInMillis

        // Add data
        testUtils.addCategory(category1, color = color1)
        testUtils.addCategory(category2, color = color1)
        testUtils.addRecordTag(tag1, color = color2)
        testUtils.addRecordTag(tag2, color = color2)
        testUtils.addActivity(name1, color = color3, categories = listOf(category1))
        testUtils.addActivity(name2, color = color3, categories = listOf(category2))
        testUtils.addActivity(name3, color = color3)

        testUtils.addRecord(name1, todayStart, todayStart + 3 * hour, tagNames = listOf(tag1))
        testUtils.addRecord(name2, todayStart + 3 * hour, todayStart + 5 * hour, tagNames = listOf(tag2))
        testUtils.addRecord(name3, yesterdayStart, yesterdayStart + hour)

        // Open stats
        NavUtils.openStatisticsScreen()
        tryAction { clickOnView(allOf(withText(R.string.statistics_total_tracked), isCompletelyDisplayed())) }
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)

        // Activity split
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionMode)
        clickOnView(withText(R.string.activity_hint))
        checkTagItem(color3, name1, "3$hourString 0$minuteString", "50%")
        checkTagItem(color3, name2, "2$hourString 0$minuteString", "33%")
        checkTagItem(color3, name3, "1$hourString 0$minuteString", "17%")

        clickBreakdownRow(name1)
        checkPieSelection(name1, "50%", "3$hourString 0$minuteString")
        tapFirstPieSlice()
        checkPieSelectionCleared()
        tapFirstPieSlice()
        checkPieSelection(name1, "50%", "3$hourString 0$minuteString")
        checkTagItem(color3, name1, "3$hourString 0$minuteString", "50%")
        checkViewIsDisplayed(
            allOf(
                withId(baseR.id.viewStatisticsSelectableItemCheck),
                hasSibling(allOf(withId(baseR.id.viewStatisticsItem), hasDescendant(withText(name1)))),
            ),
        )

        // Category split
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionMode)
        clickOnView(withText(R.string.category_hint))
        checkPieSelectionCleared()
        checkTagItem(color1, category1, "3$hourString 0$minuteString", "50%")
        checkTagItem(color1, category2, "2$hourString 0$minuteString", "33%")
        checkTagItem(viewsR.color.colorUntracked, uncategorized, "1$hourString 0$minuteString", "17%")
        clickBreakdownRow(category1)
        checkPieSelection(category1, "50%", "3$hourString 0$minuteString")

        // Tag split
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionMode)
        clickOnView(withText(R.string.record_tag_hint_short))
        checkPieSelectionCleared()
        checkTagItem(color2, tag1, "3$hourString 0$minuteString", "50%")
        checkTagItem(color2, tag2, "2$hourString 0$minuteString", "33%")
        checkTagItem(viewsR.color.colorUntracked, untagged, "1$hourString 0$minuteString", "17%")

        // Check graphs
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionGraph)
        clickOnView(withText(R.string.statistics_detail_data_split_pie_chart))
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionPieChart)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DataDistributionPieChart), isCompletelyDisplayed()),
        )
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionGraph)
        clickOnView(withText(R.string.statistics_detail_data_split_bar_chart))
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionBarChart)
        checkViewIsDisplayed(
            allOf(withTag(StatisticsDetailBlock.DataDistributionBarChart), isCompletelyDisplayed()),
        )

        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionGraph)
        clickOnView(withText(R.string.statistics_detail_data_split_pie_chart))
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_day)
        clickBreakdownRow(tag1)
        checkPieSelection(tag1, "60%", "3$hourString 0$minuteString")
        clickOnPrevDate()
        checkTagItem(viewsR.color.colorUntracked, untagged, "1$hourString 0$minuteString", "100%")
        checkPieSelectionCleared()
    }

    private fun clickBreakdownRow(name: String) = tryAction {
        val row = allOf(withId(baseR.id.viewStatisticsItem), hasDescendant(withText(name)))
        scrollStatDetailRecycler(hasDescendant(row))
        clickOnStatDetailRecycler(row)
    }

    private fun checkPieSelection(name: String, percentage: String, duration: String) = tryAction {
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionPieChart)
        checkViewIsDisplayed(allOf(withId(statisticsDetailR.id.tvPieSelectionName), withText(name)))
        checkViewIsDisplayed(allOf(withId(statisticsDetailR.id.tvPieSelectionPercent), withText(percentage)))
        checkViewIsDisplayed(allOf(withId(statisticsDetailR.id.tvPieSelectionDuration), withText(duration)))
    }

    private fun checkPieSelectionCleared() = tryAction {
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.DataDistributionPieChart)
        checkViewIsNotDisplayed(withId(statisticsDetailR.id.layoutPieSelection))
    }

    private fun tapFirstPieSlice() {
        onView(withId(statisticsDetailR.id.chartStatisticsDetailPie)).perform(
            GeneralClickAction(
                Tap.SINGLE,
                { view ->
                    GeneralLocation.CENTER_RIGHT.calculateCoordinates(view).apply { this[0] -= view.width * 0.07f }
                },
                Press.FINGER,
                InputDevice.SOURCE_UNKNOWN,
                MotionEvent.BUTTON_PRIMARY,
            ),
        )
    }

    private fun checkPreview(color: Int, icon: Int, name: String) {
        checkViewIsDisplayed(
            allOf(
                withId(statisticsDetailR.id.viewStatisticsDetailItem),
                withCardColor(color),
                hasDescendant(withTag(icon)),
                hasDescendant(withText(name)),
                isCompletelyDisplayed(),
            ),
        )
    }

    private fun checkOverviewChart(block: StatisticsDetailBlock, isEmpty: Boolean) = tryAction {
        scrollStatDetailRecyclerToTag(block)
        val inChart = isDescendantOfA(allOf(withTag(block), isCompletelyDisplayed()))
        val chart = allOf(inChart, withId(statisticsDetailR.id.chartStatisticsDetailBar))
        val emptyLabel = allOf(
            inChart,
            withId(statisticsDetailR.id.tvStatisticsDetailBarChartEmpty),
            withText(coreR.string.no_data),
        )
        checkViewIsDisplayed(chart)
        if (isEmpty) {
            checkViewIsDisplayed(emptyLabel)
        } else {
            checkViewIsNotDisplayed(emptyLabel)
        }
    }

    private fun clickOnChartGrouping(withTextId: Int) {
        clickOnView(
            allOf(
                isDescendantOfA(withTag(StatisticsDetailBlock.ChartGrouping)),
                withText(withTextId),
            ),
        )
    }

    private fun clickOnSplitChartGrouping(withTextId: Int) {
        clickOnView(
            allOf(
                isDescendantOfA(withTag(StatisticsDetailBlock.SplitChartGrouping)),
                withText(withTextId),
            ),
        )
    }

    private fun checkRecordsCard(count: Int) {
        checkViewIsDisplayed(
            allOf(
                withPluralText(coreR.plurals.statistics_detail_times_tracked, count),
                hasSibling(withText(count.toString())),
                isCompletelyDisplayed(),
            ),
        )
    }

    private fun checkCards() {
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        checkCard(coreR.string.statistics_detail_total_duration, "3$hourString 0$minuteString")

        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        checkRecordsCard(2)

        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Average)
        checkCard(coreR.string.statistics_detail_shortest_record, "1$hourString 0$minuteString")
        checkCard(coreR.string.statistics_detail_average_record, "1$hourString 30$minuteString")
        checkCard(coreR.string.statistics_detail_longest_record, "2$hourString 0$minuteString")

        checkRecordCard(coreR.string.statistics_detail_first_record, value = null, clickable = true)
        checkRecordCard(coreR.string.statistics_detail_last_record, value = null, clickable = true)
    }

    private fun BaseUiTest.checkRangeAverages(
        rangeId: Int,
        average: String = "",
        checkAverage: Boolean = true,
        averageNonEmpty: String,
        showNonEmpty: Boolean = !checkAverage || average != averageNonEmpty,
    ) {
        checkRangeAverages(
            block = StatisticsDetailBlock.RangeAverages,
            nonEmptyBlock = StatisticsDetailBlock.RangeAveragesNonEmpty,
            rangeId = rangeId,
            average = average.takeIf { checkAverage },
            averageNonEmpty = averageNonEmpty,
            showNonEmpty = showNonEmpty,
        )
    }

    private fun checkEmptyStatistics() {
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        checkCard(coreR.string.statistics_detail_total_duration, "0$minuteString")

        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        checkRecordsCard(0)

        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Average)
        checkCard(coreR.string.statistics_detail_shortest_record, "-")
        checkCard(coreR.string.statistics_detail_average_record, "-")
        checkViewIsDisplayed(
            allOf(
                isDescendantOfA(withTag(StatisticsDetailBlock.Average)),
                withText(coreR.string.statistics_detail_longest_record),
                hasSibling(withText("-")),
                isCompletelyDisplayed(),
            ),
        )

        checkRecordCard(coreR.string.statistics_detail_first_record, value = "-", clickable = false)
        checkRecordCard(coreR.string.statistics_detail_last_record, value = "-", clickable = false)

        checkViewDoesNotExist(withText(R.string.statistics_detail_section_breakdown))
    }

    private fun checkRecordCard(
        label: Int,
        value: String?,
        comparison: String? = null,
        clickable: Boolean,
    ) = tryAction {
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Dates)
        onView(allOf(recordCardMatcher(label), isCompletelyDisplayed())).check { card, exception ->
            if (exception != null) throw exception
            val primary = card.findViewById<TextView>(statisticsDetailR.id.tvStatisticsDetailCardValue)
            val secondary = card.findViewById<TextView>(statisticsDetailR.id.tvStatisticsDetailCardSecondValue)
            assertTrue(primary.text.isNotBlank())
            value?.let { assertEquals(it, primary.text.toString()) }
            assertEquals(comparison, secondary.text.toString().takeIf { secondary.visibility == View.VISIBLE })
            assertEquals(clickable, card.isClickable)
        }
    }

    private fun recordCardMatcher(label: Int) = allOf(
        isDescendantOfA(withTag(StatisticsDetailBlock.Dates)),
        withId(statisticsDetailR.id.containerStatisticsDetailCard),
        hasDescendant(withText(label)),
    )

    private fun checkRecordPopup(label: Int, checkMessage: (String) -> Unit) {
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Dates)
        val popup = onView(withId(R.id.tvPopupText)).inRoot(isPlatformPopup())
        tryAction {
            clickOnStatDetailRecycler(recordCardMatcher(label))
            popup.check { view, exception ->
                if (exception != null) throw exception
                checkMessage((view as TextView).text.toString())
            }
        }
        popup.perform(click())
    }

    private fun checkAllRecords(count: Int, viewCount: Int) {
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        clickOnStatDetailRecycler(
            allOf(
                isDescendantOfA(withTag(StatisticsDetailBlock.Total)),
                withPluralText(R.plurals.statistics_detail_times_tracked, count),
            ),
        )
        tryAction {
            onView(withId(recordsAllR.id.rvRecordsAllList))
                .check(recyclerItemCount(viewCount))
        }
        pressBack()
    }

    private fun checkTagItem(color: Int, name: String, duration: String, percentage: String) {
        // If scroll is not possible - view is not displayed.
        scrollStatDetailRecycler(
            hasDescendant(
                allOf(
                    withId(baseR.id.viewStatisticsItem),
                    withCardColor(color),
                    hasDescendant(withText(name)),
                    hasDescendant(withText(duration)),
                    hasDescendant(withText(percentage)),
                ),
            ),
        )
    }

    private fun checkNoTagItem(name: String) {
        checkViewDoesNotExist(
            allOf(
                withId(baseR.id.viewStatisticsItem),
                hasDescendant(withText(name)),
            ),
        )
    }
}
