package com.example.util.simpletimetracker

import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.contrib.RecyclerViewActions.scrollTo
import androidx.test.espresso.matcher.ViewMatchers.hasSibling
import androidx.test.espresso.matcher.ViewMatchers.isCompletelyDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import com.example.util.simpletimetracker.core.R
import com.example.util.simpletimetracker.feature_base_adapter.BaseRecyclerAdapter
import com.example.util.simpletimetracker.feature_base_adapter.BaseRecyclerViewHolder
import com.example.util.simpletimetracker.feature_base_adapter.divider.DividerViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailBlock
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailHeaderViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailValueRowViewData
import com.example.util.simpletimetracker.utils.BaseUiTest
import com.example.util.simpletimetracker.utils.checkViewIsDisplayed
import com.example.util.simpletimetracker.utils.clickOnView
import com.example.util.simpletimetracker.utils.collapseToolbar
import com.example.util.simpletimetracker.utils.tryAction
import com.example.util.simpletimetracker.utils.withTag
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.Matcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        val headerPositions = items.indices.filter { items[it] is StatisticsDetailHeaderViewData }
        val dividerPositions = items.indices.filter { items[it] is DividerViewData }
        val titles = items.filterIsInstance<StatisticsDetailHeaderViewData>().map { it.text }

        assertEquals(expectedTitles.map { recycler.context.getString(it) }, titles)
        assertEquals(headerPositions.drop(1).map { it - 1 }, dividerPositions)
        headerPositions.forEach { position ->
            val nextItem = items.getOrNull(position + 1)
            assertTrue(nextItem != null && nextItem !is StatisticsDetailHeaderViewData && nextItem !is DividerViewData)
        }
    }
}

fun BaseUiTest.checkRangeAverages(
    block: StatisticsDetailBlock,
    nonEmptyBlock: StatisticsDetailBlock,
    rangeId: Int,
    average: String?,
    averageNonEmpty: String,
    showNonEmpty: Boolean = average != averageNonEmpty,
) {
    checkStatisticsValueRow(
        block = block,
        label = getString(R.string.statistics_detail_range_averages_title, getString(rangeId)),
        value = average,
    )
    if (!showNonEmpty) {
        checkNoStatisticsValueRows(nonEmptyBlock)
    } else {
        checkStatisticsValueRow(
            block = nonEmptyBlock,
            label = getString(R.string.statistics_detail_range_averages_non_empty),
            value = averageNonEmpty,
        )
    }
}

fun checkStatisticsValueRow(
    block: StatisticsDetailBlock,
    label: String,
    value: String?,
    change: String? = null,
    comparisonBelow: String? = null,
    clickable: Boolean = false,
) = tryAction {
    scrollStatDetailRecyclerToTag(block)
    onView(allOf(withTag(block), isCompletelyDisplayed())).check { row, exception ->
        if (exception != null) throw exception
        val labelView = row.findViewById<TextView>(statDetailR.id.tvValueRowLabel)
        val valueView = row.findViewById<TextView>(statDetailR.id.tvValueRowValue)
        val changeView = row.findViewById<TextView>(statDetailR.id.tvValueRowChange)
        val comparisonBelowView = row.findViewById<TextView>(statDetailR.id.tvValueRowComparisonBelow)

        assertEquals(label, labelView.text.toString())
        assertEquals(clickable, row.isClickable)
        assertTrue(valueView.text.isNotBlank())
        value?.let { assertEquals(it, valueView.text.toString()) }
        change?.let { assertEquals(it, changeView.text.toString().takeIf { changeView.visibility == View.VISIBLE }) }
        assertEquals(
            comparisonBelow,
            comparisonBelowView.text.toString().takeIf { comparisonBelowView.visibility == View.VISIBLE },
        )

        listOf(valueView, changeView)
            .filter { it.visibility == View.VISIBLE }
            .forEach { view ->
                assertEquals(labelView.top + labelView.baseline, view.top + view.baseline)
            }

        if (comparisonBelow != null) {
            val primaryBottom = listOf(labelView, valueView, changeView)
                .filter { it.visibility == View.VISIBLE }
                .maxOf { it.bottom }
            assertTrue(comparisonBelowView.top >= primaryBottom)
        }
    }
}

fun checkStatisticsValueRowOrder(vararg blocks: StatisticsDetailBlock) = tryAction {
    onView(withId(statDetailR.id.rvStatisticsDetailContent)).check { view, exception ->
        if (exception != null) throw exception
        val items = ((view as RecyclerView).adapter as BaseRecyclerAdapter).currentList
        val actual = items.filterIsInstance<StatisticsDetailValueRowViewData>().map { it.block }
        assertEquals(blocks.toList(), actual.filter { it in blocks })
    }
}

fun checkNoStatisticsValueRows(vararg blocks: StatisticsDetailBlock) = tryAction {
    onView(withId(statDetailR.id.rvStatisticsDetailContent)).check { view, exception ->
        if (exception != null) throw exception
        val items = ((view as RecyclerView).adapter as BaseRecyclerAdapter).currentList
        assertFalse(items.filterIsInstance<StatisticsDetailValueRowViewData>().any { it.block in blocks })
    }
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
