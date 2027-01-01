package com.example.util.simpletimetracker.feature_notification.external

import com.example.util.simpletimetracker.domain.color.model.AppColor
import com.example.util.simpletimetracker.domain.extension.orEmpty
import com.example.util.simpletimetracker.domain.record.interactor.AddRecordMediator
import com.example.util.simpletimetracker.domain.record.interactor.AddRunningRecordMediator
import com.example.util.simpletimetracker.domain.recordTag.interactor.GetSelectableTagsInteractor
import com.example.util.simpletimetracker.domain.record.interactor.RecordInteractor
import com.example.util.simpletimetracker.domain.recordType.interactor.RecordTypeInteractor
import com.example.util.simpletimetracker.domain.record.interactor.RecordsUpdateInteractor
import com.example.util.simpletimetracker.domain.record.interactor.RemoveRecordMediator
import com.example.util.simpletimetracker.domain.record.interactor.RemoveRunningRecordMediator
import com.example.util.simpletimetracker.domain.record.interactor.RunningRecordInteractor
import com.example.util.simpletimetracker.domain.notifications.interactor.UpdateExternalViewsInteractor
import com.example.util.simpletimetracker.domain.notifications.model.ExternalActionCommentMode
import com.example.util.simpletimetracker.domain.notifications.model.ExternalActionFindRecordMode
import com.example.util.simpletimetracker.domain.notifications.model.ExternalCommandStatus
import com.example.util.simpletimetracker.domain.prefs.interactor.PrefsInteractor
import com.example.util.simpletimetracker.domain.record.model.Record
import com.example.util.simpletimetracker.domain.record.model.RecordBase
import com.example.util.simpletimetracker.domain.recordTag.interactor.RecordTagInteractor
import com.example.util.simpletimetracker.domain.recordTag.interactor.RecordTypeToTagInteractor
import com.example.util.simpletimetracker.domain.recordTag.model.RecordTag
import com.example.util.simpletimetracker.domain.recordTag.model.RecordTagValueType
import com.example.util.simpletimetracker.domain.recordType.model.RecordType
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject

