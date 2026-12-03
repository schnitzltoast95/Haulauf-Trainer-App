package com.example.myapplication

import android.content.ContentValues
import android.content.ContextWrapper
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapplication.data.Move
import com.example.myapplication.data.MoveCategory
import com.example.myapplication.data.Season
import com.example.myapplication.data.SeasonalCalendar
import com.example.myapplication.data.StatisticsRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.util.GregorianCalendar
import java.util.UUID

class SeasonalStatisticsRepositoryDeviceTest {
    @Test fun seasonalCountsUseOnlyCompletedCutsWithinTheCurrentLocalWindow() = runBlocking {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "seasonal-test-${UUID.randomUUID()}.db"
        // Newer SQLiteOpenHelper versions use getDatabasePath directly; isolate both paths.
        val isolated = object : ContextWrapper(base) {
            override fun getDatabasePath(name: String): File = base.getDatabasePath(databaseName)

            override fun openOrCreateDatabase(name: String, mode: Int, factory: SQLiteDatabase.CursorFactory?): SQLiteDatabase =
                base.openOrCreateDatabase(databaseName, mode, factory)

            override fun openOrCreateDatabase(name: String, mode: Int, factory: SQLiteDatabase.CursorFactory?,
                errorHandler: DatabaseErrorHandler?): SQLiteDatabase =
                base.openOrCreateDatabase(databaseName, mode, factory, errorHandler)
        }
        val repository = StatisticsRepository(isolated)
        fun date(year: Int, month: Int, day: Int) = GregorianCalendar().apply {
            clear(); set(year, month - 1, day, 12, 0, 0)
        }
        val now = date(2026, 12, 2)
        val seasonal = SeasonalCalendar.eventAt(now)!!
        val cuts = Move("test-cut", "Test cut", MoveCategory.HAU)
        val guard = Move("test-guard", "Test guard", MoveCategory.HUT)
        try {
            assertEquals("Fixture writes must use the isolated database",
                base.getDatabasePath(databaseName).absolutePath, repository.writableDatabase.path)
            val records = listOf(
                Triple(cuts, seasonal.startsAt - 1, 0),
                Triple(cuts, seasonal.startsAt, 1),
                Triple(cuts, now.timeInMillis, 2),
                Triple(guard, now.timeInMillis, 3),
                Triple(cuts, now.timeInMillis + 1, 4),
                Triple(cuts, seasonal.endsAt, 5),
                Triple(cuts, date(2025, 12, 2).timeInMillis, 6),
            )
            records.forEach { (move, timestamp, unit) ->
                repository.writableDatabase.insertOrThrow("calls", null, ContentValues().apply {
                    put("session_id", "fixture")
                    put("unit_index", unit)
                    put("move_id", move.id)
                    put("move_name", move.displayName)
                    put("category", move.category.name)
                    put("completed_at", timestamp)
                })
            }
            val snapshot = repository.snapshot(listOf(cuts, guard), now)
            assertEquals(7, snapshot.totalCalls)
            assertEquals(Season.CHRISTMAS, snapshot.seasonalChallenge?.event?.season)
            assertEquals(2, snapshot.seasonalChallenge?.progress)
            assertEquals(0, repository.snapshot(listOf(cuts, guard), date(2027, 12, 2)).seasonalChallenge?.progress)
            assertNull(repository.snapshot(listOf(cuts, guard), date(2027, 7, 12)).seasonalChallenge)
        } finally {
            repository.close()
            base.deleteDatabase(databaseName)
        }
    }
}
