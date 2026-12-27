package com.sudox.nfcwakey.statistics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class NacStatisticsUiStateTest
{

	private val zone = ZoneId.of("Asia/Jerusalem")
	private val now = ZonedDateTime.of(2026, 12, 27, 20, 0, 0, 0, zone).toInstant().toEpochMilli()

	private fun at(daysAgo: Long, minute: Int = 0) =
		now - daysAgo * 86_400_000L - 12 * 3_600_000L + minute * 60_000L

	private fun dismissed(daysAgo: Long, minute: Int = 0, seconds: Long? = 60) =
		NacWakeEvent(at(daysAgo, minute), 1, NacWakeEventType.DISMISSED, secondsToDismiss = seconds)

	private fun snoozed(daysAgo: Long) =
		NacWakeEvent(at(daysAgo), 1, NacWakeEventType.SNOOZED, snoozeSeconds = 300)

	@Test
	fun `no statistics`()
	{
		val state = buildStatisticsUiState(emptyList(), now, zone)

		assertEquals(NacWakeStreak(0, 0), state.streak)
		assertNull(state.lastWakeTime)
		assertNull(state.averageWakeTime)
		assertNull(state.longestWakeTime)
		assertEquals(7, state.wakeTimePerDay.size)
		assertFalse(state.isNewBest)
	}

	@Test
	fun `last, average and longest time to get up`()
	{
		val events = listOf(dismissed(20, seconds = 3600), dismissed(2, seconds = 120), dismissed(0, seconds = 60))
		val state = buildStatisticsUiState(events, now, zone)

		assertEquals(60L, state.lastWakeTime)
		assertEquals(90L, state.averageWakeTime)
		assertEquals(3600L, state.longestWakeTime)
	}

	@Test
	fun `no average without a wake up in the last 7 days`()
	{
		val state = buildStatisticsUiState(listOf(dismissed(9)), now, zone)

		assertNull(state.averageWakeTime)
		assertEquals(60L, state.lastWakeTime)
	}

	@Test
	fun `snoozes today and in the last 7 days`()
	{
		val events = listOf(snoozed(0), snoozed(6), snoozed(7))
		val state = buildStatisticsUiState(events, now, zone)

		assertEquals(1, state.snoozesToday)
		assertEquals(2, state.snoozesLastWeek)
	}

	@Test
	fun `new best is celebrated once, from 3 in a row`()
	{
		val two = listOf(dismissed(1), dismissed(0))
		val three = two + dismissed(2)
		val broken = three + snoozed(0).copy(time = at(0, 30))

		assertFalse(buildStatisticsUiState(two, now, zone).isNewBest)
		assertTrue(buildStatisticsUiState(three, now, zone).isNewBest)
		assertFalse(buildStatisticsUiState(three, now, zone, celebratedBest = 3).isNewBest)
		assertFalse(buildStatisticsUiState(broken, now, zone).isNewBest)
	}

}
