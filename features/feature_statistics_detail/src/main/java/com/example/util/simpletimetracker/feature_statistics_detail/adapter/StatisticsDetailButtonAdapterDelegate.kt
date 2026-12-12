package com.example.util.simpletimetracker.feature_statistics_detail.adapter

import android.content.res.ColorStateList
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.createRecyclerBindingAdapterDelegate
import com.example.util.simpletimetracker.feature_dialogs.api.R
import com.example.util.simpletimetracker.feature_views.extension.getThemedAttr
import com.example.util.simpletimetracker.feature_views.extension.setMargins
import com.example.util.simpletimetracker.feature_views.extension.setOnClickWith
import com.example.util.simpletimetracker.feature_views.extension.visible
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailButtonViewData as ViewData
import com.example.util.simpletimetracker.feature_statistics_detail.databinding.StatisticsDetailButtonItemBinding as Binding

fun createStatisticsDetailButtonAdapterDelegate(
    onClick: (StatisticsDetailBlock) -> Unit,
) = createRecyclerBindingAdapterDelegate<ViewData, Binding>(
    Binding::inflate,
) { binding, item, _ ->

    with(binding) {
        item as ViewData

        fun Int.getThemedAttr() = root.context.getThemedAttr(this)

        fun getButtonColor(isSelected: Boolean): Pair<Int, Int> {
            return if (isSelected) {
                R.attr.appInactiveColor.getThemedAttr() to R.attr.appLightTextColor.getThemedAttr()
            } else {
                R.attr.appContrastColorAlpha10.getThemedAttr() to R.attr.appTextPrimaryColor.getThemedAttr()
            }
        }

        root.tag = item.data.block
        root.setMargins(top = item.marginTopDp)

        btnStatisticsDetailButtonItem.text = item.data.text
        getButtonColor(item.data.isSelected).let { (color, textColor) ->
            btnStatisticsDetailButtonItem.backgroundTintList = ColorStateList.valueOf(color)
            btnStatisticsDetailButtonItem.setTextColor(textColor)
        }
        btnStatisticsDetailButtonItem.setOnClickWith(item.data.block, onClick)

        if (item.dataSecond != null) {
            btnStatisticsDetailButtonSecondItem.visible = true
            btnStatisticsDetailButtonSecondItem.text = item.dataSecond.text
            getButtonColor(item.dataSecond.isSelected).let { (color, textColor) ->
                btnStatisticsDetailButtonSecondItem.backgroundTintList = ColorStateList.valueOf(color)
                btnStatisticsDetailButtonSecondItem.setTextColor(textColor)
            }
            btnStatisticsDetailButtonSecondItem.setOnClickWith(item.dataSecond.block, onClick)
        } else {
            btnStatisticsDetailButtonSecondItem.visible = false
        }
    }
}

data class StatisticsDetailButtonViewData(
    val marginTopDp: Int,
    val data: Button,
    val dataSecond: Button?,
) : ViewHolderType {

    data class Button(
        val block: StatisticsDetailBlock,
        val text: String,
        val isSelected: Boolean,
    )

    override fun getUniqueId(): Long = data.block.ordinal.toLong()

    override fun isValidType(other: ViewHolderType): Boolean =
        other is ViewData
}