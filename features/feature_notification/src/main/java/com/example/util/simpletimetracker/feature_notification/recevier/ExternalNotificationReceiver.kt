package com.example.util.simpletimetracker.feature_notification.recevier

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.util.simpletimetracker.core.extension.goAsync
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_ADD_RECORD
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_AUTOMATIC_BACKUP
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_AUTOMATIC_EXPORT
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_CHANGE_RECORD
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_CREATE_RECORD_TAG
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_QUERY_ACTIVITIES
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_QUERY_RECORD_EDIT_SUPPORT
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_QUERY_RECORDS
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_QUERY_RUNNING
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_QUERY_STATISTICS
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_REMOVE_RECORD
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_RESTART_ACTIVITY
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_START_ACTIVITY
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_STOP_ACTIVITY
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_STOP_ALL_ACTIVITIES
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_STOP_LONGEST_ACTIVITY
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_STOP_SHORTEST_ACTIVITY
import com.example.util.simpletimetracker.core.utils.EXTERNAL_ACTIONS
import com.example.util.simpletimetracker.core.utils.EXTRA_ACTIVITY_NAME
import com.example.util.simpletimetracker.core.utils.EXTRA_ANSWER_TYPE
import com.example.util.simpletimetracker.core.utils.EXTRA_FILTER_TYPE
import com.example.util.simpletimetracker.core.utils.EXTRA_FIND_RECORD_MODE
import com.example.util.simpletimetracker.core.utils.EXTRA_FIND_RECORD_TIME_STARTED
import com.example.util.simpletimetracker.core.utils.EXTRA_FIND_RECORD_WITH_ACTIVITY_NAME
import com.example.util.simpletimetracker.core.utils.EXTRA_RECORD_COMMENT
import com.example.util.simpletimetracker.core.utils.EXTRA_RECORD_COMMENT_MODE
import com.example.util.simpletimetracker.core.utils.EXTRA_RECORD_ID
import com.example.util.simpletimetracker.core.utils.EXTRA_COLOR
import com.example.util.simpletimetracker.core.utils.EXTRA_RECORD_TAG_NAME
import com.example.util.simpletimetracker.core.utils.EXTRA_RECORD_TIME_ENDED
import com.example.util.simpletimetracker.core.utils.EXTRA_RECORD_TIME_STARTED
import com.example.util.simpletimetracker.core.utils.EXTRA_RECORD_TYPE_ICON
import com.example.util.simpletimetracker.core.utils.EXTRA_REQUEST_ID
import com.example.util.simpletimetracker.core.utils.EXTRA_REQUEST_RESPONSE
import com.example.util.simpletimetracker.core.utils.EXTRA_SHIFT
import com.example.util.simpletimetracker.domain.notifications.model.ExternalActionFindRecordMode
import com.example.util.simpletimetracker.feature_notification.automaticBackup.controller.AutomaticBackupBroadcastController
import com.example.util.simpletimetracker.feature_notification.automaticExport.controller.AutomaticExportBroadcastController
import com.example.util.simpletimetracker.feature_notification.external.NotificationExternalBroadcastController
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class ExternalNotificationReceiver : BroadcastReceiver() {

    @Inject
    lateinit var externalController: NotificationExternalBroadcastController

    @Inject
    lateinit var automaticBackupController: AutomaticBackupBroadcastController

    @Inject
    lateinit var automaticExportController: AutomaticExportBroadcastController

    override fun onReceive(context: Context?, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in EXTERNAL_ACTIONS) return
        val ordered = isOrderedBroadcast
        goAsync { result ->
            val answer = handleIntent(intent, action)
            // Answer is also set as result data, so ordered broadcasts
            // (ex. "adb shell am broadcast") can read it without a receiver.
            if (ordered && answer != null) result.resultData = answer
        }
    }

    private suspend fun handleIntent(intent: Intent, action: String): String? {
        when (action) {
            ACTION_EXTERNAL_AUTOMATIC_BACKUP -> {
                try {
                    automaticBackupController.onReminder()
                } finally {
                    automaticBackupController.onFinished()
                }
            }
            ACTION_EXTERNAL_AUTOMATIC_EXPORT -> {
                try {
                    automaticExportController.onReminder()
                } finally {
                    automaticExportController.onFinished()
                }
            }
            ACTION_EXTERNAL_START_ACTIVITY -> {
                val name = intent.getStringExtra(EXTRA_ACTIVITY_NAME)
                val comment = intent.getStringExtra(EXTRA_RECORD_COMMENT)
                val tagNames = intent.getStringExtra(EXTRA_RECORD_TAG_NAME)
                    ?.splitNames().orEmpty()
                val timeStarted = intent.getStringExtra(EXTRA_RECORD_TIME_STARTED)
                val requestId = intent.getStringExtra(EXTRA_REQUEST_ID)
                val requestResponse = intent.getBooleanExtra(EXTRA_REQUEST_RESPONSE, false)
                externalController.onActionExternalActivityStart(
                    name = name,
                    comment = comment,
                    tagNames = tagNames,
                    timeStarted = timeStarted,
                    requestId = requestId,
                    requestResponse = requestResponse,
                )
            }
            ACTION_EXTERNAL_STOP_ACTIVITY -> {
                val name = intent.getStringExtra(EXTRA_ACTIVITY_NAME)
                val timeEnded = intent.getStringExtra(EXTRA_RECORD_TIME_ENDED)
                val requestId = intent.getStringExtra(EXTRA_REQUEST_ID)
                val requestResponse = intent.getBooleanExtra(EXTRA_REQUEST_RESPONSE, false)
                externalController.onActionExternalActivityStop(
                    name = name,
                    timeEnded = timeEnded,
                    requestId = requestId,
                    requestResponse = requestResponse,
                )
            }
            ACTION_EXTERNAL_STOP_ALL_ACTIVITIES -> {
                externalController.onActionExternalActivityStopAll()
            }
            ACTION_EXTERNAL_STOP_SHORTEST_ACTIVITY -> {
                externalController.onActionExternalActivityStopShortest()
            }
            ACTION_EXTERNAL_STOP_LONGEST_ACTIVITY -> {
                externalController.onActionExternalActivityStopLongest()
            }
            ACTION_EXTERNAL_RESTART_ACTIVITY -> {
                val comment = intent.getStringExtra(EXTRA_RECORD_COMMENT)
                val tagNames = intent.getStringExtra(EXTRA_RECORD_TAG_NAME)
                    ?.splitNames().orEmpty()
                externalController.onActionExternalActivityRestart(
                    comment = comment,
                    tagNames = tagNames,
                )
            }
            ACTION_EXTERNAL_ADD_RECORD -> {
                val name = intent.getStringExtra(EXTRA_ACTIVITY_NAME)
                val timeStarted = intent.getStringExtra(EXTRA_RECORD_TIME_STARTED)
                val timeEnded = intent.getStringExtra(EXTRA_RECORD_TIME_ENDED)
                val comment = intent.getStringExtra(EXTRA_RECORD_COMMENT)
                val tagNames = intent.getStringExtra(EXTRA_RECORD_TAG_NAME)
                    ?.splitNames().orEmpty()
                externalController.onActionExternalRecordAdd(
                    name = name,
                    timeStarted = timeStarted,
                    timeEnded = timeEnded,
                    comment = comment,
                    tagNames = tagNames,
                )
            }
            ACTION_EXTERNAL_QUERY_RECORD_EDIT_SUPPORT -> return "true"
            ACTION_EXTERNAL_CHANGE_RECORD -> return changeRecord(intent)
            ACTION_EXTERNAL_REMOVE_RECORD -> {
                val expected = intent.getStringExtra(EXTRA_FIND_RECORD_TIME_STARTED)
                if (intent.hasExtra(EXTRA_FIND_RECORD_TIME_STARTED) && expected == null) return "invalid"
                return externalController.onActionExternalRecordRemove(
                    id = intent.getStringExtra(EXTRA_RECORD_ID),
                    expectedTimeStarted = expected,
                )
            }
            ACTION_EXTERNAL_CREATE_RECORD_TAG -> {
                val name = intent.getStringExtra(EXTRA_RECORD_TAG_NAME)
                val icon = intent.getStringExtra(EXTRA_RECORD_TYPE_ICON)
                val activityNames = intent.getStringExtra(EXTRA_ACTIVITY_NAME)
                    ?.splitNames().orEmpty()
                val color = intent.getStringExtra(EXTRA_COLOR)
                externalController.onActionExternalRecordTagAdd(
                    name = name,
                    icon = icon,
                    activityNames = activityNames,
                    color = color,
                )
            }
            ACTION_EXTERNAL_QUERY_ACTIVITIES -> {
                val answerType = intent.getStringExtra(EXTRA_ANSWER_TYPE)
                return externalController.onActionExternalQueryActivities(answerType)
            }
            ACTION_EXTERNAL_QUERY_RUNNING -> {
                val answerType = intent.getStringExtra(EXTRA_ANSWER_TYPE)
                return externalController.onActionExternalQueryRunning(answerType)
            }
            ACTION_EXTERNAL_QUERY_RECORDS -> {
                return externalController.onActionExternalQueryRecords(
                    shift = intent.getShiftExtra(),
                )
            }
            ACTION_EXTERNAL_QUERY_STATISTICS -> {
                return externalController.onActionExternalQueryStatistics(
                    shift = intent.getShiftExtra(),
                    filterType = intent.getStringExtra(EXTRA_FILTER_TYPE),
                )
            }
        }
        return null
    }

    private suspend fun changeRecord(intent: Intent): String? {
        val findMode = intent.getStringExtra(EXTRA_FIND_RECORD_MODE)
        val findName = intent.getStringExtra(EXTRA_FIND_RECORD_WITH_ACTIVITY_NAME)
        val editFields = listOf(
            EXTRA_RECORD_ID,
            EXTRA_RECORD_TIME_STARTED,
            EXTRA_RECORD_TIME_ENDED,
            EXTRA_ACTIVITY_NAME,
            EXTRA_FIND_RECORD_TIME_STARTED,
        ).filter(intent::hasExtra)

        // Only legacy requests may fall back to the current or last record.
        if (editFields.isEmpty()) {
            externalController.onActionExternalRecordChange(
                findMode = findMode,
                name = findName,
                comment = intent.getStringExtra(EXTRA_RECORD_COMMENT),
                commentMode = intent.getStringExtra(EXTRA_RECORD_COMMENT_MODE),
            )
            return null
        }
        if (intent.hasExtra(EXTRA_RECORD_COMMENT) || intent.hasExtra(EXTRA_RECORD_COMMENT_MODE)) return "invalid"
        if (editFields.any { intent.getStringExtra(it) == null }) return "invalid"

        val expected = intent.getStringExtra(EXTRA_FIND_RECORD_TIME_STARTED)
        val start = intent.getStringExtra(EXTRA_RECORD_TIME_STARTED)
        val end = intent.getStringExtra(EXTRA_RECORD_TIME_ENDED)
        val name = intent.getStringExtra(EXTRA_ACTIVITY_NAME)
        if (intent.hasExtra(EXTRA_RECORD_ID)) {
            if (intent.hasExtra(EXTRA_FIND_RECORD_MODE) || intent.hasExtra(EXTRA_FIND_RECORD_WITH_ACTIVITY_NAME)) {
                return "invalid"
            }
            return externalController.onActionExternalRecordUpdate(
                id = intent.getStringExtra(EXTRA_RECORD_ID),
                expectedTimeStarted = expected,
                name = name,
                timeStarted = start,
                timeEnded = end,
            )
        }
        if (findMode != ExternalActionFindRecordMode.CURRENT.dataValue || findName == null) return "invalid"
        if (start == null || name != null || end != null) return "invalid"
        return externalController.onActionExternalRunningRecordUpdate(
            name = findName,
            expectedTimeStarted = expected,
            timeStarted = start,
        )
    }

    // Accepts both int and string extras, as string is the only option for adb.
    private fun Intent.getShiftExtra(): Int {
        val asString = getStringExtra(EXTRA_SHIFT)?.toIntOrNull()
        return asString ?: getIntExtra(EXTRA_SHIFT, 0)
    }

    private fun String.splitNames(): List<String> {
        return split(',').map(String::trim)
    }
}
