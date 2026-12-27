package com.sudox.nfcwakey.alarm.db

import org.junit.Assert.assertEquals
import org.junit.Test

class NacSnoozeLengthTest
{

	@Test
	fun offKeepsEverySnoozeTheSame() = assertEquals(600, calcSnoozeLength(600, 0, 5))

	@Test
	fun eachSnoozeIsShorterUntilOneMinute()
	{
		val lengths = (0..5).map { calcSnoozeLength(600, 180, it) }

		assertEquals(listOf(600, 420, 240, 60, 60, 60), lengths)
	}

	@Test
	fun manySnoozesStayAtOneMinute() = assertEquals(60, calcSnoozeLength(600, 180, 50))

	@Test
	fun snoozeUnderOneMinuteIsKept() = assertEquals(30, calcSnoozeLength(30, 60, 3))

	@Test
	fun bigDecreaseGoesStraightToOneMinute() = assertEquals(60, calcSnoozeLength(600, 1800, 1))

	@Test
	fun allLengthsStopAtTheMaxNumberOfSnoozes()
	{
		assertEquals(listOf(600, 420, 240, 60), calcSnoozeLengths(600, 180, 4))
		assertEquals(emptyList<Int>(), calcSnoozeLengths(600, 180, 0))
	}

	@Test
	fun unlimitedSnoozesShowsOnlyTheFirstOnes() =
		assertEquals(List(MAX_SHOWN_SNOOZES) { 300 }, calcSnoozeLengths(300, 0, -1))

}
