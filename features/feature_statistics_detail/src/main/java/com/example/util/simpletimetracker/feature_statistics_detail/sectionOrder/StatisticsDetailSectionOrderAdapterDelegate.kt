package com.example.util.simpletimetracker.feature_statistics_detail.sectionOrder

import com.example.util.simpletimetracker.domain.statistics.model.StatisticsDetailSection
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.createRecyclerBindingAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.databinding.ItemStatisticsDetailSectionOrderBinding as Binding
import com.example.util.simpletimetracker.feature_statistics_detail.sectionOrder.StatisticsDetailSectionOrderViewData as ViewData

internal fun createStatisticsDetailSectionOrderAdapterDelegate() =
    createRecyclerBindingAdapterDelegate<ViewData, Binding>(Binding::inflate) { binding, item, _ ->
        item as ViewData

        with(binding) {
            root.contentDescription = root.context.getString(item.titleRes)
            tvSectionTitle.setText(item.titleRes)
        }
    }

internal data class StatisticsDetailSectionOrderViewData(
    val section: StatisticsDetailSection,
    val titleRes: Int,
) : ViewHolderType {

    override fun getUniqueId(): Long = section.hashCode().toLong()

    override fun isValidType(other: ViewHolderType): Boolean = other is ViewData
}
