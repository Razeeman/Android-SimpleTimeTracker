package com.example.util.simpletimetracker.feature_widget.common

import com.example.util.simpletimetracker.domain.widget.interactor.WidgetInteractor
import com.example.util.simpletimetracker.domain.widget.model.WidgetType
import javax.inject.Inject

class WidgetInteractorImpl @Inject constructor(
    private val widgetManager: WidgetManager,
    private val widgetViewsHolder: WidgetViewsHolder,
) : WidgetInteractor {

    override fun initializeCachedViews() = widgetViewsHolder.initialize()

    override fun updateSingleWidget(widgetId: Int) = widgetManager.updateSingleWidget(widgetId)

    override fun updateSingleGoalWidget(widgetId: Int) = widgetManager.updateSingleGoalWidget(widgetId)

    override fun updateSingleWidgets(typeIds: List<Long>) = widgetManager.updateSingleWidgets(typeIds)

    override fun updateStatisticsWidget(widgetId: Int) = widgetManager.updateStatisticsWidget(widgetId)

    override fun updateQuickSettingsWidget(widgetId: Int) = widgetManager.updateQuickSettingsWidget(widgetId)

    override fun updateGridWidget(widgetId: Int) = widgetManager.updateGridWidget(widgetId)

    override fun updateWidgets(type: WidgetType) = widgetManager.updateWidgets(listOf(type))
}