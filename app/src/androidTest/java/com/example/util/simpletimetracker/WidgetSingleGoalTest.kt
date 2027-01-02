package com.example.util.simpletimetracker

import android.appwidget.AppWidgetManager
import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.util.simpletimetracker.core.extension.setToStartOfDay
import com.example.util.simpletimetracker.domain.daysOfWeek.model.DayOfWeek
import com.example.util.simpletimetracker.domain.recordType.interactor.RecordTypeGoalInteractor
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.feature_widget.goals.WidgetGoalsRemoteViewsFactory
import com.example.util.simpletimetracker.feature_widget.goals.WidgetSingleGoalRemoteViewsFactory
import com.example.util.simpletimetracker.feature_widget.goals.interactor.WidgetGoalViewDataInteractor
import com.example.util.simpletimetracker.feature_widget.goals.interactor.WidgetGoalsViewDataInteractor
import com.example.util.simpletimetracker.feature_widget.goals.viewData.WidgetGoalViewData
import com.example.util.simpletimetracker.utils.BaseUiTest
import com.example.util.simpletimetracker.utils.Widget
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar
import javax.inject.Inject
import com.example.util.simpletimetracker.feature_widget.R as widgetR

@Widget
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class WidgetSingleGoalTest : BaseUiTest() {

    @Inject
    lateinit var widgetGoalViewDataInteractor: WidgetGoalViewDataInteractor

    @Inject
    lateinit var widgetGoalsViewDataInteractor: WidgetGoalsViewDataInteractor

    @Inject
    lateinit var recordTypeGoalInteractor: RecordTypeGoalInteractor

    @Inject
    lateinit var factory: WidgetSingleGoalRemoteViewsFactory

    @Inject
    lateinit var listFactory: WidgetGoalsRemoteViewsFactory

    private val weekdayGoal = RecordTypeGoal(
        idData = RecordTypeGoal.IdData.Type(0),
        range = RecordTypeGoal.Range.Daily,
        type = RecordTypeGoal.Type.Duration(7 * 3600),
        subtype = RecordTypeGoal.Subtype.Goal,
        daysOfWeek = DayOfWeek.entries.filter { it in DayOfWeek.MONDAY..DayOfWeek.FRIDAY }.toSet(),
    )

    @Test
    fun weekdaySelectionSurvivesShiftedMondayBoundary() = runBlocking {
        testUtils.addActivity("Work", goals = listOf(weekdayGoal))
        val now = System.currentTimeMillis()
        val monday = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            setToStartOfDay()
        }
        // Move the reporting boundary around the current instant without changing the device clock.
        val boundary = now - monday.timeInMillis
        prefsInteractor.setStartOfDayShift(boundary + 60_000)
        val option = widgetGoalViewDataInteractor.getSelectionViewData().single()
        val goalId = option.goalId
        val sunday = widgetGoalViewDataInteractor.getGoalData(setOf(goalId))
            .getValue(goalId)
        assertNull(sunday.progress)
        val views = factory.getViews(
            id = 1,
            options = Bundle(),
            item = sunday,
            elapsed = SystemClock.elapsedRealtime(),
            transparency = 50,
        )
        activityScenarioRule.scenario.onActivity { activity ->
            val context = activity.applicationContext
            val card = views.apply(context, FrameLayout(context))
            fun text(id: Int) = card.findViewById<TextView>(id).text.toString()
            assertEquals(
                "Work",
                text(widgetR.id.singleGoalName),
            )
            assertEquals(
                getString(R.string.widget_single_goal_not_scheduled),
                text(widgetR.id.singleGoalValue),
            )
            val daily = getString(R.string.reminders_schedule_daily)
            val goal = getString(R.string.change_record_type_goal_time_hint)
            assertEquals(
                "$daily · $goal · 7$hourString",
                text(widgetR.id.singleGoalTarget),
            )
        }
        prefsInteractor.setStartOfDayShift(boundary - 60_000)
        assertNotNull(
            widgetGoalViewDataInteractor.getGoalData(setOf(goalId))
                .getValue(goalId).progress,
        )
    }

    @Test
    fun bothWidgetsCountDownBeyondThePeriodEnd(): Unit = runBlocking {
        val monthly = weekdayGoal.copy(
            range = RecordTypeGoal.Range.Monthly,
            type = RecordTypeGoal.Type.Duration(35 * 24 * 3600),
        )
        testUtils.addActivity("Work", goals = listOf(monthly))
        val goalId = widgetGoalViewDataInteractor.getSelectionViewData().single().goalId
        val paused = widgetGoalViewDataInteractor.getGoalData(setOf(goalId))
            .getValue(goalId)
        assertNull(paused.progress?.estimate)
        testUtils.addRunningRecord("Work")
        val item = widgetGoalViewDataInteractor.getGoalData(setOf(goalId))
            .getValue(goalId)
        val list = widgetGoalsViewDataInteractor.getViewData()
        val elapsed = SystemClock.elapsedRealtime()
        activityScenarioRule.scenario.onActivity { activity ->
            val context = activity.applicationContext
            val options = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 140)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 88)
            }
            val single = factory.getViews(
                id = 1,
                options = options,
                item = item,
                elapsed = elapsed,
                transparency = 50,
            ).apply(context, FrameLayout(context))
            val cards = listFactory.getViews(
                id = 2,
                options = Bundle(),
                data = list,
                elapsed = elapsed,
                transparency = 50,
                savedPage = 0,
                shift = 0,
            ).views.apply(context, FrameLayout(context))
            val content = single.findViewById<View>(widgetR.id.singleGoalContent)
            assertTrue(content.paddingTop > 0)
            assertEquals(content.paddingTop, content.paddingBottom)
            val timer = single.findViewById<Chronometer>(widgetR.id.singleGoalTimer)
            val listTimer = cards.findViewById<Chronometer>(widgetR.id.goalCountdown)
            assertTrue(timer.isCountDown)
            assertTrue(listTimer.isCountDown)
            assertEquals(
                elapsed + requireNotNull(item.progress?.estimate).remainingMillis,
                timer.base,
            )
            assertEquals(
                elapsed + requireNotNull(list.items.single().estimate).remainingMillis,
                listTimer.base,
            )
        }
    }

    @Test
    fun singleWidgetShowsGoalAndLimitIconsLikeGoalsList(): Unit = runBlocking {
        val goal = weekdayGoal.copy(
            range = RecordTypeGoal.Range.Overall,
            type = RecordTypeGoal.Type.Count(1),
        )
        testUtils.addActivity("Work", goals = listOf(goal))
        testUtils.addActivity("Study", goals = listOf(goal.copy(subtype = RecordTypeGoal.Subtype.Limit)))
        val ids = widgetGoalViewDataInteractor.getSelectionViewData().associate { it.owner.name to it.goalId }
        val initial = widgetGoalViewDataInteractor.getGoalData(ids.values.toSet())
        testUtils.addRecord("Work")
        testUtils.addRecord("Study")
        val atLimit = widgetGoalViewDataInteractor.getGoalData(ids.values.toSet())
        testUtils.addRecord("Study")
        val exceeded = widgetGoalViewDataInteractor.getGoalData(ids.values.toSet())

        activityScenarioRule.scenario.onActivity { activity ->
            val context = activity.applicationContext
            fun icon(item: WidgetGoalViewData): ImageView {
                val views = factory.getViews(
                    id = 1,
                    options = Bundle(),
                    item = item,
                    elapsed = SystemClock.elapsedRealtime(),
                    transparency = 50,
                )
                return views.apply(context, FrameLayout(context)).findViewById(widgetR.id.singleGoalCheck)
            }
            val workId = ids.getValue("Work")
            val studyId = ids.getValue("Study")
            val reachedGoal = icon(atLimit.getValue(workId))
            val withinLimit = icon(atLimit.getValue(studyId))
            val exceededLimit = icon(exceeded.getValue(studyId))
            assertEquals(View.GONE, icon(initial.getValue(workId)).visibility)
            assertEquals(View.VISIBLE, reachedGoal.visibility)
            assertEquals(View.VISIBLE, withinLimit.visibility)
            assertEquals(View.VISIBLE, exceededLimit.visibility)
            val checkmark = (reachedGoal.drawable as BitmapDrawable).bitmap
            assertTrue(checkmark.sameAs((withinLimit.drawable as BitmapDrawable).bitmap))
            assertTrue(!checkmark.sameAs((exceededLimit.drawable as BitmapDrawable).bitmap))
        }
    }

    @Test
    fun listPaginationAndCompletionCountMatchSingleGoalProgress(): Unit = runBlocking {
        val daily = weekdayGoal.copy(daysOfWeek = DayOfWeek.entries.toSet())
        val count = daily.copy(type = RecordTypeGoal.Type.Count(1))
        testUtils.addActivity("Work", goals = listOf(daily, count))
        testUtils.addRunningRecord("Work")
        val data = widgetGoalsViewDataInteractor.getViewData()
        assertEquals(2, data.items.size)
        assertEquals(1, data.dailyProgress?.checked)
        assertEquals(2, data.dailyProgress?.total)
        val goalIds = widgetGoalViewDataInteractor.getSelectionViewData().map { it.goalId }.toSet()
        val singles = widgetGoalViewDataInteractor.getGoalData(goalIds)
        data.items.forEach { item ->
            val progress = singles.getValue(item.goal.id).progress
            assertEquals(
                item.card.goal.goalState,
                progress?.card?.goal?.goalState,
            )
            assertEquals(
                item.card.goal.goal,
                progress?.card?.goal?.goal,
            )
        }
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
        }
        activityScenarioRule.scenario.onActivity {
            fun page(shift: Int) = listFactory.getViews(
                id = 1,
                options = options,
                data = data,
                elapsed = SystemClock.elapsedRealtime(),
                transparency = 50,
                savedPage = 0,
                shift = shift,
            ).page
            assertEquals(0, page(0))
            assertEquals(1, page(1))
            assertEquals(0, page(2))
        }
    }

    @Test
    fun goalIdsDistinguishOwnersAndSchedulesAndIncludeFinishedGoals() = runBlocking {
        val weekend = weekdayGoal.copy(daysOfWeek = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))
        val count = weekdayGoal.copy(
            range = RecordTypeGoal.Range.Overall,
            type = RecordTypeGoal.Type.Count(1),
        )
        testUtils.addActivity(
            name = "Work",
            goals = listOf(
                weekdayGoal,
                weekend,
                count,
                weekdayGoal.copy(range = RecordTypeGoal.Range.Session),
            ),
        )
        testUtils.addCategory("Work", goals = listOf(count.copy(range = RecordTypeGoal.Range.Weekly)))
        testUtils.addRecordTag("Work", goals = listOf(count.copy(range = RecordTypeGoal.Range.Yearly)))
        testUtils.addRecord("Work")
        prefsInteractor.setHideFinishedGoals(true)
        val options = widgetGoalViewDataInteractor.getSelectionViewData()
        val goalsById = recordTypeGoalInteractor.getAll().associateBy { it.id }
        assertEquals(
            5,
            options.size,
        )
        assertEquals(
            2,
            options.filter {
                goalsById.getValue(it.goalId).range == RecordTypeGoal.Range.Daily
            }.distinctBy { it.schedule }.size,
        )
        val goalId = options.single { goalsById.getValue(it.goalId).range == RecordTypeGoal.Range.Overall }.goalId
        val items = widgetGoalViewDataInteractor.getGoalData(
            goalIds = options.map { it.goalId }.toSet() + Long.MAX_VALUE,
        )
        assertEquals(5, items.size)
        assertNull(items[Long.MAX_VALUE])
        assertEquals(
            getString(R.string.goal_card_reached),
            items.getValue(goalId).progress?.card?.goal?.remaining,
        )
        val categoryGoalId = options.single {
            goalsById.getValue(it.goalId).range == RecordTypeGoal.Range.Weekly
        }.goalId
        prefsInteractor.setSingleGoalWidget(1, goalId)
        prefsInteractor.setSingleGoalWidget(2, categoryGoalId)
        assertEquals(goalId, prefsInteractor.getSingleGoalWidget(1))
        assertEquals(categoryGoalId, prefsInteractor.getSingleGoalWidget(2))
        prefsInteractor.removeSingleGoalWidget(1)
        assertNull(prefsInteractor.getSingleGoalWidget(1))
        assertEquals(categoryGoalId, prefsInteractor.getSingleGoalWidget(2))
    }

    @Test
    fun widgetFollowsGoalWhenOwnerChanges() = runBlocking {
        val weeklyGoal = weekdayGoal.copy(range = RecordTypeGoal.Range.Weekly, daysOfWeek = emptySet())
        testUtils.addActivity("Work", goals = listOf(weeklyGoal))
        testUtils.addCategory("Study", goals = listOf(weeklyGoal))
        val options = widgetGoalViewDataInteractor.getSelectionViewData()
        val goalId = options.single { it.owner.name == "Work" }.goalId
        val studyGoalId = options.single { it.owner.name == "Study" }.goalId
        val category = requireNotNull(recordTypeGoalInteractor.get(studyGoalId)).idData
        prefsInteractor.setSingleGoalWidget(1, goalId)

        recordTypeGoalInteractor.add(weeklyGoal.copy(id = goalId, idData = category))

        val savedId = requireNotNull(prefsInteractor.getSingleGoalWidget(1))
        val item = widgetGoalViewDataInteractor.getGoalData(setOf(savedId)).getValue(savedId)
        assertEquals("Study", item.owner.name)
        assertEquals(category, item.progress?.goal?.idData)
    }
}
