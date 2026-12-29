package com.sudox.nfcwakey.shared

import com.sudox.nfcwakey.wakey.core.parseSleepCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Lines of an exported CSV file.
 */
class NacCsvLineTest
{

	@Test
	fun goodLinesAreRead()
	{
		assertEquals(Triple("name", "String", "Wake, up"), parseCsvLine("name,String,Wake, up"))
		assertEquals(Triple("name", "String", ""), parseCsvLine("name,String,"))
		assertEquals(Triple("volume", "Int", "75"), parseCsvLine("volume,Int,75"))
	}

	@Test
	fun damagedLinesAreSkipped()
	{
		listOf("", "volume", "volume,Int", "volume,Int,abc", "volume,Int,", "rate,Float,x", "on,Boolean,maybe", ",Int,1",
			"cycle_minutes,Sleep,95").forEach { assertNull(it, parseCsvLine(it)) }
	}

	@Test
	fun sleepLinesAreFound()
	{
		assertEquals(mapOf("cycle_minutes" to "95", "favorites" to "60|120"),
			parseSleepCsv(listOf("volume,Int,75", "cycle_minutes,Sleep,95", "bad", "favorites,Sleep,60|120")))
	}

}
