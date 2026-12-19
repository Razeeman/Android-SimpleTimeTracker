package com.example.util.simpletimetracker

import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.matcher.ViewMatchers.isCompletelyDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withSubstring
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.util.simpletimetracker.utils.BaseUiTest
import com.example.util.simpletimetracker.utils.NavUtils
import com.example.util.simpletimetracker.utils.checkViewDoesNotExist
import com.example.util.simpletimetracker.utils.checkViewIsDisplayed
import com.example.util.simpletimetracker.utils.clickOnCurrentDate
import com.example.util.simpletimetracker.utils.clickOnView
import com.example.util.simpletimetracker.utils.clickOnViewWithText
import com.example.util.simpletimetracker.utils.tryAction
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.hamcrest.CoreMatchers.allOf
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit
import com.example.util.simpletimetracker.core.R as coreR
import com.example.util.simpletimetracker.feature_base_adapter.R as baseR
import com.example.util.simpletimetracker.feature_records.R as recordsR

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class RecordsOptionsTest : BaseUiTest() {

    @Test
    fun filterType() {
        val name1 = "TypeName1"
        val name2 = "TypeName2"

        // Add data
        testUtils.addActivity(name1)
        testUtils.addActivity(name2)

        // Add records
        testUtils.addRecord(name1)
        testUtils.addRecord(name2)
        val before = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)
        testUtils.addRecord(name1, timeStarted = before, timeEnded = before)
        testUtils.addRecord(name2, timeStarted = before, timeEnded = before)

        // All records displayed
        NavUtils.openRecordsScreen()
        checkViewIsDisplayed(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name2), isCompletelyDisplayed()))

        // Filter untracked
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnView(
            allOf(isDescendantOfA(withId(baseR.id.viewRecordTypeItem)), withText(coreR.string.untracked_time_name)),
        )
        pressBack()
        tryAction { checkViewDoesNotExist(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewIsDisplayed(allOf(withText(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name2), isCompletelyDisplayed()))

        // Filter activity
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnView(allOf(isDescendantOfA(withId(baseR.id.viewRecordTypeItem)), withText(name1)))
        pressBack()
        tryAction { checkViewDoesNotExist(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewDoesNotExist(allOf(withText(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name2), isCompletelyDisplayed()))

        // Filter all
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnView(allOf(isDescendantOfA(withId(baseR.id.viewRecordTypeItem)), withText(name2)))
        pressBack()
        tryAction { checkViewDoesNotExist(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewDoesNotExist(allOf(withText(name1), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withText(name2), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(coreR.string.all_records_filtered_out), isCompletelyDisplayed()))

        // Show all
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnViewWithText(coreR.string.types_filter_show_all)
        pressBack()
        tryAction { checkViewIsDisplayed(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewIsDisplayed(allOf(withText(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name2), isCompletelyDisplayed()))

        // Hide all
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnViewWithText(coreR.string.types_filter_hide_all)
        pressBack()
        tryAction { checkViewDoesNotExist(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewDoesNotExist(allOf(withText(name1), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withText(name2), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(coreR.string.all_records_filtered_out), isCompletelyDisplayed()))
    }

    @Test
    fun filterCategory() {
        val name1 = "TypeName1"
        val name2 = "TypeName2"
        val name3 = "TypeName3"
        val tag1 = "TagName1"
        val tag2 = "TagName2"

        // Add data
        testUtils.addCategory(tag1)
        testUtils.addCategory(tag2)
        testUtils.addActivity(name = name1, categories = listOf(tag1))
        testUtils.addActivity(name = name2, categories = listOf(tag2))
        testUtils.addActivity(name = name3)

        // Add records
        NavUtils.openRecordsScreen()
        testUtils.addRecord(name1)
        testUtils.addRecord(name2)
        testUtils.addRecord(name3)
        val before = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)
        testUtils.addRecord(name1, timeStarted = before, timeEnded = before)

        // All records displayed
        NavUtils.openRecordsScreen()
        checkViewIsDisplayed(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name2), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name3), isCompletelyDisplayed()))

        // Switch filter
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnViewWithText(coreR.string.category_hint)
        pressBack()

        // All records displayed
        NavUtils.openRecordsScreen()
        checkViewIsDisplayed(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name2), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name3), isCompletelyDisplayed()))

        // Filter untracked
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnView(
            allOf(isDescendantOfA(withId(baseR.id.viewCategoryItem)), withText(coreR.string.untracked_time_name)),
        )
        pressBack()
        tryAction { checkViewDoesNotExist(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewIsDisplayed(allOf(withText(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name2), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name3), isCompletelyDisplayed()))

        // Filter uncategorized
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnView(
            allOf(isDescendantOfA(withId(baseR.id.viewCategoryItem)), withText(coreR.string.uncategorized_time_name)),
        )
        pressBack()
        tryAction { checkViewDoesNotExist(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewIsDisplayed(allOf(withText(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name2), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withText(name3), isCompletelyDisplayed()))

        // Filter tag
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnView(allOf(isDescendantOfA(withId(baseR.id.viewCategoryItem)), withText(tag1)))
        pressBack()
        tryAction { checkViewDoesNotExist(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewDoesNotExist(allOf(withText(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name2), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withText(name3), isCompletelyDisplayed()))

        // Filter all
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnView(allOf(isDescendantOfA(withId(baseR.id.viewCategoryItem)), withText(tag2)))
        pressBack()
        tryAction { checkViewDoesNotExist(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewDoesNotExist(allOf(withText(name1), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withText(name2), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withText(name3), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(coreR.string.all_records_filtered_out), isCompletelyDisplayed()))

        // Show all
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnViewWithText(coreR.string.types_filter_show_all)
        pressBack()
        tryAction { checkViewIsDisplayed(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewIsDisplayed(allOf(withText(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name2), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name3), isCompletelyDisplayed()))

        // Hide all
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnViewWithText(coreR.string.types_filter_hide_all)
        pressBack()
        tryAction { checkViewDoesNotExist(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewDoesNotExist(allOf(withText(name1), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withText(name2), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withText(name3), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(coreR.string.all_records_filtered_out), isCompletelyDisplayed()))
    }

    @Test
    fun statisticsFilterTag() {
        val name1 = "TypeName1"
        val name2 = "TypeName2"
        val name3 = "TypeName3"
        val tag1 = "TagName1"
        val tag2 = "TagName2"

        // Add data
        testUtils.addRecordTag(tag1)
        testUtils.addRecordTag(tag2)
        testUtils.addActivity(name = name1)
        testUtils.addActivity(name = name2)
        testUtils.addActivity(name = name3)

        // Add records
        NavUtils.openRecordsScreen()
        testUtils.addRecord(name1, tagNames = listOf(tag1))
        testUtils.addRecord(name2, tagNames = listOf(tag2))
        testUtils.addRecord(name3)
        val before = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)
        testUtils.addRecord(name1, timeStarted = before, timeEnded = before)

        NavUtils.openRecordsScreen()

        // All records displayed
        checkViewIsDisplayed(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withSubstring(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withSubstring(name2), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withSubstring(name3), isCompletelyDisplayed()))

        // Switch filter
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnViewWithText(coreR.string.record_tag_hint_short)
        pressBack()

        // All tags displayed
        tryAction { checkViewIsDisplayed(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewIsDisplayed(allOf(withSubstring(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withSubstring(name2), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withSubstring(name3), isCompletelyDisplayed()))

        // Filter untracked
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnView(
            allOf(isDescendantOfA(withId(baseR.id.viewCategoryItem)), withText(coreR.string.untracked_time_name)),
        )
        pressBack()
        tryAction { checkViewDoesNotExist(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewIsDisplayed(allOf(withSubstring(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withSubstring(name2), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withSubstring(name3), isCompletelyDisplayed()))

        // Filter untagged
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnView(
            allOf(isDescendantOfA(withId(baseR.id.viewCategoryItem)), withText(coreR.string.change_record_untagged)),
        )
        pressBack()
        tryAction { checkViewDoesNotExist(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewIsDisplayed(allOf(withSubstring(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withSubstring(name2), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withSubstring(name3), isCompletelyDisplayed()))

        // Filter tag
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnView(allOf(isDescendantOfA(withId(baseR.id.viewCategoryItem)), withText(tag1)))
        pressBack()
        tryAction { checkViewDoesNotExist(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewDoesNotExist(allOf(withSubstring(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withSubstring(name2), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withSubstring(name3), isCompletelyDisplayed()))

        // Filter all
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnView(allOf(isDescendantOfA(withId(baseR.id.viewCategoryItem)), withText(tag2)))
        pressBack()
        tryAction { checkViewDoesNotExist(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewDoesNotExist(allOf(withSubstring(name1), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withSubstring(name2), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withSubstring(name3), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(coreR.string.all_records_filtered_out), isCompletelyDisplayed()))

        // Show all
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnViewWithText(coreR.string.types_filter_show_all)
        pressBack()
        tryAction { checkViewIsDisplayed(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewIsDisplayed(allOf(withSubstring(name1), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withSubstring(name2), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withSubstring(name3), isCompletelyDisplayed()))

        // Hide all
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnViewWithText(coreR.string.types_filter_hide_all)
        pressBack()
        tryAction { checkViewDoesNotExist(allOf(withText(coreR.string.untracked_time_name), isCompletelyDisplayed())) }
        checkViewDoesNotExist(allOf(withSubstring(name1), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withSubstring(name2), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withSubstring(name3), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(coreR.string.all_records_filtered_out), isCompletelyDisplayed()))
    }

    @Test
    fun allFilterChoicesHiddenOnEmptyDate() {
        val name = "Test"
        val noData = allOf(withText(coreR.string.no_data), isCompletelyDisplayed())
        val allFiltered = allOf(withText(coreR.string.all_records_filtered_out), isCompletelyDisplayed())

        runBlocking { prefsInteractor.setShowUntrackedInStatistics(false) }
        testUtils.addActivity(name)
        NavUtils.openRecordsScreen()
        clickOnCurrentDate(1)
        checkViewIsDisplayed(noData)

        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        val untrackedChoice = allOf(
            isDescendantOfA(withId(baseR.id.viewRecordTypeItem)),
            withText(coreR.string.untracked_time_name),
        )
        checkViewIsDisplayed(untrackedChoice)
        clickOnView(allOf(isDescendantOfA(withId(baseR.id.viewRecordTypeItem)), withText(name)))
        pressBack()
        tryAction { checkViewIsDisplayed(noData) }

        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnView(untrackedChoice)
        pressBack()
        tryAction { checkViewIsDisplayed(allFiltered) }

        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnViewWithText(coreR.string.types_filter_show_all)
        pressBack()
        tryAction { checkViewIsDisplayed(noData) }
    }

    @Test
    fun showRecordsCalendar() {
        val name = "Test"

        // Add data
        testUtils.addActivity(name = name)
        testUtils.addRecord(name)

        // Record is shown
        NavUtils.openRecordsScreen()
        checkViewDoesNotExist(allOf(withId(recordsR.id.viewRecordsCalendar), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withId(recordsR.id.rvRecordsList), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name), isCompletelyDisplayed()))

        // Change setting
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.records_switch_to_calendar)

        // Record is not shown
        checkViewIsDisplayed(allOf(withId(recordsR.id.viewRecordsCalendar), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withId(recordsR.id.rvRecordsList), isCompletelyDisplayed()))
        checkViewDoesNotExist(allOf(withText(name), isCompletelyDisplayed()))

        val allFiltered = allOf(withText(coreR.string.all_records_filtered_out), isCompletelyDisplayed())
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnViewWithText(coreR.string.types_filter_hide_all)
        pressBack()
        tryAction { checkViewIsDisplayed(allFiltered) }
        checkViewIsDisplayed(allOf(withId(recordsR.id.viewRecordsCalendar), isCompletelyDisplayed()))

        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.chart_filter_hint)
        clickOnViewWithText(coreR.string.types_filter_show_all)
        pressBack()
        tryAction { checkViewDoesNotExist(allFiltered) }

        // Change setting
        NavUtils.openOptionsList()
        clickOnViewWithText(R.string.records_switch_to_list)

        // Record is shown
        checkViewDoesNotExist(allOf(withId(recordsR.id.viewRecordsCalendar), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withId(recordsR.id.rvRecordsList), isCompletelyDisplayed()))
        checkViewIsDisplayed(allOf(withText(name), isCompletelyDisplayed()))
    }
}
