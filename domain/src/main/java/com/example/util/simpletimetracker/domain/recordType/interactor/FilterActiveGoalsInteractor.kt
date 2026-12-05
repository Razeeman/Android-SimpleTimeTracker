package com.example.util.simpletimetracker.domain.recordType.interactor

import com.example.util.simpletimetracker.domain.record.interactor.RunningRecordInteractor
import com.example.util.simpletimetracker.domain.record.model.RecordBase
import com.example.util.simpletimetracker.domain.record.model.RunningRecord
import com.example.util.simpletimetracker.domain.recordTag.interactor.RecordTagInteractor
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import javax.inject.Inject

class FilterActiveGoalsInteractor @Inject constructor(
    private val recordTypeInteractor: RecordTypeInteractor,
    private val recordTagInteractor: RecordTagInteractor,
    private val runningRecordInteractor: RunningRecordInteractor,
) {

    suspend fun execute(goals: List<RecordTypeGoal>): List<RecordTypeGoal> {
        val hasTypeGoals = goals.any { it.idData is RecordTypeGoal.IdData.Type }
        val hasTagGoals = goals.any { it.idData is RecordTypeGoal.IdData.Tag }
        val runningRecords = if (hasTypeGoals || hasTagGoals) {
            runningRecordInteractor.getAll()
        } else {
            emptyList()
        }
        val activeTypeIds = if (hasTypeGoals) {
            val runningTypeIds = runningRecords.map(RunningRecord::id).toSet()
            recordTypeInteractor.getAll()
                .filter { !it.hidden || it.id in runningTypeIds }
                .map { it.id }
                .toSet()
        } else {
            emptySet()
        }
        val activeTagIds = if (hasTagGoals) {
            val runningTagIds = runningRecords.flatMap(RunningRecord::tags)
                .map(RecordBase.Tag::tagId).toSet()
            recordTagInteractor.getAll()
                .filter { !it.archived || it.id in runningTagIds }
                .map { it.id }
                .toSet()
        } else {
            emptySet()
        }

        return goals.filter { goal ->
            when (val owner = goal.idData) {
                is RecordTypeGoal.IdData.Type -> owner.value in activeTypeIds
                is RecordTypeGoal.IdData.Tag -> owner.value in activeTagIds
                is RecordTypeGoal.IdData.Category -> true
            }
        }
    }

    suspend fun isActive(owner: RecordTypeGoal.IdData): Boolean {
        return when (owner) {
            is RecordTypeGoal.IdData.Type -> {
                val type = recordTypeInteractor.get(owner.value) ?: return false
                !type.hidden || runningRecordInteractor.has(type.id)
            }
            is RecordTypeGoal.IdData.Tag -> {
                val tag = recordTagInteractor.get(owner.value) ?: return false
                !tag.archived || runningRecordInteractor.getAll().any { record ->
                    record.tags.any { it.tagId == tag.id }
                }
            }
            is RecordTypeGoal.IdData.Category -> true
        }
    }
}
