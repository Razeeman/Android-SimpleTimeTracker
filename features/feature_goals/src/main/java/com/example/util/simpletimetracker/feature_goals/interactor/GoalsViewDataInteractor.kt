package com.example.util.simpletimetracker.feature_goals.interactor

import android.text.SpannableStringBuilder
import com.example.util.simpletimetracker.core.mapper.RangeViewDataMapper
import com.example.util.simpletimetracker.core.mapper.TimeMapper
import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.domain.recordType.extension.toRangeLength
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_base_adapter.hint.HintViewData
import com.example.util.simpletimetracker.feature_base_adapter.hintBig.HintBigViewData
import com.example.util.simpletimetracker.feature_base_adapter.loader.LoaderViewData
import com.example.util.simpletimetracker.feature_goals.R
import com.example.util.simpletimetracker.feature_goals.api.GoalsRangeInteractor
import com.example.util.simpletimetracker.feature_goals.api.GoalsSetupData
import com.example.util.simpletimetracker.feature_goals.model.RangeViewData
import com.example.util.simpletimetracker.feature_views.extension.setForegroundSpan
import com.example.util.simpletimetracker.feature_views.extension.toSpannableString
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GoalsViewDataInteractor @Inject constructor(
    private val goalsRangeInteractor: GoalsRangeInteractor,
    private val prefsInteractor: PrefsInteractor,
    private val resourceRepo: ResourceRepo,
    private val timeMapper: TimeMapper,
    private val rangeViewDataMapper: RangeViewDataMapper,
) {

    suspend fun getRangeShift(
        dayShift: Int,
        goalRange: RecordTypeGoal.Range,
    ): Int {
        return when (goalRange) {
            is RecordTypeGoal.Range.Session -> 0 // Not possible here.
            is RecordTypeGoal.Range.Overall -> 0 // No shift for overall range.
            is RecordTypeGoal.Range.Daily -> dayShift
            is RecordTypeGoal.Range.Weekly,
            is RecordTypeGoal.Range.Monthly,
            is RecordTypeGoal.Range.Yearly,
            -> {
                val startOfDayShift = prefsInteractor.getStartOfDayShift()
                val firstDayOfWeek = prefsInteractor.getFirstDayOfWeek()
                timeMapper.toTimestampShift(
                    toTime = timeMapper.toDayDateTimestamp(
                        daysFromToday = dayShift,
                        startOfDayShift = startOfDayShift,
                    ),
                    range = goalRange.toRangeLength() ?: return 0,
                    firstDayOfWeek = firstDayOfWeek,
                ).toInt()
            }
        }
    }

    suspend fun getSetupData(): GoalsSetupData {
        return goalsRangeInteractor.getSetupData()
    }

    suspend fun getViewDataForRange(
        dayShift: Int,
        goalRange: RecordTypeGoal.Range,
        setup: GoalsSetupData,
    ): RangeViewData = withContext(Dispatchers.Default) {
        val empty = RangeViewData(
            items = emptyList(),
            hasHiddenFinishedGoals = false,
        )
        val rangeLength = goalRange.toRangeLength() ?: return@withContext empty
        val shiftForRange = getRangeShift(
            dayShift = dayShift,
            goalRange = goalRange,
        )
        val data = goalsRangeInteractor.loadRange(
            goalRange = goalRange,
            rangeLength = rangeLength,
            shiftForRange = shiftForRange,
            setup = setup,
            sortByOwner = false,
        )
        val cards = data.items.sortedBy { it.card.goal.percent }.map { it.card }
        val items = if (cards.isEmpty()) {
            emptyList()
        } else {
            val title = rangeViewDataMapper.mapToShareTitle(
                rangeLength = rangeLength,
                position = shiftForRange,
                startOfDayShift = setup.startOfDayShift,
                firstDayOfWeek = setup.firstDayOfWeek,
            )
            val count = resourceRepo.getString(
                R.string.goals_completed_count,
                data.progress.checked,
                data.progress.total,
            )
            val hint = HintViewData(
                text = "$title · $count".uppercase(),
                gravity = HintViewData.Gravity.START,
            )
            listOf(hint) + cards
        }
        RangeViewData(
            items = items,
            hasHiddenFinishedGoals = data.hasHiddenFinishedGoals,
        )
    }

    fun combineRanges(
        items: List<RangeViewData?>,
    ): List<ViewHolderType> {
        val visibleItems = items.filterNotNull().flatMap(RangeViewData::items)
        return when {
            // Have items to show - show them.
            visibleItems.isNotEmpty() -> visibleItems
            // No visible items, null means load in progress - show loader.
            items.any { it == null } -> listOf(LoaderViewData())
            // No visible items and not loading but some are hidden - show message.
            items.filterNotNull().any(RangeViewData::hasHiddenFinishedGoals) -> mapToAllFinished()
            // Empty.
            else -> mapToEmpty()
        }
    }

    private fun mapToEmpty(): List<ViewHolderType> {
        val emptyHint = resourceRepo.getString(R.string.no_goals_exist)
        val addHint = resourceRepo.getString(R.string.goal_add_hint)
            .toSpannableString()
            .apply {
                setForegroundSpan(color = resourceRepo.getColor(R.color.textHintCommon))
            }

        return HintBigViewData(
            text = SpannableStringBuilder()
                .append(emptyHint)
                .append("\n")
                .append(addHint),
            infoIconVisible = true,
            closeIconVisible = false,
        ).let(::listOf)
    }

    private fun mapToAllFinished(): List<ViewHolderType> {
        return HintBigViewData(
            text = resourceRepo.getString(R.string.all_goals_finished),
            infoIconVisible = false,
            closeIconVisible = false,
        ).let(::listOf)
    }
}
