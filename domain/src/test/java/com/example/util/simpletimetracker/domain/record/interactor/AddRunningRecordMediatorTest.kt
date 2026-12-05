package com.example.util.simpletimetracker.domain.record.interactor

import com.example.util.simpletimetracker.domain.base.CurrentTimestampProvider
import com.example.util.simpletimetracker.domain.base.ResultContainer
import com.example.util.simpletimetracker.domain.color.model.AppColor
import com.example.util.simpletimetracker.domain.complexRule.interactor.ComplexRuleProcessActionInteractor
import com.example.util.simpletimetracker.domain.notifications.interactor.ActivityStartedStoppedBroadcastInteractor
import com.example.util.simpletimetracker.domain.notifications.interactor.NotificationActivitySwitchInteractor
import com.example.util.simpletimetracker.domain.notifications.interactor.NotificationGoalCountInteractor
import com.example.util.simpletimetracker.domain.notifications.interactor.NotificationGoalTimeInteractor
import com.example.util.simpletimetracker.domain.notifications.interactor.ScheduledReminderNotificationInteractor
import com.example.util.simpletimetracker.domain.notifications.interactor.UpdateExternalViewsInteractor
import com.example.util.simpletimetracker.domain.pomodoro.interactor.PomodoroStartInteractor
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.domain.record.model.Record
import com.example.util.simpletimetracker.domain.record.model.RecordDataSelectionDialogResult
import com.example.util.simpletimetracker.domain.record.model.RecordTimerEvent
import com.example.util.simpletimetracker.domain.record.model.RunningRecord
import com.example.util.simpletimetracker.domain.recordTag.interactor.RecordTagInteractor
import com.example.util.simpletimetracker.domain.recordTag.interactor.RecordTypeToDefaultTagInteractor
import com.example.util.simpletimetracker.domain.recordType.interactor.RecordTypeInteractor
import com.example.util.simpletimetracker.domain.recordType.model.RecordType
import com.example.util.simpletimetracker.domain.utils.recordTag
import com.example.util.simpletimetracker.domain.utils.tag
import com.example.util.simpletimetracker.domain.wear.WearInteractor
import com.example.util.simpletimetracker.domain.widget.interactor.WidgetInteractor
import com.example.util.simpletimetracker.domain.widget.model.WidgetType
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.inOrder
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.eq
import org.mockito.kotlin.spy
import org.mockito.kotlin.times
import java.util.concurrent.TimeUnit

class AddRunningRecordMediatorTest {

    private val prefsInteractor: PrefsInteractor = mock()
    private val removeRunningRecordMediator: RemoveRunningRecordMediator = mock()
    private val recordInteractor: RecordInteractor = mock()
    private val recordTagInteractor: RecordTagInteractor = mock()
    private val runningRecordInteractor: RunningRecordInteractor = mock()
    private val recordTypeInteractor: RecordTypeInteractor = mock()
    private val recordTypeToDefaultTagInteractor: RecordTypeToDefaultTagInteractor = mock()
    private val notificationGoalCountInteractor: NotificationGoalCountInteractor = mock()
    private val activityStartedStoppedBroadcastInteractor: ActivityStartedStoppedBroadcastInteractor = mock()
    private val shouldShowRecordDataSelectionInteractor: ShouldShowRecordDataSelectionInteractor = mock()
    private val pomodoroStartInteractor: PomodoroStartInteractor = mock()
    private val complexRuleProcessActionInteractor: ComplexRuleProcessActionInteractor = mock()
    private val notificationActivitySwitchInteractor: NotificationActivitySwitchInteractor = mock()
    private val notificationGoalTimeInteractor: NotificationGoalTimeInteractor = mock()
    private val scheduledReminderNotificationInteractor: ScheduledReminderNotificationInteractor = mock()
    private val widgetInteractor: WidgetInteractor = mock()
    private val wearInteractor: WearInteractor = mock()
    private val currentTimestampProvider: CurrentTimestampProvider = mock()
    private val updateExternalViewsInteractor = UpdateExternalViewsInteractor(
        recordTypeCategoryInteractor = mock(),
        runningRecordInteractor = runningRecordInteractor,
        filterActiveGoalsInteractor = mock(),
        notificationTypeInteractor = mock(),
        notificationActivitySwitchInteractor = notificationActivitySwitchInteractor,
        notificationInactivityInteractor = mock(),
        notificationActivityInteractor = mock(),
        notificationGoalTimeInteractor = notificationGoalTimeInteractor,
        notificationGoalRangeEndInteractor = mock(),
        scheduledReminderNotificationInteractor = scheduledReminderNotificationInteractor,
        widgetInteractor = widgetInteractor,
        wearInteractor = wearInteractor,
        prefsInteractor = prefsInteractor,
    )
    private val addRecordMediator = spy(AddRecordMediator(recordInteractor, updateExternalViewsInteractor))

    private val processRulesInteractor = ProcessRulesInteractor(
        recordTagInteractor = recordTagInteractor,
        runningRecordInteractor = runningRecordInteractor,
        complexRuleProcessActionInteractor = complexRuleProcessActionInteractor,
        recordTypeToDefaultTagInteractor = recordTypeToDefaultTagInteractor,
    )

