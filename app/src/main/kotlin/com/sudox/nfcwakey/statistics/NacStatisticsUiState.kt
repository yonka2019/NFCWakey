package com.sudox.nfcwakey.statistics

import java.time.ZoneId

/**
 * Smallest streak to celebrate.
 */
private const val MIN_CELEBRATED_STREAK = 3

/**
 * Everything the statistics screen shows. Times to get up are in seconds.
 */
data class NacStatisticsUiState(
	val streak: NacWakeStreak = NacWakeStreak(),
	val isNewBest: Boolean = false,
	val lastWakeTime: Long? = null,
	val averageWakeTime: Long? = null,
	val longestWakeTime: Long? = null,
	val wakeTimePerDay: List<NacWakeTime> = emptyList(),
	val snoozesToday: Int = 0,
	val snoozesLastWeek: Int = 0,
	val snoozes: Long = 0,
	val snoozeMinutes: Long = 0,
	val dismissed: Long = 0,
	val dismissedWithNfc: Long = 0,
	val missed: Long = 0,
	val created: Long = 0,
	val deleted: Long = 0,
	val currentAlarms: Int = 0,
	val startedOn: Long = 0
)

/**
 * Build the part of the state that is calculated from what happened to the alarms.
 *
 * @param celebratedBest The longest streak that was already celebrated.
 */
fun buildStatisticsUiState(
	events: List<NacWakeEvent>,
	now: Long,
	zone: ZoneId = ZoneId.systemDefault(),
	celebratedBest: Int = 0
): NacStatisticsUiState
{
	val streak = calcWakeStreak(events)
	val wakeTimes = calcWakeTimes(events)
	val lastWeek = wakeTimes.filter { calcDaysAgo(it.time, now, zone) in 0..6 }
	val snoozesPerDay = calcCountPerDay(
		events.filter { it.type == NacWakeEventType.SNOOZED }.map { it.time }, now, zone)

	return NacStatisticsUiState(
		streak = streak,
		isNewBest = (streak.current == streak.best)
			&& (streak.best >= MIN_CELEBRATED_STREAK)
			&& (streak.best > celebratedBest),
		lastWakeTime = wakeTimes.lastOrNull()?.totalSeconds,
		averageWakeTime = lastWeek.takeIf { it.isNotEmpty() }?.let { week -> week.sumOf { it.totalSeconds } / week.size },
		longestWakeTime = wakeTimes.maxOfOrNull { it.totalSeconds },
		wakeTimePerDay = calcWakeTimePerDay(wakeTimes, now, zone),
		snoozesToday = snoozesPerDay.last(),
		snoozesLastWeek = snoozesPerDay.sum()
	)
}
