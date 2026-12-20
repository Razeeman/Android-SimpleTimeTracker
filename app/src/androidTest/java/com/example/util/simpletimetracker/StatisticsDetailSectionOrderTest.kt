package com.example.util.simpletimetracker

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.matcher.ViewMatchers.isCompletelyDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.util.simpletimetracker.core.extension.setToStartOfDay
import com.example.util.simpletimetracker.domain.prefs.repo.PrefsRepo
import com.example.util.simpletimetracker.domain.statistics.model.ChartFilterType
import com.example.util.simpletimetracker.domain.statistics.model.StatisticsDetailSection
import com.example.util.simpletimetracker.feature_base_adapter.BaseRecyclerAdapter
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailHeaderViewData
import com.example.util.simpletimetracker.feature_statistics_detail.mapper.StatisticsDetailViewDataMapper
import com.example.util.simpletimetracker.ui.MainActivity
import com.example.util.simpletimetracker.utils.BaseUiTest
import com.example.util.simpletimetracker.utils.Direction
import com.example.util.simpletimetracker.utils.NavUtils
import com.example.util.simpletimetracker.utils.clickOnCurrentDate
import com.example.util.simpletimetracker.utils.clickOnView
import com.example.util.simpletimetracker.utils.clickOnViewWithText
import com.example.util.simpletimetracker.utils.drag
import com.example.util.simpletimetracker.utils.tryAction
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.hamcrest.CoreMatchers.allOf
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import com.example.util.simpletimetracker.core.R as coreR
import com.example.util.simpletimetracker.feature_statistics_detail.R as detailR

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class StatisticsDetailSectionOrderTest : BaseUiTest() {

    @Inject
    lateinit var prefsRepo: PrefsRepo

    @Inject
    lateinit var viewDataMapper: StatisticsDetailViewDataMapper

    private val defaultVisibleSections = listOf(
        StatisticsDetailSection.Overview,
        StatisticsDetailSection.Records,
        StatisticsDetailSection.Consistency,
        StatisticsDetailSection.TimePatterns,
        StatisticsDetailSection.TagValues,
        StatisticsDetailSection.Breakdown,
    )

    private val swappedOrder = StatisticsDetailSection.defaultOrder.toMutableList().apply {
        add(0, removeAt(1))
    }

    @Test
    fun draggedSectionOrderPersistsAcrossRotation() {
        openTagStatistics()
        checkDetailOrder(defaultVisibleSections)
        openReorderSheet()
        checkSheetOrder(StatisticsDetailSection.defaultOrder)

        dragSecondSectionToTop()
        checkSheetOrder(swappedOrder)
        checkDetailOrder(defaultVisibleSections)
        assertEquals("", prefsRepo.statisticsDetailSectionOrder)

        val savedOrder = "1,0,2,3,4,5,6,7"
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, Configuration.ORIENTATION_LANDSCAPE)
        checkSheetOrder(swappedOrder)
        tryAction { assertEquals(savedOrder, prefsRepo.statisticsDetailSectionOrder) }

        pressBack()
        checkDetailOrder(swappedOrder.filter { it in defaultVisibleSections })
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, Configuration.ORIENTATION_PORTRAIT)
        openReorderSheet()
        checkSheetOrder(swappedOrder)
        activityScenarioRule.scenario.close()
        ActivityScenario.launch(MainActivity::class.java).use {
            openTagDetail()
            openReorderSheet()
            checkSheetOrder(swappedOrder)
        }
        assertEquals(savedOrder, prefsRepo.statisticsDetailSectionOrder)
    }

    @Test
    fun defaultButtonRestoresSectionOrderOnDismiss() {
        val defaultOrder = StatisticsDetailSection.defaultOrder
        runBlocking { prefsInteractor.setStatisticsDetailSectionOrder(swappedOrder) }
        openTagStatistics()
        checkDetailOrder(swappedOrder.filter { it in defaultVisibleSections })

        openReorderSheet()
        checkSheetOrder(swappedOrder)
        clickOnView(withId(detailR.id.btnStatisticsDetailSectionOrderDefault))
        checkSheetOrder(defaultOrder)

        pressBack()
        checkDetailOrder(defaultVisibleSections)
        assertEquals("", prefsRepo.statisticsDetailSectionOrder)
        openReorderSheet()
        checkSheetOrder(defaultOrder)
    }

    @Test
    fun defaultButtonRestoresSectionOrderAfterRotation() {
        openTagStatistics()
        openReorderSheet()
        checkSheetOrder(StatisticsDetailSection.defaultOrder)
        dragSecondSectionToTop()
        checkSheetOrder(swappedOrder)

        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, Configuration.ORIENTATION_LANDSCAPE)
        checkSheetOrder(swappedOrder)
        tryAction {
            assertEquals(swappedOrder, runBlocking { prefsInteractor.getStatisticsDetailSectionOrder() })
        }

        clickOnView(withId(detailR.id.btnStatisticsDetailSectionOrderDefault))
        checkSheetOrder(StatisticsDetailSection.defaultOrder)
        pressBack()
        tryAction { assertEquals("", prefsRepo.statisticsDetailSectionOrder) }
        checkDetailOrder(defaultVisibleSections)
    }

    @Test
    fun conditionalSectionReturnsToItsSavedPosition() {
        runBlocking { prefsInteractor.setStatisticsDetailSectionOrder(emptyList()) }
        openTagStatistics()
        checkDetailOrder(defaultVisibleSections)
        openReorderSheet()
        checkSheetOrder(StatisticsDetailSection.defaultOrder)
        pressBack()
        pressBack()

        prefsRepo.statisticsDetailSectionOrder = "7,unknown,1,7"
        openTagDetail()
        val breakdown = StatisticsDetailSection.Breakdown
        val firstSections = listOf(breakdown, StatisticsDetailSection.Records)
        val visibleOrder = firstSections + defaultVisibleSections.filterNot { it in firstSections }
        checkDetailOrder(visibleOrder)

        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_day)
        NavUtils.fixToCurrentDate()
        checkDetailOrder(visibleOrder - breakdown)
        openReorderSheet()
        checkSheetOrder(firstSections + StatisticsDetailSection.defaultOrder.filterNot { it in firstSections })
        pressBack()

        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)
        checkDetailOrder(visibleOrder)
    }

    private fun openTagStatistics() {
        val activity = "Activity"
        val tag = "Value"
        val start = Calendar.getInstance().apply {
            setToStartOfDay()
            add(Calendar.DATE, -1)
            add(Calendar.HOUR_OF_DAY, 12)
        }.timeInMillis
        testUtils.addActivity(activity)
        testUtils.addRecordTag(tag, activity, hasTagValue = true)
        testUtils.addRecord(
            typeName = activity,
            timeStarted = start,
            timeEnded = start + TimeUnit.HOURS.toMillis(1),
            tagNamesWithValues = listOf(tag to 1.5),
        )
        runBlocking { prefsInteractor.setChartFilterType(ChartFilterType.RECORD_TAG) }
        openTagDetail()
    }

    private fun openTagDetail() {
        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)
        tryAction { clickOnView(allOf(withText("Value"), isCompletelyDisplayed())) }
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)
    }

    private fun rotate(requestedOrientation: Int, expectedOrientation: Int) {
        val scenario = activityScenarioRule.scenario
        scenario.onActivity { it.requestedOrientation = requestedOrientation }
        tryAction {
            var orientation = Configuration.ORIENTATION_UNDEFINED
            scenario.onActivity { orientation = it.resources.configuration.orientation }
            assertEquals(expectedOrientation, orientation)
        }
    }

    private fun openReorderSheet() {
        NavUtils.openOptionsList()
        clickOnViewWithText(coreR.string.statistics_detail_reorder_sections)
    }

    private fun dragSecondSectionToTop() {
        onView(withId(detailR.id.rvStatisticsDetailSectionOrder)).perform(object : ViewAction {
            override fun getConstraints() = isDisplayed()
            override fun getDescription() = "press and drag from the center of the section row"
            override fun perform(uiController: UiController, view: View) {
                val recycler = view as RecyclerView
                val from = recycler.findViewHolderForAdapterPosition(1)!!.itemView
                val to = recycler.findViewHolderForAdapterPosition(0)!!.itemView
                // ItemTouchHelper swaps when the dragged row crosses the target row's top.
                val offset = from.top - to.top + to.height / 3
                drag(Direction.UP, offset = offset).perform(uiController, from)
            }
        })
    }

    private fun checkSheetOrder(expected: List<StatisticsDetailSection>) = tryAction {
        onView(withId(detailR.id.rvStatisticsDetailSectionOrder)).check { view, exception ->
            if (exception != null) throw exception
            val adapter = (view as RecyclerView).adapter as BaseRecyclerAdapter
            assertEquals(expected.map { it.hashCode().toLong() }, adapter.currentList.map { it.getUniqueId() })
        }
    }

    private fun checkDetailOrder(expected: List<StatisticsDetailSection>) = tryAction {
        var actual: List<String> = emptyList()
        activityScenarioRule.scenario.onActivity { activity ->
            val recycler = activity.findViewById<RecyclerView>(detailR.id.rvStatisticsDetailContent)
            val adapter = recycler.adapter as BaseRecyclerAdapter
            actual = adapter.currentList.filterIsInstance<StatisticsDetailHeaderViewData>().map { it.text }
        }
        assertEquals(expected.map { getString(viewDataMapper.mapSectionTitleRes(it)) }, actual)
    }
}
