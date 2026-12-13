package com.example.util.simpletimetracker.domain.prefs.interactor

import com.example.util.simpletimetracker.domain.prefs.repo.PrefsRepo
import com.example.util.simpletimetracker.domain.statistics.model.StatisticsDetailSection
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class PrefsInteractorStatisticsDetailSectionOrderTest {

    private val prefsRepo: PrefsRepo = mock()
    private val prefsInteractor = PrefsInteractor(
        prefsRepo = prefsRepo,
        isSystemInDarkModeInteractor = mock(),
        isExportFormatAvailableInteractor = mock(),
        daysOfWeekDataLocalMapper = mock(),
        calendarTypeMapper = mock(),
    )

    @Test
    fun emptyOrderUsesDefaultOrder(): Unit = runBlocking {
        whenever(prefsRepo.statisticsDetailSectionOrder).thenReturn("")
        assertEquals(
            listOf(
                StatisticsDetailSection.Overview,
                StatisticsDetailSection.Records,
                StatisticsDetailSection.Consistency,
                StatisticsDetailSection.TimePatterns,
                StatisticsDetailSection.RelatedActivities,
                StatisticsDetailSection.Goals,
                StatisticsDetailSection.TagValues,
                StatisticsDetailSection.Breakdown,
            ),
            prefsInteractor.getStatisticsDetailSectionOrder(),
        )
    }

    @Test
    fun partialOrderKeepsKnownSectionsExactlyOnce(): Unit = runBlocking {
        val expected = listOf(
            StatisticsDetailSection.TagValues,
            StatisticsDetailSection.Records,
            StatisticsDetailSection.Overview,
            StatisticsDetailSection.Consistency,
            StatisticsDetailSection.TimePatterns,
            StatisticsDetailSection.RelatedActivities,
            StatisticsDetailSection.Goals,
            StatisticsDetailSection.Breakdown,
        )
        val storedOrders = listOf(
            "6,unknown,1,6,8,",
            "6,tag_values,1,6,",
        )
        for (storedOrder in storedOrders) {
            whenever(prefsRepo.statisticsDetailSectionOrder).thenReturn(storedOrder)
            assertEquals(expected, prefsInteractor.getStatisticsDetailSectionOrder())
        }
    }
}
