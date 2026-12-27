package com.sudox.nfcwakey.alarm.db

/**
 * Shortest snooze that a decrease can lead to. [Units: sec]
 */
const val MIN_DECREASED_SNOOZE = 60

/**
 * Calculate how long the next snooze is, when each snooze is shorter than the last.
 *
 * @param base Length of the first snooze. [Units: sec]
 * @param decrease How much shorter each snooze gets. [Units: sec]
 * @param snoozeCount Number of snoozes so far.
 *
 * @return Length of the next snooze. [Units: sec]
 */
fun calcSnoozeLength(base: Int, decrease: Int, snoozeCount: Int): Int
{
	return maxOf(minOf(base, MIN_DECREASED_SNOOZE), base - decrease * snoozeCount)
}

/**
 * Most snoozes to show ahead of time.
 */
const val MAX_SHOWN_SNOOZES = 8

/**
 * Calculate the length of each snooze, first to last.
 *
 * @param maxSnooze Max number of snoozes. Unlimited when negative.
 */
fun calcSnoozeLengths(base: Int, decrease: Int, maxSnooze: Int): List<Int>
{
	val count = if (maxSnooze < 0) MAX_SHOWN_SNOOZES else minOf(maxSnooze, MAX_SHOWN_SNOOZES)

	return List(count) { calcSnoozeLength(base, decrease, it) }
}
