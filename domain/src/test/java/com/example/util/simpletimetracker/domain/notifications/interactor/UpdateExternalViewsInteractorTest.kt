package com.example.util.simpletimetracker.domain.notifications.interactor

import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.domain.record.interactor.RunningRecordInteractor
import com.example.util.simpletimetracker.domain.widget.interactor.WidgetInteractor
import com.example.util.simpletimetracker.domain.widget.model.WidgetType
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.kotlin.whenever

class UpdateExternalViewsInteractorTest {

    private val prefsInteractor: PrefsInteractor = mock()
    private val runningRecordInteractor: RunningRecordInteractor = mock()
    private val widgetInteractor: WidgetInteractor = mock()
    private val notificationActivitySwitchInteractor: NotificationActivitySwitchInteractor = mock()

    private val subject = UpdateExternalViewsInteractor(
        recordTypeCategoryInteractor = mock(),
        runningRecordInteractor = runningRecordInteractor,
        filterActiveGoalsInteractor = mock(),
        notificationTypeInteractor = mock(),
        notificationActivitySwitchInteractor = notificationActivitySwitchInteractor,
        notificationInactivityInteractor = mock(),
        notificationActivityInteractor = mock(),
        notificationGoalTimeInteractor = mock(),
        notificationGoalRangeEndInteractor = mock(),
        scheduledReminderNotificationInteractor = mock(),
        widgetInteractor = widgetInteractor,
        wearInteractor = mock(),
        prefsInteractor = prefsInteractor,
    )

    @Test
    fun deletingArchivedActivityRefreshesLastRecordNotification(): Unit = runBlocking {
        whenever(runningRecordInteractor.getAll()).thenReturn(emptyList())

        subject.onTypeRemove(
            typeId = 1L,
            fromArchive = true,
            removedGoalIds = emptyList(),
            affectedCategoryIds = emptySet(),
        )

        verify(notificationActivitySwitchInteractor).updateNotification()
    }

    @Test
    fun changingRecordActivityRefreshesSingleWidgetsForPreviousActivities(): Unit = runBlocking {
        whenever(prefsInteractor.getRetroactiveTrackingMode()).thenReturn(false)

        subject.onRecordChangeType(originalTypeIds = listOf(1L, 2L))

        verify(widgetInteractor).updateSingleWidgets(listOf(1L, 2L))
    }

    @Test
    fun noPreviousActivitiesSkipsWidgetRefresh(): Unit = runBlocking {
        subject.onRecordChangeType(originalTypeIds = emptyList())

        verifyNoInteractions(widgetInteractor)
    }

    @Test
    fun periodEndRefreshesGoalsWidgets(): Unit = runBlocking {
        subject.onGoalRangeEnd()

        verify(widgetInteractor).updateWidgets(WidgetType.GOALS)
    }

    @Test
    fun savingTagRefreshesStatisticsWidgets(): Unit = runBlocking {
        subject.onTagAddOrChange(tagId = 1L, removedGoalIds = emptyList())

        verify(widgetInteractor).updateWidgets(WidgetType.STATISTICS_CHART)
        verify(widgetInteractor).updateWidgets(WidgetType.GOALS)
    }

    @Test
    fun deletingTagRefreshesStatisticsWidgets(): Unit = runBlocking {
        subject.onTagRemove(tagId = 1L, fromArchive = false, removedGoalIds = emptyList())

        verify(widgetInteractor).updateWidgets(WidgetType.STATISTICS_CHART)
        verify(widgetInteractor).updateWidgets(WidgetType.GOALS)
    }

    @Test
    fun deletingArchivedTagRefreshesStatisticsWidgets(): Unit = runBlocking {
        subject.onTagRemove(tagId = 1L, fromArchive = true, removedGoalIds = emptyList())

        verify(widgetInteractor).updateWidgets(WidgetType.STATISTICS_CHART)
        verify(widgetInteractor).updateWidgets(WidgetType.GOALS)
    }
}
