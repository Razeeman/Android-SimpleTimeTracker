package com.example.util.simpletimetracker.feature_statistics_detail.adapter

import androidx.annotation.ColorInt
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.createRecyclerBindingAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.R
import com.example.util.simpletimetracker.feature_views.extension.setTextOptional
import kotlin.math.roundToInt
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailCompletionViewData as ViewData
import com.example.util.simpletimetracker.feature_statistics_detail.databinding.StatisticsDetailCompletionItemBinding as Binding

fun createStatisticsDetailCompletionAdapterDelegate() = createRecyclerBindingAdapterDelegate<ViewData, Binding>(
    Binding::inflate,
) { binding, item, _ ->
    item as ViewData
    with(binding) {
        root.tag = item.block
        tvCompletionCount.text = item.count
        tvCompletionComparison.setTextOptional(item.comparison)
        tvCompletionPercentage.text = item.percentage
        val color = item.color ?: root.context.getColor(R.color.textSecondary)
        progressCompletion.setIndicatorColor(color)
        progressCompletion.progress = (item.progress * progressCompletion.max / 100).roundToInt()
        // TODO STAT DETAIL animate progress?
    }
}

data class StatisticsDetailCompletionViewData(
    val block: StatisticsDetailBlock,
    val count: String,
    val percentage: String,
    val progress: Float,
    val comparison: String,
    @ColorInt val color: Int? = null,
) : ViewHolderType {

    override fun getUniqueId(): Long = block.ordinal.toLong()

    override fun isValidType(other: ViewHolderType): Boolean = other is ViewData
}