    private val subject = AddRunningRecordMediator(
        prefsInteractor = prefsInteractor,
        removeRunningRecordMediator = removeRunningRecordMediator,
        recordInteractor = recordInteractor,
        runningRecordInteractor = runningRecordInteractor,
        recordTypeInteractor = recordTypeInteractor,
        addRecordMediator = addRecordMediator,
        notificationGoalCountInteractor = notificationGoalCountInteractor,
        activityStartedStoppedBroadcastInteractor = activityStartedStoppedBroadcastInteractor,
        shouldShowRecordDataSelectionInteractor = shouldShowRecordDataSelectionInteractor,
        pomodoroStartInteractor = pomodoroStartInteractor,
        processRulesInteractor = processRulesInteractor,
        updateExternalViewsInteractor = updateExternalViewsInteractor,
        currentTimestampProvider = currentTimestampProvider,
    ).let(::spy)

    private val currentTime = TimeUnit.HOURS.toMillis(1)
    private val typeId = 1L
    private val typeId2 = 2L
    private val typeId3 = 3L
    private val typeId4 = 4L
    private val type = RecordType(
        id = typeId,
        name = "type_name",
        icon = "type_icon",
        color = AppColor(1, "", null),
        defaultDuration = 0,
        note = "",
    )
    private val tagId = 100L
    private val tagId2 = 101L
    private val tagId3 = 103L
    private val runningRecords = listOf(
        RunningRecord(
            id = typeId2,
            timeStarted = 2,
            comment = "comment2",
            tags = listOf(tag(tagId2)),
        ),
        RunningRecord(
            id = typeId3,
            timeStarted = 3,
            comment = "comment3",
            tags = listOf(tag(tagId3)),
        ),
    )

    @Before
    fun before() {
        runBlocking {
            `when`(currentTimestampProvider.get()).thenReturn(currentTime)
            `when`(prefsInteractor.getRetroactiveTrackingMode()).thenReturn(false)
            `when`(prefsInteractor.getAllowMultitasking()).thenReturn(false)
            `when`(complexRuleProcessActionInteractor.hasRules()).thenReturn(false)
            `when`(recordTypeToDefaultTagInteractor.getTags(typeId)).thenReturn(emptySet())
            `when`(recordTypeInteractor.get(typeId)).thenReturn(type)
            `when`(runningRecordInteractor.getAll()).thenReturn(emptyList())
            `when`(recordInteractor.getAllPrev(any())).thenReturn(emptyList())
            `when`(recordTagInteractor.getAll()).thenReturn(emptyList())
        }
    }

    @Test
    fun tryStartTimerAlreadyTracking(): Unit = runBlocking {
        // Given
        val tagSelectionResult: ((RecordDataSelectionDialogResult) -> Unit) = mock()

        `when`(runningRecordInteractor.get(typeId)).thenReturn(runningRecords[0])

        // When
        subject.tryStartTimer(
            typeId = typeId,
            updateNotificationSwitch = true,
            commentInputAvailable = true,
            onNeedToShowTagSelection = { tagSelectionResult.invoke(it) },
        )

        // Then
        verify(shouldShowRecordDataSelectionInteractor, never()).execute(any(), any())
        verify(tagSelectionResult, never()).invoke(any())
    }

    @Test
    fun tryStartTimerDoNotShowTagSelection(): Unit = runBlocking {
        // Given
        val tagSelectionResult: ((RecordDataSelectionDialogResult) -> Unit) = mock()

        `when`(runningRecordInteractor.get(typeId)).thenReturn(null)
        `when`(shouldShowRecordDataSelectionInteractor.execute(any(), any())).thenReturn(
            RecordDataSelectionDialogResult(emptyList(), emptyList(), emptyList()),
        )

        // When
        subject.tryStartTimer(
            typeId = typeId,
            updateNotificationSwitch = true,
            commentInputAvailable = true,
            onNeedToShowTagSelection = { tagSelectionResult.invoke(it) },
        )

        // Then
        verify(shouldShowRecordDataSelectionInteractor).execute(typeId, true)
        verify(tagSelectionResult, never()).invoke(any())
        verify(subject).startTimer(
            typeId = eq(typeId),
            tags = eq(emptyList()),
            comment = eq(""),
            timeStarted = eq(AddRunningRecordMediator.StartTime.TakeCurrent),
            updateNotificationSwitch = eq(true),
            checkDefaultDuration = eq(true),
            useSelectedTags = eq(false),
            requestId = anyOrNull(),
        )
    }

    @Test
    fun tryStartTimerShowTagSelection(): Unit = runBlocking {
        // Given
        val tagSelectionResult: ((RecordDataSelectionDialogResult) -> Unit) = mock()
        val result = RecordDataSelectionDialogResult(
            listOf(
                RecordDataSelectionDialogResult.Field.Tags,
                RecordDataSelectionDialogResult.Field.Comment,
            ),
            emptyList(),
            emptyList(),
        )

        `when`(runningRecordInteractor.get(typeId)).thenReturn(null)
        `when`(shouldShowRecordDataSelectionInteractor.execute(any(), any())).thenReturn(result)

        // When
        subject.tryStartTimer(
            typeId = typeId,
            updateNotificationSwitch = true,
            commentInputAvailable = true,
            onNeedToShowTagSelection = { tagSelectionResult.invoke(it) },
        )

        // Then
        verify(shouldShowRecordDataSelectionInteractor).execute(typeId, true)
        verify(tagSelectionResult).invoke(eq(result))
        verify(subject, never()).startTimer(
            typeId = any(),
            tags = any(),
            comment = any(),
            timeStarted = any(),
            updateNotificationSwitch = any(),
            checkDefaultDuration = any(),
            useSelectedTags = any(),
            requestId = anyOrNull(),
        )
    }

