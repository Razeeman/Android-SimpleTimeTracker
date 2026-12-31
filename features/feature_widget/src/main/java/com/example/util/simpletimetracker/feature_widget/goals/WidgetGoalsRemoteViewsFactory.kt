package com.example.util.simpletimetracker.feature_widget.goals

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.text.format.DateUtils
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.RemoteViews
import android.widget.TextView
import com.example.util.simpletimetracker.core.interactor.GetGoalCompletionEstimateInteractor.Estimate
import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.core.utils.PendingIntents
import com.example.util.simpletimetracker.core.utils.SHORTCUT_NAVIGATION_GOALS
import com.example.util.simpletimetracker.core.utils.SHORTCUT_NAVIGATION_KEY
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.feature_base_adapter.statisticsGoal.bindGoal
import com.example.util.simpletimetracker.feature_goals.interactor.GoalsViewDataInteractor.WidgetData
import com.example.util.simpletimetracker.feature_views.GoalCheckmarkView.CheckState
import com.example.util.simpletimetracker.feature_views.StatisticsGoalView
import com.example.util.simpletimetracker.feature_views.WidgetGoalCard
import com.example.util.simpletimetracker.feature_views.extension.dpToPx
import com.example.util.simpletimetracker.feature_views.extension.getBitmapFromView
import com.example.util.simpletimetracker.feature_views.extension.measureExactly
import com.example.util.simpletimetracker.feature_widget.R
import com.example.util.simpletimetracker.feature_widget.goals.WidgetGoalsProvider.Companion.ACTION_NEXT_PAGE
import com.example.util.simpletimetracker.feature_widget.goals.WidgetGoalsProvider.Companion.ACTION_OPEN_GOALS
import com.example.util.simpletimetracker.feature_widget.goals.WidgetGoalsProvider.Companion.ACTION_PREVIOUS_PAGE
import com.example.util.simpletimetracker.feature_widget.goals.WidgetGoalsProvider.Companion.ACTION_REFRESH
import com.example.util.simpletimetracker.navigation.Router
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.roundToInt

