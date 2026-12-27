package com.sudox.nfcwakey.statistics

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Time after a snooze ends in which a dismiss still belongs to it. [Units: millisec]
 */
private const val SNOOZE_GRACE = 12 * 60 * 60 * 1000L

/**
 * What happened to an alarm that rang.
 */
enum class NacWakeEventType
{
	SNOOZED,
	DISMISSED,
	MISSED
}

/**
 * One row of the snoozed, dismissed or missed statistics.
 */
data class NacWakeEvent(
	val time: Long,
	val alarmId: Long?,
	val type: NacWakeEventType,
	val snoozeSeconds: Long = 0,
	val secondsToDismiss: Long? = null
)

/**
 * Alarms in a row that were dismissed without a snooze.
 */
data class NacWakeStreak(
	val current: Int = 0,
	val best: Int = 0
)

/**
 * Calculate the streak from the whole history.
 *
 * A snooze or a missed alarm ends the streak. An alarm that was snoozed first does not
 * count when it is dismissed.
 */
fun calcWakeStreak(events: List<NacWakeEvent>): NacWakeStreak
{
	val openSnoozes = mutableMapOf<Long?, NacWakeEvent>()
	var current = 0
	var best = 0

	for (event in events.sortedBy { it.time })
	{
		val snooze = openSnoozes.remove(event.alarmId)

		when (event.type)
		{
			NacWakeEventType.SNOOZED ->
			{
				openSnoozes[event.alarmId] = event
				current = 0
			}

			NacWakeEventType.MISSED -> current = 0

			NacWakeEventType.DISMISSED ->
			{
				val wasSnoozed = (snooze != null)
					&& (event.time <= snooze.time + snooze.snoozeSeconds * 1000 + SNOOZE_GRACE)

				if (!wasSnoozed)
				{
					current += 1
					best = maxOf(best, current)
				}
			}
		}
	}

	return NacWakeStreak(current, best)
}

/**
 * Count how many times fall on each of the last days, oldest first and today last.
 */
fun calcCountPerDay(
	times: List<Long>,
	now: Long,
	zone: ZoneId = ZoneId.systemDefault(),
	days: Int = 7
): List<Int>
{
	val counts = MutableList(days) { 0 }

	times.forEach { time ->
		val index = days - 1 - calcDaysAgo(time, now, zone)

		if (index in counts.indices)
		{
			counts[index] += 1
		}
	}

	return counts
}

/**
 * Calculate how many calendar days ago a time was.
 */
internal fun calcDaysAgo(time: Long, now: Long, zone: ZoneId): Int
{
	val day = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
	val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

	return ChronoUnit.DAYS.between(day, today).toInt()
}
