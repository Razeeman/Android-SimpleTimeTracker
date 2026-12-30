package com.example.util.simpletimetracker.feature_statistics_detail.adapter

import androidx.annotation.ColorInt
import com.example.util.simpletimetracker.domain.base.Coordinates
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.createRecyclerBindingAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.customView.SeriesCalendarView
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailSeriesCalendarViewData as ViewData
import com.example.util.simpletimetracker.feature_statistics_detail.databinding.StatisticsDetailSeriesCalendarItemBinding as Binding

fun createStatisticsDetailSeriesCalendarAdapterDelegate(
    onClick: (StatisticsDetailSeriesCalendarClick) -> Unit,
) = createRecyclerBindingAdapterDelegate<ViewData, Binding>(
    Binding::inflate,
) { binding, item, _ ->

    with(binding.root) {
        item as ViewData

        item.color?.let(::setCellColor)
        setData(item.data, item.rowsCount)
        setClickListener { cell, coordinates ->
            onClick(
                StatisticsDetailSeriesCalendarClick(
                    cell = cell,
                    block = item.block,
                    coordinates = coordinates,
                ),
            )
        }
    }
}

data class StatisticsDetailSeriesCalendarViewData(
    val block: StatisticsDetailBlock,
    @ColorInt val color: Int?,
    val data: List<SeriesCalendarView.ViewData>,
    val rowsCount: Int,
) : ViewHolderType {

    override fun getUniqueId(): Long = block.ordinal.toLong()

    override fun isValidType(other: ViewHolderType): Boolean = other is ViewData
}

data class StatisticsDetailSeriesCalendarClick(
    val cell: SeriesCalendarView.ViewData,
    val block: StatisticsDetailBlock,
    val coordinates: Coordinates,
)
