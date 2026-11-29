package com.example.util.simpletimetracker.feature_change_goals.delegate

import androidx.lifecycle.LiveData
import com.example.util.simpletimetracker.core.base.ViewModelDelegate
import com.example.util.simpletimetracker.core.extension.lazySuspend
import com.example.util.simpletimetracker.core.extension.set
import com.example.util.simpletimetracker.core.interactor.CheckExactAlarmPermissionInteractor
import com.example.util.simpletimetracker.core.repo.PermissionRepo
import com.example.util.simpletimetracker.domain.color.model.AppColor
import com.example.util.simpletimetracker.domain.daysOfWeek.model.DayOfWeek
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.domain.recordType.extension.value
import com.example.util.simpletimetracker.domain.recordType.interactor.RecordTypeGoalInteractor
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.feature_change_goals.api.ChangeRecordTypeGoalsViewData
import com.example.util.simpletimetracker.feature_change_goals.api.GoalEditorData
import com.example.util.simpletimetracker.feature_change_goals.api.GoalsViewModelDelegate
import com.example.util.simpletimetracker.feature_change_goals.mapper.GoalsViewDataMapper
import com.example.util.simpletimetracker.feature_change_goals.mapper.toParams
import com.example.util.simpletimetracker.feature_change_goals.viewData.GoalListItem
import com.example.util.simpletimetracker.navigation.Router
import com.example.util.simpletimetracker.navigation.params.action.OpenSystemSettings
import com.example.util.simpletimetracker.navigation.params.screen.GoalEditorDialogParams
import kotlinx.coroutines.launch
import javax.inject.Inject

class GoalsViewModelDelegateImpl @Inject constructor(
    private val router: Router,
    private val recordTypeGoalInteractor: RecordTypeGoalInteractor,
    private val goalsViewDataMapper: GoalsViewDataMapper,
    private val checkExactAlarmPermissionInteractor: CheckExactAlarmPermissionInteractor,
    private val permissionRepo: PermissionRepo,
    private val prefsInteractor: PrefsInteractor,
) : GoalsViewModelDelegate, ViewModelDelegate() {

    override val goalsViewData: LiveData<ChangeRecordTypeGoalsViewData> by lazySuspend {
        loadGoalsViewData()
    }

    private var newGoalsState: List<GoalListItem> = emptyList()
    private var notificationsHintVisible: Boolean = false
    private var goalColor: AppColor? = null

    // Unsaved goals all have an id of 0, so negative keys uniquely identify them in the UI.
    private var nextNewGoalKey = -1L

    override fun onNotificationsHintClick() {
        router.execute(OpenSystemSettings.Notifications)
    }

    override fun onGoalAdd() {
        router.navigate(GoalEditorDialogParams())
    }

    override fun onGoalEdit(item: ChangeRecordTypeGoalsViewData.GoalViewData) {
        val goal = newGoalsState.find { it.key == item.key }?.goal ?: return
        val params = GoalEditorDialogParams(key = item.key, goal = goal.toParams())
        router.navigate(params)
    }

    override fun onGoalApply(key: Long?, goal: GoalEditorData, anchor: Any) {
        val previous = key?.let { selectedKey -> newGoalsState.find { it.key == selectedKey } ?: return }
        if (previous?.goal == goal) return

        newGoalsState = if (previous == null) {
            newGoalsState + GoalListItem(key = nextNewGoalKey--, id = 0L, goal = goal)
        } else {
            newGoalsState.map { if (it.key == key) it.copy(goal = goal) else it }
        }
        updateGoalsViewData()

        if (goal.type is RecordTypeGoal.Type.Duration && previous?.goal?.type != goal.type) {
            checkExactAlarmPermissionInteractor.execute(anchor)
        }
    }

    override fun onGoalRemove(key: Long) {
        if (newGoalsState.none { it.key == key }) return
        newGoalsState = newGoalsState.filterNot { it.key == key }
        updateGoalsViewData()
    }

    override fun updateGoalColor(color: AppColor) {
        if (goalColor == color) return
        goalColor = color
        updateGoalsViewData()
    }

    override fun onGoalsVisible() {
        val visible = !permissionRepo.areNotificationsEnabled()
        if (notificationsHintVisible == visible) return
        notificationsHintVisible = visible
        updateGoalsViewData()
    }

    override suspend fun saveGoals(id: RecordTypeGoal.IdData): List<Long> {
        val goalsToSave = newGoalsState.filter { it.goal.type.value > 0L }
        val storedGoalIds = getGoals(id)
            .map(RecordTypeGoal::id)
            .filterNot { it == 0L }.toSet()
        val keptGoalIds = goalsToSave.map(GoalListItem::id).toSet()
        val removedGoalIds = (storedGoalIds - keptGoalIds).sorted()

        goalsToSave.forEach { state ->
            val goal = state.goal
            val data = RecordTypeGoal(
                id = state.id,
                idData = id,
                range = goal.range,
                type = goal.type,
                subtype = goal.subtype,
                daysOfWeek = goal.daysOfWeek
                    .takeIf { goal.range is RecordTypeGoal.Range.Daily }
                    .orEmpty(),
            )
            recordTypeGoalInteractor.add(data)
        }
        removedGoalIds.forEach { recordTypeGoalInteractor.remove(it) }

        return removedGoalIds
    }

    override suspend fun initialize(id: RecordTypeGoal.IdData) {
        newGoalsState = sortGoals(getGoals(id)).map { goal ->
            GoalListItem(
                key = goal.id,
                id = goal.id,
                goal = GoalEditorData(
                    range = goal.range,
                    type = goal.type,
                    subtype = goal.subtype,
                    daysOfWeek = goal.daysOfWeek
                        .takeIf { goal.range is RecordTypeGoal.Range.Daily }
                        ?: DayOfWeek.entries.toSet(),
                ),
            )
        }
        nextNewGoalKey = -1L
        updateGoalsViewData()
    }

    private suspend fun getGoals(id: RecordTypeGoal.IdData): List<RecordTypeGoal> {
        return when (id) {
            is RecordTypeGoal.IdData.Type -> recordTypeGoalInteractor.getByType(id.value)
            is RecordTypeGoal.IdData.Category -> recordTypeGoalInteractor.getByCategory(id.value)
            is RecordTypeGoal.IdData.Tag -> recordTypeGoalInteractor.getByTag(id.value)
        }
    }

    private fun sortGoals(goals: List<RecordTypeGoal>): List<RecordTypeGoal> {
        val rangeOrder = GoalsViewDataMapper.goalRangeOrder
        return goals.sortedWith(
            compareBy<RecordTypeGoal> { rangeOrder.indexOf(it.range) }
                .thenBy {
                    when (it.type) {
                        is RecordTypeGoal.Type.Duration -> 0
                        is RecordTypeGoal.Type.Count -> 1
                    }
                }
                .thenBy(RecordTypeGoal::value)
                .thenBy(RecordTypeGoal::id),
        )
    }

    private fun updateGoalsViewData() = delegateScope.launch {
        goalsViewData.set(loadGoalsViewData())
    }

    private suspend fun loadGoalsViewData(): ChangeRecordTypeGoalsViewData {
        return goalsViewDataMapper.mapGoalsState(
            goalsState = newGoalsState,
            notificationsHintVisible = notificationsHintVisible,
            goalColor = goalColor,
            firstDayOfWeek = prefsInteractor.getFirstDayOfWeek(),
            isDarkTheme = prefsInteractor.getDarkMode(),
        )
    }
}