    @Test
    fun tryStartTimerRequiresTagValueSelection(): Unit = runBlocking {
        // Given
        val tagSelectionResult: ((RecordDataSelectionDialogResult) -> Unit) = mock()
        val rulesResult = ComplexRuleProcessActionInteractor.Result(
            isMultitaskingAllowed = ResultContainer.Undefined,
            disallowOnlyPreviousTypeIds = emptySet(),
            tags = emptyList(),
            tagIdsToSelectValueOnStart = setOf(tagId2),
        )
        val expected = RecordDataSelectionDialogResult(
            fields = listOf(RecordDataSelectionDialogResult.Field.Tags),
            preselectedTags = emptyList(),
            requiredValueSelectionTagIds = listOf(tagId2),
        )

        `when`(runningRecordInteractor.get(typeId)).thenReturn(null)
        `when`(shouldShowRecordDataSelectionInteractor.execute(any(), any())).thenReturn(
            expected,
        )
        `when`(complexRuleProcessActionInteractor.hasRules()).thenReturn(true)
        `when`(complexRuleProcessActionInteractor.processRules(any(), any(), any())).thenReturn(
            rulesResult,
        )

        // When
        subject.tryStartTimer(
            typeId = typeId,
            updateNotificationSwitch = true,
            commentInputAvailable = true,
            onNeedToShowTagSelection = { tagSelectionResult.invoke(it) },
        )

        // Then
        verify(tagSelectionResult).invoke(eq(expected))
        verify(subject, never()).startTimer(
            typeId = any(),
            tags = any(),
            comment = any(),
            timeStarted = any(),
            updateNotificationSwitch = any(),
            checkDefaultDuration = any(),
            useSelectedTags = any(),
            requestId = anyOrNull(),
        )
    }

    @Test
    fun tryStartTimerParams(): Unit = runBlocking {
        // Given
        val tagSelectionResult: ((RecordDataSelectionDialogResult) -> Unit) = mock()

        `when`(runningRecordInteractor.get(typeId)).thenReturn(null)
        `when`(shouldShowRecordDataSelectionInteractor.execute(any(), any())).thenReturn(
            RecordDataSelectionDialogResult(emptyList(), emptyList(), emptyList()),
        )

        // When
        subject.tryStartTimer(
            typeId = typeId,
            updateNotificationSwitch = false,
            commentInputAvailable = false,
            onNeedToShowTagSelection = { tagSelectionResult.invoke(it) },
        )

        // Then
        verify(shouldShowRecordDataSelectionInteractor).execute(typeId, false)
        verify(tagSelectionResult, never()).invoke(any())
        verify(subject).startTimer(
            typeId = eq(typeId),
            tags = eq(emptyList()),
            comment = eq(""),
            timeStarted = eq(AddRunningRecordMediator.StartTime.TakeCurrent),
            updateNotificationSwitch = eq(false),
            checkDefaultDuration = eq(true),
            useSelectedTags = eq(false),
            requestId = anyOrNull(),
        )
    }

