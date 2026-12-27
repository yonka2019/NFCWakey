package com.sudox.nfcwakey.statistics

import android.content.res.Resources
import com.sudox.nfcwakey.R
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/**
 * Longest time to get up that counts. More than this means that the alarm time was
 * changed after it rang. [Units: sec]
 */
private const val MAX_TIME_TO_DISMISS = 12 * 60 * 60L

/**
 * Time it took to get up, from the alarm time until the dismiss, snoozes included.
 */
data class NacWakeTime(
	val time: Long,
	val totalSeconds: Long,
	val snoozeSeconds: Long
)
{

	/**
	 * Time that was not spent snoozing. [Units: sec]
	 */
	val ringSeconds: Long
		get() = totalSeconds - snoozeSeconds

}

/**
 * Calculate the time from the alarm time until it was dismissed. [Units: sec]
 *
 * @return The time, or null when the alarm time does not match the dismiss.
 */
fun calcTimeToDismiss(
	hour: Int,
	minute: Int,
	dismissedAt: Long,
	zone: ZoneId = ZoneId.systemDefault()
): Long?
{
	val end = Instant.ofEpochMilli(dismissedAt).atZone(zone)
	val sameDay = end.with(LocalTime.of(hour, minute))
	val start = if (sameDay.isAfter(end)) sameDay.minusDays(1) else sameDay

	return Duration.between(start, end).seconds.takeIf { it <= MAX_TIME_TO_DISMISS }
}

/**
 * Calculate every time to get up, oldest first.
 */
fun calcWakeTimes(events: List<NacWakeEvent>): List<NacWakeTime>
{
	val snoozes = events
		.filter { it.type == NacWakeEventType.SNOOZED }
		.groupBy { it.alarmId }

	return events
		.filter { (it.type == NacWakeEventType.DISMISSED) && (it.secondsToDismiss != null) }
		.sortedBy { it.time }
		.map { event ->
			val total = event.secondsToDismiss!!
			val start = event.time - total * 1000
			val snoozed = snoozes[event.alarmId].orEmpty()
				.filter { it.time in start..event.time }
				.sumOf { it.snoozeSeconds }

			NacWakeTime(event.time, total, snoozed.coerceAtMost(total))
		}
}

/**
 * Calculate the average time to get up on each of the last days, oldest first and today
 * last. Days without an alarm are 0.
 */
fun calcWakeTimePerDay(
	wakeTimes: List<NacWakeTime>,
	now: Long,
	zone: ZoneId = ZoneId.systemDefault(),
	days: Int = 7
): List<NacWakeTime>
{
	val byDay = wakeTimes.groupBy { calcDaysAgo(it.time, now, zone) }

	return (days - 1 downTo 0).map { daysAgo ->
		val day = byDay[daysAgo].orEmpty()

		if (day.isEmpty())
		{
			NacWakeTime(0, 0, 0)
		}
		else
		{
			NacWakeTime(
				day.last().time,
				day.sumOf { it.totalSeconds } / day.size,
				day.sumOf { it.snoozeSeconds } / day.size)
		}
	}
}

/**
 * Format a time to get up, such as 45 s, 19 min or 1 h 5 min.
 */
fun Resources.formatWakeTime(seconds: Long): String
{
	val minutes = (seconds / 60).toInt()

	return when
	{
		seconds < 60 -> getString(R.string.time_seconds_short, seconds.toInt())
		minutes < 60 -> getString(R.string.time_minutes_short, minutes)
		else         -> getString(R.string.time_hours_minutes_short, minutes / 60, minutes % 60)
	}
}
