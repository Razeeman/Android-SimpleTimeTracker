package com.example.util.simpletimetracker.domain.record.interactor

import com.example.util.simpletimetracker.domain.notifications.interactor.NotificationActivitySwitchInteractor
import com.example.util.simpletimetracker.domain.notifications.interactor.NotificationGoalTimeInteractor
import com.example.util.simpletimetracker.domain.notifications.interactor.UpdateExternalViewsInteractor
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.domain.record.model.Record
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

class AddRecordMediatorTest {

    private val recordInteractor: RecordInteractor = mock()
    private val prefsInteractor: PrefsInteractor = mock()
    private val notificationActivitySwitchInteractor: NotificationActivitySwitchInteractor = mock()
    private val notificationGoalTimeInteractor: NotificationGoalTimeInteractor = mock()
    private val widgetInteractor: WidgetInteractor = mock()
    private val wearInteractor: WearInteractor = mock()

    private val externalViewsInteractor = UpdateExternalViewsInteractor(
        recordTypeCategoryInteractor = mock(),
        runningRecordInteractor = mock(),
        filterActiveGoalsInteractor = mock(),
        notificationTypeInteractor = mock(),
        notificationActivitySwitchInteractor = notificationActivitySwitchInteractor,
        notificationInactivityInteractor = mock(),
        notificationActivityInteractor = mock(),
        notificationGoalTimeInteractor = notificationGoalTimeInteractor,
        notificationGoalRangeEndInteractor = mock(),
        scheduledReminderNotificationInteractor = mock(),
        widgetInteractor = widgetInteractor,
        wearInteractor = wearInteractor,
        prefsInteractor = prefsInteractor,
    )

    private val subject = AddRecordMediator(
        recordInteractor = recordInteractor,
        externalViewsInteractor = externalViewsInteractor,
    )

    @Before
    fun before(): Unit = runBlocking {
        `when`(prefsInteractor.getRetroactiveTrackingMode()).thenReturn(false)
    }

    @Test
    fun batchAddLimitsSingleActivityWidgetRefreshToAffectedTypes(): Unit = runBlocking {
        // Given
        val firstRecord = Record(
            typeId = 1L,
            timeStarted = 1000L,
            timeEnded = 2000L,
            comment = "",
            tags = listOf(tag(10L)),
        )
        val secondRecord = firstRecord.copy(typeId = 2L, tags = listOf(tag(10L), tag(20L)))
        val thirdRecord = firstRecord.copy(timeStarted = 2000L, timeEnded = 3000L)

        // When
        subject.add(
            records = listOf(firstRecord, secondRecord, thirdRecord),
            updateNotificationSwitch = false,
        )

        // Then
        val order = inOrder(recordInteractor, widgetInteractor)
        order.verify(recordInteractor).add(firstRecord)
        order.verify(recordInteractor).add(secondRecord)
        order.verify(recordInteractor).add(thirdRecord)
        order.verify(widgetInteractor).updateSingleWidgets(listOf(1L, 2L))
        verify(widgetInteractor).updateWidgets(WidgetType.STATISTICS_CHART)
        verify(widgetInteractor).updateWidgets(WidgetType.GRID)
        verify(widgetInteractor, never()).updateWidgets(WidgetType.RECORD_TYPE)
        verify(widgetInteractor, never()).updateWidgets(WidgetType.UNIVERSAL)
        verify(notificationGoalTimeInteractor).checkAndReschedule(listOf(1L, 2L))
        verify(notificationGoalTimeInteractor).checkAndRescheduleTags(listOf(10L, 20L))
        verifyNoInteractions(wearInteractor, notificationActivitySwitchInteractor)
    }

    @Test
    fun afterAddingUntaggedRecordSkipsTagGoalRescheduling(): Unit = runBlocking {
        // When
        subject.doAfterAdd(typeIds = listOf(1L), tagIds = emptyList())

        // Then
        verifyNoInteractions(recordInteractor)
        verify(notificationGoalTimeInteractor).checkAndReschedule(listOf(1L))
        verify(notificationGoalTimeInteractor, never()).checkAndRescheduleTags(any())
    }

    @Test
    fun changingRecordTypeRefreshesSingleActivityWidgetsForBothTypes(): Unit = runBlocking {
        val originalTypeId = 1L
        val record = Record(
            id = 3L,
            typeId = 2L,
            timeStarted = 1000L,
            timeEnded = 2000L,
            comment = "",
            tags = emptyList(),
        )

        subject.add(record)
        externalViewsInteractor.onRecordChangeType(listOf(originalTypeId))

        val order = inOrder(recordInteractor, widgetInteractor)
        order.verify(recordInteractor).add(record)
        order.verify(widgetInteractor).updateSingleWidgets(listOf(record.typeId))
        order.verify(widgetInteractor).updateSingleWidgets(listOf(originalTypeId))
    }
}
