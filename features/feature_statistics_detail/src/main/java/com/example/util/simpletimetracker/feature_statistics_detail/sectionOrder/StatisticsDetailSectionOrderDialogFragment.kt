package com.example.util.simpletimetracker.feature_statistics_detail.sectionOrder

import android.content.DialogInterface
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.util.simpletimetracker.core.base.BaseBottomSheetFragment
import com.example.util.simpletimetracker.core.extension.blockContentScrollByPosition
import com.example.util.simpletimetracker.core.extension.onItemMoved
import com.example.util.simpletimetracker.core.extension.setSkipCollapsed
import com.example.util.simpletimetracker.feature_base_adapter.BaseRecyclerAdapter
import com.example.util.simpletimetracker.feature_views.extension.setOnClick
import com.example.util.simpletimetracker.feature_statistics_detail.databinding.StatisticsDetailSectionOrderDialogFragmentBinding as Binding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class StatisticsDetailSectionOrderDialogFragment : BaseBottomSheetFragment<Binding>() {

    override val inflater: (LayoutInflater, ViewGroup?, Boolean) -> Binding =
        Binding::inflate

    private val sectionAdapter: BaseRecyclerAdapter by lazy {
        BaseRecyclerAdapter(
            createStatisticsDetailSectionOrderAdapterDelegate(),
        )
    }
    private val viewModel: StatisticsDetailSectionOrderViewModel by viewModels()

    override fun initDialog() {
        setSkipCollapsed()
    }

    override fun initUi() = with(binding) {
        rvStatisticsDetailSectionOrder.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = sectionAdapter
        }
        blockContentScrollByPosition(rvStatisticsDetailSectionOrder)
    }

    override fun initUx() = with(binding) {
        btnStatisticsDetailSectionOrderDefault.setOnClick(viewModel::onDefaultClick)
        initOnItemMoved()
    }

    override fun initViewModel() {
        viewModel.viewData.observe(sectionAdapter::replace)
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        viewModel.onDismiss()
    }

    private fun initOnItemMoved() {
        binding.rvStatisticsDetailSectionOrder.onItemMoved(
            dragDirections = ItemTouchHelper.UP or ItemTouchHelper.DOWN,
            onMoved = { items, _, _ -> viewModel.onItemsMoved(items) },
        )
    }
}
