package com.example.myapplication.data

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

enum class Season { NONE, CHRISTMAS, HALLOWEEN }

/** Local-calendar boundaries, inclusive at the start and exclusive at the end. */
data class SeasonalEvent(
    val season: Season,
    val key: String,
    val startsAt: Long,
    val endsAt: Long,
    val target: Int,
) {
    fun countProgress(completedCutTimes: Iterable<Long>, nowMillis: Long): Int =
        completedCutTimes.count { it >= startsAt && it < endsAt && it <= nowMillis }
}

data class SeasonalChallenge(val event: SeasonalEvent, val progress: Int)

/** All dates and assets live in the app; no network or yearly content update is needed. */
object SeasonalCalendar {
    fun eventAt(now: Calendar = Calendar.getInstance()): SeasonalEvent? {
        val year = now.get(Calendar.YEAR)
        val zone = now.timeZone
        val instant = now.timeInMillis

        fun event(season: Season, start: Calendar, end: Calendar, target: Int) =
            SeasonalEvent(season, "${season.name.lowercase(java.util.Locale.ROOT)}-$year",
                start.timeInMillis, end.timeInMillis, target)
                .takeIf { instant >= it.startsAt && instant < it.endsAt }

        event(Season.CHRISTMAS, date(year, Calendar.DECEMBER, 1, zone),
            date(year + 1, Calendar.JANUARY, 1, zone), 120)?.let { return it }
        return event(Season.HALLOWEEN, date(year, Calendar.OCTOBER, 24, zone),
            date(year, Calendar.NOVEMBER, 1, zone), 31)
    }

    /** A hidden annual discovery, independent of the visible Halloween season and challenge. */
    fun goldenNoodleKeyAt(now: Calendar = Calendar.getInstance()): String? =
        if (now.get(Calendar.MONTH) == Calendar.OCTOBER && now.get(Calendar.DAY_OF_MONTH) == 25)
            "pasta_day-${now.get(Calendar.YEAR)}"
        else null

    private fun date(year: Int, month: Int, day: Int, zone: TimeZone): Calendar =
        GregorianCalendar(zone).apply {
            clear()
            set(year, month, day, 0, 0, 0)
        }
}
