package com.example.util.simpletimetracker.core.utils

// Same values written in manifest.
const val SHORTCUT_NAVIGATION_KEY = "shortcutNavigationTab"
const val SHORTCUT_NAVIGATION_RECORDS = "recordsTab"
const val SHORTCUT_NAVIGATION_STATISTICS = "statisticsTab"
const val SHORTCUT_NAVIGATION_SETTINGS = "settingsTab"

// Same values written in manifest.
const val ACTION_EXTERNAL_START_ACTIVITY = "com.razeeman.util.simpletimetracker.ACTION_START_ACTIVITY"
const val ACTION_EXTERNAL_STOP_ACTIVITY = "com.razeeman.util.simpletimetracker.ACTION_STOP_ACTIVITY"
const val ACTION_EXTERNAL_STOP_ALL_ACTIVITIES = "com.razeeman.util.simpletimetracker.ACTION_STOP_ALL_ACTIVITIES"
const val ACTION_EXTERNAL_STOP_SHORTEST_ACTIVITY = "com.razeeman.util.simpletimetracker.ACTION_STOP_SHORTEST_ACTIVITY"
const val ACTION_EXTERNAL_STOP_LONGEST_ACTIVITY = "com.razeeman.util.simpletimetracker.ACTION_STOP_LONGEST_ACTIVITY"
const val ACTION_EXTERNAL_RESTART_ACTIVITY = "com.razeeman.util.simpletimetracker.ACTION_RESTART_ACTIVITY"
const val ACTION_EXTERNAL_ADD_RECORD = "com.razeeman.util.simpletimetracker.ACTION_ADD_RECORD"
const val ACTION_EXTERNAL_CHANGE_RECORD = "com.razeeman.util.simpletimetracker.ACTION_CHANGE_RECORD"

// Change or remove one finished record, found by its id (as in ACTION_QUERY_RECORDS),
// or move the start of a running one, found by its activity's name.
// All answer in the result data: ok, not_found or invalid.
const val ACTION_EXTERNAL_UPDATE_RECORD = "com.razeeman.util.simpletimetracker.ACTION_UPDATE_RECORD"
const val ACTION_EXTERNAL_REMOVE_RECORD = "com.razeeman.util.simpletimetracker.ACTION_REMOVE_RECORD"
const val ACTION_EXTERNAL_UPDATE_RUNNING_RECORD = "com.razeeman.util.simpletimetracker.ACTION_UPDATE_RUNNING_RECORD"

const val ACTION_EXTERNAL_CREATE_RECORD_TAG = "com.razeeman.util.simpletimetracker.ACTION_CREATE_TAG"
const val ACTION_EXTERNAL_AUTOMATIC_BACKUP = "com.razeeman.util.simpletimetracker.ACTION_EXTERNAL_AUTOMATIC_BACKUP"
const val ACTION_EXTERNAL_AUTOMATIC_EXPORT = "com.razeeman.util.simpletimetracker.ACTION_EXTERNAL_AUTOMATIC_EXPORT"
const val ACTION_EXTERNAL_QUERY_ACTIVITIES = "com.razeeman.util.simpletimetracker.ACTION_QUERY_ACTIVITIES"
const val ACTION_EXTERNAL_QUERY_RUNNING = "com.razeeman.util.simpletimetracker.ACTION_QUERY_RUNNING"
const val ACTION_EXTERNAL_QUERY_RECORDS = "com.razeeman.util.simpletimetracker.ACTION_QUERY_RECORDS"
const val ACTION_EXTERNAL_QUERY_STATISTICS = "com.razeeman.util.simpletimetracker.ACTION_QUERY_STATISTICS"

