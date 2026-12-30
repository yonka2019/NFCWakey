package com.sudox.nfcwakey.alarm.db

import org.junit.Assert.assertEquals
import org.junit.Test

class NacSnoozeLengthTest
{

	@Test
	fun offKeepsEverySnoozeTheSame() = assertEquals(600, calcSnoozeLength(600, 0, 5))

	@Test
	fun eachSnoozeIsShorterUntilOneSecond()
	{
		val lengths = (0..5).map { calcSnoozeLength(600, 180, it) }

		assertEquals(listOf(600, 420, 240, 60, 1, 1), lengths)
	}

	@Test
	fun manySnoozesStayAtOneSecond() = assertEquals(1, calcSnoozeLength(600, 180, 50))

	@Test
	fun decreaseCanBeSeconds() =
		assertEquals(listOf(60, 45, 30, 15, 1), calcSnoozeLengths(60, 15, 5))

	@Test
	fun decreaseCanBeOneSecond() = assertEquals(57, calcSnoozeLength(60, 1, 3))

	@Test
	fun bigDecreaseGoesStraightToOneSecond() = assertEquals(1, calcSnoozeLength(600, 1800, 1))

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
