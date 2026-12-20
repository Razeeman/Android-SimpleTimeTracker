package com.example.util.simpletimetracker.feature_change_goals.view

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.WindowManager
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.viewModels
import com.example.util.simpletimetracker.core.base.BaseBottomSheetFragment
import com.example.util.simpletimetracker.core.extension.findListeners
import com.example.util.simpletimetracker.core.extension.setSkipCollapsed
import com.example.util.simpletimetracker.core.utils.getNavBarAndKeyboardInsetsBottom
import com.example.util.simpletimetracker.feature_base_adapter.BaseRecyclerAdapter
import com.example.util.simpletimetracker.feature_base_adapter.dayOfWeek.createDayOfWeekAdapterDelegate
import com.example.util.simpletimetracker.feature_change_goals.api.GoalEditorDialogListener
import com.example.util.simpletimetracker.feature_change_goals.viewData.GoalEditorViewData
import com.example.util.simpletimetracker.feature_change_goals.viewModel.GoalEditorViewModel
import com.example.util.simpletimetracker.feature_dialogs.api.DurationDialogListener
import com.example.util.simpletimetracker.feature_views.extension.setOnClick
import com.example.util.simpletimetracker.navigation.params.screen.ARGS_PARAMS
import com.example.util.simpletimetracker.navigation.params.screen.GoalEditorDialogParams
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import dagger.hilt.android.AndroidEntryPoint
import com.example.util.simpletimetracker.feature_change_goals.databinding.GoalEditorDialogFragmentBinding as Binding

@AndroidEntryPoint
class GoalEditorDialogFragment : BaseBottomSheetFragment<Binding>(), DurationDialogListener {

    override val inflater: (LayoutInflater, ViewGroup?, Boolean) -> Binding = Binding::inflate

    private val viewModel: GoalEditorViewModel by viewModels()

    private val daysAdapter by lazy {
        BaseRecyclerAdapter(
            createDayOfWeekAdapterDelegate(viewModel::onDaySelected),
        )
    }

    private var goalEditorListener: GoalEditorDialogListener? = null
    private var resultDelivered = false

    override fun onAttach(context: Context) {
        super.onAttach(context)
        goalEditorListener = context.findListeners<GoalEditorDialogListener>().lastOrNull()
    }

    override fun initDialog() {
        setSkipCollapsed()
        // The dialog owns this window and discards it on dismissal, so there's no mode to restore.
        dialog?.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    }

    // Keep Save accessible while the keyboard is open for the count field.
    override fun getBottomInset(insets: WindowInsetsCompat): Int {
        return insets.getNavBarAndKeyboardInsetsBottom()
    }

    override fun initUi() = with(binding) {
        rvChangeRecordTypeGoalDays.apply {
            itemAnimator = null
            layoutManager = FlexboxLayoutManager(context).apply {
                flexDirection = FlexDirection.ROW
                justifyContent = JustifyContent.CENTER
                flexWrap = FlexWrap.NOWRAP
            }
            adapter = daysAdapter
        }

        spinnerRecordTypeGoalRange.setProcessSameItemSelection(false)
        spinnerRecordTypeGoalType.setProcessSameItemSelection(false)
    }

    override fun initUx() = with(binding) {
        spinnerRecordTypeGoalRange.onPositionSelected = viewModel::onRangeSelected
        spinnerRecordTypeGoalType.onPositionSelected = viewModel::onTypeSelected
        fieldRecordTypeGoalRange.setOnClick(spinnerRecordTypeGoalRange::performClick)
        fieldRecordTypeGoalType.setOnClick(spinnerRecordTypeGoalType::performClick)
        fieldChangeRecordTypeGoalDuration.setOnClick(viewModel::onDurationClick)

        btnChangeRecordTypeGoalSubtype.listener = viewModel::onSubtypeSelected
        etChangeRecordTypeGoalCountValue.doAfterTextChanged { viewModel.onCountChanged(it.toString()) }

        btnGoalEditorSave.setOnClick(::applyGoal)
        btnChangeRecordTypeGoalDelete.setOnClick(::deleteGoal)
    }

    override fun initViewModel() {
        viewModel.deleteIconVisibility.observe(binding.btnChangeRecordTypeGoalDelete::isVisible::set)
        viewModel.viewData.observe(::updateViewData)
    }

    override fun onDurationSet(durationSeconds: Long, tag: String?) {
        viewModel.onDurationSet(
            tag = tag,
            duration = durationSeconds,
        )
    }

    private fun updateViewData(
        data: GoalEditorViewData,
    ) = with(binding) {
        spinnerRecordTypeGoalRange.setData(
            items = data.rangeItems,
            selectedPosition = data.rangeSelectedPosition,
        )
        val rangeText = data.rangeItems
            .getOrNull(data.rangeSelectedPosition)?.text.orEmpty()
        tvChangeRecordTypeGoalRange.text = rangeText
        fieldRecordTypeGoalRange.contentDescription = rangeText

        spinnerRecordTypeGoalType.setData(
            items = data.typeItems,
            selectedPosition = data.typeSelectedPosition,
        )
        val typeText = data.typeItems
            .getOrNull(data.typeSelectedPosition)?.text.orEmpty()
        tvChangeRecordTypeGoalType.text = typeText
        fieldRecordTypeGoalType.contentDescription = typeText
        val typeSelectable = data.typeItems.size > 1
        fieldRecordTypeGoalType.isEnabled = typeSelectable
        arrowChangeRecordTypeGoalType.isVisible = typeSelectable

        when (data.type) {
            GoalEditorViewData.Type.Duration -> {
                tvChangeRecordTypeGoalDurationValue.text = data.duration
                fieldChangeRecordTypeGoalDuration.isVisible = true
                inputChangeRecordTypeGoalCount.isInvisible = true
            }
            GoalEditorViewData.Type.Count -> {
                val editText = etChangeRecordTypeGoalCountValue
                val countText = viewModel.countText
                if (editText.text.toString() != countText) {
                    val selection = editText.selectionStart.coerceAtLeast(0)
                    editText.setText(countText)
                    editText.setSelection(selection.coerceAtMost(countText.length))
                }
                fieldChangeRecordTypeGoalDuration.isInvisible = true
                inputChangeRecordTypeGoalCount.isVisible = true
            }
        }

        rvChangeRecordTypeGoalDays.isVisible = data.daysOfWeek.isNotEmpty()
        daysAdapter.replace(data.daysOfWeek)

        btnChangeRecordTypeGoalSubtype.replace(data.subtypeItems)
    }

    private fun applyGoal() {
        if (resultDelivered) return
        val listener = goalEditorListener ?: return
        val goal = viewModel.getGoalToApply() ?: return
        resultDelivered = true
        listener.onGoalApplied(viewModel.getGoalKey(), goal)
        dismiss()
    }

    private fun deleteGoal() {
        if (resultDelivered) return
        val listener = goalEditorListener ?: return
        val key = viewModel.getGoalKey() ?: return
        resultDelivered = true
        listener.onGoalDeleted(key)
        dismiss()
    }

    companion object {
        fun createBundle(data: GoalEditorDialogParams) = Bundle().apply {
            putParcelable(ARGS_PARAMS, data)
        }
    }
}
