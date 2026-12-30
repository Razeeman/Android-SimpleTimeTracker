package com.example.util.simpletimetracker.feature_statistics_detail.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.util.simpletimetracker.core.base.BaseFragment
import com.example.util.simpletimetracker.feature_dialogs.api.CustomRangeSelectionDialogListener
import com.example.util.simpletimetracker.feature_dialogs.api.DateTimeDialogListener
import com.example.util.simpletimetracker.feature_dialogs.api.DurationDialogListener
import com.example.util.simpletimetracker.feature_dialogs.api.OptionsListDialogListener
import com.example.util.simpletimetracker.feature_dialogs.api.RecordsFilterListener
import com.example.util.simpletimetracker.core.extension.addOnBackPressedListener
import com.example.util.simpletimetracker.core.extension.onItemSwiped
import com.example.util.simpletimetracker.core.extension.setSharedTransitions
import com.example.util.simpletimetracker.core.extension.toViewData
import com.example.util.simpletimetracker.core.utils.InsetConfiguration
import com.example.util.simpletimetracker.core.utils.fragmentArgumentDelegate
import com.example.util.simpletimetracker.core.viewData.RangeSelectionOptionsListItem
import com.example.util.simpletimetracker.domain.extension.orFalse
import com.example.util.simpletimetracker.domain.extension.orZero
import com.example.util.simpletimetracker.domain.record.model.Range
import com.example.util.simpletimetracker.domain.statistics.model.StatisticsDetailSection
import com.example.util.simpletimetracker.domain.statistics.model.StatisticsDetailTagValueSettings
import com.example.util.simpletimetracker.feature_base_adapter.BaseRecyclerAdapter
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.buttonsRow.createButtonsRowAdapterDelegate
import com.example.util.simpletimetracker.feature_base_adapter.divider.createDividerAdapterDelegate
import com.example.util.simpletimetracker.feature_base_adapter.statistics.StatisticsSelectableViewData
import com.example.util.simpletimetracker.feature_base_adapter.statistics.createStatisticsAdapterDelegate
import com.example.util.simpletimetracker.feature_base_adapter.statistics.createStatisticsSelectableAdapterDelegate
import com.example.util.simpletimetracker.feature_date_selection.api.viewDelegate.DateSelectorViewDelegateProvider
import com.example.util.simpletimetracker.feature_statistics_detail.R
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.StatisticsDetailHeaderViewData
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.createStatisticsDetailBarChartAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.createStatisticsDetailButtonAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.createStatisticsDetailCardAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.createStatisticsDetailDayCalendarAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.createStatisticsDetailExpandButtonAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.createStatisticsDetailHeaderAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.createStatisticsDetailHintAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.createStatisticsDetailNextActivitiesAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.createStatisticsDetailPieChartAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.createStatisticsDetailPreviewsAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.createStatisticsDetailProgressBarAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.createStatisticsDetailValueRowAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.createStatisticsDetailSeriesCalendarAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.adapter.createStatisticsDetailSeriesChartAdapterDelegate
import com.example.util.simpletimetracker.feature_statistics_detail.api.StatisticsDetailOptionsListItem
import com.example.util.simpletimetracker.feature_statistics_detail.mapper.mapItems
import com.example.util.simpletimetracker.feature_statistics_detail.mapper.mapToViewData
import com.example.util.simpletimetracker.feature_statistics_detail.model.StatisticsDetailGoalOptionsListItem
import com.example.util.simpletimetracker.feature_statistics_detail.settings.dialog.StatisticsTagValuesSettingsDialogListener
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailPreviewCompositeViewData
import com.example.util.simpletimetracker.feature_statistics_detail.viewData.StatisticsDetailPreviewViewData
import com.example.util.simpletimetracker.feature_statistics_detail.viewModel.StatisticsDetailViewModel
import com.example.util.simpletimetracker.feature_statistics_detail.viewModel.delegate.StatisticsDetailPreviewViewModelDelegate
import com.example.util.simpletimetracker.feature_views.ColorUtils
import com.example.util.simpletimetracker.feature_views.extension.getThemedAttr
import com.example.util.simpletimetracker.feature_views.extension.postDelayed
import com.example.util.simpletimetracker.navigation.params.screen.ARGS_PARAMS
import com.example.util.simpletimetracker.navigation.params.screen.OptionsListParams
import com.example.util.simpletimetracker.navigation.params.screen.RecordsFilterResultParams
import com.example.util.simpletimetracker.navigation.params.screen.StatisticsDetailParams
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import com.example.util.simpletimetracker.feature_statistics_detail.databinding.StatisticsDetailFragmentBinding as Binding

