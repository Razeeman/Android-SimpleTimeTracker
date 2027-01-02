package com.example.util.simpletimetracker.feature_widget.goals

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import androidx.annotation.MainThread
import com.example.util.simpletimetracker.core.extension.allowDiskRead
import com.example.util.simpletimetracker.core.extension.allowVmViolations
import com.example.util.simpletimetracker.core.extension.goAsync
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.feature_widget.goals.interactor.WidgetGoalViewDataInteractor
import com.example.util.simpletimetracker.feature_widget.goals.viewData.WidgetGoalViewData
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class WidgetSingleGoalProvider : AppWidgetProvider() {

    @Inject
    lateinit var prefs: PrefsInteractor

    @Inject
    lateinit var goals: WidgetGoalViewDataInteractor

    @Inject
    lateinit var factory: WidgetSingleGoalRemoteViewsFactory

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isNotEmpty()) launchAsync { refresh(manager, ids) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        options: Bundle,
    ) {
        launchAsync { refresh(manager, intArrayOf(id)) }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        launchAsync { remove(ids) }
    }

    @MainThread
    private suspend fun refresh(manager: AppWidgetManager, ids: IntArray) {
        val goalIds = ids.associateWith { prefs.getSingleGoalWidget(it) }
        val elapsed = SystemClock.elapsedRealtime()
        val items = goals.getGoalData(goalIds.values.filterNotNull().toSet())
        val transparency = prefs.getWidgetBackgroundTransparencyPercent()
        goalIds.forEach { (id, goalId) ->
            update(
                manager = manager,
                id = id,
                item = items[goalId],
                elapsed = elapsed,
                transparency = transparency,
            )
        }
    }

    @MainThread
    private suspend fun remove(ids: IntArray) {
        ids.forEach { prefs.removeSingleGoalWidget(it) }
    }

    private fun update(
        manager: AppWidgetManager,
        id: Int,
        item: WidgetGoalViewData?,
        elapsed: Long,
        transparency: Long,
    ) {
        val views = allowDiskRead {
            allowVmViolations {
                factory.getViews(
                    id = id,
                    options = manager.getAppWidgetOptions(id),
                    item = item,
                    elapsed = elapsed,
                    transparency = transparency,
                )
            }
        }
        manager.updateAppWidget(id, views)
    }

    private fun launchAsync(block: suspend () -> Unit) {
        goAsync {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.e(error, "Failed to update single goal widgets")
            }
        }
    }
}
