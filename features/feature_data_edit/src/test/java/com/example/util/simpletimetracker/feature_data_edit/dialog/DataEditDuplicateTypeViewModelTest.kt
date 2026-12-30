package com.example.util.simpletimetracker.feature_data_edit.dialog

import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.domain.activityFilter.interactor.ActivityFilterInteractor
import com.example.util.simpletimetracker.domain.activitySuggestion.interactor.ActivitySuggestionInteractor
import com.example.util.simpletimetracker.domain.category.interactor.RecordTypeCategoryInteractor
import com.example.util.simpletimetracker.domain.color.model.AppColor
import com.example.util.simpletimetracker.domain.notifications.interactor.UpdateExternalViewsInteractor
import com.example.util.simpletimetracker.domain.recordType.interactor.RecordTypeGoalInteractor
import com.example.util.simpletimetracker.domain.recordType.interactor.RecordTypeInteractor
import com.example.util.simpletimetracker.domain.recordType.model.RecordType
import com.example.util.simpletimetracker.domain.recordType.model.RecordTypeGoal
import com.example.util.simpletimetracker.feature_base_adapter.recordType.RecordTypeViewData
import com.example.util.simpletimetracker.navigation.Router
import com.example.util.simpletimetracker.navigation.params.screen.StandardDialogParams
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DataEditDuplicateTypeViewModelTest {

    @Test
    fun `duplicate updates external views after goals and categories are copied`() {
        val type = RecordType(
            id = 1,
            name = "Games",
            icon = "",
            color = AppColor(colorId = 0, colorInt = "", gradient = null),
            defaultDuration = 0,
            note = "",
        )
        val goal = RecordTypeGoal(
            id = 5,
            idData = RecordTypeGoal.IdData.Type(1),
            range = RecordTypeGoal.Range.Daily,
            type = RecordTypeGoal.Type.Duration(60),
            subtype = RecordTypeGoal.Subtype.Goal,
            daysOfWeek = emptySet(),
        )
        val router: Router = mock()
        val resourceRepo: ResourceRepo = mock { on { getString(any()) } doReturn "" }
        val typeInteractor: RecordTypeInteractor = mock {
            onBlocking { get(1L) } doReturn type
            onBlocking { getAll(anyOrNull()) } doReturn emptyList()
            onBlocking { add(any()) } doReturn 2L
        }
        val categoryInteractor: RecordTypeCategoryInteractor = mock {
            onBlocking { getCategories(1L) } doReturn setOf(10L)
        }
        val goalInteractor: RecordTypeGoalInteractor = mock {
            onBlocking { getByType(1L) } doReturn listOf(goal)
        }
        val filterInteractor: ActivityFilterInteractor = mock {
            onBlocking { getByTypeId(1L) } doReturn emptyList()
        }
        val suggestionInteractor: ActivitySuggestionInteractor = mock {
            onBlocking { getAll() } doReturn emptyList()
        }
        val externalViewsInteractor: UpdateExternalViewsInteractor = mock()
        val viewModel = DataEditDuplicateTypeViewModel(
            router = router,
            resourceRepo = resourceRepo,
            prefsInteractor = mock(),
            recordTypeInteractor = typeInteractor,
            recordTypeCategoryInteractor = categoryInteractor,
            recordTypeGoalInteractor = goalInteractor,
            activityFilterInteractor = filterInteractor,
            recordTypeViewDataMapper = mock(),
            activitySuggestionInteractor = suggestionInteractor,
            externalViewsInteractor = externalViewsInteractor,
        )

        val item: RecordTypeViewData = mock { on { id } doReturn 1L }
        viewModel.onItemClick(item)
        val dialog = argumentCaptor<StandardDialogParams>()
        verify(router).navigate(dialog.capture(), anyOrNull())
        viewModel.onPositiveDialogClick(dialog.firstValue.tag, dialog.firstValue.data)

        runBlocking {
            inOrder(categoryInteractor, goalInteractor, externalViewsInteractor) {
                verify(categoryInteractor).addCategories(2L, listOf(10L))
                verify(goalInteractor).add(goal.copy(id = 0, idData = RecordTypeGoal.IdData.Type(2)))
                verify(externalViewsInteractor).onTypeAddOrChange(
                    typeId = 2L,
                    initialCategories = emptySet(),
                    removedCategories = emptySet(),
                    removedGoalIds = emptyList(),
                )
            }
        }
    }
}
