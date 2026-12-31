package com.example.util.simpletimetracker.feature_views

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.widget.RelativeLayout
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.isInvisible
import com.example.util.simpletimetracker.feature_views.GoalCheckmarkView.CheckState
import com.example.util.simpletimetracker.feature_views.databinding.StatisticsGoalViewLayoutBinding
import com.example.util.simpletimetracker.feature_views.extension.layoutInflater
import com.example.util.simpletimetracker.feature_views.extension.setImageSpan
import com.example.util.simpletimetracker.feature_views.extension.toSpannableString
import com.example.util.simpletimetracker.feature_views.extension.visible
import com.example.util.simpletimetracker.feature_views.viewData.RecordTypeIcon
import androidx.core.content.withStyledAttributes

class StatisticsGoalView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : RelativeLayout(
    context,
    attrs,
    defStyleAttr,
) {

    internal val binding = StatisticsGoalViewLayoutBinding.inflate(layoutInflater, this)

    var itemName: String = ""
        set(value) {
            field = value
            binding.tvStatisticsGoalItemName.text = itemName
        }

    var itemColor: Int = Color.BLACK
        set(value) {
            field = value
            binding.containerStatisticsGoalItemIcon.setCardBackgroundColor(value)
            binding.progressStatisticsGoalItem.setIndicatorColor(value)
        }

    var itemRemaining: String = ""
        set(value) {
            field = value
            binding.tvStatisticsGoalItemRemaining.text = value
        }

    var itemProgress: Int = 0
        set(value) {
            field = value
            binding.progressStatisticsGoalItem.progress = value
        }

    var itemIcon: RecordTypeIcon = RecordTypeIcon.Image(0)
        set(value) {
            binding.ivStatisticsGoalItemIcon.itemIcon = value
            field = value
        }

    var itemIconVisible: Boolean = false
        set(value) {
            binding.ivStatisticsGoalItemIcon.isInvisible = !value
            field = value
        }

    var itemGoalState: CheckState = CheckState.HIDDEN
        set(value) {
            field = value
            with(binding.ivStatisticsGoalItemCheck) {
                itemCheckState = value
                visible = value != CheckState.GOAL_NOT_REACHED && value != CheckState.HIDDEN
            }
        }

    init {
        initAttrs(context, attrs, defStyleAttr)
    }

    @SuppressLint("SetTextI18n")
    fun setCurrentValue(current: String, percent: String) {
        binding.tvStatisticsGoalItemCurrent.text = "$current · $percent"
    }

    @SuppressLint("SetTextI18n")
    fun setGoalTarget(target: String, estimate: String?) {
        val label = binding.tvStatisticsGoalItemGoal
        if (estimate.isNullOrBlank()) {
            label.text = target
            return
        }

        val clock = AppCompatResources.getDrawable(context, R.drawable.ic_access_time_24px)?.mutate()
        if (clock == null) {
            label.text = "$target · $estimate"
            return
        }

        clock.setTint(label.currentTextColor)
        val prefix = "$target · "
        label.text = "${prefix}\u00A0\u00A0$estimate".toSpannableString().setImageSpan(
            start = prefix.length,
            length = 1,
            drawable = clock,
            sizeDp = 14,
            isCentered = true,
        )
    }

    private fun initAttrs(
        context: Context,
        attrs: AttributeSet?,
        defStyleAttr: Int,
    ) {
        context
            .withStyledAttributes(
                attrs,
                R.styleable.StatisticsGoalView,
                defStyleAttr,
                0,
            ) {
                if (hasValue(R.styleable.StatisticsGoalView_itemName)) {
                    itemName = getString(R.styleable.StatisticsGoalView_itemName).orEmpty()
                }

                if (hasValue(R.styleable.StatisticsGoalView_itemColor)) {
                    itemColor = getColor(R.styleable.StatisticsGoalView_itemColor, Color.BLACK)
                }

                if (hasValue(R.styleable.StatisticsGoalView_itemIcon)) {
                    itemIcon = getResourceId(R.styleable.StatisticsGoalView_itemIcon, R.drawable.unknown)
                        .let(RecordTypeIcon::Image)
                }

                if (hasValue(R.styleable.StatisticsGoalView_itemIconText)) {
                    itemIcon = getString(R.styleable.StatisticsGoalView_itemIconText).orEmpty()
                        .let(RecordTypeIcon::Text)
                }

                if (hasValue(R.styleable.StatisticsGoalView_itemIconVisible)) {
                    itemIconVisible = getBoolean(R.styleable.StatisticsGoalView_itemIconVisible, false)
                }

                if (hasValue(R.styleable.StatisticsGoalView_itemGoal)) {
                    setGoalTarget(getString(R.styleable.StatisticsGoalView_itemGoal).orEmpty(), null)
                }

                if (hasValue(R.styleable.StatisticsGoalView_itemGoalCurrent)) {
                    val current = getString(R.styleable.StatisticsGoalView_itemGoalCurrent).orEmpty()
                    val percent = getString(R.styleable.StatisticsGoalView_itemGoalPercent).orEmpty()
                    setCurrentValue(current, percent)
                }

                if (hasValue(R.styleable.StatisticsGoalView_itemCheckState)) {
                    itemGoalState = getInt(
                        R.styleable.StatisticsGoalView_itemCheckState,
                        CheckState.HIDDEN.value,
                    ).let(CheckState.Companion::fromValue)
                }
            }
    }
}