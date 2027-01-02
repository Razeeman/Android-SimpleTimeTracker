package com.example.util.simpletimetracker.feature_widget.goals.settings

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.util.simpletimetracker.core.base.BaseViewModel
import com.example.util.simpletimetracker.core.extension.lazySuspend
import com.example.util.simpletimetracker.core.extension.set
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.domain.widget.interactor.WidgetInteractor
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_widget.goals.interactor.WidgetGoalViewDataInteractor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WidgetSingleGoalConfigureViewModel @Inject constructor(
    private val widgetGoalViewDataInteractor: WidgetGoalViewDataInteractor,
    private val prefsInteractor: PrefsInteractor,
    private val widgetInteractor: WidgetInteractor,
) : BaseViewModel() {

    lateinit var extra: WidgetSingleGoalConfigureExtra

    val content: LiveData<List<ViewHolderType>> by lazySuspend(::loadViewData)
    val handled: LiveData<Int> = MutableLiveData()

    private var configuring = false

    fun onItemClick(item: WidgetSingleGoalViewData) {
        if (configuring) return
        configuring = true
        viewModelScope.launch {
            prefsInteractor.setSingleGoalWidget(
                widgetId = extra.widgetId,
                goalId = item.goalId,
            )
            widgetInteractor.updateSingleGoalWidget(extra.widgetId)
            handled.set(extra.widgetId)
        }
    }

    private suspend fun loadViewData(): List<WidgetSingleGoalViewData> {
        return widgetGoalViewDataInteractor.getSelectionViewData()
    }
}
