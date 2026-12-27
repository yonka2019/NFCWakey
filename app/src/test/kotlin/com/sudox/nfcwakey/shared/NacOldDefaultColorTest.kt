package com.sudox.nfcwakey.shared

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Colors that come in with an import from the original app.
 */
class NacOldDefaultColorTest
{

	@Test
	fun oldDefaultsAreSkipped()
	{
		assertTrue(isOldDefaultColor("pref_theme_color", 0xfffb8c00.toInt()))
		assertTrue(isOldDefaultColor("pref_name_color", 0xff00c0fb.toInt()))
		assertTrue(isOldDefaultColor("pref_time_color", 0xffffffff.toInt()))
	}

	@Test
	fun pickedColorsAndOtherNumbersAreKept()
	{
		assertFalse(isOldDefaultColor("pref_theme_color", 0xff00ff00.toInt()))
		assertFalse(isOldDefaultColor("pref_time_color", 0xfffb8c00.toInt()))
		assertFalse(isOldDefaultColor("pref_day_button_style", 1))
	}

	@Test
	fun onlyGrayDefaultsAreRemovedOnUpdate()
	{
		assertTrue(isGrayDefaultColor("pref_name_color", 0xffc9ccd3.toInt()))
		assertTrue(isGrayDefaultColor("pref_am_color", 0xffa8a8ad.toInt()))
		assertTrue(isGrayDefaultColor("pref_pm_color", 0xffa8a8ad.toInt()))
		assertFalse(isGrayDefaultColor("pref_am_color", 0xffffffff.toInt()))
		assertFalse(isGrayDefaultColor("pref_time_color", 0xffa8a8ad.toInt()))
	}

}
