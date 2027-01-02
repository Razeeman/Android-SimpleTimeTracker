package com.example.util.simpletimetracker

import android.content.Intent
import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.contrib.PickerActions.setDate
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isCompletelyDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.withClassName
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withSubstring
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.util.simpletimetracker.GoalsTestUtils.addOverallRecords
import com.example.util.simpletimetracker.GoalsTestUtils.addRecords
import com.example.util.simpletimetracker.GoalsTestUtils.addYearlyRecords
import com.example.util.simpletimetracker.GoalsTestUtils.checkNoStatisticsGoal
import com.example.util.simpletimetracker.GoalsTestUtils.checkStatisticsGoal
import com.example.util.simpletimetracker.GoalsTestUtils.checkStatisticsMark
import com.example.util.simpletimetracker.GoalsTestUtils.checkStatisticsPercent
import com.example.util.simpletimetracker.GoalsTestUtils.durationInSeconds
import com.example.util.simpletimetracker.GoalsTestUtils.getDailyCountGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getDailyDurationGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getMonthlyCountGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getMonthlyDurationGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getOverallCountGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getOverallDurationGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getSessionDurationGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getWeeklyCountGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getWeeklyDurationGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getYearlyCountGoal
import com.example.util.simpletimetracker.GoalsTestUtils.getYearlyDurationGoal
import com.example.util.simpletimetracker.core.utils.SHORTCUT_NAVIGATION_GOALS
import com.example.util.simpletimetracker.core.utils.SHORTCUT_NAVIGATION_KEY
import com.example.util.simpletimetracker.domain.daysOfWeek.model.DayOfWeek
import com.example.util.simpletimetracker.domain.recordType.extension.value
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.domain.statistics.model.RangeLength
import com.example.util.simpletimetracker.feature_dialogs.dateTime.CustomDatePicker
import com.example.util.simpletimetracker.ui.MainActivity
import com.example.util.simpletimetracker.utils.BaseUiTest
import com.example.util.simpletimetracker.utils.NavUtils
import com.example.util.simpletimetracker.utils.checkViewIsDisplayed
import com.example.util.simpletimetracker.utils.checkViewDoesNotExist
import com.example.util.simpletimetracker.utils.recyclerViewHolderCount
import com.example.util.simpletimetracker.utils.clickOnCurrentDate
import com.example.util.simpletimetracker.utils.clickOnCurrentSelectedDate
import com.example.util.simpletimetracker.utils.clickOnView
import com.example.util.simpletimetracker.utils.clickOnViewWithId
import com.example.util.simpletimetracker.utils.clickOnViewWithText
import com.example.util.simpletimetracker.utils.longClickOnView
import com.example.util.simpletimetracker.utils.longClickOnViewWithId
import com.example.util.simpletimetracker.utils.nestedScrollTo
import com.example.util.simpletimetracker.utils.scrollRecyclerToView
import com.example.util.simpletimetracker.utils.selectTabAtPosition
import com.example.util.simpletimetracker.utils.tryAction
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.CoreMatchers.equalTo
import org.hamcrest.Matcher
import org.junit.Test
import org.junit.runner.RunWith
import com.example.util.simpletimetracker.core.R as coreR
import com.example.util.simpletimetracker.feature_base_adapter.R as baseR
import com.example.util.simpletimetracker.feature_change_goals.R as changeGoalsR
import com.example.util.simpletimetracker.feature_change_goals.api.R as changeGoalsApiR
import com.example.util.simpletimetracker.feature_change_goals.api.ChangeRecordTypeGoalsViewData
import com.example.util.simpletimetracker.feature_change_record_type.R as changeRecordTypeR
import com.example.util.simpletimetracker.feature_dialogs.R as dialogsR
import com.example.util.simpletimetracker.feature_goals.R as goalsR
import com.example.util.simpletimetracker.feature_main.R as mainR
import com.example.util.simpletimetracker.feature_statistics_detail.R as featureStatisticsDetailR
import java.util.Calendar
import java.util.concurrent.TimeUnit

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class GoalsTabTest : BaseUiTest() {

    private lateinit var goalsScenario: ActivityScenario<MainActivity>

    override fun setUp() {
        super.setUp()
        runBlocking { prefsInteractor.setShowGoalsSeparately(true) }
        // Launch a new activity so ViewPager cannot restore fragments from the old tab list.
        activityScenarioRule.scenario.close()
        goalsScenario = ActivityScenario.launch(MainActivity::class.java)
    }

    override fun after() {
        if (::goalsScenario.isInitialized) goalsScenario.close()
        super.after()
    }

    @Test
    fun widgetShortcutOpensTodayOnColdAndWarmLaunch() {
        val name = "Today"

        // Add data
        testUtils.addActivity(name, goals = listOf(getDailyCountGoal(2)))
        val shortcut = Intent(
            InstrumentationRegistry.getInstrumentation().targetContext,
            MainActivity::class.java,
        ).putExtra(SHORTCUT_NAVIGATION_KEY, SHORTCUT_NAVIGATION_GOALS)
        goalsScenario.close()
        goalsScenario = ActivityScenario.launch(shortcut)

        // Check opened screen on cold start.
        val card = allOf(
            withId(baseR.id.viewStatisticsGoalItem),
            hasDescendant(withText(name)),
        )
        tryAction { checkViewIsDisplayed(card) }
        clickOnCurrentDate(-1)

        // Check opened screen on hot start.
        NavUtils.openRunningRecordsScreen()
        goalsScenario.onActivity { it.startActivity(shortcut) }
        tryAction { checkViewIsDisplayed(card) }
        val today = timeMapper.toDayDateTitle(
            daysFromToday = 0,
            startOfDayShift = runBlocking { prefsInteractor.getStartOfDayShift() },
        )
        val count = getString(R.string.goals_completed_count, 0, 1)
        val header = "$today · $count".uppercase()
        tryAction { checkViewIsDisplayed(allOf(withId(baseR.id.tvHintItemText), withText(header))) }
    }

    @Test
    fun goalsAdded() {
        val type = "type"

        val goals = listOf(
            listOf(getSessionDurationGoal(durationInSeconds)),
            listOf(getDailyDurationGoal(durationInSeconds)),
            listOf(getDailyCountGoal(10)),
            listOf(getWeeklyDurationGoal(durationInSeconds)),
            listOf(getWeeklyCountGoal(10)),
            listOf(getMonthlyDurationGoal(durationInSeconds)),
            listOf(getMonthlyCountGoal(10)),
            listOf(getYearlyDurationGoal(durationInSeconds)),
            listOf(getYearlyCountGoal(10)),
            listOf(getOverallDurationGoal(durationInSeconds)),
            listOf(getOverallCountGoal(10)),
            listOf(
                getSessionDurationGoal(durationInSeconds),
                getDailyCountGoal(10),
                getWeeklyDurationGoal(2 * durationInSeconds),
                getMonthlyCountGoal(20),
                getYearlyDurationGoal(3 * durationInSeconds),
                getOverallDurationGoal(4 * durationInSeconds),
                getOverallCountGoal(30),
            ),
        )

        fun checkGoal(goal: RecordTypeGoal) {
            val value = when (goal.type) {
                is RecordTypeGoal.Type.Duration -> timeMapper.formatDuration(goal.value)
                is RecordTypeGoal.Type.Count -> goal.value.toString()
            }
            val card = GoalsTestUtils.goalCard(goal.range, goal.type)

            tryAction { scrollRecyclerToView(changeGoalsApiR.id.rvChangeRecordTypeGoals, card) }
            checkViewIsDisplayed(
                allOf(
                    card,
                    hasDescendant(
                        allOf(
                            withId(changeGoalsR.id.tvChangeRecordTypeGoalSummary),
                            withSubstring(value),
                        ),
                    ),
                ),
            )
        }

        testUtils.addActivity(type)
        Thread.sleep(1000)

        // Check
        goals.forEach { goalsToAdd ->
            // Add goals
            tryAction { longClickOnView(withText(type)) }
            onView(withId(changeRecordTypeR.id.fieldChangeRecordTypeGoalTime)).perform(nestedScrollTo())
            clickOnViewWithId(changeRecordTypeR.id.fieldChangeRecordTypeGoalTime)
            goalsToAdd.forEach { goal ->
                NavUtils.addGoalToActivity(goal)
                checkGoal(goal)
            }
            clickOnViewWithText(coreR.string.change_record_type_save)

            // Check goals saved
            longClickOnView(withText(type))
            onView(withId(changeRecordTypeR.id.fieldChangeRecordTypeGoalTime)).perform(nestedScrollTo())
            clickOnViewWithId(changeRecordTypeR.id.fieldChangeRecordTypeGoalTime)
            goalsToAdd.forEach { goal ->
                checkGoal(goal)
                NavUtils.deleteGoalOnActivity(goal)
            }
            clickOnViewWithText(coreR.string.change_record_type_save)
        }
    }

    @Test
    fun noGoals() {
        val noGoals = "noGoals"

        // Add data
        testUtils.addActivity(noGoals)
        NavUtils.openGoalsScreen()

        // No goals
        checkViewIsDisplayed(allOf(withSubstring(getString(R.string.no_goals_exist)), isCompletelyDisplayed()))
    }

    @Test
    fun noGoalsInStatistics() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val someGoals = "someGoals"

        // Add data
        testUtils.addActivity(
            someGoals,
            goals = listOf(
                getDailyDurationGoal(durationInSeconds),
            ),
        )

        // Goals on separate tab
        NavUtils.openGoalsScreen()
        tryAction { checkStatisticsGoal(someGoals, "0$minuteString", "$goal · 10$minuteString") }

        // No goals in statistics
        onView(withId(mainR.id.mainTabs)).perform(selectTabAtPosition(3))
        Thread.sleep(1000)
        checkNoStatisticsGoal(someGoals)
    }

    @Test
    fun allGoals() {
        val goal = getString(coreR.string.change_record_type_goal_time_hint)

        val goalDailyTimeNotFinished = "goalDailyTimeNotFinished"
        val goalDailyTimeFinished = "goalDailyTimeFinished"
        val goalDailyCountNotFinished = "goalDailyCountNotFinished"
        val goalDailyCountFinished = "goalDailyCountFinished"
        val goalWeeklyTimeNotFinished = "goalWeeklyTimeNotFinished"
        val goalWeeklyTimeFinished = "goalWeeklyTimeFinished"
        val goalWeeklyCountNotFinished = "goalWeeklyCountNotFinished"
        val goalWeeklyCountFinished = "goalWeeklyCountFinished"
        val goalMonthlyTimeNotFinished = "goalMonthlyTimeNotFinished"
        val goalMonthlyTimeFinished = "goalMonthlyTimeFinished"
        val goalMonthlyCountNotFinished = "goalMonthlyCountNotFinished"
        val goalMonthlyCountFinished = "goalMonthlyCountFinished"
        val goalYearlyTimeNotFinished = "goalYearlyTimeNotFinished"
        val goalYearlyTimeFinished = "goalYearlyTimeFinished"
        val goalYearlyCountNotFinished = "goalYearlyCountNotFinished"
        val goalYearlyCountFinished = "goalYearlyCountFinished"
        val goalOverallTimeNotFinished = "goalOverallTimeNotFinished"
        val goalOverallTimeFinished = "goalOverallTimeFinished"
        val goalOverallCountNotFinished = "goalOverallCountNotFinished"
        val goalOverallCountFinished = "goalOverallCountFinished"

        // Add data
        // Daily
        testUtils.addActivity(
            goalDailyTimeNotFinished,
            goals = listOf(getDailyDurationGoal(4 * durationInSeconds)),
        )
        addRecords(testUtils, goalDailyTimeNotFinished)

        testUtils.addActivity(
            goalDailyTimeFinished,
            goals = listOf(getDailyDurationGoal(durationInSeconds)),
        )
        addRecords(testUtils, goalDailyTimeFinished)

        testUtils.addActivity(
            goalDailyCountNotFinished,
            goals = listOf(getDailyCountGoal(4)),
        )
        addRecords(testUtils, goalDailyCountNotFinished)

        testUtils.addActivity(
            goalDailyCountFinished,
            goals = listOf(getDailyCountGoal(3)),
        )
        testUtils.addRecord(goalDailyCountFinished)
        testUtils.addRecord(goalDailyCountFinished)
        addRecords(testUtils, goalDailyCountFinished)

        // Weekly
        testUtils.addActivity(
            goalWeeklyTimeNotFinished,
            goals = listOf(getWeeklyDurationGoal(4 * durationInSeconds)),
        )
        addRecords(testUtils, goalWeeklyTimeNotFinished)

        testUtils.addActivity(
            goalWeeklyTimeFinished,
            goals = listOf(getWeeklyDurationGoal(durationInSeconds)),
        )
        addRecords(testUtils, goalWeeklyTimeFinished)

        testUtils.addActivity(
            goalWeeklyCountNotFinished,
            goals = listOf(getWeeklyCountGoal(4)),
        )
        addRecords(testUtils, goalWeeklyCountNotFinished)

        testUtils.addActivity(
            goalWeeklyCountFinished,
            goals = listOf(getWeeklyCountGoal(3)),
        )
        testUtils.addRecord(goalWeeklyCountFinished)
        testUtils.addRecord(goalWeeklyCountFinished)
        addRecords(testUtils, goalWeeklyCountFinished)

        // Monthly
        testUtils.addActivity(
            goalMonthlyTimeNotFinished,
            goals = listOf(getMonthlyDurationGoal(4 * durationInSeconds)),
        )
        addRecords(testUtils, goalMonthlyTimeNotFinished)

        testUtils.addActivity(
            goalMonthlyTimeFinished,
            goals = listOf(getMonthlyDurationGoal(durationInSeconds)),
        )
        addRecords(testUtils, goalMonthlyTimeFinished)

        testUtils.addActivity(
            goalMonthlyCountNotFinished,
            goals = listOf(getMonthlyCountGoal(4)),
        )
        addRecords(testUtils, goalMonthlyCountNotFinished)

        testUtils.addActivity(
            goalMonthlyCountFinished,
            goals = listOf(getMonthlyCountGoal(3)),
        )
        testUtils.addRecord(goalMonthlyCountFinished)
        testUtils.addRecord(goalMonthlyCountFinished)
        addRecords(testUtils, goalMonthlyCountFinished)

        // Yearly
        testUtils.addActivity(
            goalYearlyTimeNotFinished,
            goals = listOf(getYearlyDurationGoal(4 * durationInSeconds)),
        )
        addYearlyRecords(testUtils, goalYearlyTimeNotFinished)

        testUtils.addActivity(
            goalYearlyTimeFinished,
            goals = listOf(getYearlyDurationGoal(durationInSeconds)),
        )
        addYearlyRecords(testUtils, goalYearlyTimeFinished)

        testUtils.addActivity(
            goalYearlyCountNotFinished,
            goals = listOf(getYearlyCountGoal(4)),
        )
        addYearlyRecords(testUtils, goalYearlyCountNotFinished)

        testUtils.addActivity(
            goalYearlyCountFinished,
            goals = listOf(getYearlyCountGoal(3)),
        )
        testUtils.addRecord(goalYearlyCountFinished)
        testUtils.addRecord(goalYearlyCountFinished)
        addYearlyRecords(testUtils, goalYearlyCountFinished)

        // Overall
        testUtils.addActivity(
            goalOverallTimeNotFinished,
            goals = listOf(getOverallDurationGoal(4 * durationInSeconds)),
        )
        addOverallRecords(testUtils, goalOverallTimeNotFinished)

        testUtils.addActivity(
            goalOverallTimeFinished,
            goals = listOf(getOverallDurationGoal(3 * durationInSeconds)),
        )
        addOverallRecords(testUtils, goalOverallTimeFinished)

        testUtils.addActivity(
            goalOverallCountNotFinished,
            goals = listOf(getOverallCountGoal(4)),
        )
        addOverallRecords(testUtils, goalOverallCountNotFinished)

        testUtils.addActivity(
            goalOverallCountFinished,
            goals = listOf(getOverallCountGoal(3)),
        )
        testUtils.addRecord(goalOverallCountFinished)
        testUtils.addRecord(goalOverallCountFinished)
        addOverallRecords(testUtils, goalOverallCountFinished)

        // Open tab
        NavUtils.openGoalsScreen()

        // Daily
        // Goal time not finished
        scrollTo(goalDailyTimeNotFinished)
        checkStatisticsGoal(goalDailyTimeNotFinished, "10$minuteString", "$goal · 40$minuteString")
        checkStatisticsPercent(goalDailyTimeNotFinished, "25%")
        checkStatisticsMark(goalDailyTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalDailyTimeFinished)
        checkStatisticsGoal(goalDailyTimeFinished, "10$minuteString", "$goal · 10$minuteString")
        checkStatisticsMark(goalDailyTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalDailyCountNotFinished)
        checkStatisticsGoal(goalDailyCountNotFinished, "1 Record", "$goal · 4 Records")
        checkStatisticsPercent(goalDailyCountNotFinished, "25%")
        checkStatisticsMark(goalDailyCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalDailyCountFinished)
        checkStatisticsGoal(goalDailyCountFinished, "3 Records", "$goal · 3 Records")
        checkStatisticsMark(goalDailyCountFinished, isVisible = true)

        // Weekly
        // Goal time not finished
        scrollTo(goalWeeklyTimeNotFinished)
        checkStatisticsGoal(goalWeeklyTimeNotFinished, "20$minuteString", "$goal · 40$minuteString")
        checkStatisticsPercent(goalWeeklyTimeNotFinished, "50%")
        checkStatisticsMark(goalWeeklyTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalWeeklyTimeFinished)
        checkStatisticsGoal(goalWeeklyTimeFinished, "20$minuteString", "$goal · 10$minuteString")
        checkStatisticsMark(goalWeeklyTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalWeeklyCountNotFinished)
        checkStatisticsGoal(goalWeeklyCountNotFinished, "2 Records", "$goal · 4 Records")
        checkStatisticsPercent(goalWeeklyCountNotFinished, "50%")
        checkStatisticsMark(goalWeeklyCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalWeeklyCountFinished)
        checkStatisticsGoal(goalWeeklyCountFinished, "4 Records", "$goal · 3 Records")
        checkStatisticsMark(goalWeeklyCountFinished, isVisible = true)

        // Monthly
        // Goal time not finished
        scrollTo(goalMonthlyTimeNotFinished)
        checkStatisticsGoal(goalMonthlyTimeNotFinished, "30$minuteString", "$goal · 40$minuteString")
        checkStatisticsPercent(goalMonthlyTimeNotFinished, "75%")
        checkStatisticsMark(goalMonthlyTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalMonthlyTimeFinished)
        checkStatisticsGoal(goalMonthlyTimeFinished, "30$minuteString", "$goal · 10$minuteString")
        checkStatisticsMark(goalMonthlyTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalMonthlyCountNotFinished)
        checkStatisticsGoal(goalMonthlyCountNotFinished, "3 Records", "$goal · 4 Records")
        checkStatisticsPercent(goalMonthlyCountNotFinished, "75%")
        checkStatisticsMark(goalMonthlyCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalMonthlyCountFinished)
        checkStatisticsGoal(goalMonthlyCountFinished, "5 Records", "$goal · 3 Records")
        checkStatisticsMark(goalMonthlyCountFinished, isVisible = true)

        // Yearly
        // Goal time not finished
        scrollTo(goalYearlyTimeNotFinished)
        checkStatisticsGoal(goalYearlyTimeNotFinished, "30$minuteString", "$goal · 40$minuteString")
        checkStatisticsPercent(goalYearlyTimeNotFinished, "75%")
        checkStatisticsMark(goalYearlyTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalYearlyTimeFinished)
        checkStatisticsGoal(goalYearlyTimeFinished, "30$minuteString", "$goal · 10$minuteString")
        checkStatisticsMark(goalYearlyTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalYearlyCountNotFinished)
        checkStatisticsGoal(goalYearlyCountNotFinished, "3 Records", "$goal · 4 Records")
        checkStatisticsPercent(goalYearlyCountNotFinished, "75%")
        checkStatisticsMark(goalYearlyCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalYearlyCountFinished)
        checkStatisticsGoal(goalYearlyCountFinished, "5 Records", "$goal · 3 Records")
        checkStatisticsMark(goalYearlyCountFinished, isVisible = true)

        // Overall
        // Goal time not finished
        scrollTo(goalOverallTimeNotFinished)
        checkStatisticsGoal(goalOverallTimeNotFinished, "30$minuteString", "$goal · 40$minuteString")
        checkStatisticsPercent(goalOverallTimeNotFinished, "75%")
        checkStatisticsMark(goalOverallTimeNotFinished, isVisible = false)

        // Goal time finished
        scrollTo(goalOverallTimeFinished)
        checkStatisticsGoal(goalOverallTimeFinished, "30$minuteString", "$goal · 30$minuteString")
        checkStatisticsMark(goalOverallTimeFinished, isVisible = true)

        // Goal count not finished
        scrollTo(goalOverallCountNotFinished)
        checkStatisticsGoal(goalOverallCountNotFinished, "3 Records", "$goal · 4 Records")
        checkStatisticsPercent(goalOverallCountNotFinished, "75%")
        checkStatisticsMark(goalOverallCountNotFinished, isVisible = false)

        // Goal count finished
        scrollTo(goalOverallCountFinished)
        checkStatisticsGoal(goalOverallCountFinished, "5 Records", "$goal · 3 Records")
        checkStatisticsMark(goalOverallCountFinished, isVisible = true)
    }

    @Test
    fun dateSelection() {
        val typeName = "typeName"

        // Add data
        testUtils.addActivity(
            name = typeName,
            goals = listOf(
                getDailyDurationGoal(durationInSeconds),
                getMonthlyDurationGoal(2 * durationInSeconds),
                getYearlyDurationGoal(3 * durationInSeconds),
                getOverallDurationGoal(4 * durationInSeconds),
            ),
        )

        val goalHint = getString(coreR.string.change_record_type_goal_time_hint)
        val dailyGoalValue = "$goalHint · 10$minuteString"
        val monthlyGoalValue = "$goalHint · 20$minuteString"
        val yearlyGoalValue = "$goalHint · 30$minuteString"
        val overallGoalValue = "$goalHint · 40$minuteString"

        val startOfDayShift = runBlocking { prefsInteractor.getStartOfDayShift() }
        val firstDayOfWeek = runBlocking { prefsInteractor.getFirstDayOfWeek() }

        fun getRangeTitleForDay(dayShift: Int, goalRange: RecordTypeGoal.Range): String {
            val range = when (goalRange) {
                is RecordTypeGoal.Range.Daily -> RangeLength.Day
                is RecordTypeGoal.Range.Monthly -> RangeLength.Month
                is RecordTypeGoal.Range.Yearly -> RangeLength.Year
                else -> error("Unexpected goal range: $goalRange")
            }
            val rangeShift = if (range == RangeLength.Day) {
                dayShift
            } else {
                timeMapper.toTimestampShift(
                    toTime = timeMapper.toDayDateTimestamp(dayShift, startOfDayShift),
                    range = range,
                    firstDayOfWeek = firstDayOfWeek,
                ).toInt()
            }
            return getRangeTitle(rangeShift, goalRange, startOfDayShift, firstDayOfWeek)
        }

        fun checkRange(title: String, current: String, goal: String) {
            val titleMatcher = allOf(withId(baseR.id.tvHintItemText), withText(title))
            tryAction { scrollRecyclerToView(goalsR.id.rvGoalsList, titleMatcher) }
            checkViewIsDisplayed(titleMatcher)
            scrollTo(typeName, hasDescendant(withSubstring(goal)))
            checkStatisticsGoal(typeName, current, goal)
        }

        val firstDayCalendar = Calendar.getInstance().apply {
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val firstDay = firstDayCalendar.timeInMillis
        val prevDay = Calendar.getInstance().apply {
            timeInMillis = firstDay
            add(Calendar.DATE, -1)
        }.timeInMillis

        val shiftToFirstDay = timeMapper.toTimestampShift(
            toTime = firstDay,
            range = RangeLength.Day,
            firstDayOfWeek = firstDayOfWeek,
        ).toInt()

        val todayTitle = getRangeTitleForDay(shiftToFirstDay, RecordTypeGoal.Range.Daily)
        val prevTitle = getRangeTitleForDay(shiftToFirstDay - 1, RecordTypeGoal.Range.Daily)
        val todayMonthTitle = getRangeTitleForDay(shiftToFirstDay, RecordTypeGoal.Range.Monthly)
        val prevMonthTitle = getRangeTitleForDay(shiftToFirstDay - 1, RecordTypeGoal.Range.Monthly)
        val todayYearTitle = getRangeTitleForDay(shiftToFirstDay, RecordTypeGoal.Range.Yearly)
        val prevYearTitle = getRangeTitleForDay(shiftToFirstDay - 1, RecordTypeGoal.Range.Yearly)

        testUtils.addRecord(
            typeName = typeName,
            timeStarted = firstDay,
            timeEnded = firstDay + TimeUnit.MINUTES.toMillis(1),
        )
        testUtils.addRecord(
            typeName = typeName,
            timeStarted = prevDay,
            timeEnded = prevDay + TimeUnit.MINUTES.toMillis(2),
        )

        // Open goals
        NavUtils.openGoalsScreen()
        clickOnCurrentSelectedDate()
        onView(withClassName(equalTo(CustomDatePicker::class.java.name))).perform(
            setDate(
                firstDayCalendar.get(Calendar.YEAR),
                firstDayCalendar.get(Calendar.MONTH) + 1,
                firstDayCalendar.get(Calendar.DAY_OF_MONTH),
            ),
        )
        clickOnViewWithId(R.id.btnDateTimeDialogPositive)

        // Check first day
        checkRange(todayTitle, "1$minuteString", dailyGoalValue)
        checkRange(todayMonthTitle, "1$minuteString", monthlyGoalValue)
        checkRange(todayYearTitle, "1$minuteString", yearlyGoalValue)
        checkRange(getString(R.string.range_overall), "3$minuteString", overallGoalValue)

        // Check prev day
        clickOnCurrentDate(shiftToFirstDay - 1)
        checkRange(prevTitle, "2$minuteString", dailyGoalValue)
        checkRange(prevMonthTitle, "2$minuteString", monthlyGoalValue)
        checkRange(prevYearTitle, "2$minuteString", yearlyGoalValue)
        checkRange(getString(R.string.range_overall), "3$minuteString", overallGoalValue)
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
        NavUtils.openGoalsScreen()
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

    @Test
    fun multipleDailyGoals() {
        val typeName = "multipleDailyGoals"
        val firstGoal = getDailyDurationGoal(durationInSeconds)
        val secondGoal = getDailyDurationGoal(2 * durationInSeconds)
        val editedDuration = TimeUnit.MINUTES.toSeconds(15)

        fun card(duration: Long): Matcher<View> {
            return GoalsTestUtils.goalCard(
                range = RecordTypeGoal.Range.Daily,
                type = RecordTypeGoal.Type.Duration(duration),
                value = timeMapper.formatDuration(duration),
            )
        }

        fun openGoals() {
            val activityCard = allOf(
                withId(baseR.id.viewRecordTypeItem),
                hasDescendant(withText(typeName)),
            )
            tryAction {
                scrollRecyclerToView(R.id.rvRunningRecordsList, activityCard)
                longClickOnView(allOf(isDescendantOfA(activityCard), withText(typeName), isCompletelyDisplayed()))
            }
            tryAction {
                checkViewIsDisplayed(
                    allOf(withId(changeRecordTypeR.id.etChangeRecordTypeName), withText(typeName)),
                )
            }
            onView(withId(changeRecordTypeR.id.fieldChangeRecordTypeGoalTime)).perform(nestedScrollTo())
            clickOnViewWithId(changeRecordTypeR.id.fieldChangeRecordTypeGoalTime)
        }

        fun checkGoals(vararg durations: Long) {
            tryAction {
                onView(withId(changeGoalsApiR.id.rvChangeRecordTypeGoals))
                    .check(recyclerViewHolderCount<ChangeRecordTypeGoalsViewData.GoalViewData>(durations.size))
            }
            durations.forEach { duration ->
                tryAction { scrollRecyclerToView(changeGoalsApiR.id.rvChangeRecordTypeGoals, card(duration)) }
                checkViewIsDisplayed(card(duration))
            }
        }

        testUtils.addActivity(typeName)
        openGoals()
        NavUtils.addGoalToActivity(firstGoal)
        NavUtils.addGoalToActivity(secondGoal)
        clickOnViewWithText(coreR.string.change_record_type_save)

        // Both goals survive saving and reopening, despite sharing a range and type.
        openGoals()
        checkGoals(firstGoal.value, secondGoal.value)
        GoalsTestUtils.editGoal(firstGoal.range, firstGoal.type, timeMapper.formatDuration(firstGoal.value))
        val durationField = GoalsTestUtils.visibleGoalField(changeGoalsR.id.fieldChangeRecordTypeGoalDuration)
        clickOnView(durationField)
        longClickOnViewWithId(dialogsR.id.btnNumberKeyboardDelete)
        clickOnViewWithText(coreR.string.duration_dialog_save)
        GoalsTestUtils.saveGoal()
        checkViewIsDisplayed(
            allOf(
                withText(coreR.string.change_record_type_goal_invalid_target),
                withId(com.google.android.material.R.id.snackbar_text),
            ),
        ).perform(click())

        clickOnView(durationField)
        listOf(
            dialogsR.id.tvNumberKeyboard0,
            dialogsR.id.tvNumberKeyboard0,
            dialogsR.id.tvNumberKeyboard1,
            dialogsR.id.tvNumberKeyboard5,
            dialogsR.id.tvNumberKeyboard0,
            dialogsR.id.tvNumberKeyboard0,
        ).forEach(::clickOnViewWithId)
        clickOnViewWithText(coreR.string.duration_dialog_save)
        GoalsTestUtils.saveGoal()
        clickOnViewWithText(coreR.string.change_record_type_save)

        // Editing the first target leaves the second target intact.
        openGoals()
        checkGoals(editedDuration, secondGoal.value)
        checkViewDoesNotExist(card(firstGoal.value))
        GoalsTestUtils.editGoal(firstGoal.range, firstGoal.type, timeMapper.formatDuration(editedDuration))
        GoalsTestUtils.deleteGoal()
        clickOnViewWithText(coreR.string.change_record_type_save)

        // Deleting the edited goal preserves the other goal after reopening.
        openGoals()
        checkGoals(secondGoal.value)
        checkViewDoesNotExist(card(editedDuration))
    }

    @Test
    fun countGoalDraftSurvivesRotationAndRequiresParentSave() {
        val name = "Count goal activity"
        val goal = getDailyCountGoal(5)
        val countField = GoalsTestUtils.visibleGoalField(changeGoalsR.id.etChangeRecordTypeGoalCountValue)

        fun openGoals() {
            tryAction { longClickOnView(withText(name)) }
            onView(withId(changeRecordTypeR.id.fieldChangeRecordTypeGoalTime)).perform(nestedScrollTo())
            clickOnViewWithId(changeRecordTypeR.id.fieldChangeRecordTypeGoalTime)
        }

        testUtils.addActivity(name = name, goals = listOf(goal))
        openGoals()
        GoalsTestUtils.editGoal(goal.range, goal.type)
        onView(countField).perform(click(), replaceText("7"))

        closeSoftKeyboard()
        goalsScenario.recreate()
        tryAction { checkViewIsDisplayed(allOf(countField, withText("7"))) }
        GoalsTestUtils.dismissGoalEditor()

        GoalsTestUtils.editGoal(goal.range, goal.type)
        checkViewIsDisplayed(allOf(countField, withText("5")))
        onView(countField).perform(click(), replaceText("0"))
        GoalsTestUtils.saveGoal()
        checkViewIsDisplayed(
            allOf(
                withText(coreR.string.change_record_type_goal_invalid_target),
                withId(com.google.android.material.R.id.snackbar_text),
            ),
        ).perform(click())
        onView(countField).perform(click(), replaceText("9"))
        GoalsTestUtils.saveGoal()

        pressBack()
        pressBack()
        openGoals()
        GoalsTestUtils.editGoal(goal.range, goal.type)
        checkViewIsDisplayed(allOf(countField, withText("5")))
    }

    private fun scrollTo(
        typeName: String,
        additionalMatcher: Matcher<View>? = null,
    ) {
        val matchers = listOfNotNull(
            withId(baseR.id.viewStatisticsGoalItem),
            hasDescendant(withText(typeName)),
            additionalMatcher,
        )

        tryAction { scrollRecyclerToView(goalsR.id.rvGoalsList, allOf(matchers)) }
    }

    private fun getRangeTitle(
        shift: Int,
        goalRange: RecordTypeGoal.Range,
        startOfDayShift: Long,
        firstDayOfWeek: DayOfWeek,
    ): String {
        return when (goalRange) {
            is RecordTypeGoal.Range.Session -> ""
            is RecordTypeGoal.Range.Daily -> timeMapper.toDayDateTitle(shift, startOfDayShift)
            is RecordTypeGoal.Range.Weekly -> timeMapper.toWeekDateTitle(shift, startOfDayShift, firstDayOfWeek)
            is RecordTypeGoal.Range.Monthly -> timeMapper.toMonthDateTitle(shift, startOfDayShift)
            is RecordTypeGoal.Range.Yearly -> timeMapper.toYearDateTitle(shift, startOfDayShift)
            is RecordTypeGoal.Range.Overall -> getString(R.string.range_overall)
        }
    }
}