@AndroidEntryPoint
class StatisticsDetailFragment :
    BaseFragment<Binding>(),
    DateTimeDialogListener,
    DurationDialogListener,
    CustomRangeSelectionDialogListener,
    RecordsFilterListener,
    OptionsListDialogListener,
    StatisticsTagValuesSettingsDialogListener {

    override val inflater: (LayoutInflater, ViewGroup?, Boolean) -> Binding =
        Binding::inflate

    override var insetConfiguration: InsetConfiguration =
        InsetConfiguration.ApplyToView { binding.root }

    @Inject
    lateinit var dateSelectorViewDelegateProvider: DateSelectorViewDelegateProvider

    private val viewModel: StatisticsDetailViewModel by viewModels()
    private val dateSelectorViewDelegate by lazy {
        dateSelectorViewDelegateProvider.provide(
            viewModel = viewModel.dateSelectorViewModelDelegate,
            binding = binding.containerDatesSelector,
            fragment = this,
        )
    }

    private val contentAdapter: BaseRecyclerAdapter by lazy {
        BaseRecyclerAdapter(
            createStatisticsDetailHeaderAdapterDelegate(),
            createDividerAdapterDelegate(),
            createStatisticsDetailPreviewsAdapterDelegate(
                onClick = viewModel::onPreviewItemClick,
                onLongClick = viewModel::onPreviewItemLongClick,
            ),
            createStatisticsDetailBarChartAdapterDelegate(
                onBarClick = viewModel::onChartClick,
            ),
            createStatisticsDetailPieChartAdapterDelegate(
                onPieClick = viewModel::onChartClick,
            ),
            createStatisticsDetailDayCalendarAdapterDelegate(),
            createButtonsRowAdapterDelegate(
                onClick = viewModel::onButtonsRowClick,
            ),
            createStatisticsDetailButtonAdapterDelegate(
                onClick = viewModel::onButtonClick,
            ),
            createStatisticsDetailCardAdapterDelegate(
                onClick = throttle(viewModel::onCardClick),
            ),
            createStatisticsDetailValueRowAdapterDelegate(
                onClick = throttle(viewModel::onCardClick),
            ),
            createStatisticsDetailSeriesChartAdapterDelegate(),
            createStatisticsDetailExpandButtonAdapterDelegate(
                onClick = viewModel::onButtonClick,
            ),
            createStatisticsDetailSeriesCalendarAdapterDelegate(
                onClick = throttle(viewModel::onStreaksCalendarClick),
            ),
            createStatisticsDetailProgressBarAdapterDelegate(),
            createStatisticsDetailHintAdapterDelegate(),
            createStatisticsDetailNextActivitiesAdapterDelegate(),
            createStatisticsAdapterDelegate(
                onItemClick = null,
            ),
            createStatisticsSelectableAdapterDelegate(
                onItemClick = viewModel::onStatisticsItemClick,
            ),
        )
    }
    private val params: StatisticsDetailParams by fragmentArgumentDelegate(
        key = ARGS_PARAMS, default = StatisticsDetailParams.Empty,
    )

    override fun initUi(): Unit = with(binding) {
        setPreview()

        setSharedTransitions(
            additionalCondition = { params.transitionName.isNotEmpty() },
            transitionName = params.transitionName,
            sharedView = viewStatisticsDetailItem,
        )

        rvStatisticsDetailContent.adapter = contentAdapter

        dateSelectorViewDelegate.initUi()
    }

    override fun initUx() = with(binding) {
        addOnBackPressedListener {
            // Force show preview otherwise shared transition would brake.
            viewStatisticsDetailItem.isVisible = true
            viewModel.onBackPressed()
        }
        dateSelectorViewDelegate.initUx(
            onOptionsClick = viewModel::onOptionsClick,
            onOptionsLongClick = viewModel::onOptionsLongClick,
        )
        initOnItemSwiped()
    }

    override fun onDateTimeSet(timestamp: Long, tag: String?) {
        viewModel.onDateTimeSet(timestamp, tag)
    }

    override fun onCustomRangeSelected(range: Range) {
        viewModel.onCustomRangeSelected(range)
    }

    override fun onCountSet(count: Long, tag: String?) {
        viewModel.onCountSet(count, tag)
    }

    override fun initViewModel(): Unit = with(viewModel) {
        initialize(params)
        scrollToTop.observe { scrollToTop() } // TODO expand appbar on short list.
        content.observe(::setContent)
        previewViewData.observe(::setPreviewViewData)
        dateSelectorViewDelegate.initViewModel()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onVisible()
    }

    override fun onFilterChanged(result: RecordsFilterResultParams) {
        viewModel.onTypesFilterSelected(result)
    }

    override fun onFilterDismissed(tag: String) {
        viewModel.onTypesFilterDismissed(tag)
    }

    override fun onOptionsItemClick(id: OptionsListParams.Item.Id) {
        when (id) {
            is StatisticsDetailGoalOptionsListItem -> {
                viewModel.onGoalSelected(id)
            }
            is StatisticsDetailOptionsListItem -> {
                viewModel.onOptionsItemClick(id)
            }
            is RangeSelectionOptionsListItem -> {
                viewModel.onRangeSelected(id)
            }
        }
    }

    override fun onStatisticsTagValuesSettingsChanged(result: StatisticsDetailTagValueSettings) {
        viewModel.onTagValuesSettingsChanged(result)
    }

    private fun setPreview() = params.preview?.run {
        val preview = StatisticsDetailPreviewViewData(
            id = 0L,
            type = StatisticsDetailPreviewViewData.Type.FILTER,
            dataType = StatisticsDetailPreviewViewData.DataType.ACTIVITY,
            name = name,
            iconId = iconId?.toViewData(),
            iconColor = null,
            color = color,
            isFiltered = false,
        )

        StatisticsDetailPreviewCompositeViewData(
            data = StatisticsDetailPreviewViewModelDelegate.mapToViewData(
                items = emptyList<ViewHolderType>().mapItems(),
            ),
            preview = StatisticsDetailPreviewCompositeViewData.Preview(
                previewColor = preview.color,
                comparisonPreviewColor = null,
                mainPreview = preview,
            ),
        ).let(::setPreviewViewData)
    }

    private fun setPreviewViewData(viewData: StatisticsDetailPreviewCompositeViewData?) = with(binding) {
        val preview = viewData?.preview?.mainPreview

        if (preview == null) {
            viewStatisticsDetailItem.isVisible = false
            return@with
        } else {
            val firstItem = (rvStatisticsDetailContent.layoutManager as? LinearLayoutManager)
                ?.findFirstCompletelyVisibleItemPosition().orZero()
            viewStatisticsDetailItem.isVisible = true
            // If content is scrolled - prevent app bar from expanding on item visible.
            if (firstItem > 1) {
                appBarStatisticsDetail.setExpanded(false, false)
            }
        }

        viewStatisticsDetailItem.itemName = preview.name
        viewStatisticsDetailItem.itemColor = preview.color
        if (preview.iconId != null) {
            viewStatisticsDetailItem.itemIconVisible = true
            viewStatisticsDetailItem.itemIcon = preview.iconId
        } else {
            viewStatisticsDetailItem.itemIconVisible = false
        }
    }

    private fun scrollToTop() = with(binding) {
        rvStatisticsDetailContent.apply {
            postDelayed(300) {
                appBarStatisticsDetail.setExpanded(true)
                scrollToPosition(0)
            }
        }
    }

    private fun setContent(items: List<ViewHolderType>) = with(binding) {
        fun List<ViewHolderType>.firstSection(): StatisticsDetailSection? {
            return firstNotNullOfOrNull { (it as? StatisticsDetailHeaderViewData)?.section }
        }

        val defaultSection = StatisticsDetailSection.defaultOrder.first()
        val previousSection = contentAdapter.currentList.firstSection() ?: defaultSection
        val firstSection = items.firstSection()
        val resetScroll = firstSection != null && firstSection != previousSection

        // The first visible section can change when its data loads or when the reorder dialog
        // closes. Reset after the list commits so RecyclerView does not anchor to the old section.
        contentAdapter.submitList(items) {
            if (!resetScroll) return@submitList
            appBarStatisticsDetail.setExpanded(true, false)
            rvStatisticsDetailContent.stopScroll()
            (rvStatisticsDetailContent.layoutManager as? LinearLayoutManager)
                ?.scrollToPositionWithOffset(0, 0)
        }
    }

    private fun initOnItemSwiped() = with(binding) {
        fun ViewHolderType.canBeSwiped(): Boolean = this is StatisticsSelectableViewData
        fun Int.changeAlpha(alpha: Float): Int = ColorUtils.changeAlpha(this, alpha)
        fun RecyclerView.ViewHolder.getItemType(): ViewHolderType? =
            adapterPosition.let(contentAdapter::getItemByPosition)

        fun RecyclerView.ViewHolder.isSelectable(): Boolean {
            val itemsCount = contentAdapter.currentList
                .filterIsInstance<StatisticsSelectableViewData>().size
            val currentItem = getItemType()
            return itemsCount > 1 && currentItem?.canBeSwiped().orFalse()
        }

        val context = rvStatisticsDetailContent.context
        rvStatisticsDetailContent.onItemSwiped(
            startIconRes = R.drawable.show,
            endIconRes = R.drawable.hide,
            iconColor = context.getThemedAttr(R.attr.appContrastColor),
            startText = context.getString(R.string.records_filter_exclude_other),
            endText = context.getString(R.string.records_filter_exclude),
            textColor = context.getThemedAttr(R.attr.appContrastColor).changeAlpha(0.3f),
            backgroundColor = context.getThemedAttr(R.attr.appContrastColor).changeAlpha(0.1f),
            getIsSelectable = { it?.isSelectable().orFalse() },
            onSwipedStart = { it?.getItemType()?.let(viewModel::onSwipedStart) },
            onSwipedEnd = { it?.getItemType()?.let(viewModel::onSwipedEnd) },
        )
    }

    companion object {
        fun createBundle(data: StatisticsDetailParams): Bundle = Bundle().apply {
            putParcelable(ARGS_PARAMS, data)
        }
    }
}
