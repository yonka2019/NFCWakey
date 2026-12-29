package com.sudox.nfcwakey.alarm.activealarm

import com.sudox.nfcwakey.R

/**
 * Look of the alarm screen. The order is saved in the settings, so only add at the end.
 *
 * @param titleId Name of the screen.
 * @param isSlide Whether to slide to dismiss, instead of holding a button.
 * @param isStart Whether the texts are at the start, instead of the center.
 * @param hasStreakBackground Whether the streak has a background.
 * @param snoozeColor Color of the snooze button.
 */
enum class NacAlarmScreen(
	val titleId: Int,
	val isSlide: Boolean,
	val isStart: Boolean,
	val hasStreakBackground: Boolean,
	val snoozeColor: Int
)
{
	SUNRISE(R.string.title_screen_sunrise, false, false, false, 0xFF282828.toInt()),
	RINGS(R.string.title_screen_rings, false, false, false, 0xFF1F2238.toInt()),
	MOON(R.string.title_screen_moon, true, true, false, 0x00000000),
	WAVE(R.string.title_screen_wave, true, false, true, 0x14FFFFFF),
	MOUNTAINS(R.string.title_screen_mountains, false, true, false, 0x24FFFFFF),
	AURORA(R.string.title_screen_aurora, false, false, true, 0x24FFFFFF);

	companion object
	{

		/**
		 * Get the screen of an index, or the default one.
		 */
		fun from(index: Int): NacAlarmScreen = entries.getOrElse(index) { SUNRISE }

	}
}
