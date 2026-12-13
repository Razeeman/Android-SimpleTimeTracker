package com.example.util.simpletimetracker.feature_statistics_detail.adapter

import android.graphics.Typeface
import androidx.core.view.updatePaddingRelative
import com.example.util.simpletimetracker.domain.statistics.model.StatisticsDetailSection
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.createRecyclerBindingAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.R
import com.example.util.simpletimetracker.feature_views.extension.dpToPx
import com.example.util.simpletimetracker.feature_views.extension.getThemedAttr
import com.example.util.simpletimetracker.feature_views.extension.setMargins
import com.example.util.simpletimetracker.feature_statistics_detail.databinding.StatisticsDetailTextItemBinding as Binding

fun createStatisticsDetailHeaderAdapterDelegate() =
    createRecyclerBindingAdapterDelegate<StatisticsDetailHeaderViewData, Binding>(Binding::inflate) { binding, item, _ ->
        item as StatisticsDetailHeaderViewData
        with(binding.root) {
            text = item.text
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(context.getThemedAttr(R.attr.appTextPrimaryColor))
            val verticalPadding = 6.dpToPx()
            updatePaddingRelative(top = verticalPadding, bottom = verticalPadding)
        }
    }

fun createStatisticsDetailHintAdapterDelegate(
    horizontalPaddingDp: Int? = null, // TODO STAT DETAIL remove?
) = createRecyclerBindingAdapterDelegate<StatisticsDetailHintViewData, Binding>(
    Binding::inflate,
) { binding, item, _ ->
    item as StatisticsDetailHintViewData
    with(binding.root) {
        val topSpacing = if (item.compact) 0 else 8
        val horizontalPadding = horizontalPaddingDp?.dpToPx()
        setMargins(top = topSpacing)
        updatePaddingRelative(
            start = horizontalPadding ?: paddingStart,
            top = topSpacing.dpToPx(),
            end = horizontalPadding ?: paddingEnd,
        )
        tag = item.block
        text = item.text
        setTextColor(context.getThemedAttr(R.attr.appTextPrimaryColor))
    }
}

data class StatisticsDetailHeaderViewData(
    val section: StatisticsDetailSection,
    val text: String,
) : ViewHolderType {

    override fun getUniqueId(): Long = section.hashCode().toLong()

    override fun isValidType(other: ViewHolderType): Boolean = other is StatisticsDetailHeaderViewData
}

data class StatisticsDetailHintViewData(
    val block: StatisticsDetailBlock,
    val text: String,
    val compact: Boolean,
) : ViewHolderType {

    override fun getUniqueId(): Long = block.ordinal.toLong()

    override fun isValidType(other: ViewHolderType): Boolean = other is StatisticsDetailHintViewData
}
