package com.example.util.simpletimetracker.feature_statistics_detail.adapter

import android.view.View.OnClickListener
import com.example.util.simpletimetracker.core.extension.getCoordinates
import com.example.util.simpletimetracker.domain.base.Coordinates
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.createRecyclerBindingAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailClickablePopup
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailCardInternalViewData.ValueChange
import com.example.util.simpletimetracker.feature_views.extension.setTextOptional
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailValueRowViewData as ViewData
import com.example.util.simpletimetracker.feature_statistics_detail.databinding.StatisticsDetailValueRowItemBinding as Binding

fun createStatisticsDetailValueRowAdapterDelegate(
    onClick: (StatisticsDetailClickablePopup, Coordinates) -> Unit,
) = createRecyclerBindingAdapterDelegate<ViewData, Binding>(
    Binding::inflate,
) { binding, item, _ ->
    item as ViewData
    with(binding) {
        root.tag = item.block
        tvValueRowLabel.text = item.label
        tvValueRowValue.text = item.value
        tvValueRowComparisonBelow.setTextOptional(item.comparison)
        val change = item.valueChange as? ValueChange.Present
        tvValueRowChange.setTextOptional(change?.text)
        change?.let { tvValueRowChange.setTextColor(it.color) }

        root.setOnClickListener(item.popup?.let { popup ->
            OnClickListener { onClick(popup, root.getCoordinates()) }
        })
        root.isClickable = item.popup != null
        root.isFocusable = root.isClickable
    }
}

data class StatisticsDetailValueRowViewData(
    val block: StatisticsDetailBlock,
    val label: String,
    val value: String,
    val valueChange: ValueChange = ValueChange.None,
    val comparison: String = "",
    val popup: StatisticsDetailClickablePopup? = null,
) : ViewHolderType {

    override fun getUniqueId(): Long = block.ordinal.toLong()

    override fun isValidType(other: ViewHolderType): Boolean = other is ViewData
}
