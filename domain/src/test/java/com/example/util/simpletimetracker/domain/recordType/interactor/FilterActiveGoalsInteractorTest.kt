package com.example.util.simpletimetracker.domain.recordType.interactor

import com.example.util.simpletimetracker.domain.color.model.AppColor
import com.example.util.simpletimetracker.domain.record.interactor.RunningRecordInteractor
import com.example.util.simpletimetracker.domain.record.model.RunningRecord
import com.example.util.simpletimetracker.domain.record.repo.RunningRecordRepo
import com.example.util.simpletimetracker.domain.recordTag.interactor.RecordTagInteractor
import com.example.util.simpletimetracker.domain.recordType.model.RecordType
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal.IdData
import com.example.util.simpletimetracker.domain.utils.recordTag
import com.example.util.simpletimetracker.domain.utils.tag
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class FilterActiveGoalsInteractorTest {

    private val recordTypeInteractor: RecordTypeInteractor = mock()
    private val recordTagInteractor: RecordTagInteractor = mock()
    private val runningRecordRepo: RunningRecordRepo = mock()
    private val subject = FilterActiveGoalsInteractor(
        recordTypeInteractor = recordTypeInteractor,
        recordTagInteractor = recordTagInteractor,
        runningRecordInteractor = RunningRecordInteractor(runningRecordRepo),
    )

    @Test
    fun batchAndSingleChecksAgreeWhenArchivedOwnersStartAndStopMatching(): Unit = runBlocking {
        val types = listOf(recordType(1), recordType(2, hidden = true))
        val tags = listOf(recordTag(10), recordTag(11).copy(archived = true))
        whenever(recordTypeInteractor.getAll()).thenReturn(types)
        whenever(recordTagInteractor.getAll()).thenReturn(tags)
        types.forEach { whenever(recordTypeInteractor.get(it.id)).thenReturn(it) }
        tags.forEach { whenever(recordTagInteractor.get(it.id)).thenReturn(it) }

        val activeType = IdData.Type(1)
        val archivedType = IdData.Type(2)
        val deletedType = IdData.Type(3)
        val activeTag = IdData.Tag(10)
        val archivedTag = IdData.Tag(11)
        val deletedTag = IdData.Tag(12)
        val category = IdData.Category(20)
        val owners = listOf(activeType, archivedType, deletedType, activeTag, archivedTag, deletedTag, category)
        val goals = owners.map { owner ->
            RecordTypeGoal(
                idData = owner,
                range = RecordTypeGoal.Range.Daily,
                type = RecordTypeGoal.Type.Duration(60),
                subtype = RecordTypeGoal.Subtype.Goal,
                daysOfWeek = emptySet(),
            )
        }
        val archivedTimer = RunningRecord(2, 0, "", listOf(tag(11)))
        val otherTimer = RunningRecord(1, 0, "", listOf(tag(11)))
        val staleTimer = RunningRecord(3, 0, "", listOf(tag(12)))

        suspend fun check(runningRecords: List<RunningRecord>, expected: List<IdData>) {
            whenever(runningRecordRepo.getAll()).thenReturn(runningRecords)
            owners.filterIsInstance<IdData.Type>().forEach { owner ->
                whenever(runningRecordRepo.has(owner.value))
                    .thenReturn(runningRecords.any { it.id == owner.value })
            }

            assertEquals(expected, subject.execute(goals).map(RecordTypeGoal::idData))
            assertEquals(expected, owners.filter { subject.isActive(it) })
        }

        check(
            emptyList(),
            listOf(activeType, activeTag, category),
        )
        check(
            listOf(archivedTimer, otherTimer, staleTimer),
            listOf(activeType, archivedType, activeTag, archivedTag, category),
        )
        check(
            listOf(otherTimer),
            listOf(activeType, activeTag, archivedTag, category),
        )
        check(
            listOf(otherTimer.copy(tags = emptyList())),
            listOf(activeType, activeTag, category),
        )
    }

    private fun recordType(id: Long, hidden: Boolean = false): RecordType {
        return RecordType(
            id = id,
            name = "",
            icon = "",
            color = AppColor(0, "", null),
            defaultDuration = 0,
            note = "",
            hidden = hidden,
        )
    }
}
