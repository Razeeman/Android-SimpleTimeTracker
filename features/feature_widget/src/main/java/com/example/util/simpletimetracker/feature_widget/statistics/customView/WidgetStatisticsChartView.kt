package com.example.util.simpletimetracker.feature_widget.statistics.customView

import android.content.Context
import android.util.AttributeSet
import androidx.cardview.widget.CardView
import androidx.core.view.updateLayoutParams
import androidx.core.content.ContextCompat
import com.example.util.simpletimetracker.feature_views.ColorUtils
import com.example.util.simpletimetracker.feature_views.extension.layoutInflater
import com.example.util.simpletimetracker.feature_views.extension.measureExactly
import com.example.util.simpletimetracker.feature_views.extension.visible
import com.example.util.simpletimetracker.feature_views.pieChart.PieChartView
import com.example.util.simpletimetracker.feature_views.pieChart.PiePortion
import com.example.util.simpletimetracker.feature_widget.R
import com.example.util.simpletimetracker.feature_widget.databinding.WidgetStatisticsChartViewLayoutBinding

class WidgetStatisticsChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CardView(
    context,
    attrs,
    defStyleAttr,
) {

    private val binding = WidgetStatisticsChartViewLayoutBinding.inflate(layoutInflater, this)
    private val minBottomMargin = (binding.chartWidgetStatistics.layoutParams as MarginLayoutParams).bottomMargin

    init {
        ContextCompat.getColor(context, R.color.widget_universal_background_color).let(::setCardBackgroundColor)
        radius = context.resources.getDimensionPixelOffset(R.dimen.widget_universal_corner_radius).toFloat()
        cardElevation = 0f
        preventCornerOverlap = false
        useCompatPadding = false
    }

    fun measureForWidget(width: Int, height: Int) {
        val headerHeight = binding.tvWidgetStatisticsHeader.layoutParams.height
        binding.chartWidgetStatistics.updateLayoutParams<MarginLayoutParams> {
            // The shadow can extend into the header while the circle stays below it.
            val topSpace = (headerHeight - PieChartView.SHADOW_INSET_PX).coerceAtLeast(minBottomMargin)
            topMargin = topSpace - headerHeight
            val chartWidth = width - leftMargin - rightMargin
            val spareHeight = height - topSpace - chartWidth
            bottomMargin = spareHeight.coerceIn(minBottomMargin, topSpace)
        }
        measureExactly(width, height)
    }

    fun setSegments(
        header: String,
        data: List<PiePortion>,
        total: CharSequence,
        backgroundAlpha: Float,
    ) = with(binding) {
        ColorUtils.changeAlpha(
            color = ContextCompat.getColor(context, R.color.widget_universal_background_color),
            alpha = backgroundAlpha,
        ).let(::setCardBackgroundColor)
        tvWidgetStatisticsHeader.text = header
        if (data.isEmpty()) {
            switchDataVisibility(hasData = false)
        } else {
            switchDataVisibility(hasData = true)
            chartWidgetStatistics.setSegments(
                data = data,
                selectedPiePosition = null,
                piesAreClickable = false,
                animateOpen = false,
            )
            tvWidgetStatisticsTotal.text = total
        }
        invalidate()
    }

    private fun switchDataVisibility(hasData: Boolean) = with(binding) {
        groupWidgetStatisticsDataState.visible = hasData
        groupWidgetStatisticsEmptyState.visible = !hasData
    }
}