class WidgetGoalsRemoteViewsFactory @Inject constructor(
    @ApplicationContext private val context: Context,
    private val router: Router,
    private val resourceRepo: ResourceRepo,
) {
    private val themedContext = ContextThemeWrapper(context, R.style.AppTheme)

    fun getViews(
        id: Int,
        options: Bundle,
        data: WidgetData,
        elapsed: Long,
        transparency: Long,
        savedPage: Int,
        shift: Int,
    ): Result {
        val widthKey = if (resourceRepo.isLandscape()) {
            AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
        } else {
            AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH
        }
        val heightKey = if (resourceRepo.isLandscape()) {
            AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
        } else {
            AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT
        }
        // The fallback size matches minWidth and minHeight in widget_goals_info.xml.
        val widthDp = options.getInt(widthKey).takeIf { it > 0 } ?: 250
        val heightDp = options.getInt(heightKey).takeIf { it > 0 } ?: 180
        val height = heightDp.dpToPx()
        val width = widthDp.dpToPx()

        val views = RemoteViews(context.packageName, R.layout.widget_goals)
        views.setImageViewResource(R.id.goalsBackground, R.drawable.bg_widget_goals)
        views.setInt(
            R.id.goalsBackground,
            "setImageAlpha",
            ((100 - transparency) * 2.55).roundToInt(),
        )
        views.setOnClickPendingIntent(R.id.btnRefresh, getClickIntent(id, ACTION_REFRESH))
        val dailyGoals = data.items.filter { it.goal.range == RecordTypeGoal.Range.Daily }
        val header = if (dailyGoals.isEmpty()) {
            data.date
        } else {
            val checkedCount = dailyGoals.count {
                it.card.goal.goalState == CheckState.GOAL_REACHED ||
                    it.card.goal.goalState == CheckState.LIMIT_NOT_REACHED
            }
            val count = resourceRepo.getString(
                R.string.widget_goals_page_count,
                checkedCount,
                dailyGoals.size,
            )
            "${data.date} · ${rangeLabel(RecordTypeGoal.Range.Daily)} $count"
        }
        views.setTextViewText(R.id.goalsHeader, header)
        views.removeAllViews(R.id.goalsCards)
        views.setViewVisibility(R.id.goalsEmpty, View.GONE)
        if (data.items.isEmpty()) {
            setPaginationVisibility(views, View.GONE)
            views.setViewVisibility(R.id.goalsEmpty, View.VISIBLE)
            views.setTextViewText(R.id.goalsEmpty, data.emptyMessage)
            return Result(views, 0)
        }

        // Measure the tallest variant even when a running timer hides the current value.
        val card = WidgetGoalCard(StatisticsGoalView(themedContext))
        val cardHeight = card.bind(
            width = width,
            targetText = resourceRepo.getString(R.string.widget_goals_preview_daily),
            currentText = "00:00",
            remainingText = "00:00",
            isTracking = true,
            isCountdown = true,
        )
        val listPaddingTop = resourceRepo.getDimenInDp(R.dimen.widget_refresh_touch_size).dpToPx()
        val arrowsHeight = resourceRepo.getDimenInDp(R.dimen.widget_grid_controls_button_size).dpToPx()
        val available = (height - listPaddingTop - arrowsHeight).coerceAtLeast(1)
        val capacity = (available / cardHeight).coerceAtLeast(1)
        val pageCount = (data.items.size - 1) / capacity + 1
        val page = Math.floorMod(savedPage.coerceIn(0, pageCount - 1) + shift, pageCount)
        setPaginationVisibility(
            views = views,
            visibility = if (pageCount > 1) View.VISIBLE else View.GONE,
        )
        if (pageCount > 1) {
            val pageCountText = resourceRepo.getString(
                R.string.widget_goals_page_count,
                page + 1,
                pageCount,
            )
            views.setTextViewText(R.id.goalsPageCount, pageCountText)
            views.setOnClickPendingIntent(
                R.id.btnGridWidgetPrev,
                getClickIntent(id, ACTION_PREVIOUS_PAGE),
            )
            views.setOnClickPendingIntent(
                R.id.btnGridWidgetNext,
                getClickIntent(id, ACTION_NEXT_PAGE),
            )
        }
        val slotHeight = if (capacity == 1) available / capacity else cardHeight
        data.items
            .drop(page * capacity)
            .take(capacity)
            .forEach { item ->
                val row = renderCard(
                    card = card,
                    item = item,
                    width = width,
                    height = slotHeight,
                    elapsed = elapsed,
                )
                views.addView(R.id.goalsCards, row)
            }

        return Result(views, page)
    }

    private fun setPaginationVisibility(views: RemoteViews, visibility: Int) {
        views.setViewVisibility(R.id.goalsPageCount, visibility)
        views.setViewVisibility(R.id.ivGridWidgetPrev, visibility)
        views.setViewVisibility(R.id.ivGridWidgetNext, visibility)
        views.setViewVisibility(R.id.btnGridWidgetPrev, visibility)
        views.setViewVisibility(R.id.btnGridWidgetNext, visibility)
    }

    private fun renderCard(
        card: WidgetGoalCard,
        item: WidgetData.Item,
        width: Int,
        height: Int,
        elapsed: Long,
    ): RemoteViews {
        val view = card.view
        view.bindGoal(item.card)
        val isDuration = item.goal.type is RecordTypeGoal.Type.Duration
        val isTracking = isDuration && item.runningCount == 1L
        val isCountdown = item.estimate as? Estimate.Completion
        val current = when {
            isTracking -> timeSample(item.tracked)
            isDuration && item.runningCount > 1L -> null
            else -> item.card.goal.goalCurrent
        }
        val remaining = when (val estimate = item.estimate) {
            is Estimate.Completion -> timeSample(estimate.timestamp - estimate.currentTimestamp)
            is Estimate.NotReached -> resourceRepo.getString(R.string.goal_estimate_not_reached)
            null -> item.card.goal.remaining
        }
        val target = "${rangeLabel(item.goal.range)} · ${item.card.goal.goal}"
        card.bind(
            width = width,
            targetText = target,
            currentText = current,
            remainingText = remaining,
            isTracking = isTracking,
            isCountdown = isCountdown != null,
        )
        view.measureExactly(width, height)
        val row = RemoteViews(context.packageName, R.layout.widget_goals_card)
        row.setImageViewBitmap(R.id.goalImage, view.getBitmapFromView())
        row.setOnClickPendingIntent(R.id.goalCard, getOpenGoalsIntent())
        row.setContentDescription(
            R.id.goalCard,
            listOfNotNull(
                item.card.name,
                remaining.takeUnless { isCountdown != null },
                target,
                current.takeUnless { isTracking },
            ).joinToString(", "),
        )
        if (isTracking) {
            addTimer(
                row = row,
                view = view,
                label = card.current,
                base = elapsed - item.tracked,
                countdown = false,
            )
        }
        if (isCountdown != null) {
            addTimer(
                row = row,
                view = view,
                label = card.remaining,
                base = elapsed + isCountdown.timestamp - isCountdown.currentTimestamp,
                countdown = true,
            )
        }
        return row
    }

    /**
     * Aligns a live chronometer with the transparent label in the card bitmap.
     * The launcher updates the time without a widget refresh.
     * [base] is the start time or countdown deadline in elapsed realtime.
     */
    private fun addTimer(
        row: RemoteViews,
        view: StatisticsGoalView,
        label: TextView,
        base: Long,
        countdown: Boolean,
    ) {
        val id = if (countdown) R.id.goalCountdown else R.id.goalTracked
        val wrapper = if (countdown) R.id.goalCountdownLabel else R.id.goalTrackedLabel
        val bounds = Rect()
        label.getDrawingRect(bounds)
        view.offsetDescendantRectToMyCoords(label, bounds)
        val rtl = view.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val start = if (rtl) {
            view.width - bounds.right + label.compoundPaddingRight
        } else {
            bounds.left + label.compoundPaddingLeft
        }
        val top = bounds.top + label.baseline + label.paint.fontMetricsInt.ascent
        val padding = start.coerceAtLeast(0)
        row.setViewPadding(
            id,
            if (rtl) 0 else padding,
            top.coerceAtLeast(0),
            if (rtl) padding else 0,
            0,
        )
        row.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_PX, label.textSize)
        row.setChronometer(id, base, null, true)
        row.setChronometerCountDown(id, countdown)
        row.setViewVisibility(wrapper, View.VISIBLE)
    }

    private fun timeSample(duration: Long): String {
        return DateUtils.formatElapsedTime(duration / 1000)
    }

    private fun rangeLabel(range: RecordTypeGoal.Range): String {
        return when (range) {
            RecordTypeGoal.Range.Daily -> R.string.reminders_schedule_daily
            RecordTypeGoal.Range.Weekly -> R.string.reminders_schedule_weekly
            RecordTypeGoal.Range.Monthly -> R.string.reminders_schedule_monthly
            RecordTypeGoal.Range.Yearly -> R.string.reminders_schedule_yearly
            RecordTypeGoal.Range.Overall -> R.string.range_overall
            RecordTypeGoal.Range.Session -> null // Session goals are excluded
        }?.let(resourceRepo::getString).orEmpty()
    }

    private fun getClickIntent(
        id: Int,
        action: String,
    ): PendingIntent {
        val intent = Intent(action, null, context, WidgetGoalsProvider::class.java)
            .apply { putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id) }
        return PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntents.getFlags(),
        )
    }

    private fun getOpenGoalsIntent(): PendingIntent? {
        val intent = router.getMainStartIntent()
        intent.action = ACTION_OPEN_GOALS
        intent.putExtra(SHORTCUT_NAVIGATION_KEY, SHORTCUT_NAVIGATION_GOALS)
        return PendingIntent.getActivity(context, 0, intent, PendingIntents.getFlags())
    }

    data class Result(
        val views: RemoteViews,
        val page: Int,
    )
}
