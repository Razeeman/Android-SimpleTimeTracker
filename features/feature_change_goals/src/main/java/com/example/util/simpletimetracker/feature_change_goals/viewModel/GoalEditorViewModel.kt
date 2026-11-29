package com.example.util.simpletimetracker.feature_change_goals.viewModel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.util.simpletimetracker.core.base.BaseViewModel
import com.example.util.simpletimetracker.core.extension.lazySuspend
import com.example.util.simpletimetracker.core.extension.set
import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.domain.extension.addOrRemove
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal.Range
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal.Type
import com.example.util.simpletimetracker.feature_base_adapter.buttonsRow.view.ButtonsRowViewData
import com.example.util.simpletimetracker.feature_base_adapter.dayOfWeek.DayOfWeekViewData
import com.example.util.simpletimetracker.feature_change_goals.R
import com.example.util.simpletimetracker.feature_change_goals.api.GoalEditorData
import com.example.util.simpletimetracker.feature_change_goals.mapper.GoalsViewDataMapper
import com.example.util.simpletimetracker.feature_change_goals.mapper.toModel
import com.example.util.simpletimetracker.feature_change_goals.mapper.toParams
import com.example.util.simpletimetracker.feature_change_goals.viewData.ChangeRecordTypeGoalSubtypeViewData
import com.example.util.simpletimetracker.feature_change_goals.viewData.GoalEditorViewData
import com.example.util.simpletimetracker.navigation.Router
import com.example.util.simpletimetracker.navigation.params.notification.SnackBarParams
import com.example.util.simpletimetracker.navigation.params.screen.ARGS_PARAMS
import com.example.util.simpletimetracker.navigation.params.screen.DurationDialogParams
import com.example.util.simpletimetracker.navigation.params.screen.GoalEditorDialogParams
import com.example.util.simpletimetracker.navigation.params.screen.RecordTypeGoalParams
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GoalEditorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val prefsInteractor: PrefsInteractor,
    private val router: Router,
    private val resourceRepo: ResourceRepo,
    private val goalsViewDataMapper: GoalsViewDataMapper,
) : BaseViewModel() {

    val viewData: LiveData<GoalEditorViewData> by lazySuspend { loadViewData() }
    val deleteIconVisibility: LiveData<Boolean> by lazy { MutableLiveData(params.key != null) }

    private val params: GoalEditorDialogParams = savedStateHandle[ARGS_PARAMS]
        ?: GoalEditorDialogParams()
    private val initialGoal = params.goal.toModel()
    private var editorData: GoalEditorData = savedStateHandle.get<RecordTypeGoalParams>(DRAFT_TAG)
        ?.toModel() ?: initialGoal

    private var countText: String
        get() {
            return savedStateHandle[COUNT_TEXT_TAG]
                ?: (initialGoal.type as? Type.Count)?.value
                    ?.takeIf { it > 0L }?.toString().orEmpty()
        }
        set(value) {
            savedStateHandle[COUNT_TEXT_TAG] = value
        }

    fun onRangeSelected(position: Int) {
        val newRange = goalsViewDataMapper.toGoalRange(position)
        val current = editorData
        val needToResetType = newRange is Range.Session && current.type is Type.Count
        val newType = if (needToResetType) Type.Duration(0) else current.type
        if (needToResetType) countText = ""
        changeGoal(current.copy(range = newRange, type = newType))
    }

    fun onTypeSelected(position: Int) {
        val current = editorData
        if (current.range == Range.Session) return
        val type = goalsViewDataMapper.toGoalType(position)
        if (current.type::class == type::class) return
        countText = ""
        changeGoal(current.copy(type = type))
    }

    fun onSubtypeSelected(viewData: ButtonsRowViewData) {
        val current = editorData
        if (viewData !is ChangeRecordTypeGoalSubtypeViewData) return
        if (current.subtype::class == viewData.subtype::class) return
        changeGoal(current.copy(subtype = viewData.subtype))
    }

    fun onDaySelected(viewData: DayOfWeekViewData) {
        val current = editorData
        if (current.range != Range.Daily) return
        val newDays = current.daysOfWeek.addOrRemove(viewData.dayOfWeek)
        changeGoal(current.copy(daysOfWeek = newDays))
    }

    fun onCountChanged(value: String) {
        if (editorData.type !is Type.Count || countText == value) return
        countText = value
    }

    // TODO CHANGE GOAL change summary item background to be more similar to stat item on goals tab
    fun onDurationClick() {
        val current = editorData
        if (current.type !is Type.Duration) return
        val data = DurationDialogParams(
            tag = DURATION_DIALOG_TAG,
            value = DurationDialogParams.Value.DurationSeconds(current.type.value),
            hideDisableButton = true,
        )
        router.navigate(data)
    }

    fun onDurationSet(tag: String?, duration: Long) {
        if (tag != DURATION_DIALOG_TAG || editorData.type !is Type.Duration) return
        changeGoal(editorData.copy(type = Type.Duration(duration)))
    }

    fun getGoalToApply(): GoalEditorData? {
        val current = editorData
        val type = when (val draftType = current.type) {
            is Type.Duration -> draftType
            is Type.Count -> countText.toLongOrNull()?.let(Type::Count)
        }
        if (type == null || type.value <= 0L) {
            router.show(
                SnackBarParams(
                    message = resourceRepo.getString(R.string.change_record_type_goal_invalid_target),
                    duration = SnackBarParams.Duration.Short,
                    inDialog = true,
                ),
            )
            return null
        }
        return current.copy(type = type)
    }

    fun getGoalKey(): Long? {
        return params.key
    }

    private fun changeGoal(value: GoalEditorData) {
        if (editorData == value) return
        editorData = value
        savedStateHandle[DRAFT_TAG] = value.toParams()
        updateViewData()
    }

    private fun updateViewData() = viewModelScope.launch {
        viewData.set(loadViewData())
    }

    private suspend fun loadViewData(): GoalEditorViewData {
        return goalsViewDataMapper.mapGoalEditorViewData(
            state = editorData,
            countText = countText,
            isDarkTheme = prefsInteractor.getDarkMode(),
            firstDayOfWeek = prefsInteractor.getFirstDayOfWeek(),
        )
    }

    companion object {
        private const val DRAFT_TAG = "draft"
        private const val COUNT_TEXT_TAG = "count_text"
        private const val DURATION_DIALOG_TAG = "goal_editor_duration"
    }
}
