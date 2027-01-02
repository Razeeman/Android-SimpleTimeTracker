package com.example.util.simpletimetracker.feature_widget.common

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.util.simpletimetracker.domain.widget.model.WidgetType
import com.example.util.simpletimetracker.feature_widget.grid.WidgetGridProvider
import com.example.util.simpletimetracker.feature_widget.quickSettings.WidgetQuickSettingsProvider
import com.example.util.simpletimetracker.feature_widget.single.WidgetSingleProvider
import com.example.util.simpletimetracker.feature_widget.statistics.WidgetStatisticsChartProvider
import com.example.util.simpletimetracker.feature_widget.universal.WidgetUniversalProvider
import com.example.util.simpletimetracker.feature_widget.goals.WidgetGoalsProvider
import com.example.util.simpletimetracker.feature_widget.goals.WidgetSingleGoalProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun updateSingleWidget(widgetId: Int) {
        val intent = Intent(context, WidgetSingleProvider::class.java)
        intent.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
        context.sendBroadcast(intent)
    }

    fun updateSingleGoalWidget(widgetId: Int) {
        val intent = Intent(context, WidgetSingleGoalProvider::class.java)
        intent.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
        context.sendBroadcast(intent)
    }

    fun updateSingleWidgets(typeIds: List<Long>) {
        val provider = WidgetSingleProvider::class.java
        val intent = Intent(context, provider)
        intent.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        val ids = AppWidgetManager.getInstance(context)
            ?.getAppWidgetIds(ComponentName(context, provider)) ?: intArrayOf()
        intent.putExtra(WidgetSingleProvider.TYPE_IDS_EXTRA, typeIds.toLongArray())
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        context.sendBroadcast(intent)
    }

    fun updateStatisticsWidget(widgetId: Int) {
        val intent = Intent(context, WidgetStatisticsChartProvider::class.java)
        intent.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
        context.sendBroadcast(intent)
    }

    fun updateQuickSettingsWidget(widgetId: Int) {
        val intent = Intent(context, WidgetQuickSettingsProvider::class.java)
        intent.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
        context.sendBroadcast(intent)
    }

    fun updateGridWidget(widgetId: Int) {
        val intent = Intent(context, WidgetGridProvider::class.java)
        intent.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
        context.sendBroadcast(intent)
    }

    fun updateWidgets(types: List<WidgetType>) {
        val widgetsToUpdate = types
            .takeUnless { it.isEmpty() }
            ?: WidgetType.entries

        val providers = widgetsToUpdate.flatMap { type ->
            when (type) {
                WidgetType.RECORD_TYPE -> listOf(WidgetSingleProvider::class.java)
                WidgetType.GOALS -> listOf(WidgetGoalsProvider::class.java, WidgetSingleGoalProvider::class.java)
                WidgetType.GRID -> listOf(WidgetGridProvider::class.java)
                WidgetType.UNIVERSAL -> listOf(WidgetUniversalProvider::class.java)
                WidgetType.STATISTICS_CHART -> listOf(WidgetStatisticsChartProvider::class.java)
                WidgetType.QUICK_SETTINGS -> listOf(WidgetQuickSettingsProvider::class.java)
            }
        }

        providers.forEach { provider ->
            val intent = Intent(context, provider)
            intent.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            val ids = AppWidgetManager.getInstance(context)
                ?.getAppWidgetIds(ComponentName(context, provider)) ?: intArrayOf()
            if (ids.isEmpty()) return@forEach
            intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            context.sendBroadcast(intent)
        }
    }
}