package com.example.util.simpletimetracker

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isCompletelyDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.util.simpletimetracker.GoalsTestUtils.addOverallRecords
import com.example.util.simpletimetracker.GoalsTestUtils.addRecords
import com.example.util.simpletimetracker.GoalsTestUtils.addYearlyRecords
import com.example.util.simpletimetracker.GoalsTestUtils.checkNoStatisticsGoal
import com.example.util.simpletimetracker.GoalsTestUtils.checkStatisticsGoal
import com.example.util.simpletimetracker.GoalsTestUtils.checkStatisticsMark
import com.example.util.simpletimetracker.GoalsTestUtils.checkStatisticsPercent
import com.example.util.simpletimetracker.GoalsTestUtils.checkStatisticsStatus
import com.example.util.simpletimetracker.GoalsTestUtils.durationInSeconds
import com.example.util.simpletimetracker.GoalsTestUtils.getDailyCountGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getDailyCountGoalCategory
import com.example.util.simpletimetracker.GoalsTestUtils.getDailyCountGoalTag
import com.example.util.simpletimetracker.GoalsTestUtils.getDailyDurationGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getDailyDurationGoalCategory
import com.example.util.simpletimetracker.GoalsTestUtils.getDailyDurationGoalTag
import com.example.util.simpletimetracker.GoalsTestUtils.getMonthlyCountGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getMonthlyCountGoalCategory
import com.example.util.simpletimetracker.GoalsTestUtils.getMonthlyCountGoalTag
import com.example.util.simpletimetracker.GoalsTestUtils.getMonthlyDurationGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getMonthlyDurationGoalCategory
import com.example.util.simpletimetracker.GoalsTestUtils.getMonthlyDurationGoalTag
import com.example.util.simpletimetracker.GoalsTestUtils.getOverallCountGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getOverallCountGoalCategory
import com.example.util.simpletimetracker.GoalsTestUtils.getOverallCountGoalTag
import com.example.util.simpletimetracker.GoalsTestUtils.getOverallDurationGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getOverallDurationGoalCategory
import com.example.util.simpletimetracker.GoalsTestUtils.getOverallDurationGoalTag
import com.example.util.simpletimetracker.GoalsTestUtils.getWeeklyCountGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getWeeklyCountGoalCategory
import com.example.util.simpletimetracker.GoalsTestUtils.getWeeklyCountGoalTag
import com.example.util.simpletimetracker.GoalsTestUtils.getWeeklyDurationGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getWeeklyDurationGoalCategory
import com.example.util.simpletimetracker.GoalsTestUtils.getWeeklyDurationGoalTag
import com.example.util.simpletimetracker.GoalsTestUtils.getYearlyCountGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getYearlyCountGoalCategory
import com.example.util.simpletimetracker.GoalsTestUtils.getYearlyCountGoalTag
import com.example.util.simpletimetracker.GoalsTestUtils.getYearlyDurationGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getYearlyDurationGoalCategory
import com.example.util.simpletimetracker.GoalsTestUtils.getYearlyDurationGoalTag
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.feature_views.GoalCheckmarkView.CheckState
import com.example.util.simpletimetracker.utils.BaseUiTest
import com.example.util.simpletimetracker.utils.NavUtils
import com.example.util.simpletimetracker.utils.checkViewIsDisplayed
import com.example.util.simpletimetracker.utils.clickOnCurrentDate
import com.example.util.simpletimetracker.utils.clickOnView
import com.example.util.simpletimetracker.utils.clickOnViewWithText
import com.example.util.simpletimetracker.utils.scrollRecyclerInPagerToView
import com.example.util.simpletimetracker.utils.scrollToBottom
import com.example.util.simpletimetracker.utils.tryAction
import dagger.hilt.android.testing.HiltAndroidTest
import org.hamcrest.CoreMatchers.allOf
import org.junit.Test
import org.junit.runner.RunWith
import com.example.util.simpletimetracker.core.R as coreR
import com.example.util.simpletimetracker.feature_base_adapter.R as baseR
import com.example.util.simpletimetracker.feature_statistics.R as statisticsR
import com.example.util.simpletimetracker.feature_statistics_detail.R as featureStatisticsDetailR

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class GoalsStatisticsTest : BaseUiTest() {

    @Test
    fun dailyGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinished"
        val goalTimeFinished = "goalTimeFinished"
        val goalCountNotFinished = "goalCountNotFinished"
        val goalCountFinished = "goalCountFinished"
        val otherGoals = "otherDailyGoals"

        // Add data
        testUtils.addActivity(
            goalTimeNotFinished,
            goals = listOf(getDailyDurationGoal(4 * durationInSeconds)),
        )
        addRecords(testUtils, goalTimeNotFinished)

        testUtils.addActivity(
            goalTimeFinished,
            goals = listOf(getDailyDurationGoal(durationInSeconds)),
        )
        addRecords(testUtils, goalTimeFinished)

        testUtils.addActivity(
            goalCountNotFinished,
            goals = listOf(getDailyCountGoal(4)),
        )
        addRecords(testUtils, goalCountNotFinished)

        testUtils.addActivity(
            goalCountFinished,
            goals = listOf(getDailyCountGoal(3)),
        )
        testUtils.addRecord(goalCountFinished)
        testUtils.addRecord(goalCountFinished)
        addRecords(testUtils, goalCountFinished)

        testUtils.addActivity(
            otherGoals,
            goals = listOf(
                getWeeklyDurationGoal(durationInSeconds),
                getMonthlyCountGoal(1),
            ),
        )
        addRecords(testUtils, otherGoals)

        NavUtils.openStatisticsScreen()

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "10$minuteString", "$goal · 40$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "25%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)
        checkStatisticsStatus(goalTimeNotFinished, "30$minuteString", CheckState.GOAL_NOT_REACHED)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "10$minuteString", "$goal · 10$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)
        val reached = getString(coreR.string.notification_goal_time_description)
        checkStatisticsStatus(goalTimeFinished, reached, CheckState.GOAL_REACHED)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "1 Record", "$goal · 4 Records")
        checkStatisticsPercent(goalCountNotFinished, "25%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "3 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun dailyLimits() {
        val atLimit = "At daily limit"
        val overLimit = "Over daily limit"
        val limit = getDailyDurationGoal(durationInSeconds).copy(subtype = RecordTypeGoal.Subtype.Limit)
        testUtils.addActivity(atLimit, goals = listOf(limit))
        testUtils.addActivity(overLimit, goals = listOf(limit.copy(type = RecordTypeGoal.Type.Duration(300))))
        addRecords(testUtils, atLimit)
        addRecords(testUtils, overLimit)

        NavUtils.openStatisticsScreen()
        scrollTo(atLimit)
        checkStatisticsPercent(atLimit, "100%")
        val label = getString(coreR.string.goal_card_at_limit)
        checkStatisticsStatus(atLimit, label, CheckState.LIMIT_NOT_REACHED)

        scrollTo(overLimit)
        checkStatisticsPercent(overLimit, "200%")
        val reached = getString(coreR.string.notification_limit_time_description)
        checkStatisticsStatus(overLimit, reached, CheckState.LIMIT_REACHED)
    }

    @Test
    fun weeklyGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinished"
        val goalTimeFinished = "goalTimeFinished"
        val goalCountNotFinished = "goalCountNotFinished"
        val goalCountFinished = "goalCountFinished"
        val otherGoals = "otherWeeklyGoals"

        // Add data
        testUtils.addActivity(
            goalTimeNotFinished,
            goals = listOf(getWeeklyDurationGoal(4 * durationInSeconds)),
        )
        addRecords(testUtils, goalTimeNotFinished)

        testUtils.addActivity(
            goalTimeFinished,
            goals = listOf(getWeeklyDurationGoal(durationInSeconds)),
        )
        addRecords(testUtils, goalTimeFinished)

        testUtils.addActivity(
            goalCountNotFinished,
            goals = listOf(getWeeklyCountGoal(4)),
        )
        addRecords(testUtils, goalCountNotFinished)

        testUtils.addActivity(
            goalCountFinished,
            goals = listOf(getWeeklyCountGoal(3)),
        )
        testUtils.addRecord(goalCountFinished)
        testUtils.addRecord(goalCountFinished)
        addRecords(testUtils, goalCountFinished)

        testUtils.addActivity(
            otherGoals,
            goals = listOf(
                getDailyDurationGoal(durationInSeconds),
                getMonthlyCountGoal(1),
            ),
        )
        addRecords(testUtils, otherGoals)

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_week)

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "20$minuteString", "$goal · 40$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "50%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "20$minuteString", "$goal · 10$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "2 Records", "$goal · 4 Records")
        checkStatisticsPercent(goalCountNotFinished, "50%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "4 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun monthlyGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinished"
        val goalTimeFinished = "goalTimeFinished"
        val goalCountNotFinished = "goalCountNotFinished"
        val goalCountFinished = "goalCountFinished"
        val otherGoals = "otherMonthlyGoals"

        // Add data
        testUtils.addActivity(
            goalTimeNotFinished,
            goals = listOf(getMonthlyDurationGoal(4 * durationInSeconds)),
        )
        addRecords(testUtils, goalTimeNotFinished)

        testUtils.addActivity(
            goalTimeFinished,
            goals = listOf(getMonthlyDurationGoal(durationInSeconds)),
        )
        addRecords(testUtils, goalTimeFinished)

        testUtils.addActivity(
            goalCountNotFinished,
            goals = listOf(getMonthlyCountGoal(4)),
        )
        addRecords(testUtils, goalCountNotFinished)

        testUtils.addActivity(
            goalCountFinished,
            goals = listOf(getMonthlyCountGoal(3)),
        )
        testUtils.addRecord(goalCountFinished)
        testUtils.addRecord(goalCountFinished)
        addRecords(testUtils, goalCountFinished)

        testUtils.addActivity(
            otherGoals,
            goals = listOf(
                getDailyDurationGoal(durationInSeconds),
                getWeeklyCountGoal(1),
            ),
        )
        addRecords(testUtils, otherGoals)

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_month)

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "30$minuteString", "$goal · 40$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "75%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "30$minuteString", "$goal · 10$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "3 Records", "$goal · 4 Records")
        checkStatisticsPercent(goalCountNotFinished, "75%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "5 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun yearlyGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinished"
        val goalTimeFinished = "goalTimeFinished"
        val goalCountNotFinished = "goalCountNotFinished"
        val goalCountFinished = "goalCountFinished"
        val otherGoals = "otherYearlyGoals"

        // Add data
        testUtils.addActivity(
            goalTimeNotFinished,
            goals = listOf(getYearlyDurationGoal(4 * durationInSeconds)),
        )
        addYearlyRecords(testUtils, goalTimeNotFinished)

        testUtils.addActivity(
            goalTimeFinished,
            goals = listOf(getYearlyDurationGoal(durationInSeconds)),
        )
        addYearlyRecords(testUtils, goalTimeFinished)

        testUtils.addActivity(
            goalCountNotFinished,
            goals = listOf(getYearlyCountGoal(4)),
        )
        addYearlyRecords(testUtils, goalCountNotFinished)

        testUtils.addActivity(
            goalCountFinished,
            goals = listOf(getYearlyCountGoal(3)),
        )
        testUtils.addRecord(goalCountFinished)
        testUtils.addRecord(goalCountFinished)
        addYearlyRecords(testUtils, goalCountFinished)

        testUtils.addActivity(
            otherGoals,
            goals = listOf(
                getDailyDurationGoal(durationInSeconds),
                getWeeklyCountGoal(1),
            ),
        )
        addYearlyRecords(testUtils, otherGoals)

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_year)

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "30$minuteString", "$goal · 40$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "75%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "30$minuteString", "$goal · 10$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "3 Records", "$goal · 4 Records")
        checkStatisticsPercent(goalCountNotFinished, "75%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "5 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun overallGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinished"
        val goalTimeFinished = "goalTimeFinished"
        val goalCountNotFinished = "goalCountNotFinished"
        val goalCountFinished = "goalCountFinished"
        val otherGoals = "otherOverallGoals"

        // Add data
        testUtils.addActivity(
            goalTimeNotFinished,
            goals = listOf(getOverallDurationGoal(4 * durationInSeconds)),
        )
        addOverallRecords(testUtils, goalTimeNotFinished)

        testUtils.addActivity(
            goalTimeFinished,
            goals = listOf(getOverallDurationGoal(3 * durationInSeconds)),
        )
        addOverallRecords(testUtils, goalTimeFinished)

        testUtils.addActivity(
            goalCountNotFinished,
            goals = listOf(getOverallCountGoal(4)),
        )
        addOverallRecords(testUtils, goalCountNotFinished)

        testUtils.addActivity(
            goalCountFinished,
            goals = listOf(getOverallCountGoal(3)),
        )
        testUtils.addRecord(goalCountFinished)
        testUtils.addRecord(goalCountFinished)
        addOverallRecords(testUtils, goalCountFinished)

        testUtils.addActivity(
            otherGoals,
            goals = listOf(
                getDailyDurationGoal(durationInSeconds),
                getWeeklyCountGoal(1),
            ),
        )
        addOverallRecords(testUtils, otherGoals)

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "30$minuteString", "$goal · 40$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "75%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "30$minuteString", "$goal · 30$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "3 Records", "$goal · 4 Records")
        checkStatisticsPercent(goalCountNotFinished, "75%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "5 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun dailyCategoryGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinished"
        val goalTimeFinished = "goalTimeFinished"
        val goalCountNotFinished = "goalCountNotFinished"
        val goalCountFinished = "goalCountFinished"
        val otherGoals = "otherDailyGoals"

        // Add data
        testUtils.addCategory(
            goalTimeNotFinished,
            goals = listOf(getDailyDurationGoalCategory(8 * durationInSeconds)),
        )
        testUtils.addActivity(
            goalTimeNotFinished.first(),
            categories = listOf(goalTimeNotFinished),
        )
        testUtils.addActivity(
            goalTimeNotFinished.second(),
            categories = listOf(goalTimeNotFinished),
        )
        addRecords(testUtils, goalTimeNotFinished.first())
        addRecords(testUtils, goalTimeNotFinished.second())

        testUtils.addCategory(
            goalTimeFinished,
            goals = listOf(getDailyDurationGoalCategory(2 * durationInSeconds)),
        )
        testUtils.addActivity(
            goalTimeFinished.first(),
            categories = listOf(goalTimeFinished),
        )
        testUtils.addActivity(
            goalTimeFinished.second(),
            categories = listOf(goalTimeFinished),
        )
        addRecords(testUtils, goalTimeFinished.first())
        addRecords(testUtils, goalTimeFinished.second())

        testUtils.addCategory(
            goalCountNotFinished,
            goals = listOf(getDailyCountGoalCategory(8)),
        )
        testUtils.addActivity(
            goalCountNotFinished.first(),
            categories = listOf(goalCountNotFinished),
        )
        testUtils.addActivity(
            goalCountNotFinished.second(),
            categories = listOf(goalCountNotFinished),
        )
        addRecords(testUtils, goalCountNotFinished.first())
        addRecords(testUtils, goalCountNotFinished.second())

        testUtils.addCategory(
            goalCountFinished,
            goals = listOf(getDailyCountGoalCategory(3)),
        )
        testUtils.addActivity(
            goalCountFinished.first(),
            categories = listOf(goalCountFinished),
        )
        testUtils.addActivity(
            goalCountFinished.second(),
            categories = listOf(goalCountFinished),
        )
        testUtils.addRecord(goalCountFinished.first())
        testUtils.addRecord(goalCountFinished.second())
        addRecords(testUtils, goalCountFinished.first())

        testUtils.addCategory(
            otherGoals,
            goals = listOf(
                getWeeklyDurationGoalCategory(durationInSeconds),
                getMonthlyCountGoalCategory(1),
            ),
        )
        testUtils.addActivity(
            otherGoals.first(),
            categories = listOf(otherGoals),
        )
        testUtils.addActivity(
            otherGoals.second(),
            categories = listOf(otherGoals),
        )
        addRecords(testUtils, otherGoals.first())
        addRecords(testUtils, otherGoals.second())

        NavUtils.openStatisticsScreen()
        NavUtils.openFilter()
        clickOnViewWithText(coreR.string.category_hint)
        pressBack()

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "20$minuteString", "$goal · 1$hourString 20$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "25%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "20$minuteString", "$goal · 20$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "2 Records", "$goal · 8 Records")
        checkStatisticsPercent(goalCountNotFinished, "25%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "3 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun weeklyCategoryGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinished"
        val goalTimeFinished = "goalTimeFinished"
        val goalCountNotFinished = "goalCountNotFinished"
        val goalCountFinished = "goalCountFinished"
        val otherGoals = "otherWeeklyGoals"

        // Add data
        testUtils.addCategory(
            goalTimeNotFinished,
            goals = listOf(getWeeklyDurationGoalCategory(8 * durationInSeconds)),
        )
        testUtils.addActivity(
            goalTimeNotFinished.first(),
            categories = listOf(goalTimeNotFinished),
        )
        testUtils.addActivity(
            goalTimeNotFinished.second(),
            categories = listOf(goalTimeNotFinished),
        )
        addRecords(testUtils, goalTimeNotFinished.first())
        addRecords(testUtils, goalTimeNotFinished.second())

        testUtils.addCategory(
            goalTimeFinished,
            goals = listOf(getWeeklyDurationGoalCategory(2 * durationInSeconds)),
        )
        testUtils.addActivity(
            goalTimeFinished.first(),
            categories = listOf(goalTimeFinished),
        )
        testUtils.addActivity(
            goalTimeFinished.second(),
            categories = listOf(goalTimeFinished),
        )
        addRecords(testUtils, goalTimeFinished.first())
        addRecords(testUtils, goalTimeFinished.second())

        testUtils.addCategory(
            goalCountNotFinished,
            goals = listOf(getWeeklyCountGoalCategory(8)),
        )
        testUtils.addActivity(
            goalCountNotFinished.first(),
            categories = listOf(goalCountNotFinished),
        )
        testUtils.addActivity(
            goalCountNotFinished.second(),
            categories = listOf(goalCountNotFinished),
        )
        addRecords(testUtils, goalCountNotFinished.first())
        addRecords(testUtils, goalCountNotFinished.second())

        testUtils.addCategory(
            goalCountFinished,
            goals = listOf(getWeeklyCountGoalCategory(3)),
        )
        testUtils.addActivity(
            goalCountFinished.first(),
            categories = listOf(goalCountFinished),
        )
        testUtils.addActivity(
            goalCountFinished.second(),
            categories = listOf(goalCountFinished),
        )
        testUtils.addRecord(goalCountFinished.first())
        testUtils.addRecord(goalCountFinished.second())
        addRecords(testUtils, goalCountFinished.first())

        testUtils.addCategory(
            otherGoals,
            goals = listOf(
                getDailyDurationGoalCategory(durationInSeconds),
                getMonthlyCountGoalCategory(1),
            ),
        )
        testUtils.addActivity(
            otherGoals.first(),
            categories = listOf(otherGoals),
        )
        testUtils.addActivity(
            otherGoals.second(),
            categories = listOf(otherGoals),
        )
        addRecords(testUtils, otherGoals.first())
        addRecords(testUtils, otherGoals.second())

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_week)
        NavUtils.openFilter()
        clickOnViewWithText(coreR.string.category_hint)
        pressBack()

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "40$minuteString", "$goal · 1$hourString 20$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "50%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "40$minuteString", "$goal · 20$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "4 Records", "$goal · 8 Records")
        checkStatisticsPercent(goalCountNotFinished, "50%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "4 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun monthlyCategoryGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinished"
        val goalTimeFinished = "goalTimeFinished"
        val goalCountNotFinished = "goalCountNotFinished"
        val goalCountFinished = "goalCountFinished"
        val otherGoals = "otherMonthlyGoals"

        // Add data
        testUtils.addCategory(
            goalTimeNotFinished,
            goals = listOf(getMonthlyDurationGoalCategory(8 * durationInSeconds)),
        )
        testUtils.addActivity(
            goalTimeNotFinished.first(),
            categories = listOf(goalTimeNotFinished),
        )
        testUtils.addActivity(
            goalTimeNotFinished.second(),
            categories = listOf(goalTimeNotFinished),
        )
        addRecords(testUtils, goalTimeNotFinished.first())
        addRecords(testUtils, goalTimeNotFinished.second())

        testUtils.addCategory(
            goalTimeFinished,
            goals = listOf(getMonthlyDurationGoalCategory(2 * durationInSeconds)),
        )
        testUtils.addActivity(
            goalTimeFinished.first(),
            categories = listOf(goalTimeFinished),
        )
        testUtils.addActivity(
            goalTimeFinished.second(),
            categories = listOf(goalTimeFinished),
        )
        addRecords(testUtils, goalTimeFinished.first())
        addRecords(testUtils, goalTimeFinished.second())

        testUtils.addCategory(
            goalCountNotFinished,
            goals = listOf(getMonthlyCountGoalCategory(8)),
        )
        testUtils.addActivity(
            goalCountNotFinished.first(),
            categories = listOf(goalCountNotFinished),
        )
        testUtils.addActivity(
            goalCountNotFinished.second(),
            categories = listOf(goalCountNotFinished),
        )
        addRecords(testUtils, goalCountNotFinished.first())
        addRecords(testUtils, goalCountNotFinished.second())

        testUtils.addCategory(
            goalCountFinished,
            goals = listOf(getMonthlyCountGoalCategory(3)),
        )
        testUtils.addActivity(
            goalCountFinished.first(),
            categories = listOf(goalCountFinished),
        )
        testUtils.addActivity(
            goalCountFinished.second(),
            categories = listOf(goalCountFinished),
        )
        testUtils.addRecord(goalCountFinished.first())
        testUtils.addRecord(goalCountFinished.second())
        addRecords(testUtils, goalCountFinished.first())

        testUtils.addCategory(
            otherGoals,
            goals = listOf(
                getDailyDurationGoalCategory(durationInSeconds),
                getWeeklyCountGoalCategory(1),
            ),
        )
        testUtils.addActivity(
            otherGoals.first(),
            categories = listOf(otherGoals),
        )
        testUtils.addActivity(
            otherGoals.second(),
            categories = listOf(otherGoals),
        )
        addRecords(testUtils, otherGoals.first())
        addRecords(testUtils, otherGoals.second())

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_month)
        NavUtils.openFilter()
        clickOnViewWithText(coreR.string.category_hint)
        pressBack()

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "1$hourString 0$minuteString", "$goal · 1$hourString 20$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "75%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "1$hourString 0$minuteString", "$goal · 20$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "6 Records", "$goal · 8 Records")
        checkStatisticsPercent(goalCountNotFinished, "75%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "5 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun yearlyCategoryGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinished"
        val goalTimeFinished = "goalTimeFinished"
        val goalCountNotFinished = "goalCountNotFinished"
        val goalCountFinished = "goalCountFinished"
        val otherGoals = "otherYearlyGoals"

        // Add data
        testUtils.addCategory(
            goalTimeNotFinished,
            goals = listOf(getYearlyDurationGoalCategory(8 * durationInSeconds)),
        )
        testUtils.addActivity(
            goalTimeNotFinished.first(),
            categories = listOf(goalTimeNotFinished),
        )
        testUtils.addActivity(
            goalTimeNotFinished.second(),
            categories = listOf(goalTimeNotFinished),
        )
        addYearlyRecords(testUtils, goalTimeNotFinished.first())
        addYearlyRecords(testUtils, goalTimeNotFinished.second())

        testUtils.addCategory(
            goalTimeFinished,
            goals = listOf(getYearlyDurationGoalCategory(2 * durationInSeconds)),
        )
        testUtils.addActivity(
            goalTimeFinished.first(),
            categories = listOf(goalTimeFinished),
        )
        testUtils.addActivity(
            goalTimeFinished.second(),
            categories = listOf(goalTimeFinished),
        )
        addYearlyRecords(testUtils, goalTimeFinished.first())
        addYearlyRecords(testUtils, goalTimeFinished.second())

        testUtils.addCategory(
            goalCountNotFinished,
            goals = listOf(getYearlyCountGoalCategory(8)),
        )
        testUtils.addActivity(
            goalCountNotFinished.first(),
            categories = listOf(goalCountNotFinished),
        )
        testUtils.addActivity(
            goalCountNotFinished.second(),
            categories = listOf(goalCountNotFinished),
        )
        addYearlyRecords(testUtils, goalCountNotFinished.first())
        addYearlyRecords(testUtils, goalCountNotFinished.second())

        testUtils.addCategory(
            goalCountFinished,
            goals = listOf(getYearlyCountGoalCategory(3)),
        )
        testUtils.addActivity(
            goalCountFinished.first(),
            categories = listOf(goalCountFinished),
        )
        testUtils.addActivity(
            goalCountFinished.second(),
            categories = listOf(goalCountFinished),
        )
        testUtils.addRecord(goalCountFinished.first())
        testUtils.addRecord(goalCountFinished.second())
        addYearlyRecords(testUtils, goalCountFinished.first())

        testUtils.addCategory(
            otherGoals,
            goals = listOf(
                getDailyDurationGoalCategory(durationInSeconds),
                getWeeklyCountGoalCategory(1),
            ),
        )
        testUtils.addActivity(
            otherGoals.first(),
            categories = listOf(otherGoals),
        )
        testUtils.addActivity(
            otherGoals.second(),
            categories = listOf(otherGoals),
        )
        addYearlyRecords(testUtils, otherGoals.first())
        addYearlyRecords(testUtils, otherGoals.second())

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_year)
        NavUtils.openFilter()
        clickOnViewWithText(coreR.string.category_hint)
        pressBack()

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "1$hourString 0$minuteString", "$goal · 1$hourString 20$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "75%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "1$hourString 0$minuteString", "$goal · 20$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "6 Records", "$goal · 8 Records")
        checkStatisticsPercent(goalCountNotFinished, "75%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "5 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun overallCategoryGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinished"
        val goalTimeFinished = "goalTimeFinished"
        val goalCountNotFinished = "goalCountNotFinished"
        val goalCountFinished = "goalCountFinished"
        val otherGoals = "otherOverallGoals"

        // Add data
        testUtils.addCategory(
            goalTimeNotFinished,
            goals = listOf(getOverallDurationGoalCategory(8 * durationInSeconds)),
        )
        testUtils.addActivity(
            goalTimeNotFinished.first(),
            categories = listOf(goalTimeNotFinished),
        )
        testUtils.addActivity(
            goalTimeNotFinished.second(),
            categories = listOf(goalTimeNotFinished),
        )
        addOverallRecords(testUtils, goalTimeNotFinished.first())
        addOverallRecords(testUtils, goalTimeNotFinished.second())

        testUtils.addCategory(
            goalTimeFinished,
            goals = listOf(getOverallDurationGoalCategory(2 * durationInSeconds)),
        )
        testUtils.addActivity(
            goalTimeFinished.first(),
            categories = listOf(goalTimeFinished),
        )
        testUtils.addActivity(
            goalTimeFinished.second(),
            categories = listOf(goalTimeFinished),
        )
        addOverallRecords(testUtils, goalTimeFinished.first())
        addOverallRecords(testUtils, goalTimeFinished.second())

        testUtils.addCategory(
            goalCountNotFinished,
            goals = listOf(getOverallCountGoalCategory(8)),
        )
        testUtils.addActivity(
            goalCountNotFinished.first(),
            categories = listOf(goalCountNotFinished),
        )
        testUtils.addActivity(
            goalCountNotFinished.second(),
            categories = listOf(goalCountNotFinished),
        )
        addOverallRecords(testUtils, goalCountNotFinished.first())
        addOverallRecords(testUtils, goalCountNotFinished.second())

        testUtils.addCategory(
            goalCountFinished,
            goals = listOf(getOverallCountGoalCategory(3)),
        )
        testUtils.addActivity(
            goalCountFinished.first(),
            categories = listOf(goalCountFinished),
        )
        testUtils.addActivity(
            goalCountFinished.second(),
            categories = listOf(goalCountFinished),
        )
        testUtils.addRecord(goalCountFinished.first())
        testUtils.addRecord(goalCountFinished.second())
        addOverallRecords(testUtils, goalCountFinished.first())

        testUtils.addCategory(
            otherGoals,
            goals = listOf(
                getDailyDurationGoalCategory(durationInSeconds),
                getWeeklyCountGoalCategory(1),
            ),
        )
        testUtils.addActivity(
            otherGoals.first(),
            categories = listOf(otherGoals),
        )
        testUtils.addActivity(
            otherGoals.second(),
            categories = listOf(otherGoals),
        )
        addOverallRecords(testUtils, otherGoals.first())
        addOverallRecords(testUtils, otherGoals.second())

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)
        NavUtils.openFilter()
        clickOnViewWithText(coreR.string.category_hint)
        pressBack()

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "1$hourString 0$minuteString", "$goal · 1$hourString 20$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "75%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "1$hourString 0$minuteString", "$goal · 20$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "6 Records", "$goal · 8 Records")
        checkStatisticsPercent(goalCountNotFinished, "75%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "5 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun dailyTagGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinishedTag"
        val goalTimeFinished = "goalTimeFinishedTag"
        val goalCountNotFinished = "goalCountNotFinishedTag"
        val goalCountFinished = "goalCountFinishedTag"
        val otherGoals = "otherDailyTags"

        // Activities
        testUtils.addActivity(goalTimeNotFinished.first())
        testUtils.addActivity(goalTimeNotFinished.second())
        testUtils.addActivity(goalTimeFinished.first())
        testUtils.addActivity(goalTimeFinished.second())
        testUtils.addActivity(goalCountNotFinished.first())
        testUtils.addActivity(goalCountNotFinished.second())
        testUtils.addActivity(goalCountFinished.first())
        testUtils.addActivity(goalCountFinished.second())
        testUtils.addActivity(otherGoals.first())
        testUtils.addActivity(otherGoals.second())

        // Tags
        testUtils.addRecordTag(
            goalTimeNotFinished,
            typeName = goalTimeNotFinished.first(),
            goals = listOf(getDailyDurationGoalTag(8 * durationInSeconds)),
        )
        testUtils.addRecordTag(
            goalTimeFinished,
            typeName = goalTimeFinished.first(),
            goals = listOf(getDailyDurationGoalTag(2 * durationInSeconds)),
        )
        testUtils.addRecordTag(
            goalCountNotFinished,
            typeName = goalCountNotFinished.first(),
            goals = listOf(getDailyCountGoalTag(8)),
        )
        testUtils.addRecordTag(
            goalCountFinished,
            typeName = goalCountFinished.first(),
            goals = listOf(getDailyCountGoalTag(3)),
        )
        testUtils.addRecordTag(
            otherGoals,
            typeName = otherGoals.first(),
            goals = listOf(
                getWeeklyDurationGoalTag(durationInSeconds),
                getMonthlyCountGoalTag(1),
            ),
        )

        // Records
        addRecords(testUtils, goalTimeNotFinished.first(), tagNames = listOf(goalTimeNotFinished))
        addRecords(testUtils, goalTimeNotFinished.second(), tagNames = listOf(goalTimeNotFinished))
        addRecords(testUtils, goalTimeFinished.first(), tagNames = listOf(goalTimeFinished))
        addRecords(testUtils, goalTimeFinished.second(), tagNames = listOf(goalTimeFinished))

        addRecords(testUtils, goalCountNotFinished.first(), tagNames = listOf(goalCountNotFinished))
        addRecords(testUtils, goalCountNotFinished.second(), tagNames = listOf(goalCountNotFinished))

        testUtils.addRecord(goalCountFinished.first(), tagNames = listOf(goalCountFinished))
        testUtils.addRecord(goalCountFinished.second(), tagNames = listOf(goalCountFinished))
        addRecords(testUtils, goalCountFinished.first(), tagNames = listOf(goalCountFinished))

        addRecords(testUtils, otherGoals.first(), tagNames = listOf(otherGoals))
        addRecords(testUtils, otherGoals.second(), tagNames = listOf(otherGoals))

        NavUtils.openStatisticsScreen()
        NavUtils.openFilter()
        clickOnViewWithText(coreR.string.record_tag_hint_short)
        pressBack()

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "20$minuteString", "$goal · 1$hourString 20$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "25%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "20$minuteString", "$goal · 20$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "2 Records", "$goal · 8 Records")
        checkStatisticsPercent(goalCountNotFinished, "25%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "3 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun weeklyTagGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinishedTag"
        val goalTimeFinished = "goalTimeFinishedTag"
        val goalCountNotFinished = "goalCountNotFinishedTag"
        val goalCountFinished = "goalCountFinishedTag"
        val otherGoals = "otherWeeklyTags"

        // Activities
        testUtils.addActivity(goalTimeNotFinished.first())
        testUtils.addActivity(goalTimeNotFinished.second())
        testUtils.addActivity(goalTimeFinished.first())
        testUtils.addActivity(goalTimeFinished.second())
        testUtils.addActivity(goalCountNotFinished.first())
        testUtils.addActivity(goalCountNotFinished.second())
        testUtils.addActivity(goalCountFinished.first())
        testUtils.addActivity(goalCountFinished.second())
        testUtils.addActivity(otherGoals.first())
        testUtils.addActivity(otherGoals.second())

        // Tags
        testUtils.addRecordTag(
            tagName = goalTimeNotFinished,
            typeName = goalTimeNotFinished.first(),
            goals = listOf(getWeeklyDurationGoalTag(8 * durationInSeconds)),
        )
        testUtils.addRecordTag(
            tagName = goalTimeFinished,
            typeName = goalTimeFinished.first(),
            goals = listOf(getWeeklyDurationGoalTag(2 * durationInSeconds)),
        )
        testUtils.addRecordTag(
            tagName = goalCountNotFinished,
            typeName = goalCountNotFinished.first(),
            goals = listOf(getWeeklyCountGoalTag(8)),
        )
        testUtils.addRecordTag(
            tagName = goalCountFinished,
            typeName = goalCountFinished.first(),
            goals = listOf(getWeeklyCountGoalTag(3)),
        )
        testUtils.addRecordTag(
            tagName = otherGoals,
            typeName = otherGoals.first(),
            goals = listOf(
                getDailyDurationGoalTag(durationInSeconds),
                getMonthlyCountGoalTag(1),
            ),
        )

        // Records
        addRecords(testUtils, goalTimeNotFinished.first(), tagNames = listOf(goalTimeNotFinished))
        addRecords(testUtils, goalTimeNotFinished.second(), tagNames = listOf(goalTimeNotFinished))
        addRecords(testUtils, goalTimeFinished.first(), tagNames = listOf(goalTimeFinished))
        addRecords(testUtils, goalTimeFinished.second(), tagNames = listOf(goalTimeFinished))

        addRecords(testUtils, goalCountNotFinished.first(), tagNames = listOf(goalCountNotFinished))
        addRecords(testUtils, goalCountNotFinished.second(), tagNames = listOf(goalCountNotFinished))

        testUtils.addRecord(goalCountFinished.first(), tagNames = listOf(goalCountFinished))
        testUtils.addRecord(goalCountFinished.second(), tagNames = listOf(goalCountFinished))
        addRecords(testUtils, goalCountFinished.first(), tagNames = listOf(goalCountFinished))

        addRecords(testUtils, otherGoals.first(), tagNames = listOf(otherGoals))
        addRecords(testUtils, otherGoals.second(), tagNames = listOf(otherGoals))

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_week)
        NavUtils.openFilter()
        clickOnViewWithText(coreR.string.record_tag_hint_short)
        pressBack()

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "40$minuteString", "$goal · 1$hourString 20$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "50%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "40$minuteString", "$goal · 20$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "4 Records", "$goal · 8 Records")
        checkStatisticsPercent(goalCountNotFinished, "50%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "4 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun monthlyTagGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinishedTag"
        val goalTimeFinished = "goalTimeFinishedTag"
        val goalCountNotFinished = "goalCountNotFinishedTag"
        val goalCountFinished = "goalCountFinishedTag"
        val otherGoals = "otherMonthlyTags"

        // Activities
        testUtils.addActivity(goalTimeNotFinished.first())
        testUtils.addActivity(goalTimeNotFinished.second())
        testUtils.addActivity(goalTimeFinished.first())
        testUtils.addActivity(goalTimeFinished.second())
        testUtils.addActivity(goalCountNotFinished.first())
        testUtils.addActivity(goalCountNotFinished.second())
        testUtils.addActivity(goalCountFinished.first())
        testUtils.addActivity(goalCountFinished.second())
        testUtils.addActivity(otherGoals.first())
        testUtils.addActivity(otherGoals.second())

        // Tags
        testUtils.addRecordTag(
            goalTimeNotFinished,
            typeName = goalTimeNotFinished.first(),
            goals = listOf(getMonthlyDurationGoalTag(8 * durationInSeconds)),
        )
        testUtils.addRecordTag(
            goalTimeFinished,
            typeName = goalTimeFinished.first(),
            goals = listOf(getMonthlyDurationGoalTag(2 * durationInSeconds)),
        )
        testUtils.addRecordTag(
            goalCountNotFinished,
            typeName = goalCountNotFinished.first(),
            goals = listOf(getMonthlyCountGoalTag(8)),
        )
        testUtils.addRecordTag(
            goalCountFinished,
            typeName = goalCountFinished.first(),
            goals = listOf(getMonthlyCountGoalTag(3)),
        )
        testUtils.addRecordTag(
            otherGoals,
            typeName = otherGoals.first(),
            goals = listOf(
                getDailyDurationGoalTag(durationInSeconds),
                getWeeklyCountGoalTag(1),
            ),
        )

        // Records
        addRecords(testUtils, goalTimeNotFinished.first(), tagNames = listOf(goalTimeNotFinished))
        addRecords(testUtils, goalTimeNotFinished.second(), tagNames = listOf(goalTimeNotFinished))
        addRecords(testUtils, goalTimeFinished.first(), tagNames = listOf(goalTimeFinished))
        addRecords(testUtils, goalTimeFinished.second(), tagNames = listOf(goalTimeFinished))

        addRecords(testUtils, goalCountNotFinished.first(), tagNames = listOf(goalCountNotFinished))
        addRecords(testUtils, goalCountNotFinished.second(), tagNames = listOf(goalCountNotFinished))

        testUtils.addRecord(goalCountFinished.first(), tagNames = listOf(goalCountFinished))
        testUtils.addRecord(goalCountFinished.second(), tagNames = listOf(goalCountFinished))
        addRecords(testUtils, goalCountFinished.first(), tagNames = listOf(goalCountFinished))

        addRecords(testUtils, otherGoals.first(), tagNames = listOf(otherGoals))
        addRecords(testUtils, otherGoals.second(), tagNames = listOf(otherGoals))

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_month)
        NavUtils.openFilter()
        clickOnViewWithText(coreR.string.record_tag_hint_short)
        pressBack()

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "1$hourString 0$minuteString", "$goal · 1$hourString 20$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "75%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "1$hourString 0$minuteString", "$goal · 20$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "6 Records", "$goal · 8 Records")
        checkStatisticsPercent(goalCountNotFinished, "75%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "5 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun yearlyTagGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinishedTag"
        val goalTimeFinished = "goalTimeFinishedTag"
        val goalCountNotFinished = "goalCountNotFinishedTag"
        val goalCountFinished = "goalCountFinishedTag"
        val otherGoals = "otherYearlyTags"

        // Activities
        testUtils.addActivity(goalTimeNotFinished.first())
        testUtils.addActivity(goalTimeNotFinished.second())
        testUtils.addActivity(goalTimeFinished.first())
        testUtils.addActivity(goalTimeFinished.second())
        testUtils.addActivity(goalCountNotFinished.first())
        testUtils.addActivity(goalCountNotFinished.second())
        testUtils.addActivity(goalCountFinished.first())
        testUtils.addActivity(goalCountFinished.second())
        testUtils.addActivity(otherGoals.first())
        testUtils.addActivity(otherGoals.second())

        // Tags
        testUtils.addRecordTag(
            goalTimeNotFinished,
            typeName = goalTimeNotFinished.first(),
            goals = listOf(getYearlyDurationGoalTag(8 * durationInSeconds)),
        )
        testUtils.addRecordTag(
            goalTimeFinished,
            typeName = goalTimeFinished.first(),
            goals = listOf(getYearlyDurationGoalTag(2 * durationInSeconds)),
        )
        testUtils.addRecordTag(
            goalCountNotFinished,
            typeName = goalCountNotFinished.first(),
            goals = listOf(getYearlyCountGoalTag(8)),
        )
        testUtils.addRecordTag(
            goalCountFinished,
            typeName = goalCountFinished.first(),
            goals = listOf(getYearlyCountGoalTag(3)),
        )
        testUtils.addRecordTag(
            otherGoals,
            typeName = otherGoals.first(),
            goals = listOf(
                getDailyDurationGoalTag(durationInSeconds),
                getWeeklyCountGoalTag(1),
            ),
        )

        // Records
        addYearlyRecords(testUtils, goalTimeNotFinished.first(), tagNames = listOf(goalTimeNotFinished))
        addYearlyRecords(testUtils, goalTimeNotFinished.second(), tagNames = listOf(goalTimeNotFinished))
        addYearlyRecords(testUtils, goalTimeFinished.first(), tagNames = listOf(goalTimeFinished))
        addYearlyRecords(testUtils, goalTimeFinished.second(), tagNames = listOf(goalTimeFinished))

        addYearlyRecords(testUtils, goalCountNotFinished.first(), tagNames = listOf(goalCountNotFinished))
        addYearlyRecords(testUtils, goalCountNotFinished.second(), tagNames = listOf(goalCountNotFinished))

        testUtils.addRecord(goalCountFinished.first(), tagNames = listOf(goalCountFinished))
        testUtils.addRecord(goalCountFinished.second(), tagNames = listOf(goalCountFinished))
        addYearlyRecords(testUtils, goalCountFinished.first(), tagNames = listOf(goalCountFinished))

        addYearlyRecords(testUtils, otherGoals.first(), tagNames = listOf(otherGoals))
        addYearlyRecords(testUtils, otherGoals.second(), tagNames = listOf(otherGoals))

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_year)
        NavUtils.openFilter()
        clickOnViewWithText(coreR.string.record_tag_hint_short)
        pressBack()

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "1$hourString 0$minuteString", "$goal · 1$hourString 20$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "75%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "1$hourString 0$minuteString", "$goal · 20$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "6 Records", "$goal · 8 Records")
        checkStatisticsPercent(goalCountNotFinished, "75%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "5 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun overallTagGoal() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalTimeNotFinished = "goalTimeNotFinishedTag"
        val goalTimeFinished = "goalTimeFinishedTag"
        val goalCountNotFinished = "goalCountNotFinishedTag"
        val goalCountFinished = "goalCountFinishedTag"
        val otherGoals = "otherOverallTags"

        // Activities
        testUtils.addActivity(goalTimeNotFinished.first())
        testUtils.addActivity(goalTimeNotFinished.second())
        testUtils.addActivity(goalTimeFinished.first())
        testUtils.addActivity(goalTimeFinished.second())
        testUtils.addActivity(goalCountNotFinished.first())
        testUtils.addActivity(goalCountNotFinished.second())
        testUtils.addActivity(goalCountFinished.first())
        testUtils.addActivity(goalCountFinished.second())
        testUtils.addActivity(otherGoals.first())
        testUtils.addActivity(otherGoals.second())

        // Tags
        testUtils.addRecordTag(
            goalTimeNotFinished,
            typeName = goalTimeNotFinished.first(),
            goals = listOf(getOverallDurationGoalTag(8 * durationInSeconds)),
        )
        testUtils.addRecordTag(
            goalTimeFinished,
            typeName = goalTimeFinished.first(),
            goals = listOf(getOverallDurationGoalTag(2 * durationInSeconds)),
        )
        testUtils.addRecordTag(
            goalCountNotFinished,
            typeName = goalCountNotFinished.first(),
            goals = listOf(getOverallCountGoalTag(8)),
        )
        testUtils.addRecordTag(
            goalCountFinished,
            typeName = goalCountFinished.first(),
            goals = listOf(getOverallCountGoalTag(3)),
        )
        testUtils.addRecordTag(
            otherGoals,
            typeName = otherGoals.first(),
            goals = listOf(
                getDailyDurationGoalTag(durationInSeconds),
                getWeeklyCountGoalTag(1),
            ),
        )

        // Records
        addOverallRecords(testUtils, goalTimeNotFinished.first(), tagNames = listOf(goalTimeNotFinished))
        addOverallRecords(testUtils, goalTimeNotFinished.second(), tagNames = listOf(goalTimeNotFinished))
        addOverallRecords(testUtils, goalTimeFinished.first(), tagNames = listOf(goalTimeFinished))
        addOverallRecords(testUtils, goalTimeFinished.second(), tagNames = listOf(goalTimeFinished))

        addOverallRecords(testUtils, goalCountNotFinished.first(), tagNames = listOf(goalCountNotFinished))
        addOverallRecords(testUtils, goalCountNotFinished.second(), tagNames = listOf(goalCountNotFinished))

        testUtils.addRecord(goalCountFinished.first(), tagNames = listOf(goalCountFinished))
        testUtils.addRecord(goalCountFinished.second(), tagNames = listOf(goalCountFinished))
        addOverallRecords(testUtils, goalCountFinished.first(), tagNames = listOf(goalCountFinished))

        addOverallRecords(testUtils, otherGoals.first(), tagNames = listOf(otherGoals))
        addOverallRecords(testUtils, otherGoals.second(), tagNames = listOf(otherGoals))

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)
        NavUtils.openFilter()
        clickOnViewWithText(coreR.string.record_tag_hint_short)
        pressBack()

        // Goal time not finished
        scrollTo(goalTimeNotFinished)
        checkStatisticsGoal(goalTimeNotFinished, "1$hourString 0$minuteString", "$goal · 1$hourString 20$minuteString")
        checkStatisticsPercent(goalTimeNotFinished, "75%")
        checkStatisticsMark(goalTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalTimeFinished)
        checkStatisticsGoal(goalTimeFinished, "1$hourString 0$minuteString", "$goal · 20$minuteString")
        checkStatisticsMark(goalTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalCountNotFinished)
        checkStatisticsGoal(goalCountNotFinished, "6 Records", "$goal · 8 Records")
        checkStatisticsPercent(goalCountNotFinished, "75%")
        checkStatisticsMark(goalCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalCountFinished)
        checkStatisticsGoal(goalCountFinished, "5 Records", "$goal · 3 Records")
        checkStatisticsMark(goalCountFinished, isVisible = true)

        // Other goals
        scrollBottom()
        checkNoStatisticsGoal(otherGoals)
    }

    @Test
    fun goalNavigation() {
        val typeName = "typeName"

        // Add data
        testUtils.addActivity(
            name = typeName,
            goals = listOf(getDailyDurationGoal(durationInSeconds)),
        )
        testUtils.addRecord(typeName)

        // Check
        NavUtils.openStatisticsScreen()
        scrollTo(typeName)
        clickOnView(
            allOf(
                withId(baseR.id.viewStatisticsGoalItem),
                hasDescendant(withText(typeName)),
                isCompletelyDisplayed(),
            ),
        )
        checkViewIsDisplayed(
            allOf(
                withId(featureStatisticsDetailR.id.viewStatisticsDetailItem),
                hasDescendant(withText(typeName)),
            ),
        )
    }

    private fun scrollTo(typeName: String) {
        tryAction {
            scrollRecyclerInPagerToView(
                statisticsR.id.rvStatisticsList,
                allOf(withId(baseR.id.viewStatisticsGoalItem), hasDescendant(withText(typeName))),
            )
        }
    }

    private fun scrollBottom() {
        onView(allOf(withId(statisticsR.id.rvStatisticsList), isCompletelyDisplayed())).perform(scrollToBottom())
    }

    private fun String.first(): String {
        return this + "1"
    }

    private fun String.second(): String {
        return this + "2"
    }
}
