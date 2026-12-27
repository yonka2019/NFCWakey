package com.sudox.nfcwakey.statistics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class NacWakeTimeTest
{

	private val zone = ZoneId.of("Asia/Jerusalem")

	private fun at(day: Int, hour: Int, minute: Int, second: Int = 0) =
		ZonedDateTime.of(2026, 12, day, hour, minute, second, 0, zone).toInstant().toEpochMilli()

	private fun snooze(time: Long, minutes: Long, id: Long = 1) =
		NacWakeEvent(time, id, NacWakeEventType.SNOOZED, minutes * 60)

	private fun dismiss(time: Long, seconds: Long?, id: Long = 1) =
		NacWakeEvent(time, id, NacWakeEventType.DISMISSED, secondsToDismiss = seconds)

	@Test
	fun fromAlarmTimeToDismiss() =
		assertEquals(1140L, calcTimeToDismiss(7, 0, at(27, 7, 19), zone))

	@Test
	fun dismissedAtOnce() =
		assertEquals(5L, calcTimeToDismiss(7, 0, at(27, 7, 0, 5), zone))

	@Test
	fun pastMidnight() =
		assertEquals(1140L, calcTimeToDismiss(23, 55, at(28, 0, 14), zone))

	@Test
	fun alarmTimeThatMovedIsSkipped() =
		assertNull(calcTimeToDismiss(7, 30, at(27, 7, 5), zone))

	@Test
	fun snoozesAreTakenFromTheTotal()
	{
		val wakes = calcWakeTimes(listOf(
			snooze(at(27, 7, 1), 10),
			snooze(at(27, 7, 12), 7),
			dismiss(at(27, 7, 20), 1200)))

		assertEquals(listOf(NacWakeTime(at(27, 7, 20), 1200, 1020)), wakes)
		assertEquals(180L, wakes[0].ringSeconds)
	}

	@Test
	fun otherAlarmsAndEarlierDaysDoNotMix()
	{
		val wakes = calcWakeTimes(listOf(
			snooze(at(26, 7, 1), 10),
			snooze(at(27, 7, 1), 10, id = 2),
			dismiss(at(27, 7, 2), 120)))

		assertEquals(0L, wakes[0].snoozeSeconds)
	}

	@Test
	fun rowsWithoutTimeAreSkipped() =
		assertEquals(emptyList<NacWakeTime>(), calcWakeTimes(listOf(dismiss(at(27, 7, 2), null))))

	@Test
	fun averagePerDayOldestFirst()
	{
		val wakes = listOf(
			NacWakeTime(at(27, 7, 0), 600, 0),
			NacWakeTime(at(27, 9, 0), 1200, 600),
			NacWakeTime(at(20, 7, 0), 900, 0))

		val days = calcWakeTimePerDay(wakes, at(27, 12, 0), zone)

		assertEquals(7, days.size)
		assertEquals(NacWakeTime(0, 900, 300), days[6].copy(time = 0))
		assertEquals(0L, days[0].totalSeconds)
	}

}
