package com.example.myapplication

import com.example.myapplication.data.Season
import com.example.myapplication.data.SeasonalCalendar
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

class SeasonalCalendarTest {
    private val berlin = TimeZone.getTimeZone("Europe/Berlin")

    private fun date(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0,
        zone: TimeZone = berlin): Calendar = GregorianCalendar(zone).apply {
        clear()
        set(year, month - 1, day, hour, minute, 0)
    }

    @Test fun christmasStartsAtLocalMidnightAndEndsAtNewYear() {
        assertNull(SeasonalCalendar.eventAt(date(2026, 11, 30, 23, 59)))
        val event = SeasonalCalendar.eventAt(date(2026, 12, 1))!!
        assertEquals(Season.CHRISTMAS, event.season)
        assertEquals(120, event.target)
        assertEquals(date(2026, 12, 1).timeInMillis, event.startsAt)
        assertEquals(date(2027, 1, 1).timeInMillis, event.endsAt)
        assertEquals(event, SeasonalCalendar.eventAt(date(2026, 12, 31, 23, 59)))
        assertNull(SeasonalCalendar.eventAt(date(2027, 1, 1)))
    }

    @Test fun halloweenContinuesThroughPastaDayWithoutAnAnnouncedPastaSeason() {
        assertNull(SeasonalCalendar.eventAt(date(2026, 10, 23, 23, 59)))
        val halloween = SeasonalCalendar.eventAt(date(2026, 10, 24))!!
        assertEquals(Season.HALLOWEEN, halloween.season)
        assertEquals("halloween-2026", halloween.key)
        assertEquals(31, halloween.target)
        assertEquals(date(2026, 11, 1).timeInMillis, halloween.endsAt)
        (24..31).forEach { day ->
            assertEquals("October $day at midnight", halloween,
                SeasonalCalendar.eventAt(date(2026, 10, day)))
            assertEquals("October $day before midnight", halloween,
                SeasonalCalendar.eventAt(date(2026, 10, day, 23, 59)))
        }
        assertNull(SeasonalCalendar.eventAt(date(2026, 11, 1)))
    }

    @Test fun hiddenNoodleAppearsForExactlyOctober25InLocalTime() {
        val start = date(2026, 10, 25)
        val end = date(2026, 10, 26)
        assertNull(SeasonalCalendar.goldenNoodleKeyAt(
            (start.clone() as Calendar).apply { add(Calendar.MILLISECOND, -1) }))
        assertEquals("pasta_day-2026", SeasonalCalendar.goldenNoodleKeyAt(start))
        assertEquals("pasta_day-2026", SeasonalCalendar.goldenNoodleKeyAt(
            (end.clone() as Calendar).apply { add(Calendar.MILLISECOND, -1) }))
        assertNull(SeasonalCalendar.goldenNoodleKeyAt(end))
        assertNull(SeasonalCalendar.goldenNoodleKeyAt(date(2026, 12, 2)))
        assertNull(SeasonalCalendar.goldenNoodleKeyAt(date(2026, 11, 24)))
    }

    @Test fun hiddenNoodleFollowsTimezoneInsteadOfUtcDay() {
        val instant = date(2026, 10, 24, 23, 30, TimeZone.getTimeZone("UTC"))
        val inBerlin = date(2026, 1, 1).apply { timeInMillis = instant.timeInMillis }
        val inHonolulu = date(2026, 1, 1, zone = TimeZone.getTimeZone("Pacific/Honolulu"))
            .apply { timeInMillis = instant.timeInMillis }
        assertNull(SeasonalCalendar.goldenNoodleKeyAt(instant))
        assertEquals("pasta_day-2026", SeasonalCalendar.goldenNoodleKeyAt(inBerlin))
        assertNull(SeasonalCalendar.goldenNoodleKeyAt(inHonolulu))
    }

    @Test fun hiddenNoodleKeyRenewsYearlyAndLookupDoesNotMutateCalendar() {
        val first = date(2026, 10, 25, 15, 41)
        val original = first.clone() as Calendar
        assertEquals("pasta_day-2026", SeasonalCalendar.goldenNoodleKeyAt(first))
        assertEquals(original, first)
        assertEquals("pasta_day-2027", SeasonalCalendar.goldenNoodleKeyAt(date(2027, 10, 25)))
        assertEquals("pasta_day-2028", SeasonalCalendar.goldenNoodleKeyAt(date(2028, 10, 25)))
    }

