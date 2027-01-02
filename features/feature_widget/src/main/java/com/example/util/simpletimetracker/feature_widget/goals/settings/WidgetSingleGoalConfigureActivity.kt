package com.example.util.simpletimetracker.feature_widget.goals.settings

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.view.LayoutInflater
import androidx.activity.viewModels
import androidx.core.view.isVisible
import com.example.util.simpletimetracker.core.base.BaseActivity
import com.example.util.simpletimetracker.core.manager.ThemeManager
import com.example.util.simpletimetracker.core.provider.ContextProvider
import com.example.util.simpletimetracker.core.utils.applyNavBarInsets
import com.example.util.simpletimetracker.feature_base_adapter.BaseRecyclerAdapter
import com.example.util.simpletimetracker.feature_widget.utils.getAppWidgetIdOrInvalid
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import com.example.util.simpletimetracker.feature_widget.databinding.WidgetSingleGoalConfigureActivityBinding as Binding

@AndroidEntryPoint
class WidgetSingleGoalConfigureActivity : BaseActivity<Binding>() {

    override val inflater: (LayoutInflater) -> Binding = Binding::inflate

    @Inject
    override lateinit var themeManager: ThemeManager

    @Inject
    override lateinit var contextProvider: ContextProvider

    private val viewModel: WidgetSingleGoalConfigureViewModel by viewModels()

    private val contentAdapter: BaseRecyclerAdapter by lazy {
        BaseRecyclerAdapter(
            createWidgetSingleGoalAdapterDelegate(viewModel::onItemClick),
        )
    }

    override fun initUi() = with(binding) {
        setResult(RESULT_CANCELED)
        goals.applyNavBarInsets()
        goals.adapter = contentAdapter
    }

    override fun initViewModel() {
        val widgetId = intent.getAppWidgetIdOrInvalid()
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        viewModel.extra = WidgetSingleGoalConfigureExtra(widgetId)
        viewModel.content.observe { items ->
            binding.empty.isVisible = items.isEmpty()
            contentAdapter.replace(items)
        }
        viewModel.handled.observe(::exit)
    }

    private fun exit(widgetId: Int) {
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        setResult(RESULT_OK, result)
        finish()
    }
}
