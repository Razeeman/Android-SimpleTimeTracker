package com.example.util.simpletimetracker.feature_widget.goals

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.core.utils.PendingIntents
import com.example.util.simpletimetracker.feature_views.extension.dpToPx
import com.example.util.simpletimetracker.feature_views.extension.getBitmapFromView
import com.example.util.simpletimetracker.feature_views.extension.measureExactly
import com.example.util.simpletimetracker.feature_views.viewData.RecordTypeIcon
import com.example.util.simpletimetracker.feature_widget.R
import com.example.util.simpletimetracker.feature_widget.common.WidgetViewsHolder
import com.example.util.simpletimetracker.feature_widget.goals.mapper.WidgetGoalMapper
import com.example.util.simpletimetracker.feature_widget.goals.settings.WidgetSingleGoalConfigureActivity
import com.example.util.simpletimetracker.feature_widget.goals.viewData.WidgetGoalViewData
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class WidgetSingleGoalRemoteViewsFactory @Inject constructor(
    @ApplicationContext private val context: Context,
    private val widgetGoalMapper: WidgetGoalMapper,
    private val widgetViewsHolder: WidgetViewsHolder,
    private val resourceRepo: ResourceRepo,
) {
    private val iconSize by lazy {
        resourceRepo.getDimenInDp(R.dimen.widget_single_goal_icon_size).dpToPx()
    }

    fun getViews(
        id: Int,
        options: Bundle,
        item: WidgetGoalViewData?,
        elapsed: Long,
        transparency: Long,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_single_goal)
        widgetGoalMapper.setBackground(views, transparency)
        val (width, height) = widgetGoalMapper.size(options, 140, 100)
        val owner = item?.owner
        val progress = item?.progress
        val countdown = progress?.estimate?.remainingMillis
        val value = when {
            item == null -> context.getString(R.string.widget_single_goal_unavailable)
            progress == null -> context.getString(R.string.widget_single_goal_not_scheduled)
            else -> widgetGoalMapper.remaining(progress)
        }
        val target = item?.target.orEmpty()
        val name = owner?.name.orEmpty()

        // Name and icon.
        views.setViewVisibility(R.id.singleGoalOwner, if (item == null) View.GONE else View.VISIBLE)
        views.setTextViewText(R.id.singleGoalName, name)
        views.setContentDescription(R.id.singleGoalName, name)
        if (owner != null) {
            val tile = widgetViewsHolder.getSingleGoalIconView(context).apply {
                setBackgroundResource(R.drawable.bg_widget_timer)
                background.setTint(owner.color)
                val padding = 4.dpToPx()
                setPadding(padding, padding, padding, padding)
                itemIcon = owner.icon ?: RecordTypeIcon.Image(0)
                measureExactly(resourceRepo.getDimenInDp(R.dimen.widget_single_goal_icon_size).dpToPx())
            }
            views.setImageViewBitmap(R.id.singleGoalIcon, tile.getBitmapFromView())
        }
        val state = progress?.card?.goal?.goalState
        if (state != null && state.showOnGoalCard) {
            // Take size from layout.
            val checkSize = widgetViewsHolder.singleGoalMeasurementBinding.singleGoalCheck.layoutParams.width
            val checkmark = widgetViewsHolder.singleGoalCheckmarkView.apply {
                itemCheckState = state
                measureExactly(checkSize)
            }
            views.setImageViewBitmap(R.id.singleGoalCheck, checkmark.getBitmapFromView())
            views.setViewVisibility(R.id.singleGoalCheck, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.singleGoalCheck, View.GONE)
        }

        // Target.
        views.setViewVisibility(R.id.singleGoalTarget, if (item == null) View.GONE else View.VISIBLE)
        views.setTextViewText(R.id.singleGoalTarget, target)

        // Value or remaining.
        views.setTextViewText(R.id.singleGoalValue, value)
        views.setViewVisibility(R.id.singleGoalValue, if (countdown == null) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.singleGoalTimer, if (countdown == null) View.GONE else View.VISIBLE)
        views.setChronometer(R.id.singleGoalTimer, 0, null, false)
        if (countdown != null) {
            val deadline = elapsed + countdown
            views.setChronometerCountDown(R.id.singleGoalTimer, true)
            views.setChronometer(R.id.singleGoalTimer, deadline, null, true)
        }

        views.setOnClickPendingIntent(
            R.id.singleGoalCard,
            if (item == null) pickerIntent(id) else widgetGoalMapper.getOpenGoalsIntent(),
        )

        // Change text size to fit into.
        fitRows(
            views = views,
            width = width,
            height = height,
            showOwner = item != null,
            value = value,
            target = target,
            countdown = countdown != null,
        )
        return views
    }

    private fun fitRows(
        views: RemoteViews,
        width: Int,
        height: Int,
        showOwner: Boolean,
        value: String,
        target: String,
        countdown: Boolean,
    ) {
        val binding = widgetViewsHolder.singleGoalMeasurementBinding
        val valueLabel = if (countdown) binding.singleGoalTimer else binding.singleGoalValue
        val targetLabel = binding.singleGoalTarget

        val sidePadding = minOf(12.dpToPx(), width / 10)
        val availableWidth = width - 2 * sidePadding
        val minimumTextSize = 10
        var valueTextSize = 28
        var targetTextSize = 14
        valueLabel.textSize = valueTextSize.toFloat()
        targetLabel.textSize = targetTextSize.toFloat()

        // Measure the widest digit in each position so the timer can tick without resizing.
        val sampleValueText = if (countdown) {
            val widest = ('0'..'9').maxBy { valueLabel.paint.measureText(it.toString()) }
            value.map { if (it.isDigit()) widest else it }.joinToString("")
        } else {
            value
        }

        // Adjust text sizes.
        while (
            valueTextSize > minimumTextSize &&
            valueLabel.paint.measureText(sampleValueText) > availableWidth
        ) {
            valueLabel.textSize = (--valueTextSize).toFloat()
        }
        while (
            targetTextSize > minimumTextSize &&
            targetLabel.paint.measureText(target) > availableWidth
        ) {
            targetLabel.textSize = (--targetTextSize).toFloat()
        }

        fun remainingHeight(): Int {
            val top = if (showOwner) iconSize else 0
            val bottom = if (target.isEmpty()) 0 else targetLabel.lineHeight
            return height - top - valueLabel.lineHeight - bottom
        }

        // Shrink the text to make room for padding above and below the content.
        val minVerticalPadding = 6.dpToPx()
        while (
            remainingHeight() < 2 * minVerticalPadding &&
            (valueTextSize > minimumTextSize || targetTextSize > minimumTextSize)
        ) {
            if (valueTextSize > minimumTextSize) valueLabel.textSize = (--valueTextSize).toFloat()
            if (targetTextSize > minimumTextSize) targetLabel.textSize = (--targetTextSize).toFloat()
        }
        // Height left after the text and icon fit.
        val space = remainingHeight().coerceAtLeast(0)
        // Dividing it by two gives each side an equal share.
        val verticalPadding = minOf(minVerticalPadding, space / 2)
        // Divide the space left after padding into four equal parts. Each of the two row gaps
        // gets one part. Centering the content leaves the other two above and below it.
        // Cap each gap at 24dp to keep the rows close together on tall widgets.
        val gap = minOf((space - 2 * verticalPadding) / 4, 24.dpToPx())
        views.setViewPadding(
            R.id.singleGoalContent,
            sidePadding,
            verticalPadding,
            sidePadding,
            verticalPadding,
        )
        views.setViewPadding(
            valueLabel.id,
            0,
            if (target.isEmpty()) 0 else gap,
            0,
            0,
        )
        views.setViewPadding(
            R.id.singleGoalTarget,
            0,
            gap,
            0,
            0,
        )
        // Local view is used to measure how much text fits.
        // This call applies the resulting size to the actual widget through RemoteViews.
        views.setTextViewTextSize(
            valueLabel.id,
            TypedValue.COMPLEX_UNIT_PX,
            valueLabel.textSize,
        )
        views.setTextViewTextSize(
            R.id.singleGoalTarget,
            TypedValue.COMPLEX_UNIT_PX,
            targetLabel.textSize,
        )
    }

    private fun pickerIntent(id: Int): PendingIntent {
        val intent = Intent(context, WidgetSingleGoalConfigureActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        return PendingIntent.getActivity(context, id, intent, PendingIntents.getFlags())
    }
}
