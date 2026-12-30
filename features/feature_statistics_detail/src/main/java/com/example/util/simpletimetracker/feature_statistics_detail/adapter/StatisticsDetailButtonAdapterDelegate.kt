package com.example.util.simpletimetracker.feature_statistics_detail.adapter

import android.content.res.ColorStateList
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.createRecyclerBindingAdapterDelegate
import com.example.util.simpletimetracker.feature_dialogs.api.R
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailButtonViewData.Button
import com.example.util.simpletimetracker.feature_views.extension.getThemedAttr
import com.example.util.simpletimetracker.feature_views.extension.getThemedAttrRes
import com.example.util.simpletimetracker.feature_views.extension.setMargins
import com.example.util.simpletimetracker.feature_views.extension.setOnClickWith
import com.example.util.simpletimetracker.feature_views.extension.visible
import com.google.android.material.button.MaterialButton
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

        fun MaterialButton.bindButton(data: Button) {
            text = data.text
            setIconResource(if (data.hasIcon) context.getThemedAttrRes(R.attr.appArrow) else 0)
            val (color, textColor) = getButtonColor(data.isSelected)
            backgroundTintList = ColorStateList.valueOf(color)
            setTextColor(textColor)
            setOnClickWith(data.block, onClick)
        }

        root.tag = item.data.block
        root.setMargins(top = item.marginTopDp)

        btnStatisticsDetailButtonItem.bindButton(item.data)
        btnStatisticsDetailButtonSecondItem.visible = item.dataSecond != null
        item.dataSecond?.let { btnStatisticsDetailButtonSecondItem.bindButton(it) }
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
        val hasIcon: Boolean = false,
    )

    override fun getUniqueId(): Long = data.block.ordinal.toLong()

    override fun isValidType(other: ViewHolderType): Boolean =
        other is ViewData
}