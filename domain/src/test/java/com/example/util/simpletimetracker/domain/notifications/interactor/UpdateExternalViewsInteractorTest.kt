package com.example.util.simpletimetracker.domain.notifications.interactor

import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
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
    private val widgetInteractor: WidgetInteractor = mock()

    private val subject = UpdateExternalViewsInteractor(
        recordTypeCategoryInteractor = mock(),
        runningRecordInteractor = mock(),
        filterActiveGoalsInteractor = mock(),
        notificationTypeInteractor = mock(),
        notificationActivitySwitchInteractor = mock(),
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
    fun savingTagRefreshesStatisticsWidgets(): Unit = runBlocking {
        subject.onTagAddOrChange(tagId = 1L, removedGoalIds = emptyList())

        verify(widgetInteractor).updateWidgets(WidgetType.STATISTICS_CHART)
    }

    @Test
    fun deletingTagRefreshesStatisticsWidgets(): Unit = runBlocking {
        subject.onTagRemove(tagId = 1L, fromArchive = false, removedGoalIds = emptyList())

        verify(widgetInteractor).updateWidgets(WidgetType.STATISTICS_CHART)
    }

    @Test
    fun deletingArchivedTagRefreshesStatisticsWidgets(): Unit = runBlocking {
        subject.onTagRemove(tagId = 1L, fromArchive = true, removedGoalIds = emptyList())

        verify(widgetInteractor).updateWidgets(WidgetType.STATISTICS_CHART)
    }
}
