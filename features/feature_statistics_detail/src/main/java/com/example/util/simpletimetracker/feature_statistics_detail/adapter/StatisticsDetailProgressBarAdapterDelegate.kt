package com.example.util.simpletimetracker.feature_statistics_detail.adapter

import androidx.annotation.ColorInt
import com.example.util.simpletimetracker.domain.base.OneShotValue
import com.example.util.simpletimetracker.domain.extension.orFalse
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.createRecyclerBindingAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.R
import com.example.util.simpletimetracker.feature_views.ColorUtils
import kotlin.math.roundToInt
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailProgressBarViewData as ViewData
import com.example.util.simpletimetracker.feature_statistics_detail.databinding.StatisticsDetailProgressBarItemBinding as Binding

fun createStatisticsDetailProgressBarAdapterDelegate() = createRecyclerBindingAdapterDelegate<ViewData, Binding>(
    Binding::inflate,
) { binding, item, _ ->
    item as ViewData
    with(binding) {
        root.tag = item.block
        val color = item.color ?: root.context.getColor(R.color.textSecondary)
        progressStatisticsDetail.setIndicatorColor(color)
        progressStatisticsDetail.trackColor = ColorUtils.changeAlpha(color, 0.15f)

        val animate = item.animate.getValue().orFalse()
        val progress = (item.progress * progressStatisticsDetail.max / 100).roundToInt()
        if (progress != progressStatisticsDetail.progress) {
            progressStatisticsDetail.setProgressCompat(progress, animate)
        }
    }
}

data class StatisticsDetailProgressBarViewData(
    val block: StatisticsDetailBlock,
    val progress: Float,
    val animate: OneShotValue<Boolean>,
    @ColorInt val color: Int? = null,
) : ViewHolderType {

    override fun getUniqueId(): Long = block.ordinal.toLong()

    override fun isValidType(other: ViewHolderType): Boolean = other is ViewData
}
