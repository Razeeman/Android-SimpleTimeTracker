package com.example.util.simpletimetracker.feature_widget.goals

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import com.example.util.simpletimetracker.core.extension.allowDiskRead
import com.example.util.simpletimetracker.core.extension.allowVmViolations
import com.example.util.simpletimetracker.core.extension.goAsync
import com.example.util.simpletimetracker.domain.extension.orZero
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.feature_widget.goals.interactor.WidgetGoalsViewDataInteractor
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class WidgetGoalsProvider : AppWidgetProvider() {

    @Inject
    @ApplicationContext
    lateinit var context: Context

    @Inject
    lateinit var widgetGoalsViewDataInteractor: WidgetGoalsViewDataInteractor

    @Inject
    lateinit var prefsInteractor: PrefsInteractor

    @Inject
    lateinit var widgetGoalsRemoteViewsFactory: WidgetGoalsRemoteViewsFactory

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val shift = when (intent.action) {
            ACTION_PREVIOUS_PAGE -> -1
            ACTION_REFRESH -> 0
            ACTION_NEXT_PAGE -> 1
            else -> return
        }
        val id = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            launchAsync { refresh(intArrayOf(id), shift) }
        }
    }

    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
    ) {
        if (ids.isNotEmpty()) launchAsync { refresh(ids) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        options: Bundle,
    ) {
        launchAsync { refresh(intArrayOf(id)) }
    }

    override fun onDeleted(
        context: Context,
        ids: IntArray,
    ) {
        ids.forEach { pending.remove(it) }
        launchAsync {
            ids.forEach { id ->
                pageMutex.withLock { prefsInteractor.removeGoalsWidgetPage(id) }
            }
        }
    }

    private suspend fun refresh(ids: IntArray, shift: Int = 0) {
        val requests = ids.associateWith { id ->
            val currentShift = pending[id]?.shift.orZero()
            Request(currentShift + shift).also { pending[id] = it }
        }
        try {
            val elapsed = SystemClock.elapsedRealtime()
            val data = widgetGoalsViewDataInteractor.getGoalsData()
            val transparency = prefsInteractor.getWidgetBackgroundTransparencyPercent()
            val manager = AppWidgetManager.getInstance(context)
            requests.forEach { (id, request) ->
                pageMutex.withLock {
                    if (pending[id] !== request) return@withLock
                    val page = prefsInteractor.getGoalsWidgetPage(id)
                    if (pending[id] !== request) return@withLock
                    val rendered = allowDiskRead {
                        allowVmViolations {
                            widgetGoalsRemoteViewsFactory.getViews(
                                id = id,
                                options = manager.getAppWidgetOptions(id),
                                data = data,
                                elapsed = elapsed,
                                transparency = transparency,
                                savedPage = page,
                                shift = request.shift,
                            )
                        }
                    }
                    manager.updateAppWidget(id, rendered.views)
                    pending.remove(id)
                    prefsInteractor.setGoalsWidgetPage(id, rendered.page)
                }
            }
        } finally {
            requests.forEach { (id, request) -> pending.remove(id, request) }
        }
    }

    private fun launchAsync(block: suspend () -> Unit) {
        goAsync {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.e(error, "Failed to process goals widget broadcast")
            }
        }
    }

    private class Request(val shift: Int)

    companion object {
        const val ACTION_PREVIOUS_PAGE = "com.example.util.simpletimetracker.widget.goals.PREVIOUS_PAGE"
        const val ACTION_REFRESH = "com.example.util.simpletimetracker.widget.goals.REFRESH"
        const val ACTION_NEXT_PAGE = "com.example.util.simpletimetracker.widget.goals.NEXT_PAGE"
        const val ACTION_OPEN_GOALS = "com.example.util.simpletimetracker.widget.goals.OPEN_GOALS"

        // Provider instances share the latest request per widget on the main thread.
        // Each replacement carries forward uncommitted page taps and supersedes the older render.
        private val pending = mutableMapOf<Int, Request>()

        // Broadcasts can use different provider instances. Share the lock so a refresh
        // or deletion waits for any in-flight page save to finish.
        private val pageMutex = Mutex()
    }
}