    @Test
    fun default(): Unit = runBlocking {
        // When
        subject.startTimer(
            typeId = typeId,
            tags = emptyList(),
            comment = "",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Then
        verify(runningRecordInteractor).add(
            RunningRecord(
                id = typeId,
                timeStarted = currentTime,
                comment = "",
                tags = emptyList(),
            ),
        )
        verify(scheduledReminderNotificationInteractor).onActivityLifecycleEvent(
            event = RecordTimerEvent.STARTED,
            activityId = typeId,
            tagIds = emptyList(),
        )
        verify(notificationActivitySwitchInteractor).updateNotification()
    }

    @Test
    fun startTimerWithMissingTypeDoesNotSaveOrRefresh(): Unit = runBlocking {
        // Given
        `when`(recordTypeInteractor.get(typeId)).thenReturn(null)

        // When
        subject.startTimer(typeId = typeId, tags = emptyList(), comment = "")

        // Then
        verify(runningRecordInteractor, never()).add(any())
        verify(recordInteractor, never()).add(any())
        verifyNoInteractions(widgetInteractor, wearInteractor)
    }

    @Test
    fun addAfterChangeKeepsTimerRunningWithoutEmittingLifecycleEvent(): Unit = runBlocking {
        // Given
        `when`(recordTypeInteractor.get(typeId)).thenReturn(type.copy(defaultDuration = 1))

        // When
        subject.addAfterChange(
            typeId = typeId,
            timeStarted = currentTime,
            comment = "comment",
            tags = listOf(tag(tagId)),
        )

        // Then
        verify(runningRecordInteractor).add(
            RunningRecord(
                id = typeId,
                timeStarted = currentTime,
                comment = "comment",
                tags = listOf(tag(tagId)),
            ),
        )
        verify(recordInteractor, never()).add(any())
        verify(notificationActivitySwitchInteractor).updateNotification()
        verify(notificationGoalTimeInteractor).checkAndRescheduleTags(listOf(tagId))
        verifyNoInteractions(scheduledReminderNotificationInteractor)
    }

    @Test
    fun addAfterChangeWithMissingTypeDoesNotSaveOrRefresh(): Unit = runBlocking {
        // Given
        `when`(recordTypeInteractor.get(typeId)).thenReturn(null)

        // When
        subject.addAfterChange(
            typeId = typeId,
            timeStarted = currentTime,
            comment = "",
            tags = emptyList(),
        )

        // Then
        verify(runningRecordInteractor, never()).add(any())
        verify(recordInteractor, never()).add(any())
        verifyNoInteractions(widgetInteractor, wearInteractor, scheduledReminderNotificationInteractor)
    }

    @Test
    fun startTimerAdditional() = runBlocking {
        // Given
        `when`(recordTagInteractor.getAll()).thenReturn(listOf(recordTag(tagId)))

        // When
        subject.startTimer(
            typeId = 1,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Then
        verify(activityStartedStoppedBroadcastInteractor).onActionActivityStarted(
            typeId = typeId,
            tagIds = listOf(tagId),
            comment = "comment",
            timeStarted = currentTime,
            requestId = null,
        )
        verify(notificationGoalCountInteractor).checkAndShow(typeId)
        verify(pomodoroStartInteractor).checkAndStart(typeId)
    }

    @Test
    fun startTimerUseSelectedTags(): Unit = runBlocking {
        // Given
        val selectedTags = listOf(tag(tagId2, 2.5))
        `when`(recordTagInteractor.getAll()).thenReturn(listOf(recordTag(tagId2)))

        // When
        subject.startTimer(
            typeId = typeId,
            tags = selectedTags,
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
            useSelectedTags = true,
        )

        // Then
        verify(recordTypeToDefaultTagInteractor, never()).getTags(any())
        verify(activityStartedStoppedBroadcastInteractor).onActionActivityStarted(
            typeId = typeId,
            tagIds = selectedTags.map { it.tagId },
            comment = "comment",
            timeStarted = currentTime,
            requestId = null,
        )
        verify(runningRecordInteractor).add(
            RunningRecord(
                id = typeId,
                timeStarted = currentTime,
                comment = "comment",
                tags = selectedTags,
            ),
        )
    }

    @Test
    fun multitaskingEnabled(): Unit = runBlocking {
        // Given
        `when`(prefsInteractor.getAllowMultitasking()).thenReturn(true)

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Then
        verify(runningRecordInteractor, never()).getAll()
        verify(removeRunningRecordMediator, never()).removeWithRecordAdd(
            runningRecord = any(),
            updateWidgets = any(),
            updateNotificationSwitch = any(),
            timeEnded = anyOrNull(),
            requestId = anyOrNull(),
        )
    }

    @Test
    fun multitaskingDisabled(): Unit = runBlocking {
        // Given
        `when`(prefsInteractor.getAllowMultitasking()).thenReturn(false)
        `when`(runningRecordInteractor.getAll()).thenReturn(runningRecords)

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Then
        verify(runningRecordInteractor).getAll()
        verify(removeRunningRecordMediator).removeWithRecordAdd(
            runningRecord = eq(runningRecords[0]),
            updateWidgets = eq(false),
            updateNotificationSwitch = eq(false),
            timeEnded = eq(currentTime),
            requestId = anyOrNull(),
        )
        verify(removeRunningRecordMediator).removeWithRecordAdd(
            runningRecord = eq(runningRecords[1]),
            updateWidgets = eq(false),
            updateNotificationSwitch = eq(false),
            timeEnded = eq(currentTime),
            requestId = anyOrNull(),
        )
    }

    @Test
    fun defaultTag(): Unit = runBlocking {
        // Given
        `when`(recordTagInteractor.getAll()).thenReturn(listOf(recordTag(tagId), recordTag(tagId2)))
        `when`(recordTypeToDefaultTagInteractor.getTags(typeId)).thenReturn(setOf(tagId2))

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Then
        verify(runningRecordInteractor).add(
            RunningRecord(
                id = typeId,
                timeStarted = currentTime,
                comment = "comment",
                tags = listOf(tag(tagId), tag(tagId2)),
            ),
        )
    }

    @Test
    fun rulesMultitaskingEnabled(): Unit = runBlocking {
        // Given
        `when`(prefsInteractor.getAllowMultitasking()).thenReturn(false)
        `when`(complexRuleProcessActionInteractor.hasRules()).thenReturn(true)
        `when`(runningRecordInteractor.getAll()).thenReturn(runningRecords)
        `when`(complexRuleProcessActionInteractor.processRules(any(), any(), any())).thenReturn(
            ComplexRuleProcessActionInteractor.Result(
                isMultitaskingAllowed = ResultContainer.Defined(true),
                disallowOnlyPreviousTypeIds = emptySet(),
                tags = emptyList(),
                tagIdsToSelectValueOnStart = emptySet(),
            ),
        )

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Than
        verify(complexRuleProcessActionInteractor).processRules(
            timeStarted = eq(value = currentTime),
            startingTypeId = eq(typeId),
            currentTypeIds = eq(setOf(typeId2, typeId3)),
        )
        verify(removeRunningRecordMediator, never()).removeWithRecordAdd(
            runningRecord = any(),
            updateWidgets = any(),
            updateNotificationSwitch = any(),
            timeEnded = anyOrNull(),
            requestId = anyOrNull(),
        )
    }

    @Test
    fun rulesMultitaskingDisabled(): Unit = runBlocking {
        // Given
        `when`(prefsInteractor.getAllowMultitasking()).thenReturn(true)
        `when`(complexRuleProcessActionInteractor.hasRules()).thenReturn(true)
        `when`(runningRecordInteractor.getAll()).thenReturn(runningRecords)
        `when`(complexRuleProcessActionInteractor.processRules(any(), any(), any())).thenReturn(
            ComplexRuleProcessActionInteractor.Result(
                isMultitaskingAllowed = ResultContainer.Defined(false),
                disallowOnlyPreviousTypeIds = emptySet(),
                tags = emptyList(),
                tagIdsToSelectValueOnStart = emptySet(),
            ),
        )

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Than
        verify(complexRuleProcessActionInteractor).processRules(
            timeStarted = eq(value = currentTime),
            startingTypeId = eq(typeId),
            currentTypeIds = eq(setOf(typeId2, typeId3)),
        )
        verify(removeRunningRecordMediator, times(2)).removeWithRecordAdd(
            runningRecord = any(),
            updateWidgets = any(),
            updateNotificationSwitch = any(),
            timeEnded = anyOrNull(),
            requestId = anyOrNull(),
        )
    }

    @Test
    fun rulesDisallowOnlyPreviousStopsSubset(): Unit = runBlocking {
        // Given
        `when`(prefsInteractor.getAllowMultitasking()).thenReturn(true)
        `when`(complexRuleProcessActionInteractor.hasRules()).thenReturn(true)
        `when`(runningRecordInteractor.getAll()).thenReturn(runningRecords)
        `when`(complexRuleProcessActionInteractor.processRules(any(), any(), any())).thenReturn(
            ComplexRuleProcessActionInteractor.Result(
                isMultitaskingAllowed = ResultContainer.Defined(false),
                disallowOnlyPreviousTypeIds = setOf(typeId2),
                tags = emptyList(),
                tagIdsToSelectValueOnStart = emptySet(),
            ),
        )

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Than
        verify(complexRuleProcessActionInteractor).processRules(
            timeStarted = eq(value = currentTime),
            startingTypeId = eq(typeId),
            currentTypeIds = eq(setOf(typeId2, typeId3)),
        )
        verify(removeRunningRecordMediator).removeWithRecordAdd(
            runningRecord = eq(runningRecords[0]),
            updateWidgets = eq(false),
            updateNotificationSwitch = eq(false),
            timeEnded = eq(currentTime),
            requestId = anyOrNull(),
        )
        verify(removeRunningRecordMediator, never()).removeWithRecordAdd(
            runningRecord = eq(runningRecords[1]),
            updateWidgets = any(),
            updateNotificationSwitch = any(),
            timeEnded = anyOrNull(),
            requestId = anyOrNull(),
        )
    }

    @Test
    fun rulesTags(): Unit = runBlocking {
        // Given
        `when`(recordTagInteractor.getAll()).thenReturn(
            listOf(recordTag(tagId), recordTag(tagId2)),
        )
        `when`(complexRuleProcessActionInteractor.hasRules()).thenReturn(true)
        `when`(runningRecordInteractor.getAll()).thenReturn(runningRecords)
        `when`(complexRuleProcessActionInteractor.processRules(any(), any(), any())).thenReturn(
            ComplexRuleProcessActionInteractor.Result(
                isMultitaskingAllowed = ResultContainer.Undefined,
                disallowOnlyPreviousTypeIds = emptySet(),
                tags = listOf(tag(tagId2)),
                tagIdsToSelectValueOnStart = emptySet(),
            ),
        )

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Than
        verify(complexRuleProcessActionInteractor).processRules(
            timeStarted = eq(value = currentTime),
            startingTypeId = eq(typeId),
            currentTypeIds = eq(setOf(typeId2, typeId3)),
        )
        verify(runningRecordInteractor).add(
            RunningRecord(
                id = typeId,
                timeStarted = currentTime,
                comment = "comment",
                tags = listOf(tag(tagId), tag(tagId2)),
            ),
        )
    }

    @Test
    fun rulesAssignTagValueFromRules(): Unit = runBlocking {
        // Given
        `when`(recordTagInteractor.getAll()).thenReturn(
            listOf(recordTag(tagId), recordTag(tagId2)),
        )
        `when`(complexRuleProcessActionInteractor.hasRules()).thenReturn(true)
        `when`(runningRecordInteractor.getAll()).thenReturn(runningRecords)
        `when`(complexRuleProcessActionInteractor.processRules(any(), any(), any())).thenReturn(
            ComplexRuleProcessActionInteractor.Result(
                isMultitaskingAllowed = ResultContainer.Undefined,
                disallowOnlyPreviousTypeIds = emptySet(),
                tags = listOf(tag(tagId2, 3.5)),
                tagIdsToSelectValueOnStart = emptySet(),
            ),
        )

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Then
        verify(runningRecordInteractor).add(
            RunningRecord(
                id = typeId,
                timeStarted = currentTime,
                comment = "comment",
                tags = listOf(tag(tagId), tag(tagId2, 3.5)),
            ),
        )
    }

    @Test
    fun ruleTagValueOverridesCurrentNull(): Unit = runBlocking {
        // Given
        `when`(recordTagInteractor.getAll()).thenReturn(listOf(recordTag(tagId)))
        `when`(complexRuleProcessActionInteractor.hasRules()).thenReturn(true)
        `when`(runningRecordInteractor.getAll()).thenReturn(runningRecords)
        `when`(complexRuleProcessActionInteractor.processRules(any(), any(), any())).thenReturn(
            ComplexRuleProcessActionInteractor.Result(
                isMultitaskingAllowed = ResultContainer.Undefined,
                disallowOnlyPreviousTypeIds = emptySet(),
                tags = listOf(tag(tagId, 2.0)),
                tagIdsToSelectValueOnStart = emptySet(),
            ),
        )

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Then
        verify(runningRecordInteractor).add(
            RunningRecord(
                id = typeId,
                timeStarted = currentTime,
                comment = "comment",
                tags = listOf(tag(tagId, 2.0)),
            ),
        )
    }

    @Test
    fun rulesWithPrevRecords(): Unit = runBlocking {
        // Given
        `when`(complexRuleProcessActionInteractor.hasRules()).thenReturn(true)
        `when`(runningRecordInteractor.getAll()).thenReturn(emptyList())
        `when`(recordInteractor.getAllPrev(any())).thenReturn(
            listOf(
                Record(
                    id = 0L,
                    typeId = typeId2,
                    timeStarted = 0,
                    timeEnded = 0,
                    comment = "",
                    tags = emptyList(),
                ),
                Record(
                    id = 0L,
                    typeId = typeId3,
                    timeStarted = 0,
                    timeEnded = 0,
                    comment = "",
                    tags = emptyList(),
                ),
            ),
        )
        `when`(complexRuleProcessActionInteractor.processRules(any(), any(), any())).thenReturn(
            ComplexRuleProcessActionInteractor.Result(
                isMultitaskingAllowed = ResultContainer.Undefined,
                disallowOnlyPreviousTypeIds = emptySet(),
                tags = emptyList(),
                tagIdsToSelectValueOnStart = emptySet(),
            ),
        )

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Than
        verify(complexRuleProcessActionInteractor).processRules(
            timeStarted = eq(value = currentTime),
            startingTypeId = eq(typeId),
            currentTypeIds = eq(setOf(typeId2, typeId3)),
        )
    }

    @Test
    fun rulesWithPastTimestamp(): Unit = runBlocking {
        // Given
        val timestamp = 1L
        `when`(complexRuleProcessActionInteractor.hasRules()).thenReturn(true)
        `when`(runningRecordInteractor.getAll()).thenReturn(runningRecords)
        `when`(recordInteractor.getAllPrev(any())).thenReturn(
            listOf(
                Record(
                    id = 0L,
                    typeId = typeId2,
                    timeStarted = 0,
                    timeEnded = 0,
                    comment = "",
                    tags = emptyList(),
                ),
                Record(
                    id = 0L,
                    typeId = typeId3,
                    timeStarted = 0,
                    timeEnded = 0,
                    comment = "",
                    tags = emptyList(),
                ),
            ),
        )
        `when`(complexRuleProcessActionInteractor.processRules(any(), any(), any())).thenReturn(
            ComplexRuleProcessActionInteractor.Result(
                isMultitaskingAllowed = ResultContainer.Undefined,
                disallowOnlyPreviousTypeIds = emptySet(),
                tags = emptyList(),
                tagIdsToSelectValueOnStart = emptySet(),
            ),
        )

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.Timestamp(timestamp),
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Than
        verify(complexRuleProcessActionInteractor).processRules(
            timeStarted = eq(timestamp),
            startingTypeId = eq(typeId),
            currentTypeIds = eq(setOf(typeId2, typeId3)),
        )
    }

    @Test
    fun defaultDurationRefreshesWidgetsAndWearAfterSaving(): Unit = runBlocking {
        // Given
        `when`(runningRecordInteractor.getAll()).thenReturn(runningRecords)
        `when`(recordTagInteractor.getAll()).thenReturn(listOf(recordTag(tagId)))
        `when`(recordTypeInteractor.get(typeId)).thenReturn(
            type.copy(defaultDuration = 1),
        )

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Then
        val order = inOrder(removeRunningRecordMediator, recordInteractor, widgetInteractor, wearInteractor)
        runningRecords.forEach { runningRecord ->
            order.verify(removeRunningRecordMediator).removeWithRecordAdd(
                runningRecord = runningRecord,
                updateWidgets = false,
                updateNotificationSwitch = false,
                timeEnded = currentTime,
                requestId = null,
            )
        }
        order.verify(recordInteractor).add(
            Record(
                id = 0L,
                typeId = typeId,
                timeStarted = currentTime,
                timeEnded = currentTime + 1000L,
                comment = "comment",
                tags = listOf(tag(tagId)),
            ),
        )
        order.verify(widgetInteractor).updateWidgets(WidgetType.RECORD_TYPE)
        order.verify(widgetInteractor).updateWidgets(WidgetType.UNIVERSAL)
        order.verify(wearInteractor).update()
        verify(widgetInteractor, never()).updateSingleWidgets(any())
        verify(notificationActivitySwitchInteractor).updateNotification()
        verify(notificationGoalTimeInteractor).checkAndRescheduleTags(listOf(tagId))
        verify(runningRecordInteractor, never()).add(any())
    }

    @Test
    fun defaultDurationWithCheckDisabled(): Unit = runBlocking {
        // Given
        `when`(recordTagInteractor.getAll()).thenReturn(listOf(recordTag(tagId)))
        `when`(recordTypeInteractor.get(typeId)).thenReturn(
            type.copy(defaultDuration = 1),
        )

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = false,
        )

        // Than
        verify(runningRecordInteractor).add(
            RunningRecord(
                id = typeId,
                timeStarted = currentTime,
                comment = "comment",
                tags = listOf(tag(tagId)),
            ),
        )
        verify(recordInteractor, never()).add(any())
    }

    @Test
    fun retroactiveNoPrevRefreshesWidgetsAndWear(): Unit = runBlocking {
        // Given
        `when`(recordTagInteractor.getAll()).thenReturn(listOf(recordTag(tagId)))
        `when`(prefsInteractor.getRetroactiveTrackingMode()).thenReturn(true)
        `when`(recordInteractor.getAllPrev(any())).thenReturn(emptyList())

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Then
        verify(runningRecordInteractor, never()).add(any())
        verify(addRecordMediator).add(
            record = eq(
                Record(
                    id = 0L,
                    typeId = typeId,
                    timeStarted = currentTime - TimeUnit.MINUTES.toMillis(5),
                    timeEnded = currentTime,
                    comment = "comment",
                    tags = listOf(tag(tagId)),
                ),
            ),
            updateNotificationSwitch = eq(true),
            isInstantRecord = eq(false),
        )
        verify(widgetInteractor).updateWidgets(WidgetType.RECORD_TYPE)
        verify(widgetInteractor).updateWidgets(WidgetType.UNIVERSAL)
        verify(wearInteractor).update()
        verify(widgetInteractor, never()).updateSingleWidgets(any())
    }

    @Test
    fun retroactive(): Unit = runBlocking {
        // Given
        `when`(recordTagInteractor.getAll()).thenReturn(listOf(recordTag(tagId)))
        `when`(prefsInteractor.getRetroactiveTrackingMode()).thenReturn(true)
        `when`(recordInteractor.getAllPrev(any())).thenReturn(
            listOf(
                Record(
                    id = 10L,
                    typeId = typeId2,
                    timeStarted = 1000,
                    timeEnded = 2000,
                    comment = "",
                    tags = emptyList(),
                ),
            ),
        )

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Then
        verify(runningRecordInteractor, never()).add(any())
        verify(addRecordMediator).add(
            record = eq(
                Record(
                    id = 0L,
                    typeId = typeId,
                    timeStarted = 2000,
                    timeEnded = currentTime,
                    comment = "comment",
                    tags = listOf(tag(tagId)),
                ),
            ),
            updateNotificationSwitch = eq(true),
            isInstantRecord = eq(false),
        )
    }

    @Test
    fun retroactiveNoMerge(): Unit = runBlocking {
        // Given
        `when`(recordTagInteractor.getAll()).thenReturn(listOf(recordTag(tagId), recordTag(tagId2)))
        `when`(prefsInteractor.getRetroactiveTrackingMode()).thenReturn(true)
        `when`(recordInteractor.getAllPrev(any())).thenReturn(
            listOf(
                Record(
                    id = 10L,
                    typeId = typeId,
                    timeStarted = 1000,
                    timeEnded = 2000,
                    comment = "comment1",
                    tags = listOf(tag(tagId)),
                ),
            ),
        )

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId2)),
            comment = "comment2",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Then
        verify(runningRecordInteractor, never()).add(any())
        verify(addRecordMediator).add(
            record = eq(
                Record(
                    id = 0L,
                    typeId = typeId,
                    timeStarted = 2000,
                    timeEnded = currentTime,
                    comment = "comment2",
                    tags = listOf(tag(tagId2)),
                ),
            ),
            updateNotificationSwitch = eq(true),
            isInstantRecord = eq(false),
        )
    }

    @Test
    fun retroactiveMergeKeepData(): Unit = runBlocking {
        // Given
        `when`(prefsInteractor.getRetroactiveTrackingMode()).thenReturn(true)
        `when`(recordTagInteractor.getAll()).thenReturn(listOf(recordTag(tagId)))
        `when`(recordInteractor.getAllPrev(any())).thenReturn(
            listOf(
                Record(
                    id = 10L,
                    typeId = typeId,
                    timeStarted = 1000,
                    timeEnded = 2000,
                    comment = "comment1",
                    tags = listOf(tag(tagId)),
                ),
            ),
        )

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Then
        verify(runningRecordInteractor, never()).add(any())
        verify(addRecordMediator).add(
            record = eq(
                Record(
                    id = 10L,
                    typeId = typeId,
                    timeStarted = 1000,
                    timeEnded = currentTime,
                    comment = "comment1",
                    tags = listOf(tag(tagId)),
                ),
            ),
            updateNotificationSwitch = eq(true),
            isInstantRecord = eq(false),
        )
    }

    @Test
    fun retroactiveUsesDefaultDurationEvenWhenCheckDisabled(): Unit = runBlocking {
        // Given
        `when`(recordTagInteractor.getAll()).thenReturn(listOf(recordTag(tagId2)))
        `when`(prefsInteractor.getRetroactiveTrackingMode()).thenReturn(true)
        `when`(recordInteractor.getAllPrev(any())).thenReturn(
            listOf(
                Record(
                    id = 10L,
                    typeId = typeId,
                    timeStarted = 1000,
                    timeEnded = 2000,
                    comment = "comment1",
                    tags = listOf(tag(tagId)),
                ),
            ),
        )
        `when`(recordTypeInteractor.get(typeId)).thenReturn(
            type.copy(defaultDuration = 1),
        )

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId2)),
            comment = "comment2",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = false,
        )

        // Then
        verify(runningRecordInteractor, never()).add(any())
        verify(addRecordMediator).add(
            record = eq(
                Record(
                    id = 0L,
                    typeId = typeId,
                    timeStarted = currentTime - 1000,
                    timeEnded = currentTime,
                    comment = "comment2",
                    tags = listOf(tag(tagId2)),
                ),
            ),
            updateNotificationSwitch = eq(true),
            isInstantRecord = eq(true),
        )
    }

    @Test
    fun retroactiveMultitasking(): Unit = runBlocking {
        // Given
        `when`(recordTagInteractor.getAll()).thenReturn(listOf(recordTag(tagId), recordTag(tagId2)))
        `when`(prefsInteractor.getRetroactiveTrackingMode()).thenReturn(true)
        `when`(prefsInteractor.getAllowMultitasking()).thenReturn(true)
        `when`(recordInteractor.getAllPrev(any())).thenReturn(
            listOf(
                Record(
                    id = 10L,
                    typeId = typeId2,
                    timeStarted = 1000,
                    timeEnded = 3000,
                    comment = "comment1",
                    tags = listOf(tag(tagId)),
                ),
                Record(
                    id = 20L,
                    typeId = typeId3,
                    timeStarted = 2000,
                    timeEnded = 3000,
                    comment = "comment2",
                    tags = listOf(tag(tagId2)),
                ),
            ),
        )
        val types = listOf(
            RecordType(typeId2, "", "", AppColor(1, "", null), 0, ""),
            RecordType(typeId3, "", "", AppColor(1, "", null), 0, ""),
        )
        `when`(recordTypeInteractor.getAll()).thenReturn(types)

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Then
        verify(runningRecordInteractor, never()).add(any())
        verify(recordInteractor).updateTimeEnded(
            recordId = eq(10L),
            timeEnded = eq(currentTime),
        )
        verify(recordInteractor).updateTimeEnded(
            recordId = eq(20L),
            timeEnded = eq(currentTime),
        )
        verify(addRecordMediator).add(
            record = eq(
                Record(
                    id = 0L,
                    typeId = typeId,
                    timeStarted = 3000,
                    timeEnded = currentTime,
                    comment = "comment",
                    tags = listOf(tag(tagId)),
                ),
            ),
            updateNotificationSwitch = eq(true),
            isInstantRecord = eq(false),
        )
    }

    @Test
    fun retroactiveMultitaskingMerge(): Unit = runBlocking {
        // Given
        `when`(prefsInteractor.getRetroactiveTrackingMode()).thenReturn(true)
        `when`(prefsInteractor.getAllowMultitasking()).thenReturn(true)
        `when`(recordTagInteractor.getAll()).thenReturn(listOf(recordTag(tagId), recordTag(tagId2)))
        `when`(recordInteractor.getAllPrev(any())).thenReturn(
            listOf(
                Record(
                    id = 5L,
                    typeId = typeId,
                    timeStarted = 500,
                    timeEnded = 3000,
                    comment = "comment",
                    tags = listOf(tag(tagId)),
                ),
                Record(
                    id = 10L,
                    typeId = typeId2,
                    timeStarted = 1000,
                    timeEnded = 3000,
                    comment = "comment1",
                    tags = listOf(tag(tagId)),
                ),
                Record(
                    id = 20L,
                    typeId = typeId3,
                    timeStarted = 2000,
                    timeEnded = 3000,
                    comment = "comment2",
                    tags = listOf(tag(tagId2)),
                ),
                Record(
                    id = 30L,
                    typeId = typeId4,
                    timeStarted = 3000,
                    timeEnded = 3000,
                    comment = "",
                    tags = emptyList(),
                ),
            ),
        )
        val types = listOf(
            RecordType(typeId2, "", "", AppColor(1, "", null), 0, ""),
            RecordType(typeId3, "", "", AppColor(1, "", null), 0, ""),
            RecordType(typeId4, "", "", AppColor(1, "", null), 1, ""),
        )
        `when`(recordTypeInteractor.getAll()).thenReturn(types)

        // When
        subject.startTimer(
            typeId = typeId,
            tags = listOf(tag(tagId)),
            comment = "comment",
            timeStarted = AddRunningRecordMediator.StartTime.TakeCurrent,
            updateNotificationSwitch = true,
            checkDefaultDuration = true,
        )

        // Then
        verify(runningRecordInteractor, never()).add(any())
        verify(recordInteractor, never()).updateTimeEnded(
            recordId = eq(5L),
            timeEnded = any(),
        )
        verify(recordInteractor).updateTimeEnded(
            recordId = eq(10L),
            timeEnded = eq(currentTime),
        )
        verify(recordInteractor).updateTimeEnded(
            recordId = eq(20L),
            timeEnded = eq(currentTime),
        )
        verify(recordInteractor, never()).updateTimeEnded(
            recordId = eq(30L),
            timeEnded = any(),
        )
        verify(addRecordMediator).add(
            record = eq(
                Record(
                    id = 5L,
                    typeId = typeId,
                    timeStarted = 500,
                    timeEnded = currentTime,
                    comment = "comment",
                    tags = listOf(tag(tagId)),
                ),
            ),
            updateNotificationSwitch = eq(true),
            isInstantRecord = eq(false),
        )
    }
}
