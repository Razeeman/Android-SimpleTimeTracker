package com.example.util.simpletimetracker

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.contrib.RecyclerViewActions.scrollTo
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.hasSibling
import androidx.test.espresso.matcher.ViewMatchers.isCompletelyDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import com.example.util.simpletimetracker.core.R
import com.example.util.simpletimetracker.feature_base_adapter.BaseRecyclerAdapter
import com.example.util.simpletimetracker.feature_base_adapter.BaseRecyclerViewHolder
import com.example.util.simpletimetracker.feature_base_adapter.divider.DividerViewData
import com.example.util.simpletimetracker.feature_base_adapter.header.HeaderViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailBlock
import com.example.util.simpletimetracker.utils.BaseUiTest
import com.example.util.simpletimetracker.utils.checkViewIsDisplayed
import com.example.util.simpletimetracker.utils.clickOnView
import com.example.util.simpletimetracker.utils.collapseToolbar
import com.example.util.simpletimetracker.utils.tryAction
import com.example.util.simpletimetracker.utils.withTag
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.Matcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import com.example.util.simpletimetracker.feature_statistics_detail.R as statDetailR

// Scroll

fun scrollStatDetailRecyclerToTag(tag: Any) {
    scrollStatDetailRecyclerToView(withTag(tag))
}

fun scrollStatDetailRecycler(matcher: Matcher<View>) {
    scrollStatDetailRecyclerToView(matcher)
}

// Click

fun clickOnStatDetailRecycler(matcher: Matcher<View>) {
    clickOnStatDetailRecyclerItem(matcher)
}

// Custom

fun checkStatDetailSections(vararg expectedTitles: Int) = tryAction {
    onView(withId(statDetailR.id.rvStatisticsDetailContent)).check { view, exception ->
        if (exception != null) throw exception
        val recycler = view as RecyclerView
        val items = (recycler.adapter as BaseRecyclerAdapter).currentList
        val headerPositions = items.indices.filter { items[it] is HeaderViewData }
        val dividerPositions = items.indices.filter { items[it] is DividerViewData }
        val titles = items.filterIsInstance<HeaderViewData>().map { it.text }

        assertEquals(expectedTitles.map { recycler.context.getString(it) }, titles)
        assertEquals(headerPositions.drop(1).map { it - 1 }, dividerPositions)
        headerPositions.forEach { position ->
            val nextItem = items.getOrNull(position + 1)
            assertTrue(nextItem != null && nextItem !is HeaderViewData && nextItem !is DividerViewData)
        }
    }
}

fun BaseUiTest.checkRangeAverages(
    block: StatisticsDetailBlock,
    rangeId: Int,
    average: String = "",
    checkAverage: Boolean = true,
    averageNonEmpty: String,
) {
    val range = getString(rangeId)
    val title = getString(R.string.statistics_detail_range_averages_title, range)

    scrollStatDetailRecyclerToTag(block)
    checkViewIsDisplayed(
        allOf(
            withTag(block),
            hasDescendant(withText(title)),
            if (checkAverage) {
                hasDescendant(
                    allOf(
                        withText(R.string.statistics_detail_range_averages),
                        hasSibling(withText(average)),
                    ),
                )
            } else {
                hasDescendant(withText(title))
            },
            hasDescendant(
                allOf(
                    withText(R.string.statistics_detail_range_averages_non_empty),
                    hasSibling(withText(averageNonEmpty)),
                ),
            ),
            isCompletelyDisplayed(),
        ),
    )
}

fun checkCard(cardTitleId: Int, text: String) {
    checkViewIsDisplayed(
        allOf(
            withText(cardTitleId),
            hasSibling(withText(text)),
            isCompletelyDisplayed(),
        ),
    )
}

// Private

private fun scrollStatDetailRecyclerToView(matcher: Matcher<View>) {
    onView(withId(statDetailR.id.rvStatisticsDetailContent))
        .perform(collapseToolbar())
    onView(withId(statDetailR.id.rvStatisticsDetailContent))
        .perform(scrollTo<BaseRecyclerViewHolder>(matcher))
}

private fun clickOnStatDetailRecyclerItem(matcher: Matcher<View>) {
    clickOnView(allOf(isDescendantOfA(withId(statDetailR.id.rvStatisticsDetailContent)), matcher))
}
