package com.example.util.simpletimetracker.feature_statistics_detail.adapter

import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.createRecyclerBindingAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.R
import com.example.util.simpletimetracker.feature_views.extension.setOnClickWith
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailExpandButtonViewData as ViewData
import com.example.util.simpletimetracker.feature_statistics_detail.databinding.StatisticsDetailExpandButtonItemBinding as Binding

fun createStatisticsDetailExpandButtonAdapterDelegate(
    onClick: (StatisticsDetailBlock) -> Unit,
) = createRecyclerBindingAdapterDelegate<ViewData, Binding>(
    Binding::inflate,
) { binding, item, _ ->
    item as ViewData
    val textRes = if (item.isExpanded) {
        R.string.change_record_type_less_fields
    } else {
        R.string.change_record_type_more_fields
    }
    binding.tvStatisticsDetailExpandText.setText(textRes)
    binding.arrowStatisticsDetailExpand.rotation = if (item.isExpanded) 180f else 0f
    binding.btnStatisticsDetailExpand.setOnClickWith(item.block, onClick)
}

data class StatisticsDetailExpandButtonViewData(
    val block: StatisticsDetailBlock,
    val isExpanded: Boolean,
) : ViewHolderType {

    override fun getUniqueId(): Long = block.ordinal.toLong()

    override fun isValidType(other: ViewHolderType): Boolean = other is ViewData
}
