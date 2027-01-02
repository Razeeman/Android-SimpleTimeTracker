package com.example.util.simpletimetracker.feature_widget.common

import android.content.Context
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import com.example.util.simpletimetracker.core.extension.allowVmViolations
import com.example.util.simpletimetracker.feature_views.GoalCheckmarkView
import com.example.util.simpletimetracker.feature_views.IconView
import com.example.util.simpletimetracker.feature_views.RecordTypeView
import com.example.util.simpletimetracker.feature_widget.R
import com.example.util.simpletimetracker.feature_widget.databinding.WidgetSingleGoalBinding
import com.example.util.simpletimetracker.feature_widget.statistics.customView.WidgetStatisticsChartView
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Used inflate on app start views that would be used for widgets.
 */
@Singleton
class WidgetViewsHolder @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private var recordTypeView: RecordTypeView? = null
    private var singleGoalIconView: IconView? = null
    private var statisticsView: WidgetStatisticsChartView? = null
    private var statisticsRefreshView: IconView? = null
    private var gridRecordTypeView: RecordTypeView? = null

    val singleGoalCheckmarkView by lazy {
        allowVmViolations {
            GoalCheckmarkView(ContextThemeWrapper(context, R.style.AppTheme))
        }
    }

    val singleGoalMeasurementBinding by lazy {
        allowVmViolations {
            val themedContext = ContextThemeWrapper(context, R.style.AppTheme)
            WidgetSingleGoalBinding.inflate(LayoutInflater.from(themedContext))
        }
    }

    fun initialize() {
        getRecordTypeView(context)
        getSingleGoalIconView(context)
        getGridRecordTypeView(context)
        getStatisticsView(context)
        getStatisticsRefreshView(context)
    }

    fun getRecordTypeView(context: Context): RecordTypeView {
        recordTypeView?.let { return it }
        val view = allowVmViolations {
            RecordTypeView(ContextThemeWrapper(context, R.style.AppTheme))
        }
        recordTypeView = view
        return view
    }

    fun getSingleGoalIconView(context: Context): IconView {
        singleGoalIconView?.let { return it }
        val view = allowVmViolations {
            IconView(ContextThemeWrapper(context, R.style.AppTheme))
        }
        singleGoalIconView = view
        return view
    }

    fun getGridRecordTypeView(context: Context): RecordTypeView {
        gridRecordTypeView?.let { return it }
        val view = allowVmViolations {
            RecordTypeView(ContextThemeWrapper(context, R.style.AppTheme))
        }
        gridRecordTypeView = view
        return view
    }

    fun getStatisticsView(context: Context): WidgetStatisticsChartView {
        statisticsView?.let { return it }
        val view = allowVmViolations {
            WidgetStatisticsChartView(ContextThemeWrapper(context, R.style.AppTheme))
        }
        statisticsView = view
        return view
    }

    fun getStatisticsRefreshView(context: Context): IconView {
        statisticsRefreshView?.let { return it }
        val view = allowVmViolations {
            IconView(ContextThemeWrapper(context, R.style.AppTheme))
        }
        statisticsRefreshView = view
        return view
    }
}