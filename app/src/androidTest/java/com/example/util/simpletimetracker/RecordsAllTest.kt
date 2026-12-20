package com.example.util.simpletimetracker

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.swipeDown
import androidx.test.espresso.assertion.PositionAssertions.isCompletelyAbove
import androidx.test.espresso.matcher.RootMatchers.isPlatformPopup
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.hasSibling
import androidx.test.espresso.matcher.ViewMatchers.isCompletelyDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.util.simpletimetracker.core.mapper.ColorMapper
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailBlock
import com.example.util.simpletimetracker.utils.BaseUiTest
import com.example.util.simpletimetracker.utils.NavUtils
import com.example.util.simpletimetracker.utils.checkViewDoesNotExist
import com.example.util.simpletimetracker.utils.checkViewIsDisplayed
import com.example.util.simpletimetracker.utils.clickOnCurrentDate
import com.example.util.simpletimetracker.utils.clickOnCurrentSelectedDate
import com.example.util.simpletimetracker.utils.clickOnPrevDate
import com.example.util.simpletimetracker.utils.clickOnView
import com.example.util.simpletimetracker.utils.clickOnViewWithId
import com.example.util.simpletimetracker.utils.clickOnViewWithText
import com.example.util.simpletimetracker.utils.recyclerItemCount
import com.example.util.simpletimetracker.utils.tryAction
import com.example.util.simpletimetracker.utils.withPluralText
import com.example.util.simpletimetracker.utils.withTag
import dagger.hilt.android.testing.HiltAndroidTest
import org.hamcrest.CoreMatchers.allOf
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar
import java.util.concurrent.TimeUnit
import com.example.util.simpletimetracker.core.R as coreR
import com.example.util.simpletimetracker.feature_base_adapter.R as baseR
import com.example.util.simpletimetracker.feature_change_record.R as changeRecordR
import com.example.util.simpletimetracker.feature_records_all.R as recordsAllR
import com.example.util.simpletimetracker.feature_statistics_detail.R as statisticsDetailR

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class RecordsAllTest : BaseUiTest() {

    @Test
    fun recordsAll() {
        val name = "TypeName"
        val comment = "comment"
        val tag = "TagName"
        val fullName = "$name - $tag"

        // Add activity
        testUtils.addActivity(name)
        testUtils.addRecordTag(tag, name)

        // Add records
        NavUtils.openRecordsScreen()
        NavUtils.addRecordWithTime(
            name = name,
            hourStarted = 15,
            minutesStarted = 0,
            hourEnded = 16,
            minutesEnded = 0,
        )

        val firstRecord = allOf(
            withId(baseR.id.viewRecordItem),
            hasDescendant(withText(name)),
            hasDescendant(withText("1$hourString 0$minuteString")),
            isCompletelyDisplayed(),
        )

        // Record added
        checkViewIsDisplayed(firstRecord)

        // Add another record
        clickOnPrevDate()
        NavUtils.addRecordWithTime(
            name = name,
            hourStarted = 17,
            minutesStarted = 0,
            hourEnded = 19,
            minutesEnded = 0,
            comment = comment,
            tag = tag,
        )

        val secondRecord = allOf(
            withId(baseR.id.viewRecordItem),
            hasDescendant(withText(fullName)),
            hasDescendant(withText("2$hourString 0$minuteString")),
            hasDescendant(withText(comment)),
            isCompletelyDisplayed(),
        )

        // Another record added
        checkViewIsDisplayed(secondRecord)

        // Open statistics
        NavUtils.openStatisticsScreen()
        clickOnView(allOf(withText(name), isCompletelyDisplayed()))
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)

        // Open records all
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        clickOnStatDetailRecycler(recordsCountLabel(2))

        // Records shown
        checkViewIsDisplayed(firstRecord)
        checkViewIsDisplayed(secondRecord)
        onView(firstRecord).check(isCompletelyAbove(secondRecord))

        // Sort by duration
        clickOnViewWithId(recordsAllR.id.spinnerRecordsAllSort)
        clickOnViewWithText(coreR.string.records_all_sort_duration)

        // Check new order
        tryAction { onView(secondRecord).check(isCompletelyAbove(firstRecord)) }
    }

    @Test
    fun recordsAllDayFromStatisticsPopups() {
        val activity = "Activity"
        val otherActivity = "Other activity"

        fun addRecord(
            comment: String,
            day: Int,
            startMinutes: Long,
            endMinutes: Long,
            typeName: String = activity,
        ) {
            val dayStart = Calendar.getInstance().apply {
                clear()
                set(2021, Calendar.JULY, day)
            }.timeInMillis
            testUtils.addRecord(
                typeName = typeName,
                timeStarted = dayStart + TimeUnit.MINUTES.toMillis(startMinutes),
                timeEnded = dayStart + TimeUnit.MINUTES.toMillis(endMinutes),
                comment = comment,
            )
        }

        testUtils.addActivity(activity)
        testUtils.addActivity(otherActivity)
        addRecord("Previous day", day = 13, startMinutes = 600, endMinutes = 660)
        addRecord("First record", day = 14, startMinutes = -420, endMinutes = 60)
        addRecord("Longest in range", day = 15, startMinutes = 120, endMinutes = 420)
        addRecord("Shortest record", day = 16, startMinutes = 480, endMinutes = 510)
        addRecord("Latest end", day = 17, startMinutes = 1320, endMinutes = 1440)
        addRecord("Latest start", day = 17, startMinutes = 1350, endMinutes = 1395)
        addRecord("Different activity", day = 17, startMinutes = 480, endMinutes = 540, typeName = otherActivity)
        addRecord("Next day", day = 18, startMinutes = 60, endMinutes = 120)

        NavUtils.openStatisticsScreen()
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)
        tryAction { clickOnView(allOf(withText(activity), isCompletelyDisplayed())) }
        clickOnCurrentSelectedDate()
        clickOnViewWithText(coreR.string.range_custom)
        NavUtils.setCustomRange(2021, Calendar.JULY, 14, 2021, Calendar.JULY, 17)

        fun checkPopupDay(block: StatisticsDetailBlock, label: Int, vararg comments: String) {
            scrollStatDetailRecyclerToTag(block)
            clickOnStatDetailRecycler(
                allOf(
                    isDescendantOfA(withTag(block)),
                    withId(statisticsDetailR.id.containerStatisticsDetailCard),
                    hasDescendant(withText(label)),
                ),
            )
            onView(allOf(withId(coreR.id.btnPopupAction), withText(coreR.string.statistics_detail_section_records)))
                .inRoot(isPlatformPopup())
                .perform(click())
            tryAction {
                comments.forEach { comment ->
                    checkViewIsDisplayed(allOf(withId(baseR.id.viewRecordItem), hasDescendant(withText(comment))))
                }
                onView(withId(recordsAllR.id.rvRecordsAllList)).check(recyclerItemCount(comments.size + 1))
            }
            pressBack()
        }

        checkPopupDay(StatisticsDetailBlock.Average, coreR.string.statistics_detail_shortest_record, "Shortest record")
        checkPopupDay(StatisticsDetailBlock.Average, coreR.string.statistics_detail_longest_record, "Longest in range")
        checkPopupDay(StatisticsDetailBlock.Dates, coreR.string.statistics_detail_first_record, "First record")
        checkPopupDay(StatisticsDetailBlock.Dates, coreR.string.statistics_detail_last_record, "Latest end", "Latest start")
    }

    @Test
    fun recordsAllDelete() {
        val name = "Test"

        // Add activity
        testUtils.addActivity(name)

        // Add records
        NavUtils.openRecordsScreen()
        NavUtils.addRecordWithTime(
            name = name,
            hourStarted = 15,
            minutesStarted = 0,
            hourEnded = 16,
            minutesEnded = 0,
        )

        val firstRecord = allOf(
            withId(baseR.id.viewRecordItem),
            hasDescendant(withText(name)),
            hasDescendant(withText("1$hourString 0$minuteString")),
            isCompletelyDisplayed(),
        )

        // Record added
        tryAction { checkViewIsDisplayed(firstRecord) }

        // Add another record
        NavUtils.addRecordWithTime(
            name = name,
            hourStarted = 17,
            minutesStarted = 0,
            hourEnded = 19,
            minutesEnded = 0,
        )

        val secondRecord = allOf(
            withId(baseR.id.viewRecordItem),
            hasDescendant(withText(name)),
            hasDescendant(withText("2$hourString 0$minuteString")),
            isCompletelyDisplayed(),
        )

        // Another record added
        tryAction { checkViewIsDisplayed(secondRecord) }

        // Check statistics
        NavUtils.openStatisticsScreen()
        clickOnView(allOf(withText(name), isCompletelyDisplayed()))
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        checkViewIsDisplayed(allOf(recordsCountLabel(2), hasSibling(withText("2"))))

        // Open records all
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        clickOnStatDetailRecycler(recordsCountLabel(2))

        // Records shown
        tryAction { checkViewIsDisplayed(firstRecord) }
        tryAction { checkViewIsDisplayed(secondRecord) }

        // Delete item
        clickOnView(firstRecord)
        checkViewIsDisplayed(withId(changeRecordR.id.btnChangeRecordDelete))
        clickOnViewWithId(changeRecordR.id.btnChangeRecordDelete)

        // Check message
        checkViewIsDisplayed(
            allOf(
                withText(getString(coreR.string.record_removed, "($name)")),
                withId(com.google.android.material.R.id.snackbar_text),
            ),
        )

        // Record is deleted
        checkViewDoesNotExist(firstRecord)
        checkViewIsDisplayed(secondRecord)

        // Check detailed statistics
        pressBack()
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        checkViewIsDisplayed(
            allOf(
                recordsCountLabel(1),
                hasSibling(withText("1")),
            ),
        )
    }

    @Test
    fun recordsAllCategories() {
        val typeName1 = "type1"
        val typeName2 = "type2"
        val typeName3 = "type3"
        val color1 = ColorMapper.getAvailableColors()[0]
        val color2 = ColorMapper.getAvailableColors()[1]
        val color3 = ColorMapper.getAvailableColors()[2]
        val categoryName1 = "category1"
        val categoryName2 = "category2"

        // Add categories
        testUtils.addCategory(categoryName1)
        testUtils.addCategory(categoryName2)

        // Add activity
        testUtils.addActivity(name = typeName1, color = color1, categories = listOf(categoryName1))
        testUtils.addActivity(name = typeName2, color = color2, categories = listOf(categoryName1))
        testUtils.addActivity(name = typeName3, color = color3, categories = listOf(categoryName2))

        // Add records
        NavUtils.openRecordsScreen()
        testUtils.addRecord(typeName3)
        NavUtils.addRecordWithTime(
            name = typeName1,
            hourStarted = 15,
            minutesStarted = 0,
            hourEnded = 16,
            minutesEnded = 0,
        )

        val firstRecord = allOf(
            withId(baseR.id.viewRecordItem),
            hasDescendant(withText(typeName1)),
            hasDescendant(withText("1$hourString 0$minuteString")),
            isCompletelyDisplayed(),
        )

        // Record added
        tryAction { checkViewIsDisplayed(firstRecord) }

        // Add another record
        clickOnPrevDate()
        NavUtils.addRecordWithTime(
            name = typeName2,
            hourStarted = 17,
            minutesStarted = 0,
            hourEnded = 19,
            minutesEnded = 0,
        )

        val secondRecord = allOf(
            withId(baseR.id.viewRecordItem),
            hasDescendant(withText(typeName2)),
            hasDescendant(withText("2$hourString 0$minuteString")),
            isCompletelyDisplayed(),
        )

        // Another record added
        tryAction { checkViewIsDisplayed(secondRecord) }

        // Open statistics
        NavUtils.openStatisticsScreen()
        NavUtils.openFilter()
        clickOnViewWithText(coreR.string.category_hint)
        pressBack()
        tryAction { clickOnView(allOf(withText(categoryName1), isCompletelyDisplayed())) }
        clickOnCurrentDate()
        clickOnViewWithText(coreR.string.range_overall)

        // Open records all
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        clickOnStatDetailRecycler(recordsCountLabel(2))

        // Records shown
        tryAction { checkViewIsDisplayed(firstRecord) }
        checkViewIsDisplayed(secondRecord)
        onView(firstRecord).check(isCompletelyAbove(secondRecord))

        // Sort by duration
        clickOnViewWithId(recordsAllR.id.spinnerRecordsAllSort)
        clickOnViewWithText(coreR.string.records_all_sort_duration)

        // Check new order
        tryAction { onView(secondRecord).check(isCompletelyAbove(firstRecord)) }
    }

    @Test
    fun recordsAllFilter() {
        val name1 = "Test1"
        val name2 = "Test2"
        val name3 = "Test3"

        // Add activity
        testUtils.addActivity(name1)
        testUtils.addActivity(name2)
        testUtils.addActivity(name3)

        // Add records
        NavUtils.openRecordsScreen()
        testUtils.addRecord(name1)
        testUtils.addRecord(name2)
        testUtils.addRecord(name3)

        // Open records all
        NavUtils.openStatisticsScreen()
        clickOnView(allOf(withText(name1), isCompletelyDisplayed()))
        tryAction { clickOnCurrentDate() }
        tryAction { clickOnViewWithText(coreR.string.range_overall) }
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        clickOnStatDetailRecycler(recordsCountLabel(1))

        // Check records
        val record1 = allOf(withText(name1), isCompletelyDisplayed())
        val record2 = allOf(withText(name2), isCompletelyDisplayed())
        val record3 = allOf(withText(name3), isCompletelyDisplayed())

        checkViewIsDisplayed(record1)
        checkViewDoesNotExist(record2)
        checkViewDoesNotExist(record3)

        // Change filter
        pressBack()
        onView(withId(statisticsDetailR.id.containerStatisticsDetailContent)).perform(swipeDown())
        NavUtils.openFilter()
        checkViewIsDisplayed(allOf(isDescendantOfA(withId(baseR.id.viewRecordTypeItem)), withText(name1)))
        checkViewIsDisplayed(allOf(isDescendantOfA(withId(baseR.id.viewRecordTypeItem)), withText(name2)))
        checkViewIsDisplayed(allOf(isDescendantOfA(withId(baseR.id.viewRecordTypeItem)), withText(name3)))
        clickOnView(allOf(isDescendantOfA(withId(baseR.id.viewRecordTypeItem)), withText(name2)))
        pressBack()

        // Check records
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        clickOnStatDetailRecycler(recordsCountLabel(2))
        checkViewIsDisplayed(record1)
        checkViewIsDisplayed(record2)
        checkViewDoesNotExist(record3)

        // Change filter
        pressBack()
        onView(withId(statisticsDetailR.id.containerStatisticsDetailContent)).perform(swipeDown())
        NavUtils.openFilter()
        clickOnView(allOf(isDescendantOfA(withId(baseR.id.viewRecordTypeItem)), withText(name1)))
        clickOnView(allOf(isDescendantOfA(withId(baseR.id.viewRecordTypeItem)), withText(name2)))
        pressBack()

        // Check records
        scrollStatDetailRecyclerToTag(StatisticsDetailBlock.Total)
        clickOnStatDetailRecycler(recordsCountLabel(0))
        checkViewDoesNotExist(record1)
        checkViewDoesNotExist(record2)
        checkViewDoesNotExist(record3)
        checkViewIsDisplayed(withText(coreR.string.no_data))
    }

    private fun recordsCountLabel(count: Int) = allOf(
        isDescendantOfA(withTag(StatisticsDetailBlock.Total)),
        withId(statisticsDetailR.id.tvStatisticsDetailCardDescription),
        withPluralText(coreR.plurals.statistics_detail_times_tracked, count),
    )
}
