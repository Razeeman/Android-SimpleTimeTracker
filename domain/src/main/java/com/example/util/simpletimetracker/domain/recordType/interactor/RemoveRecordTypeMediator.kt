package com.example.util.simpletimetracker.domain.recordType.interactor

import com.example.util.simpletimetracker.domain.category.interactor.RecordTypeCategoryInteractor
import com.example.util.simpletimetracker.domain.notifications.interactor.UpdateExternalViewsInteractor
import com.example.util.simpletimetracker.domain.record.interactor.RemoveRunningRecordMediator
import javax.inject.Inject

class RemoveRecordTypeMediator @Inject constructor(
    private val recordTypeInteractor: RecordTypeInteractor,
    private val recordTypeGoalInteractor: RecordTypeGoalInteractor,
    private val recordTypeCategoryInteractor: RecordTypeCategoryInteractor,
    private val removeRunningRecordMediator: RemoveRunningRecordMediator,
    private val externalViewsInteractor: UpdateExternalViewsInteractor,
) {

    suspend fun remove(
        typeId: Long,
        fromArchive: Boolean,
    ) {
        val removedGoalIds = recordTypeGoalInteractor.getByType(typeId).map { it.id }
        // Keep the category IDs so their alarms can be canceled after membership is removed.
        val affectedCategoryIds = recordTypeCategoryInteractor.getCategories(typeId)
        removeRunningRecordMediator.remove(
            typeId = typeId,
            updateWidgets = false,
            updateNotificationSwitch = false,
        )
        recordTypeInteractor.remove(typeId)
        externalViewsInteractor.onTypeRemove(
            typeId = typeId,
            fromArchive = fromArchive,
            removedGoalIds = removedGoalIds,
            affectedCategoryIds = affectedCategoryIds,
        )
    }
}