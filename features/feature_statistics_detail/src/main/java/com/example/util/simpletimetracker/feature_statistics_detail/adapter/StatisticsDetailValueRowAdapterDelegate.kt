package com.example.util.simpletimetracker.feature_statistics_detail.adapter

import android.view.View.OnClickListener
import com.example.util.simpletimetracker.core.extension.getCoordinates
import com.example.util.simpletimetracker.domain.base.Coordinates
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.createRecyclerBindingAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.R
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailCardInternalViewData.ClickableType
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailCardInternalViewData.ValueChange
import com.example.util.simpletimetracker.feature_views.extension.getThemedAttr
import com.example.util.simpletimetracker.feature_views.extension.setTextOptional
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailValueRowViewData as ViewData
import com.example.util.simpletimetracker.feature_statistics_detail.databinding.StatisticsDetailValueRowItemBinding as Binding

fun createStatisticsDetailValueRowAdapterDelegate(
    onClick: (ClickableType, Coordinates) -> Unit,
) = createRecyclerBindingAdapterDelegate<ViewData, Binding>(
    Binding::inflate,
) { binding, item, _ ->
    item as ViewData
    with(binding) {
        root.tag = item.block
        tvValueRowLabel.text = item.label
        val labelColor = if (item.usePrimaryLabelColor) {
            root.context.getThemedAttr(R.attr.appTextPrimaryColor)
        } else {
            root.context.getColor(R.color.textSecondary)
        }
        tvValueRowLabel.setTextColor(labelColor)
        tvValueRowValue.text = item.value
        tvValueRowComparisonLabel.setTextOptional(item.comparisonLabel)
        tvValueRowComparisonBelow.setTextOptional(item.comparison)
        val change = item.valueChange as? ValueChange.Present
        tvValueRowChange.setTextOptional(change?.text)
        change?.let { tvValueRowChange.setTextColor(it.color) }

        val clickListener = item.clickable?.let { clickable ->
            OnClickListener { onClick(clickable, root.getCoordinates()) }
        }
        root.setOnClickListener(clickListener)
        root.isClickable = item.clickable != null
        root.isFocusable = root.isClickable
    }
}

data class StatisticsDetailValueRowViewData(
    val block: StatisticsDetailBlock,
    val label: String,
    val value: String,
    val valueChange: ValueChange = ValueChange.None,
    val comparisonLabel: String? = null,
    val comparison: String = "",
    val clickable: ClickableType? = null,
    val usePrimaryLabelColor: Boolean = false,
) : ViewHolderType {

    override fun getUniqueId(): Long = block.ordinal.toLong()

    override fun isValidType(other: ViewHolderType): Boolean = other is ViewData
}