class ExternalBroadcastInteractor @Inject constructor(
    private val recordTypeInteractor: RecordTypeInteractor,
    private val addRunningRecordMediator: AddRunningRecordMediator,
    private val addRecordMediator: AddRecordMediator,
    private val removeRunningRecordMediator: RemoveRunningRecordMediator,
    private val runningRecordInteractor: RunningRecordInteractor,
    private val recordInteractor: RecordInteractor,
    private val getSelectableTagsInteractor: GetSelectableTagsInteractor,
    private val recordsUpdateInteractor: RecordsUpdateInteractor,
    private val recordTagInteractor: RecordTagInteractor,
    private val recordTypeToTagInteractor: RecordTypeToTagInteractor,
    private val removeRecordMediator: RemoveRecordMediator,
    private val externalViewsInteractor: UpdateExternalViewsInteractor,
    private val prefsInteractor: PrefsInteractor,
) {

    suspend fun onActionActivityStart(
        name: String,
        comment: String?,
        tagNames: List<String>,
        timeStarted: String?,
        requestId: String?,
    ): ExternalCommandStatus {
        val typeId = getTypeIdByName(name) ?: return ExternalCommandStatus.UNKNOWN_ACTIVITY
        val runningRecord = runningRecordInteractor.get(typeId)
        if (runningRecord != null) return ExternalCommandStatus.ALREADY_RUNNING
        val tagIds = findTagIdByName(tagNames, typeId)
        val newTimeStarted = timeStarted?.let(::parseTimestamp)

        addRunningRecordMediator.startTimer(
            typeId = typeId,
            comment = comment.orEmpty(),
            tags = mapTagIdsToTags(tagIds),
            timeStarted = if (newTimeStarted != null) {
                AddRunningRecordMediator.StartTime.Timestamp(newTimeStarted)
            } else {
                AddRunningRecordMediator.StartTime.TakeCurrent
            },
            requestId = requestId,
        )
        return ExternalCommandStatus.STARTED
    }

    suspend fun onActionActivityStopByName(
        name: String,
        timeEnded: String?,
        requestId: String?,
    ): ExternalCommandStatus {
        val typeId = getTypeIdByName(name) ?: return ExternalCommandStatus.UNKNOWN_ACTIVITY
        val newTimeEnded = timeEnded?.let(::parseTimestamp)
        val runningRecord = runningRecordInteractor.get(typeId)
            ?: return ExternalCommandStatus.NOT_RUNNING

        removeRunningRecordMediator.removeWithRecordAdd(
            runningRecord = runningRecord,
            timeEnded = newTimeEnded,
            requestId = requestId,
        )
        return ExternalCommandStatus.STOPPED
    }

    suspend fun onActionActivityStopAll() {
        runningRecordInteractor.getAll()
            .forEach { removeRunningRecordMediator.removeWithRecordAdd(it) }
    }

    suspend fun onActionActivityStopShortest() {
        runningRecordInteractor.getAll()
            .maxByOrNull { it.timeStarted }
            ?.let { removeRunningRecordMediator.removeWithRecordAdd(it) }
    }

    suspend fun onActionActivityStopLongest() {
        runningRecordInteractor.getAll()
            .minByOrNull { it.timeStarted }
            ?.let { removeRunningRecordMediator.removeWithRecordAdd(it) }
    }

    suspend fun onActionActivityRestart(
        comment: String?,
        tagNames: List<String>,
    ) {
        val previousRecord = recordInteractor.getPrev(
            timeStarted = System.currentTimeMillis(),
        ) ?: return
        val typeId = previousRecord.typeId
        val tagIds = findTagIdByName(tagNames, typeId)

        addRunningRecordMediator.startTimer(
            typeId = typeId,
            comment = comment
                ?: previousRecord.comment,
            tags = tagIds
                .takeUnless { tagNames.isEmpty() }
                ?.let(::mapTagIdsToTags)
                ?: previousRecord.tags,
        )
    }

    suspend fun onRecordAdd(
        name: String,
        timeStarted: String,
        timeEnded: String,
        comment: String?,
        tagNames: List<String>,
    ) {
        val typeId = getTypeIdByName(name) ?: return
        val newTimeStarted = parseTimestamp(timeStarted) ?: return
        val newTimeEnded = parseTimestamp(timeEnded) ?: return
        val tagIds = findTagIdByName(tagNames, typeId)

        Record(
            id = 0, // Zero creates new record.
            typeId = typeId,
            timeStarted = newTimeStarted,
            timeEnded = newTimeEnded,
            comment = comment.orEmpty(),
            tags = mapTagIdsToTags(tagIds),
        ).let {
            addRecordMediator.add(it)
            recordsUpdateInteractor.send()
        }
    }

    suspend fun onRecordChange(
        findModeData: String?,
        name: String?,
        comment: String?,
        commentModeData: String?,
    ) {
        val typeId = name?.let { getTypeIdByName(it) }
        val findMode = ExternalActionFindRecordMode.entries.firstOrNull {
            it.dataValue == findModeData
        } ?: ExternalActionFindRecordMode.CURRENT_OR_LAST
        val commentMode = ExternalActionCommentMode.entries.firstOrNull {
            it.dataValue == commentModeData
        } ?: ExternalActionCommentMode.SET

        fun processComment(
            oldComment: String,
            newComment: String,
        ): String {
            return when (commentMode) {
                ExternalActionCommentMode.SET -> newComment
                ExternalActionCommentMode.APPEND -> oldComment + newComment
                ExternalActionCommentMode.PREFIX -> newComment + oldComment
            }
        }

        suspend fun changeCurrent(): Boolean {
            var wasChanged = false
            runningRecordInteractor.getAll().let { allRecords ->
                if (typeId != null) allRecords.filter { it.id == typeId } else allRecords
            }.forEach { record ->
                record.copy(
                    comment = processComment(
                        oldComment = record.comment,
                        newComment = comment.orEmpty(),
                    ),
                ).let { runningRecordInteractor.add(it) }
                wasChanged = true
            }
            return wasChanged
        }

        suspend fun changeLast() {
            recordInteractor.getAllPrev(System.currentTimeMillis()).let { allRecords ->
                if (typeId != null) allRecords.filter { it.typeId == typeId } else allRecords
            }.forEach { record ->
                record.copy(
                    comment = processComment(
                        oldComment = record.comment,
                        newComment = comment.orEmpty(),
                    ),
                ).let { recordInteractor.add(it) }
            }
            recordsUpdateInteractor.send()
        }

        when (findMode) {
            ExternalActionFindRecordMode.CURRENT_OR_LAST -> {
                val currentWasChanged = changeCurrent()
                if (!currentWasChanged) changeLast()
            }
            ExternalActionFindRecordMode.CURRENT -> changeCurrent()
            ExternalActionFindRecordMode.LAST -> changeLast()
        }
    }

    /**
     * Changes one finished record, found by [id], the way the record editor saves it: its
     * activity ([name]), start and end, each only if given. Comment and tags stay. With
     * [expectedTimeStarted], only if the record still starts then, so a caller working
     * from old data changes nothing.
     */
    suspend fun onRecordUpdate(
        id: String?,
        expectedTimeStarted: String?,
        name: String?,
        timeStarted: String?,
        timeEnded: String?,
    ): String {
        if (!prefsInteractor.getAutomatedTrackingAllowRecordEdits()) return ANSWER_DISABLED
        val record = findRecord(id, expectedTimeStarted) ?: return ANSWER_NOT_FOUND
        val typeId = if (name != null) getTypeIdByName(name) ?: return ANSWER_INVALID else record.typeId
        val newTimeStarted = if (timeStarted != null) parseTimestamp(timeStarted) ?: return ANSWER_INVALID else record.timeStarted
        val newTimeEnded = if (timeEnded != null) parseTimestamp(timeEnded) ?: return ANSWER_INVALID else record.timeEnded
        if (newTimeEnded <= newTimeStarted) return ANSWER_INVALID

        addRecordMediator.add(
            record.copy(typeId = typeId, timeStarted = newTimeStarted, timeEnded = newTimeEnded),
        )
        if (typeId != record.typeId) {
            externalViewsInteractor.onRecordChangeType(listOf(record.typeId))
        }
        recordsUpdateInteractor.send()
        return ANSWER_OK
    }

    /**
     * Removes one finished record, found by [id], the way deleting it in the app does.
     * With [expectedTimeStarted], only if it still starts then.
     */
    suspend fun onRecordRemove(
        id: String?,
        expectedTimeStarted: String?,
    ): String {
        if (!prefsInteractor.getAutomatedTrackingAllowRecordEdits()) return ANSWER_DISABLED
        val record = findRecord(id, expectedTimeStarted) ?: return ANSWER_NOT_FOUND
        removeRecordMediator.remove(
            recordIds = listOf(record.id),
            typeIds = listOf(record.typeId),
            tagIds = record.tags.map(RecordBase.Tag::tagId).distinct(),
        )
        recordsUpdateInteractor.send()
        return ANSWER_OK
    }

    /**
     * Moves the start of the running [name] to [timeStarted] (not later than now), the
     * way the running record editor saves it: comment and tags stay, a running pomodoro
     * carries on, and no start reminders fire. With [expectedTimeStarted], only if it
     * still starts then.
     */
    suspend fun onRunningRecordUpdate(
        name: String?,
        expectedTimeStarted: String?,
        timeStarted: String?,
    ): String {
        if (!prefsInteractor.getAutomatedTrackingAllowRecordEdits()) return ANSWER_DISABLED
        val typeId = name?.let { getTypeIdByName(it) } ?: return ANSWER_NOT_FOUND
        val record = runningRecordInteractor.get(typeId) ?: return ANSWER_NOT_FOUND
        if (expectedTimeStarted != null && parseTimestamp(expectedTimeStarted) != record.timeStarted) {
            return ANSWER_NOT_FOUND
        }
        val newTimeStarted = timeStarted?.let(::parseTimestamp) ?: return ANSWER_INVALID
        if (newTimeStarted > System.currentTimeMillis()) return ANSWER_INVALID

        removeRunningRecordMediator.remove(
            typeId = typeId,
            updateWidgets = false,
            updateNotificationSwitch = false,
            checkPomodoroStop = false,
        )
        addRunningRecordMediator.addAfterChange(
            typeId = typeId,
            timeStarted = newTimeStarted,
            comment = record.comment,
            tags = record.tags,
        )
        return ANSWER_OK
    }

    // Finished records only: a running record's id is its activity's id, not a record's.
    private suspend fun findRecord(id: String?, expectedTimeStarted: String?): Record? {
        val record = id?.toLongOrNull()?.let { recordInteractor.get(it) } ?: return null
        if (expectedTimeStarted != null && parseTimestamp(expectedTimeStarted) != record.timeStarted) return null
        return record
    }

    suspend fun onRecordTagAdd(
        name: String?,
        icon: String?,
        activityNames: List<String>,
        color: String?,
    ) {
        if (name == null) return

        val tagExists = recordTagInteractor.get(name).isNotEmpty()

        if (tagExists) return

        val typeIds = if (activityNames.isNotEmpty()) {
            recordTypeInteractor.getAll()
                .filter { it.name in activityNames }
                .map(RecordType::id)
                .distinct()
        } else {
            emptyList()
        }

        RecordTag(
            name = name,
            icon = icon.orEmpty(),
            color = parseColor(color),
            iconColorSource = 0,
            note = "",
            valueType = RecordTagValueType.NONE,
            valueSuffix = "",
        ).let {
            val tagId = recordTagInteractor.add(it)
            if (typeIds.isNotEmpty()) {
                recordTypeToTagInteractor.addTypes(tagId, typeIds)
            }
        }
    }

    private fun parseColor(color: String?): AppColor {
        val hex = color?.trim()?.removePrefix("#")
        val colorInt = hex
            ?.takeIf { it.matches(Regex("[0-9a-fA-F]{6}")) }
            ?.toLong(16)
            ?.or(0xFF000000)
            ?.toInt()?.toString().orEmpty()
        return AppColor(colorId = 0, colorInt = colorInt, gradient = null)
    }

    private suspend fun getTypeIdByName(name: String): Long? {
        return recordTypeInteractor.getAll().firstOrNull { it.name == name }?.id
    }

    private suspend fun findTagIdByName(
        names: List<String>,
        typeId: Long,
    ): List<Long> {
        if (names.isEmpty()) return emptyList()
        return getSelectableTagsInteractor.execute(typeId)
            .filter { it.name in names && !it.archived }
            .map { it.id }
            .orEmpty()
    }

    /**
     * Supported formats:
     * [dateTimeFormat],
     * UTC timestamp in milliseconds.
     */
    private fun parseTimestamp(timeString: String): Long? {
        return parseDateTime(timeString)
            ?: timeString.toLongOrNull()
    }

    private fun parseDateTime(timeString: String): Long? {
        return synchronized(dateTimeFormat) {
            runCatching {
                dateTimeFormat.parse(timeString)
            }.getOrNull()?.time
        }
    }

    private fun mapTagIdsToTags(ids: List<Long>): List<RecordBase.Tag> {
        return ids.map {
            RecordBase.Tag(
                tagId = it,
                numericValue = null, // TODO value selection?
            )
        }
    }

    companion object {
        private val dateTimeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

        private const val ANSWER_OK = "ok"
        private const val ANSWER_NOT_FOUND = "not_found"
        private const val ANSWER_INVALID = "invalid"
        private const val ANSWER_DISABLED = "disabled"
    }
}