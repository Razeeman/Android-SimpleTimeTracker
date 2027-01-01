package com.example.util.simpletimetracker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_CHANGE_RECORD
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_QUERY_RECORD_EDIT_SUPPORT
import com.example.util.simpletimetracker.core.utils.ACTION_EXTERNAL_REMOVE_RECORD
import com.example.util.simpletimetracker.core.utils.EXTRA_ACTIVITY_NAME
import com.example.util.simpletimetracker.core.utils.EXTRA_FIND_RECORD_MODE
import com.example.util.simpletimetracker.core.utils.EXTRA_FIND_RECORD_TIME_STARTED
import com.example.util.simpletimetracker.core.utils.EXTRA_FIND_RECORD_WITH_ACTIVITY_NAME
import com.example.util.simpletimetracker.core.utils.EXTRA_RECORD_COMMENT
import com.example.util.simpletimetracker.core.utils.EXTRA_RECORD_COMMENT_MODE
import com.example.util.simpletimetracker.core.utils.EXTRA_RECORD_ID
import com.example.util.simpletimetracker.core.utils.EXTRA_RECORD_TIME_ENDED
import com.example.util.simpletimetracker.core.utils.EXTRA_RECORD_TIME_STARTED
import com.example.util.simpletimetracker.domain.record.interactor.RunningRecordInteractor
import com.example.util.simpletimetracker.domain.record.model.Record
import com.example.util.simpletimetracker.domain.record.model.RunningRecord
import com.example.util.simpletimetracker.utils.BaseUiTest
import dagger.hilt.android.testing.HiltAndroidTest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ExternalRecordEditBroadcastTest : BaseUiTest() {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Inject
    lateinit var runningRecordInteractor: RunningRecordInteractor

    private val hour = TimeUnit.HOURS.toMillis(1)

    // Whole seconds, as STT keeps them and reports them.
    private val start = (System.currentTimeMillis() - 3 * hour) / 1000 * 1000

    @Test
    fun editsRequireExplicitOptInEvenWhenQueriesAreEnabled() {
        runBlocking { prefsInteractor.setAutomatedTrackingReceiveQueries(true) }
        testUtils.addActivity("work")
        testUtils.addRecord("work", timeStarted = start, timeEnded = start + hour)
        testUtils.addRunningRecord("work", timeStarted = start + hour)
        val record = records().single()
        val running = runningRecords().single()
        val id = EXTRA_RECORD_ID to record.id.toString()

        assertEquals("true", send(ACTION_EXTERNAL_QUERY_RECORD_EDIT_SUPPORT))
        assertEquals(
            "disabled",
            send(ACTION_EXTERNAL_CHANGE_RECORD, id, EXTRA_RECORD_TIME_ENDED to (start + 600_000).toString()),
        )
        assertEquals(
            "disabled",
            send(
                ACTION_EXTERNAL_CHANGE_RECORD,
                EXTRA_FIND_RECORD_MODE to "current",
                EXTRA_FIND_RECORD_WITH_ACTIVITY_NAME to "work",
                EXTRA_RECORD_TIME_STARTED to (start + 2 * hour).toString(),
            ),
        )
        assertEquals("disabled", send(ACTION_EXTERNAL_REMOVE_RECORD, id))
        assertEquals(record, records().single())
        assertEquals(running, runningRecords().single())
    }

    @Test
    fun turningOffRecordEditsBlocksFurtherChanges() {
        testUtils.addActivity("work")
        testUtils.addRecord("work", timeStarted = start, timeEnded = start + hour)
        val id = EXTRA_RECORD_ID to records().single().id.toString()
        enableRecordEdits()
        assertEquals("ok", send(ACTION_EXTERNAL_CHANGE_RECORD, id, EXTRA_RECORD_TIME_ENDED to (start + 600_000).toString()))
        runBlocking { prefsInteractor.setAutomatedTrackingAllowRecordEdits(false) }
        assertEquals("disabled", send(ACTION_EXTERNAL_REMOVE_RECORD, id))
        assertEquals(start + 600_000, records().single().timeEnded)
    }

    @Test
    fun updateChangesActivityAndTimesAndKeepsComment() {
        enableRecordEdits()
        testUtils.addActivity("work")
        testUtils.addActivity("rest")
        testUtils.addRecord("work", timeStarted = start, timeEnded = start + hour, comment = "keep me")
        val record = records().single()

        val answer = send(
            ACTION_EXTERNAL_CHANGE_RECORD,
            EXTRA_RECORD_ID to record.id.toString(),
            EXTRA_FIND_RECORD_TIME_STARTED to start.toString(),
            EXTRA_ACTIVITY_NAME to "rest",
            EXTRA_RECORD_TIME_STARTED to (start + 600_000).toString(),
            EXTRA_RECORD_TIME_ENDED to (start + hour + 600_000).toString(),
        )

        assertEquals("ok", answer)
        val changed = records().single()
        assertEquals(record.id, changed.id)
        assertEquals(typeId("rest"), changed.typeId)
        assertEquals(start + 600_000, changed.timeStarted)
        assertEquals(start + hour + 600_000, changed.timeEnded)
        assertEquals("keep me", changed.comment)
    }

    @Test
    fun updateOnlyWhatIsGiven() {
        enableRecordEdits()
        testUtils.addActivity("work")
        testUtils.addRecord("work", timeStarted = start, timeEnded = start + hour)
        val record = records().single()

        val answer = send(
            ACTION_EXTERNAL_CHANGE_RECORD,
            EXTRA_RECORD_ID to record.id.toString(),
            EXTRA_RECORD_TIME_ENDED to (start + 2 * hour).toString(),
        )

        assertEquals("ok", answer)
        val changed = records().single()
        assertEquals(typeId("work"), changed.typeId)
        assertEquals(start, changed.timeStarted)
        assertEquals(start + 2 * hour, changed.timeEnded)
    }

    @Test
    fun updateFromOldDataChangesNothing() {
        enableRecordEdits()
        testUtils.addActivity("work")
        testUtils.addActivity("rest")
        testUtils.addRecord("work", timeStarted = start, timeEnded = start + hour)
        val record = records().single()

        val answer = send(
            ACTION_EXTERNAL_CHANGE_RECORD,
            EXTRA_RECORD_ID to record.id.toString(),
            EXTRA_FIND_RECORD_TIME_STARTED to (start - 60_000).toString(),
            EXTRA_ACTIVITY_NAME to "rest",
        )

        assertEquals("not_found", answer)
        assertEquals(record, records().single())
    }

    @Test
    fun updateRejectsEndBeforeStartAndUnknownActivity() {
        enableRecordEdits()
        testUtils.addActivity("work")
        testUtils.addRecord("work", timeStarted = start, timeEnded = start + hour)
        val record = records().single()

        val backwards = send(
            ACTION_EXTERNAL_CHANGE_RECORD,
            EXTRA_RECORD_ID to record.id.toString(),
            EXTRA_RECORD_TIME_ENDED to (start - 1).toString(),
        )
        val unknown = send(
            ACTION_EXTERNAL_CHANGE_RECORD,
            EXTRA_RECORD_ID to record.id.toString(),
            EXTRA_ACTIVITY_NAME to "no such activity",
        )

        assertEquals("invalid", backwards)
        assertEquals("invalid", unknown)
        assertEquals(record, records().single())
    }

    @Test
    fun updateUnknownIdIsNotFound() {
        enableRecordEdits()
        assertEquals("not_found", send(ACTION_EXTERNAL_CHANGE_RECORD, EXTRA_RECORD_ID to "987654"))
    }

    @Test
    fun legacyCommentModesStillWork() {
        testUtils.addActivity("work")
        testUtils.addRunningRecord("work", timeStarted = start, comment = "old")
        assertNull(send(ACTION_EXTERNAL_CHANGE_RECORD, EXTRA_RECORD_COMMENT to "new"))
        send(ACTION_EXTERNAL_CHANGE_RECORD, EXTRA_RECORD_COMMENT_MODE to "append", EXTRA_RECORD_COMMENT to "!")
        send(ACTION_EXTERNAL_CHANGE_RECORD, EXTRA_RECORD_COMMENT_MODE to "prefix", EXTRA_RECORD_COMMENT to "A ")
        assertEquals("A new!", runningRecords().single().comment)
    }

    @Test
    fun missingIdAndInvalidSelectorsNeverFallBackToCommentChanges() {
        enableRecordEdits()
        testUtils.addActivity("work")
        testUtils.addRunningRecord("work", timeStarted = start, comment = "keep")
        val before = runningRecords().single()
        assertEquals("true", send(ACTION_EXTERNAL_QUERY_RECORD_EDIT_SUPPORT))
        assertEquals("invalid", send(ACTION_EXTERNAL_CHANGE_RECORD, EXTRA_RECORD_TIME_STARTED to start.toString()))
        assertEquals("invalid", send(ACTION_EXTERNAL_CHANGE_RECORD, EXTRA_ACTIVITY_NAME to "work"))
        assertEquals("invalid", send(ACTION_EXTERNAL_CHANGE_RECORD, EXTRA_FIND_RECORD_TIME_STARTED to start.toString()))
        assertEquals("invalid", send(ACTION_EXTERNAL_CHANGE_RECORD, EXTRA_RECORD_ID to "1", EXTRA_RECORD_COMMENT to "x"))
        assertEquals(before, runningRecords().single())
    }

    @Test
    fun removeDeletesOnlyThatRecord() {
        enableRecordEdits()
        testUtils.addActivity("work")
        testUtils.addRecord("work", timeStarted = start, timeEnded = start + hour)
        testUtils.addRecord("work", timeStarted = start + hour, timeEnded = start + 2 * hour)
        val (first, second) = records().sortedBy(Record::timeStarted)

        val answer = send(
            ACTION_EXTERNAL_REMOVE_RECORD,
            EXTRA_RECORD_ID to first.id.toString(),
            EXTRA_FIND_RECORD_TIME_STARTED to start.toString(),
        )

        assertEquals("ok", answer)
        assertEquals(listOf(second), records())
    }

    @Test
    fun removeFromOldDataChangesNothing() {
        enableRecordEdits()
        testUtils.addActivity("work")
        testUtils.addRecord("work", timeStarted = start, timeEnded = start + hour)
        val record = records().single()

        val answer = send(
            ACTION_EXTERNAL_REMOVE_RECORD,
            EXTRA_RECORD_ID to record.id.toString(),
            EXTRA_FIND_RECORD_TIME_STARTED to (start + 1).toString(),
        )

        assertEquals("not_found", answer)
        assertTrue(records().isNotEmpty())
    }

    @Test
    fun runningRecordIsNotARecord() {
        enableRecordEdits()
        testUtils.addActivity("work")
        testUtils.addRunningRecord("work")
        val activityId = typeId("work")

        // A running record's id is its activity's id: no finished record has it here.
        assertEquals("not_found", send(ACTION_EXTERNAL_REMOVE_RECORD, EXTRA_RECORD_ID to activityId.toString()))
        assertNull(records().firstOrNull())
    }

    @Test
    fun updateRunningMovesItsStartAndKeepsComment() {
        enableRecordEdits()
        testUtils.addActivity("work")
        testUtils.addRunningRecord("work", timeStarted = start, comment = "keep me")

        val answer = send(
            ACTION_EXTERNAL_CHANGE_RECORD,
            EXTRA_FIND_RECORD_MODE to "current",
            EXTRA_FIND_RECORD_WITH_ACTIVITY_NAME to "work",
            EXTRA_FIND_RECORD_TIME_STARTED to start.toString(),
            EXTRA_RECORD_TIME_STARTED to (start - hour).toString(),
        )

        assertEquals("ok", answer)
        val running = runningRecords().single()
        assertEquals(typeId("work"), running.id)
        assertEquals(start - hour, running.timeStarted)
        assertEquals("keep me", running.comment)
        assertTrue("nothing was stopped", records().isEmpty())
    }

    @Test
    fun updateRunningRejectsOldDataFutureStartAndWhatIsNotRunning() {
        enableRecordEdits()
        testUtils.addActivity("work")
        testUtils.addActivity("rest")
        testUtils.addRunningRecord("work", timeStarted = start)
        fun update(name: String, seen: Long, newStart: Long) = send(
            ACTION_EXTERNAL_CHANGE_RECORD,
            EXTRA_FIND_RECORD_MODE to "current",
            EXTRA_FIND_RECORD_WITH_ACTIVITY_NAME to name,
            EXTRA_FIND_RECORD_TIME_STARTED to seen.toString(),
            EXTRA_RECORD_TIME_STARTED to newStart.toString(),
        )

        assertEquals("not_found", update("work", start - 1000, start - hour))
        assertEquals("not_found", update("rest", start, start - hour))
        assertEquals("not_found", update("nobody", start, start - hour))
        assertEquals("invalid", update("work", start, System.currentTimeMillis() + hour))
        assertEquals(start, runningRecords().single().timeStarted)
    }

    private fun enableRecordEdits() = runBlocking {
        prefsInteractor.setAutomatedTrackingAllowRecordEdits(true)
    }

    private fun runningRecords(): List<RunningRecord> = runBlocking { runningRecordInteractor.getAll() }

    private fun records(): List<Record> = runBlocking { testUtils.recordInteractor.getAll() }

    private fun typeId(name: String): Long = runBlocking {
        testUtils.recordTypeInteractor.getAll().first { it.name == name }.id
    }

    private fun send(action: String, vararg extras: Pair<String, String>): String? {
        val latch = CountDownLatch(1)
        var data: String? = null
        val resultReceiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                data = resultData
                latch.countDown()
            }
        }
        Intent(action).apply {
            setPackage(context.packageName)
            extras.forEach { (key, value) -> putExtra(key, value) }
        }.let { context.sendOrderedBroadcast(it, null, resultReceiver, null, 0, null, null) }
        assertTrue("Timed out waiting for $action", latch.await(5, TimeUnit.SECONDS))
        return data
    }
}
