package com.kebabclicker.app.game

import com.kebabclicker.app.model.EventCatalog
import com.kebabclicker.app.model.EventSchedule
import com.kebabclicker.app.model.SpecialEventDef
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters
import kotlin.math.max

data class EventWindow(
    val def: SpecialEventDef,
    val startMs: Long,
    val endMs: Long,
    val windowKey: String,
) {
    fun remainingMs(nowMs: Long): Long = max(0L, endMs - nowMs)
    fun startsInMs(nowMs: Long): Long = max(0L, startMs - nowMs)
}

data class CombinedEventBonuses(
    val clickMultiplier: Double = 1.0,
    val coinMultiplier: Double = 1.0,
    val chefMultiplier: Double = 1.0,
    val goldenChance: Double = 0.05,
    val goldenValueMultiplier: Double = 1.0,
    val eventPointsPerClick: Int = 0,
    val eventPointsPerSecond: Int = 0,
    val eventPointsPerGolden: Int = 0,
    val christmasActive: Boolean = false,
    val halloweenActive: Boolean = false,
)

data class EventSnapshot(
    val nowMs: Long = 0L,
    val activeEvents: List<EventWindow> = emptyList(),
    val upcomingEvents: List<EventWindow> = emptyList(),
    val bonuses: CombinedEventBonuses = CombinedEventBonuses(),
) {
    val primaryEvent: EventWindow? get() = activeEvents.firstOrNull()
    val christmasEvent: EventWindow? get() = activeEvents.firstOrNull { it.def.isChristmas }
    val halloweenEvent: EventWindow? get() = activeEvents.firstOrNull { it.def.isHalloween }
}

/**
 * Pure date/time evaluator for all time-limited events using the device's local date and time.
 */
object EventManager {

    fun evaluate(nowMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): EventSnapshot {
        val nowZdt = Instant.ofEpochMilli(nowMs).atZone(zoneId)
        val active = mutableListOf<EventWindow>()
        val upcoming = mutableListOf<EventWindow>()

        for (def in EventCatalog) {
            val current = findActiveWindow(def, nowZdt, nowMs, zoneId)
            if (current != null) {
                active += current
            } else {
                upcoming += findNextWindow(def, nowZdt, nowMs, zoneId)
            }
        }

        val sortedActive = active.sortedByDescending { it.def.priority }
        val sortedUpcoming = upcoming.sortedBy { it.startMs }

        val bonuses = if (sortedActive.isEmpty()) {
            CombinedEventBonuses()
        } else {
            CombinedEventBonuses(
                clickMultiplier = sortedActive.fold(1.0) { acc, w -> acc * w.def.clickMultiplier },
                coinMultiplier = sortedActive.fold(1.0) { acc, w -> acc * w.def.coinMultiplier },
                chefMultiplier = sortedActive.fold(1.0) { acc, w -> acc * w.def.chefMultiplier },
                goldenChance = sortedActive.maxOf { it.def.goldenChance }.coerceAtLeast(0.05),
                goldenValueMultiplier = sortedActive.fold(1.0) { acc, w -> acc * w.def.goldenValueMultiplier },
                eventPointsPerClick = sortedActive.sumOf { it.def.eventPointsPerClick },
                eventPointsPerSecond = sortedActive.sumOf { it.def.eventPointsPerSecond },
                eventPointsPerGolden = sortedActive.sumOf { it.def.eventPointsPerGolden },
                christmasActive = sortedActive.any { it.def.isChristmas },
                halloweenActive = sortedActive.any { it.def.isHalloween },
            )
        }

        return EventSnapshot(
            nowMs = nowMs,
            activeEvents = sortedActive,
            upcomingEvents = sortedUpcoming,
            bonuses = bonuses,
        )
    }

    private fun findActiveWindow(
        def: SpecialEventDef,
        nowZdt: ZonedDateTime,
        nowMs: Long,
        zoneId: ZoneId,
    ): EventWindow? {
        val candidates = candidateWindows(def, nowZdt, zoneId)
        return candidates.firstOrNull { nowMs in it.startMs..it.endMs }
    }