    @Test fun formerEasterWindowsAreOrdinaryDaysWithoutAReplacementSeason() {
        listOf(
            Triple(2024, 3, 31), Triple(2026, 4, 5), Triple(2027, 3, 28),
            Triple(2028, 4, 16), Triple(2038, 4, 25), Triple(2100, 3, 28),
        ).forEach { (year, month, day) ->
            (-7..1).forEach { offset ->
                val ordinary = date(year, month, day, 12).apply { add(Calendar.DAY_OF_MONTH, offset) }
                assertNull("Former Easter window $year, day offset $offset", SeasonalCalendar.eventAt(ordinary))
                assertNull(SeasonalCalendar.goldenNoodleKeyAt(ordinary))
            }
        }
    }

    @Test fun localDayBoundariesFollowSelectedTimezone() {
        val utc = TimeZone.getTimeZone("UTC")
        val instant = date(2026, 11, 30, 23, 30, utc)
        val inBerlin = date(2026, 1, 1).apply { timeInMillis = instant.timeInMillis }
        assertNull(SeasonalCalendar.eventAt(instant))
        assertEquals(Season.CHRISTMAS, SeasonalCalendar.eventAt(inBerlin)?.season)
        val inHonolulu = date(2026, 1, 1, zone = TimeZone.getTimeZone("Pacific/Honolulu"))
            .apply { timeInMillis = instant.timeInMillis }
        assertNull(SeasonalCalendar.eventAt(inHonolulu))
    }

    @Test fun halloweenWindowUsesCalendarDaysAcrossDaylightSavingChange() {
        // Berlin moves back one hour on October 25 in 2026.
        val event = SeasonalCalendar.eventAt(date(2026, 10, 25, 12))!!
        assertEquals(8 * 24 * 60 * 60 * 1000L + 60 * 60 * 1000L,
            event.endsAt - event.startsAt)
        assertEquals(date(2026, 11, 1).timeInMillis, event.endsAt)
    }

    @Test fun seasonalKeysAndWindowsRenewEveryYearIncludingLeapYears() {
        val first = SeasonalCalendar.eventAt(date(2027, 12, 2))!!
        val next = SeasonalCalendar.eventAt(date(2028, 12, 2))!!
        assertNotEquals(first.key, next.key)
        assertEquals("christmas-2028", next.key)
        assertEquals(date(2028, 12, 1).timeInMillis, next.startsAt)
        assertNull(SeasonalCalendar.eventAt(date(2028, 2, 29)))
    }

    @Test fun eventLookupDoesNotMutateSuppliedCalendar() {
        val now = date(2026, 12, 2, 15, 41)
        val original = now.clone() as Calendar
        SeasonalCalendar.eventAt(now)
        assertEquals(original, now)
    }

    @Test fun progressIncludesStartAndNowButExcludesEndPastSeasonAndFutureRecords() {
        val now = date(2026, 12, 2, 12)
        val event = SeasonalCalendar.eventAt(now)!!
        val timestamps = listOf(
            date(2025, 12, 20).timeInMillis,
            event.startsAt - 1,
            event.startsAt,
            now.timeInMillis - 1,
            now.timeInMillis,
            now.timeInMillis + 1,
            event.endsAt - 1,
            event.endsAt,
        )
        assertEquals(3, event.countProgress(timestamps, now.timeInMillis))
        assertEquals(5, event.countProgress(timestamps, event.endsAt))
        assertEquals(0, event.countProgress(timestamps, event.startsAt - 1))
    }

    @Test fun emptyProgressIsZeroAndProgressCanExceedTheTarget() {
        val now = date(2026, 10, 25, 12)
        val event = SeasonalCalendar.eventAt(now)!!
        assertEquals(0, event.countProgress(emptyList(), now.timeInMillis))
        assertEquals(40, event.countProgress(List(40) { now.timeInMillis }, now.timeInMillis))
    }

    @Test fun normalSummerDayHasNoSeasonOrSeasonalChallenge() {
        assertNull(SeasonalCalendar.eventAt(date(2026, 7, 12, 12)))
    }
}
