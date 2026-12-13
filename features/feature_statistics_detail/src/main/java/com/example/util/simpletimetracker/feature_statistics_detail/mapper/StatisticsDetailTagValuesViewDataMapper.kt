package com.example.util.simpletimetracker.feature_statistics_detail.mapper

import com.example.util.simpletimetracker.core.extension.removeTrailingZeroes
import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.domain.base.DurationFormat
import com.example.util.simpletimetracker.domain.statistics.model.RangeLength
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.buttonsRow.ButtonsRowItemViewData
import com.example.util.simpletimetracker.feature_statistics_detail.R
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailBarChartViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailBlock
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailButtonViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailHintViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailValueRowViewData
import com.example.util.simpletimetracker.feature_statistics_detail.conts.TAG_VALUE_PRECISION
import com.example.util.simpletimetracker.feature_statistics_detail.model.ChartBarDataDuration
import com.example.util.simpletimetracker.feature_statistics_detail.model.ChartGrouping
import com.example.util.simpletimetracker.feature_statistics_detail.model.ChartLength
import com.example.util.simpletimetracker.feature_statistics_detail.model.ChartMode
import com.example.util.simpletimetracker.domain.statistics.model.ChartValueMode
import javax.inject.Inject

class StatisticsDetailTagValuesViewDataMapper @Inject constructor(
    private val resourceRepo: ResourceRepo,
    private val statisticsDetailViewDataMapper: StatisticsDetailViewDataMapper,
) {

    fun mapTagValueChartViewData(
        data: List<ChartBarDataDuration>,
        prevData: List<ChartBarDataDuration>,
        rangeLength: RangeLength,
        availableChartGroupings: List<ChartGrouping>,
        appliedChartGrouping: ChartGrouping,
        availableChartLengths: List<ChartLength>,
        appliedChartLength: ChartLength,
        chartMode: ChartMode.TAG_VALUE,
        chartValueMode: ChartValueMode,
        yAxisZoomed: Boolean,
        valueSuffix: String,
        durationFormat: DurationFormat,
        showSeconds: Boolean,
        isDarkTheme: Boolean,
    ): List<ViewHolderType> {
        val items = mutableListOf<ViewHolderType>()

        val chartData = statisticsDetailViewDataMapper.mapChartData(
            data = data,
            goals = emptyList(), // Don't show goal.
            rangeLength = rangeLength,
            chartMode = chartMode,
            yAxisZoomed = yAxisZoomed,
            showSelectedBarOnStart = true,
            useSingleColor = true,
            drawRoundCaps = true,
        )
        val rangeAverages = statisticsDetailViewDataMapper.mapRangeAverages(
            block = StatisticsDetailBlock.TagValuesRangeAverages,
            nonEmptyBlock = StatisticsDetailBlock.TagValuesRangeAveragesNonEmpty,
            data = data,
            prevData = prevData,
            compareData = emptyList(),
            showComparison = false,
            rangeLength = rangeLength,
            chartGrouping = appliedChartGrouping,
            chartMode = chartMode,
            durationFormat = durationFormat,
            showSeconds = showSeconds,
            isDarkTheme = isDarkTheme,
        )
        val chartGroupingViewData = statisticsDetailViewDataMapper.mapToChartGroupingViewData(
            availableChartGroupings = availableChartGroupings,
            appliedChartGrouping = appliedChartGrouping,
        )
        val chartLengthViewData = statisticsDetailViewDataMapper.mapToChartLengthViewData(
            availableChartLengths = availableChartLengths,
            appliedChartLength = appliedChartLength,
        )

        if (chartData != null) {
            if (valueSuffix.isNotEmpty()) {
                items += StatisticsDetailHintViewData(
                    block = StatisticsDetailBlock.TagValuesHint,
                    text = valueSuffix,
                    compact = true,
                )
            }
            items += StatisticsDetailBarChartViewData(
                block = StatisticsDetailBlock.TagValuesChartData,
                singleColor = null, // Replaced later.
                marginTopDp = 0,
                showEmptyState = false,
                data = chartData,
            )
        }

        if (chartGroupingViewData.size > 1) {
            items += ButtonsRowItemViewData(
                block = StatisticsDetailBlock.TagValuesChartGrouping,
                marginTopDp = 4,
                data = chartGroupingViewData,
            )
        }

        if (chartLengthViewData.isNotEmpty()) {
            items += ButtonsRowItemViewData(
                block = StatisticsDetailBlock.TagValuesChartLength,
                marginTopDp = getTopMargin(items),
                data = chartLengthViewData,
            )
        }

        items += mapTagValuesSettingsItem(
            marginTopDp = getTopMargin(items),
        )

        items += rangeAverages

        if (chartData != null) {
            items += mapTagValueSummary(data, chartValueMode)
        }

        return items
    }

    private fun mapTagValueSummary(
        data: List<ChartBarDataDuration>,
        chartValueMode: ChartValueMode,
    ): List<StatisticsDetailValueRowViewData> {
        val emptyValue by lazy { resourceRepo.getString(R.string.statistics_detail_empty) }
        val barValues = data.mapNotNull { bar -> bar.totalDuration }

        fun formatValue(value: Long?): String {
            return value?.toFloat()?.div(TAG_VALUE_PRECISION)?.toString()?.removeTrailingZeroes() ?: emptyValue
        }

        return buildList {
            add(
                StatisticsDetailValueRowViewData(
                    block = StatisticsDetailBlock.TagValuesMin,
                    label = resourceRepo.getString(R.string.records_filter_duration_min),
                    value = formatValue(barValues.minOrNull()),
                ),
            )
            if (chartValueMode != ChartValueMode.AVERAGE) {
                add(
                    StatisticsDetailValueRowViewData(
                        block = StatisticsDetailBlock.TagValuesTotal,
                        label = resourceRepo.getString(R.string.statistics_detail_total_duration),
                        value = formatValue(barValues.takeIf { it.isNotEmpty() }?.sum()),
                    ),
                )
            }
            add(
                StatisticsDetailValueRowViewData(
                    block = StatisticsDetailBlock.TagValuesMax,
                    label = resourceRepo.getString(R.string.records_filter_duration_max),
                    value = formatValue(barValues.maxOrNull()),
                ),
            )
        }
    }

    private fun mapTagValuesSettingsItem(
        marginTopDp: Int,
    ): ViewHolderType {
        return StatisticsDetailButtonViewData(
            marginTopDp = marginTopDp,
            data = StatisticsDetailButtonViewData.Button(
                block = StatisticsDetailBlock.TagValuesSettings,
                text = resourceRepo.getString(R.string.shortcut_navigation_settings),
                isSelected = false,
            ),
            dataSecond = null,
        )
    }

    private fun getTopMargin(currentItems: List<ViewHolderType>): Int {
        // Update margin top depending on if it has buttons before.
        val hasButtonsBefore = currentItems.lastOrNull() is ButtonsRowItemViewData
        return if (hasButtonsBefore) -10 else 4
    }
}