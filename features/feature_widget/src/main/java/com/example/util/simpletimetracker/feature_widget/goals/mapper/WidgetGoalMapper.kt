package com.example.util.simpletimetracker.feature_widget.goals.mapper

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Bundle
import android.text.format.DateUtils
import android.widget.RemoteViews
import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.core.utils.PendingIntents
import com.example.util.simpletimetracker.core.utils.SHORTCUT_NAVIGATION_GOALS
import com.example.util.simpletimetracker.core.utils.SHORTCUT_NAVIGATION_KEY
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.feature_goals.api.GoalsRangeInteractor.GoalItem
import com.example.util.simpletimetracker.feature_views.extension.dpToPx
import com.example.util.simpletimetracker.feature_widget.R
import com.example.util.simpletimetracker.feature_widget.goals.WidgetGoalsProvider.Companion.ACTION_OPEN_GOALS
import com.example.util.simpletimetracker.navigation.Router
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.roundToInt

class WidgetGoalMapper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val router: Router,
    private val resourceRepo: ResourceRepo,
) {
    fun size(
        options: Bundle,
        fallbackWidth: Int,
        fallbackHeight: Int,
    ): Pair<Int, Int> {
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
        val widthDp = options.getInt(widthKey).takeIf { it > 0 } ?: fallbackWidth
        val heightDp = options.getInt(heightKey).takeIf { it > 0 } ?: fallbackHeight
        val height = heightDp.dpToPx()
        val width = widthDp.dpToPx()

        return width to height
    }

    fun setBackground(
        views: RemoteViews,
        transparency: Long,
    ) {
        views.setImageViewResource(R.id.goalsBackground, R.drawable.bg_widget_goals)
        views.setInt(
            R.id.goalsBackground,
            "setImageAlpha",
            ((100 - transparency) * 2.55).roundToInt(),
        )
    }

    fun remaining(item: GoalItem): String {
        return item.estimate?.remainingMillis?.let(::timeSample) ?: item.card.goal.remaining
    }

    fun timeSample(duration: Long): String {
        return DateUtils.formatElapsedTime(duration / 1000)
    }

    fun rangeLabel(range: RecordTypeGoal.Range): String {
        return when (range) {
            RecordTypeGoal.Range.Daily -> R.string.reminders_schedule_daily
            RecordTypeGoal.Range.Weekly -> R.string.reminders_schedule_weekly
            RecordTypeGoal.Range.Monthly -> R.string.reminders_schedule_monthly
            RecordTypeGoal.Range.Yearly -> R.string.reminders_schedule_yearly
            RecordTypeGoal.Range.Overall -> R.string.range_overall
            RecordTypeGoal.Range.Session -> null // Session goals are excluded
        }?.let(resourceRepo::getString).orEmpty()
    }

    fun getOpenGoalsIntent(): PendingIntent? {
        val intent = router.getMainStartIntent()
        intent.action = ACTION_OPEN_GOALS
        intent.putExtra(SHORTCUT_NAVIGATION_KEY, SHORTCUT_NAVIGATION_GOALS)
        return PendingIntent.getActivity(context, 0, intent, PendingIntents.getFlags())
    }
}
