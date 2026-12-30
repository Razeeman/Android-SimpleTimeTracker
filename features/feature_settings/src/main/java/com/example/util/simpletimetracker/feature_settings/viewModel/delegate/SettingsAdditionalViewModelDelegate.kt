package com.example.util.simpletimetracker.feature_settings.viewModel.delegate

import androidx.lifecycle.LiveData
import com.example.util.simpletimetracker.core.base.ViewModelDelegate
import com.example.util.simpletimetracker.core.extension.lazySuspend
import com.example.util.simpletimetracker.core.extension.set
import com.example.util.simpletimetracker.core.repo.ResourceRepo
import com.example.util.simpletimetracker.domain.extension.flip
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.domain.notifications.interactor.UpdateExternalViewsInteractor
import com.example.util.simpletimetracker.domain.record.interactor.RecordsContainerUpdateInteractor
import com.example.util.simpletimetracker.feature_base_adapter.ViewHolderType
import com.example.util.simpletimetracker.feature_settings.R
import com.example.util.simpletimetracker.feature_settings.api.OnSettingChangedInteractor
import com.example.util.simpletimetracker.feature_settings.api.SettingsBlock
import com.example.util.simpletimetracker.feature_settings.interactor.SettingsAdditionalViewDataInteractor
import com.example.util.simpletimetracker.feature_settings.mapper.SettingsAutomatedTrackingMapper
import com.example.util.simpletimetracker.feature_settings.mapper.SettingsMapper
import com.example.util.simpletimetracker.feature_settings.model.OptionsContent
import com.example.util.simpletimetracker.feature_settings.model.SettingsDialogTags
import com.example.util.simpletimetracker.navigation.Router
import com.example.util.simpletimetracker.navigation.params.screen.ActivitySuggestionsParams
import com.example.util.simpletimetracker.navigation.params.screen.ShortcutsParams
import com.example.util.simpletimetracker.navigation.params.screen.ComplexRulesParams
import com.example.util.simpletimetracker.navigation.params.screen.DataEditParams
import com.example.util.simpletimetracker.navigation.params.screen.DurationDialogParams
import com.example.util.simpletimetracker.navigation.params.screen.TypesSelectionDialogParams
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs

class SettingsAdditionalViewModelDelegate @Inject constructor(
    private val router: Router,
    private val prefsInteractor: PrefsInteractor,
    private val resourceRepo: ResourceRepo,
    private val settingsMapper: SettingsMapper,
    private val settingsAutomatedTrackingMapper: SettingsAutomatedTrackingMapper,
    private val settingsAdditionalViewDataInteractor: SettingsAdditionalViewDataInteractor,
    private val onSettingChangedInteractor: OnSettingChangedInteractor,
    private val externalViewsInteractor: UpdateExternalViewsInteractor,
    private val recordsContainerUpdateInteractor: RecordsContainerUpdateInteractor,
) : SettingsDelegate, ViewModelDelegate() {

    val keepScreenOnCheckbox: LiveData<Boolean>
        by lazySuspend { prefsInteractor.getKeepScreenOn() }

    private var parent: SettingsParent? = null
    private var isCollapsed: Boolean = true

    override fun init(parent: SettingsParent) {
        this.parent = parent
    }

    override suspend fun getViewData(): SettingsDelegate.ViewData {
        return SettingsDelegate.ViewData(
            key = Companion,
            data = settingsAdditionalViewDataInteractor.execute(isCollapsed = isCollapsed),
        )
    }

    override suspend fun getSheetViewData(content: OptionsContent): List<ViewHolderType>? {
        return when (content) {
            OptionsContent.AdditionalAutomatedTracking -> settingsAdditionalViewDataInteractor.executeAutomatedTrackingOptions()
            else -> null
        }
    }

    override fun onBlockClicked(block: SettingsBlock) {
        when (block) {
            SettingsBlock.AdditionalCollapse -> onCollapseClick()
            SettingsBlock.AdditionalIgnoreShort -> onIgnoreShortRecordsClicked()
            SettingsBlock.AdditionalShiftStartOfDay -> onStartOfDayClicked()
            SettingsBlock.AdditionalShiftStartOfDayButton -> onStartOfDaySignClicked()
            SettingsBlock.AdditionalAutomatedTracking -> onAutomatedTrackingClick()
            SettingsBlock.AdditionalAutomatedTrackingHelp -> onAutomatedTrackingHelpClick()
            SettingsBlock.AdditionalShowTagSelection -> onShowRecordTagSelectionClicked()
            SettingsBlock.AdditionalCloseAfterOneTag -> onRecordTagSelectionCloseClicked()
            SettingsBlock.AdditionalCloseAfterOneTagExcludeActivities -> onCloseAfterOneTagExcludeActivitiesClicked()
            SettingsBlock.AdditionalTagSelectionExcludeActivities -> onRecordTagSelectionExcludeActivitiesClicked()
            SettingsBlock.AdditionalShowCommentInput -> onShowCommentInputClicked()
            SettingsBlock.AdditionalCommentInputExcludeActivities -> onCommentInputExcludeActivitiesClicked()
            SettingsBlock.AdditionalKeepStatisticsRange -> onKeepStatisticsRangeClicked()
            SettingsBlock.AdditionalRetroactiveTrackingMode -> onRetroactiveTrackingModeClicked()
            SettingsBlock.AdditionalSendEvents -> onAutomatedTrackingSendEventsClicked()
            SettingsBlock.AdditionalReceiveQueries -> onAutomatedTrackingReceiveQueriesClicked()
            SettingsBlock.AdditionalAllowRecordEdits -> onAutomatedTrackingAllowRecordEditsClicked()
            SettingsBlock.AdditionalKeepScreenOn -> onKeepScreenOnClicked()
            SettingsBlock.AdditionalStartTimerByLongClick -> onStartTimerByLongClickClicked()
            SettingsBlock.AdditionalDataEdit -> onDataEditClick()
            SettingsBlock.AdditionalComplexRules -> onComplexRulesClick()
            SettingsBlock.AdditionalActivitySuggestions -> onActivitySuggestionsClick()
            SettingsBlock.AdditionalShortcuts -> onShortcutsClick()
            else -> {
                // Do nothing
            }
        }
    }

    override fun onSpinnerPositionSelected(block: SettingsBlock, position: Int) {
        when (block) {
            SettingsBlock.DisplayRepeatButtonMode -> onRepeatButtonSelected(position)
            SettingsBlock.AdditionalFirstDayOfWeek -> onFirstDayOfWeekSelected(position)
            else -> {
                // Do nothing
            }
        }
    }

    override fun onDurationSet(tag: String?, duration: Long) {
        onDurationSetDelegate(tag, duration)
    }

    override fun onDurationDisabled(tag: String?) {
        onDurationDisabledDelegate(tag)
    }

    override fun onTypesSelected(typeIds: List<Long>, tag: String) {
        onTypesSelectedDelegate(typeIds, tag)
    }

    override fun collapse() {
        isCollapsed = true
    }

    private fun onCollapseClick() = delegateScope.launch {
        isCollapsed = isCollapsed.flip()
        parent?.updateContent()
    }

    private fun onFirstDayOfWeekSelected(position: Int) {
        val newDayOfWeek = settingsMapper.toDayOfWeek(position)

        delegateScope.launch {
            prefsInteractor.setFirstDayOfWeek(newDayOfWeek)
            externalViewsInteractor.onFirstDayOfWeekChange()
            parent?.updateContent()
            recordsContainerUpdateInteractor.sendDateSelectorUpdate()
        }
    }

    private fun onRepeatButtonSelected(position: Int) {
        val newType = settingsMapper.toRepeatButtonType(position)

        delegateScope.launch {
            prefsInteractor.setRepeatButtonType(newType)
            parent?.updateContent()
        }
    }

    private fun onStartOfDayClicked() {
        delegateScope.launch {
            DurationDialogParams(
                tag = SettingsDialogTags.START_OF_DAY_DIALOG_TAG,
                value = DurationDialogParams.Value.DurationSeconds(
                    duration = abs(prefsInteractor.getStartOfDayShift()) / 1000,
                ),
                showSeconds = false,
            ).let(router::navigate)
        }
    }

    private fun onStartOfDaySignClicked() {
        delegateScope.launch {
            val newValue = prefsInteractor.getStartOfDayShift() * -1
            prefsInteractor.setStartOfDayShift(newValue)
            externalViewsInteractor.onStartOfDaySignChange()
            parent?.updateContent()
            recordsContainerUpdateInteractor.sendDateSelectorUpdate()
        }
    }

    private fun onKeepStatisticsRangeClicked() {
        delegateScope.launch {
            val newValue = !prefsInteractor.getKeepStatisticsRange()
            prefsInteractor.setKeepStatisticsRange(newValue)
            parent?.updateContent()
        }
    }

    private fun onRetroactiveTrackingModeClicked() {
        delegateScope.launch {
            val newValue = !prefsInteractor.getRetroactiveTrackingMode()
            prefsInteractor.setRetroactiveTrackingMode(newValue)
            parent?.updateContent()
            onSettingChangedInteractor.onRetroactiveTrackingModeChange()
        }
    }

    private fun onIgnoreShortRecordsClicked() {
        delegateScope.launch {
            DurationDialogParams(
                tag = SettingsDialogTags.IGNORE_SHORT_RECORDS_DIALOG_TAG,
                value = DurationDialogParams.Value.DurationSeconds(
                    duration = prefsInteractor.getIgnoreShortRecordsDuration(),
                ),
            ).let(router::navigate)
        }
    }

    private fun onShowRecordTagSelectionClicked() {
        delegateScope.launch {
            val newValue = !prefsInteractor.getShowRecordTagSelection()
            prefsInteractor.setShowRecordTagSelection(newValue)
            externalViewsInteractor.onShowRecordTagSelectionChange()
            parent?.updateContent()
        }
    }

    private fun onRecordTagSelectionCloseClicked() {
        delegateScope.launch {
            val newValue = !prefsInteractor.getRecordTagSelectionCloseAfterOne()
            prefsInteractor.setRecordTagSelectionCloseAfterOne(newValue)
            parent?.updateContent()
        }
    }

    private fun onRecordTagSelectionExcludeActivitiesClicked() = delegateScope.launch {
        TypesSelectionDialogParams(
            tag = SettingsDialogTags.TAG_EXCLUDE_ACTIVITIES_TYPES_SELECTION,
            title = resourceRepo.getString(
                R.string.record_tag_selection_exclude_activities_title,
            ),
            subtitle = resourceRepo.getString(
                R.string.record_tag_selection_exclude_activities_hint,
            ),
            type = TypesSelectionDialogParams.Type.Activity,
            selectedTypeIds = prefsInteractor.getRecordTagSelectionExcludeActivities(),
            selectedTagValues = emptyList(),
            selectedTagValueOnStart = emptyList(),
            isMultiSelectAvailable = true,
            idsShouldBeVisible = emptyList(),
            showHints = true,
            allowTagValueSelection = false,
        ).let(router::navigate)
    }

    private fun onCloseAfterOneTagExcludeActivitiesClicked() = delegateScope.launch {
        TypesSelectionDialogParams(
            tag = SettingsDialogTags.CLOSE_AFTER_ONE_TAG_EXCLUDE_ACTIVITIES_TYPES_SELECTION,
            title = resourceRepo.getString(
                R.string.record_tag_selection_exclude_activities_title,
            ),
            subtitle = "",
            type = TypesSelectionDialogParams.Type.Activity,
            selectedTypeIds = prefsInteractor.getCloseAfterOneTagExcludeActivities(),
            selectedTagValues = emptyList(),
            selectedTagValueOnStart = emptyList(),
            isMultiSelectAvailable = true,
            idsShouldBeVisible = emptyList(),
            showHints = true,
            allowTagValueSelection = false,
        ).let(router::navigate)
    }

    private fun onShowCommentInputClicked() = delegateScope.launch {
        delegateScope.launch {
            val newValue = !prefsInteractor.getShowCommentInput()
            prefsInteractor.setShowCommentInput(newValue)
            parent?.updateContent()
            externalViewsInteractor.onShowCommentInputChange()
        }
    }

    private fun onCommentInputExcludeActivitiesClicked() = delegateScope.launch {
        TypesSelectionDialogParams(
            tag = SettingsDialogTags.COMMENT_EXCLUDE_ACTIVITIES_TYPES_SELECTION,
            title = resourceRepo.getString(
                R.string.record_tag_selection_exclude_activities_title,
            ),
            subtitle = resourceRepo.getString(
                R.string.record_tag_selection_exclude_activities_hint,
            ),
            type = TypesSelectionDialogParams.Type.Activity,
            selectedTypeIds = prefsInteractor.getCommentInputExcludeActivities(),
            selectedTagValues = emptyList(),
            selectedTagValueOnStart = emptyList(),
            isMultiSelectAvailable = true,
            idsShouldBeVisible = emptyList(),
            showHints = true,
            allowTagValueSelection = false,
        ).let(router::navigate)
    }

    private fun onAutomatedTrackingSendEventsClicked() {
        delegateScope.launch {
            val newValue = !prefsInteractor.getAutomatedTrackingSendEvents()
            prefsInteractor.setAutomatedTrackingSendEvents(newValue)
            parent?.updateContent()
        }
    }

    private fun onAutomatedTrackingReceiveQueriesClicked() {
        delegateScope.launch {
            val newValue = !prefsInteractor.getAutomatedTrackingReceiveQueries()
            prefsInteractor.setAutomatedTrackingReceiveQueries(newValue)
            parent?.updateContent()
        }
    }

    private fun onAutomatedTrackingAllowRecordEditsClicked() {
        delegateScope.launch {
            val newValue = !prefsInteractor.getAutomatedTrackingAllowRecordEdits()
            prefsInteractor.setAutomatedTrackingAllowRecordEdits(newValue)
            parent?.updateContent()
        }
    }

    private fun onKeepScreenOnClicked() {
        delegateScope.launch {
            val newValue = !prefsInteractor.getKeepScreenOn()
            prefsInteractor.setKeepScreenOn(newValue)
            keepScreenOnCheckbox.set(newValue)
            parent?.updateContent()
        }
    }

    private fun onStartTimerByLongClickClicked() {
        delegateScope.launch {
            val newValue = !prefsInteractor.getStartTimerByLongClick()
            prefsInteractor.setStartTimerByLongClick(newValue)
            parent?.updateContent()
        }
    }

    private fun onDataEditClick() {
        router.navigate(DataEditParams)
    }

    private fun onComplexRulesClick() {
        router.navigate(ComplexRulesParams)
    }

    private fun onActivitySuggestionsClick() {
        router.navigate(ActivitySuggestionsParams)
    }

    private fun onShortcutsClick() {
        router.navigate(ShortcutsParams)
    }

    private fun onAutomatedTrackingClick() {
        parent?.openOptions(OptionsContent.AdditionalAutomatedTracking)
    }

    private fun onAutomatedTrackingHelpClick() {
        delegateScope.launch {
            val isDarkTheme = prefsInteractor.getDarkMode()
            settingsAutomatedTrackingMapper.toAutomatedTrackingHelpDialog(isDarkTheme)
                .let(router::navigate)
        }
    }

    private fun onDurationSetDelegate(tag: String?, duration: Long) = delegateScope.launch {
        when (tag) {
            SettingsDialogTags.IGNORE_SHORT_RECORDS_DIALOG_TAG -> {
                prefsInteractor.setIgnoreShortRecordsDuration(duration)
                parent?.updateContent()
            }
            SettingsDialogTags.START_OF_DAY_DIALOG_TAG -> {
                val wasPositive = prefsInteractor.getStartOfDayShift() >= 0
                val newValue = if (wasPositive) duration else duration * -1
                prefsInteractor.setStartOfDayShift(newValue * 1000)
                externalViewsInteractor.onStartOfDayChange()
                parent?.updateContent()
                recordsContainerUpdateInteractor.sendDateSelectorUpdate()
            }
        }
    }

    private fun onDurationDisabledDelegate(tag: String?) = delegateScope.launch {
        when (tag) {
            SettingsDialogTags.IGNORE_SHORT_RECORDS_DIALOG_TAG -> {
                prefsInteractor.setIgnoreShortRecordsDuration(0)
                parent?.updateContent()
            }
            SettingsDialogTags.START_OF_DAY_DIALOG_TAG -> {
                prefsInteractor.setStartOfDayShift(0)
                externalViewsInteractor.onStartOfDayChange()
                parent?.updateContent()
                recordsContainerUpdateInteractor.sendDateSelectorUpdate()
            }
        }
    }

    private fun onTypesSelectedDelegate(typeIds: List<Long>, tag: String) = delegateScope.launch {
        when (tag) {
            SettingsDialogTags.TAG_EXCLUDE_ACTIVITIES_TYPES_SELECTION -> {
                prefsInteractor.setRecordTagSelectionExcludeActivities(typeIds)
            }
            SettingsDialogTags.COMMENT_EXCLUDE_ACTIVITIES_TYPES_SELECTION -> {
                prefsInteractor.setCommentInputExcludeActivities(typeIds)
            }
            SettingsDialogTags.CLOSE_AFTER_ONE_TAG_EXCLUDE_ACTIVITIES_TYPES_SELECTION -> {
                prefsInteractor.setCloseAfterOneTagExcludeActivities(typeIds)
            }
        }
    }

    companion object : SettingsDelegate.Key
}