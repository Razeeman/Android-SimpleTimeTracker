package com.example.util.simpletimetracker.feature_statistics_detail.adapter

import android.view.ViewGroup
import androidx.core.view.updateLayoutParams
import com.example.util.simpletimetracker.domain.base.Coordinates
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.createRecyclerBindingAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.R
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailCardInternalViewData
import com.example.util.simpletimetracker.feature_views.extension.dpToPx
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailCardViewData as ViewData
import com.example.util.simpletimetracker.feature_statistics_detail.databinding.StatisticsDetailCardItemBinding as Binding

fun createStatisticsDetailCardAdapterDelegate(
    onClick: (StatisticsDetailCardInternalViewData.ClickableType, Coordinates) -> Unit,
) = createRecyclerBindingAdapterDelegate<ViewData, Binding>(
    Binding::inflate,
) { binding, item, _ ->

    with(binding.root) {
        item as ViewData

        tag = item.block
        setCardElevated(item.isElevated)
        val horizontalMargin = resources.getDimensionPixelSize(R.dimen.statistics_detail_horizontal_inset) -
            horizontalShadowPadding
        updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = item.marginTopDp.dpToPx()
            marginStart = horizontalMargin
            marginEnd = horizontalMargin
        }
        itemsDescription = item.title
        items = item.data
        listener = onClick
    }
}

data class StatisticsDetailCardViewData(
    val block: StatisticsDetailBlock,
    val title: String, // TODO STAT DETAIL remove?
    val marginTopDp: Int,
    val data: List<StatisticsDetailCardInternalViewData>,
    val isElevated: Boolean = false, // TODO STAT DETAIL remove?
) : ViewHolderType {

    override fun getUniqueId(): Long = block.ordinal.toLong()

    override fun isValidType(other: ViewHolderType): Boolean = other is ViewData
}