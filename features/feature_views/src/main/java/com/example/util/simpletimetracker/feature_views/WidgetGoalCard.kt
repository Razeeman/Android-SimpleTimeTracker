package com.example.util.simpletimetracker.feature_views

import android.graphics.Color
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.TextView
import kotlin.math.ceil
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePaddingRelative
import com.example.util.simpletimetracker.feature_views.extension.dpToPx

/** The two value labels also reserve the exact space used by the launcher's chronometers. */
class WidgetGoalCard(
    val view: StatisticsGoalView,
) {
    private val binding = view.binding
    private val textColor = ContextCompat.getColor(view.context, R.color.textLight)
    private val name = binding.tvStatisticsGoalItemName
    private val target = binding.tvStatisticsGoalItemGoal
    val remaining: TextView = binding.tvStatisticsGoalItemRemaining
    val current: TextView = binding.tvStatisticsGoalItemCurrent

    init {
        view.layoutDirection = View.LAYOUT_DIRECTION_LOCALE
        view.gravity = Gravity.CENTER_VERTICAL
        val sideMargin = view.resources.getDimensionPixelSize(R.dimen.widget_goals_side_margin)
        view.updatePaddingRelative(start = sideMargin, end = sideMargin)
        binding.progressStatisticsGoalItem.isVisible = false
        // The widget bitmap omits the elevation shadow, so skip the padding reserved for it.
        binding.containerStatisticsGoalItemIcon.apply {
            cardElevation = 0f
            useCompatPadding = false
        }
        listOf(name, target, current, remaining).forEach {
            it.maxLines = 1
            it.setHorizontallyScrolling(false)
            it.ellipsize = TextUtils.TruncateAt.END
            it.includeFontPadding = false
            it.setTextColor(textColor)
            it.textSize = if (it == name || it == remaining) 14f else 12f
        }
        (name.parent as View).background = null
    }

    fun bind(
        width: Int,
        targetText: String,
        currentText: String?,
        remainingText: String,
        isTracking: Boolean,
        isCountdown: Boolean,
    ): Int {
        current.gravity = Gravity.START
        remaining.gravity = Gravity.START

        target.text = targetText
        current.isVisible = currentText != null
        current.text = currentText
        remaining.text = remainingText

        current.setTextColor(if (isTracking) Color.TRANSPARENT else textColor)
        remaining.setTextColor(if (isCountdown) Color.TRANSPARENT else textColor)

        val available = width - view.paddingLeft - view.paddingRight - ICON_SPACE_DP.dpToPx()
        val remainingWidth = available - REMAINING_LABEL_INSET_DP.dpToPx()
        remaining.reserve(remainingWidth)
        current.reserve(available - CURRENT_LABEL_INSET_DP.dpToPx())
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )

        return view.measuredHeight
    }

    private fun TextView.reserve(maxWidth: Int) {
        val textWidth = ceil(paint.measureText(text.toString())).toInt()
        val padding = compoundPaddingLeft + compoundPaddingRight
        updateLayoutParams {
            this.width = (textWidth + padding + 2)
                .coerceAtMost(maxWidth.coerceAtLeast(1))
        }
    }

    private companion object {
        const val ICON_SPACE_DP = 54
        const val REMAINING_LABEL_INSET_DP = 32
        const val CURRENT_LABEL_INSET_DP = 48
    }
}