val EXTERNAL_ACTIONS = setOf(
    ACTION_EXTERNAL_START_ACTIVITY,
    ACTION_EXTERNAL_STOP_ACTIVITY,
    ACTION_EXTERNAL_STOP_ALL_ACTIVITIES,
    ACTION_EXTERNAL_STOP_SHORTEST_ACTIVITY,
    ACTION_EXTERNAL_STOP_LONGEST_ACTIVITY,
    ACTION_EXTERNAL_RESTART_ACTIVITY,
    ACTION_EXTERNAL_ADD_RECORD,
    ACTION_EXTERNAL_CHANGE_RECORD,
    ACTION_EXTERNAL_UPDATE_RECORD,
    ACTION_EXTERNAL_REMOVE_RECORD,
    ACTION_EXTERNAL_UPDATE_RUNNING_RECORD,
    ACTION_EXTERNAL_CREATE_RECORD_TAG,
    ACTION_EXTERNAL_AUTOMATIC_BACKUP,
    ACTION_EXTERNAL_AUTOMATIC_EXPORT,
    ACTION_EXTERNAL_QUERY_ACTIVITIES,
    ACTION_EXTERNAL_QUERY_RUNNING,
    ACTION_EXTERNAL_QUERY_RECORDS,
    ACTION_EXTERNAL_QUERY_STATISTICS,
)

// Sent by the app in response to ACTION_EXTERNAL_QUERY_ACTIVITIES / ACTION_EXTERNAL_QUERY_RUNNING.
const val ACTION_EXTERNAL_RESPONSE_ACTIVITIES = "com.razeeman.util.simpletimetracker.ACTION_RESPONSE_ACTIVITIES"
const val ACTION_EXTERNAL_RESPONSE_RUNNING = "com.razeeman.util.simpletimetracker.ACTION_RESPONSE_RUNNING"
const val ACTION_EXTERNAL_RESPONSE_RECORDS = "com.razeeman.util.simpletimetracker.ACTION_RESPONSE_RECORDS"
const val ACTION_EXTERNAL_RESPONSE_STATISTICS = "com.razeeman.util.simpletimetracker.ACTION_RESPONSE_STATISTICS"

// Sent for start/stop commands that opt in with EXTRA_REQUEST_RESPONSE.
const val ACTION_EXTERNAL_RESPONSE_COMMAND = "com.razeeman.util.simpletimetracker.ACTION_RESPONSE_COMMAND"

const val EVENT_STARTED_ACTIVITY = "com.razeeman.util.simpletimetracker.EVENT_STARTED_ACTIVITY"
const val EVENT_STOPPED_ACTIVITY = "com.razeeman.util.simpletimetracker.EVENT_STOPPED_ACTIVITY"
const val EVENT_COMPLETED_GOAL = "com.razeeman.util.simpletimetracker.EVENT_COMPLETED_GOAL"

const val EXTRA_ACTIVITY_NAME = "extra_activity_name"
const val EXTRA_CATEGORY_NAME = "extra_category_name"
const val EXTRA_RECORD_COMMENT = "extra_record_comment"
const val EXTRA_RECORD_TAG_NAME = "extra_record_tag"
const val EXTRA_RECORD_TYPE_NOTE = "extra_record_type_note"
const val EXTRA_RECORD_TYPE_ICON = "extra_record_type_icon"
const val EXTRA_RECORD_TIME_STARTED = "extra_record_time_started"
const val EXTRA_RECORD_TIME_ENDED = "extra_record_time_ended"
const val EXTRA_RECORD_COMMENT_MODE = "extra_record_comment_mode" // set, append, prefix
const val EXTRA_FIND_RECORD_MODE = "extra_find_record_mode" // current_or_last, current, last
const val EXTRA_FIND_RECORD_WITH_ACTIVITY_NAME = "extra_find_record_with_activity_name"
const val EXTRA_RECORD_ID = "extra_record_id"
const val EXTRA_FIND_RECORD_TIME_STARTED = "extra_find_record_time_started" // acts only if it still starts then
const val EXTRA_GOAL_TYPE = "extra_goal_type" // duration, count
const val EXTRA_GOAL_VALUE = "extra_goal_value"
const val EXTRA_ANSWER_TYPE = "extra_answer_type" // simple, json
const val EXTRA_REQUEST_ID = "extra_request_id"
const val EXTRA_REQUEST_RESPONSE = "extra_request_response"
const val EXTRA_COMMAND_ACTION = "extra_command_action"
const val EXTRA_STATUS = "extra_status"
const val EXTRA_COLOR = "extra_color" // #RRGGBB or RRGGBB
const val EXTRA_DATA = "data"
const val EXTRA_SHIFT = "extra_shift" // days from today, 0 - today, -1 - yesterday
const val EXTRA_FILTER_TYPE = "extra_filter_type" // activity, category, record_tag

const val DELAY_DATA_LOAD_MS = 300L // Same as @integer/screen_animation_time