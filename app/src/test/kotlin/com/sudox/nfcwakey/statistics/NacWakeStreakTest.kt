package com.sudox.nfcwakey.statistics

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

private const val MINUTE = 60_000L
private const val HOUR = 60 * MINUTE

class NacWakeStreakTest
{

	private fun snoozed(time: Long, id: Long = 1, minutes: Long = 10) =
		NacWakeEvent(time, id, NacWakeEventType.SNOOZED, minutes * 60)

	private fun dismissed(time: Long, id: Long = 1) =
		NacWakeEvent(time, id, NacWakeEventType.DISMISSED)

	private fun missed(time: Long, id: Long = 1) =
		NacWakeEvent(time, id, NacWakeEventType.MISSED)

	private fun check(current: Int, best: Int, vararg events: NacWakeEvent) =
		assertEquals(NacWakeStreak(current, best), calcWakeStreak(events.toList()))

	@Test
	fun noHistory() = check(0, 0)

	@Test
	fun everyDismissWithoutSnoozeCounts() =
		check(3, 3, dismissed(24 * HOUR), dismissed(48 * HOUR), dismissed(72 * HOUR))

	@Test
	fun snoozedAlarmEndsTheStreakAndDoesNotCount() =
		check(0, 2, dismissed(24 * HOUR), dismissed(48 * HOUR),
			snoozed(72 * HOUR), dismissed(72 * HOUR + 10 * MINUTE))

	@Test
	fun streakStartsAgainAfterSnooze() =
		check(1, 1, dismissed(24 * HOUR), snoozed(48 * HOUR),
			dismissed(48 * HOUR + 10 * MINUTE), dismissed(72 * HOUR))

	@Test
	fun missedAlarmEndsTheStreak() =
		check(1, 2, dismissed(24 * HOUR), dismissed(48 * HOUR), missed(72 * HOUR),
			dismissed(96 * HOUR))

	@Test
	fun twoAlarmsKeepTheirOwnSnoozes() =
		check(1, 1, snoozed(0, id = 1), dismissed(MINUTE, id = 2),
			dismissed(10 * MINUTE, id = 1))

	@Test
	fun forgottenSnoozeDoesNotTouchTheNextDay() =
		check(1, 1, snoozed(0), dismissed(24 * HOUR))

	@Test
	fun orderOfRowsDoesNotMatter() =
		check(1, 1, dismissed(72 * HOUR), dismissed(48 * HOUR + 10 * MINUTE),
			snoozed(48 * HOUR), dismissed(24 * HOUR))

	@Test
	fun countsPerDayOldestFirst()
	{
		val zone = ZoneId.of("Asia/Jerusalem")
		val now = ZonedDateTime.of(2026, 12, 27, 9, 0, 0, 0, zone)
		val times = listOf(now, now.minusHours(1), now.minusHours(10), now.minusDays(6), now.minusDays(7))
			.map { it.toInstant().toEpochMilli() }

		val counts = calcCountPerDay(times, now.toInstant().toEpochMilli(), zone)

		assertEquals(listOf(1, 0, 0, 0, 0, 1, 2), counts)
	}

}