    private fun findNextWindow(
        def: SpecialEventDef,
        nowZdt: ZonedDateTime,
        nowMs: Long,
        zoneId: ZoneId,
    ): EventWindow {
        val candidates = candidateWindows(def, nowZdt, zoneId)
        return candidates.filter { it.startMs > nowMs }.minByOrNull { it.startMs }
            ?: candidates.last()
    }

    private fun candidateWindows(
        def: SpecialEventDef,
        nowZdt: ZonedDateTime,
        zoneId: ZoneId,
    ): List<EventWindow> {
        val today = nowZdt.toLocalDate()
        return when (val s = def.schedule) {
            is EventSchedule.AnnualRange -> {
                val y = today.year
                listOf(y - 1, y, y + 1).map { year ->
                    val startDate = LocalDate.of(year, s.startMonth, s.startDay.coerceAtMost(YearMonth.of(year, s.startMonth).lengthOfMonth()))
                    val endYear = if (s.endMonth < s.startMonth || (s.endMonth == s.startMonth && s.endDay < s.startDay)) year + 1 else year
                    val endDate = LocalDate.of(endYear, s.endMonth, s.endDay.coerceAtMost(YearMonth.of(endYear, s.endMonth).lengthOfMonth()))
                    val startMs = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
                    val endMs = endDate.atTime(23, 59, 59, 999_000_000).atZone(zoneId).toInstant().toEpochMilli()
                    EventWindow(def, startMs, endMs, "${startDate.year}-${startDate.monthValue}")
                }
            }

            is EventSchedule.EasterWindow -> {
                val y = today.year
                listOf(y - 1, y, y + 1).map { year ->
                    val easter = computeEasterSunday(year)
                    val startDate = easter.minusDays(s.daysBefore)
                    val endDate = easter.plusDays(s.daysAfter)
                    val startMs = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
                    val endMs = endDate.atTime(23, 59, 59, 999_000_000).atZone(zoneId).toInstant().toEpochMilli()
                    EventWindow(def, startMs, endMs, "$year-easter")
                }
            }

            is EventSchedule.MonthlyDays -> {
                val ym = YearMonth.from(today)
                listOf(ym.minusMonths(1), ym, ym.plusMonths(1)).map { m ->
                    val startDay = s.startDay.coerceIn(1, m.lengthOfMonth())
                    val endDay = s.endDay.coerceIn(startDay, m.lengthOfMonth())
                    val startMs = m.atDay(startDay).atStartOfDay(zoneId).toInstant().toEpochMilli()
                    val endMs = m.atDay(endDay).atTime(23, 59, 59, 999_000_000).atZone(zoneId).toInstant().toEpochMilli()
                    EventWindow(def, startMs, endMs, "${m.year}-${m.monthValue}")
                }
            }

            is EventSchedule.WeeklyWindow -> {
                val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                listOf(-1L, 0L, 1L).map { weekOffset ->
                    val baseMonday = monday.plusWeeks(weekOffset)
                    val startOffset = (s.startDay.value - DayOfWeek.MONDAY.value).toLong()
                    var endOffset = (s.endDay.value - DayOfWeek.MONDAY.value).toLong()
                    if (endOffset < startOffset) endOffset += 7L
                    val startDateTime = baseMonday.plusDays(startOffset).atTime(s.startHour, 0, 0)
                    val endDateTime = if (s.inclusiveEndMinute) {
                        baseMonday.plusDays(endOffset).atTime(s.endHour, 59, 59, 999_000_000)
                    } else {
                        baseMonday.plusDays(endOffset).atTime(s.endHour, 0, 0).minusNanos(1_000_000)
                    }
                    val weekYear = baseMonday.get(IsoFields.WEEK_BASED_YEAR)
                    val weekNum = baseMonday.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                    EventWindow(
                        def = def,
                        startMs = startDateTime.atZone(zoneId).toInstant().toEpochMilli(),
                        endMs = endDateTime.atZone(zoneId).toInstant().toEpochMilli(),
                        windowKey = "$weekYear-W$weekNum",
                    )
                }
            }
        }
    }

    /** Meeus/Jones/Butcher Gregorian Easter algorithm. */
    fun computeEasterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }
}
