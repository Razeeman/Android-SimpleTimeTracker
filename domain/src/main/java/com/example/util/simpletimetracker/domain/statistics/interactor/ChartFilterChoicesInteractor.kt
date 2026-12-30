package com.example.util.simpletimetracker.domain.statistics.interactor

import com.example.util.simpletimetracker.domain.base.UNCATEGORIZED_ITEM_ID
import com.example.util.simpletimetracker.domain.base.UNTRACKED_ITEM_ID
import com.example.util.simpletimetracker.domain.statistics.model.ChartFilterType
import javax.inject.Inject

class ChartFilterChoicesInteractor @Inject constructor() {

    fun getChoiceIds(
        filterType: ChartFilterType,
        existingIds: Collection<Long>,
        showUntracked: Boolean,
    ): List<Long> = buildList {
        addAll(existingIds)
        if (showUntracked) add(UNTRACKED_ITEM_ID)
        if (filterType != ChartFilterType.ACTIVITY) add(UNCATEGORIZED_ITEM_ID)
    }

    fun areAllChoicesHidden(
        filterType: ChartFilterType,
        existingIds: Collection<Long>,
        filteredIds: List<Long>,
        showUntracked: Boolean,
    ): Boolean {
        val choiceIds = getChoiceIds(filterType, existingIds, showUntracked)
        return choiceIds.isNotEmpty() && filteredIds.toSet().containsAll(choiceIds)
    }
}
