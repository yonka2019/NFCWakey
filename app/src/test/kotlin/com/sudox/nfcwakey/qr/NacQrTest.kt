package com.sudox.nfcwakey.qr

import androidx.camera.core.CameraState
import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix
import com.google.zxing.oned.EAN13Writer
import com.google.zxing.oned.UPCAWriter
import com.sudox.nfcwakey.alarm.db.NacAlarm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NacQrTest
{

	/** Camera picture of a code: gray, noisy edges of the row (stride), optionally on its side. */
	private class Picture(code: BitMatrix, scaleX: Int, scaleY: Int, turned: Boolean)
	{
		private val margin = 60
		private val w0 = code.width * scaleX + 2 * margin
		private val h0 = code.height * scaleY + 2 * margin
		val width = if (turned) h0 else w0
		val height = if (turned) w0 else h0
		val rowStride = width + 32
		val luma = ByteArray(rowStride * height) { 90 }

		init
		{
			for (y in 0 until height) for (x in 0 until width)
			{
				val cx = ((if (turned) y else x) - margin).floorDiv(scaleX)
				val cy = ((if (turned) x else y) - margin).floorDiv(scaleY)
				val isBlack = (cx in 0 until code.width) && (cy in 0 until code.height) && code[cx, cy]

				luma[y * rowStride + x] = if (isBlack) 40 else 200.toByte()
			}
		}
	}

	/** Two pictures, like the camera gives: the reader turns every second one. */
	private fun read(p: Picture): String?
	{
		val reader = NacQrReader()
		return reader.read(p.luma, p.width, p.height, p.rowStride)
			?: reader.read(p.luma, p.width, p.height, p.rowStride)
	}

	@Test
	fun createdQrIsReadBack()
	{
		val value = newQrValue()

		assertTrue(isAppQr(value))
		assertEquals(value, read(Picture(encodeQr(value), 6, 6, false)))
		assertEquals(value, read(Picture(encodeQr(value), 6, 6, true)))
	}

	@Test
	fun productBarcodeIsReadInBothDirections()
	{
		val code = EAN13Writer().encode("4006381333931", BarcodeFormat.EAN_13, 0, 1)

		assertEquals("4006381333931", read(Picture(code, 3, 150, false)))
		assertEquals("4006381333931", read(Picture(code, 3, 150, true)))
	}

	@Test
	fun upcAIsAlwaysReadAsEan13()
	{
		val code = UPCAWriter().encode("036000291452", BarcodeFormat.UPC_A, 0, 1)

		assertEquals("0036000291452", read(Picture(code, 3, 150, false)))
	}

	@Test
	fun emptyPictureHasNoCode()
	{
		assertNull(NacQrReader().read(ByteArray(640 * 480) { 120 }, 640, 480, 640))
	}

	@Test
	fun bothLinkFormsAreTheSameCode()
	{
		val value = newQrValue()
		val button = "nfcwakey://stop/" + value.substringAfter("#")

		assertEquals(qrKey(value), qrKey(button))
		assertEquals(qrKey(value), qrKey(" $value\n"))
		assertNotEquals(qrKey(value), qrKey(newQrValue()))
	}

	@Test
	fun onlyChosenCodesMatch()
	{
		val alarm = NacAlarm()
		alarm.setQrCodes(listOf("milk", "coffee, black"))

		assertTrue(alarm.shouldUseQr)
		assertTrue(alarm.matchesQr("milk"))
		assertTrue(alarm.matchesQr("coffee, black"))
		assertFalse(alarm.matchesQr("tea"))
		assertFalse(alarm.matchesQr(""))
	}

	@Test
	fun nothingMatchesWhenOff()
	{
		val alarm = NacAlarm()
		assertFalse(alarm.matchesQr("milk"))

		alarm.setQrCodes(listOf("milk"))
		alarm.shouldUseQr = false
		assertFalse(alarm.matchesQr("milk"))
	}

	@Test
	fun removingTheLastCodeTurnsQrOff()
	{
		val alarm = NacAlarm()
		alarm.setQrCodes(listOf("milk", "tea"))

		assertFalse(alarm.removeQrCode("coffee"))
		assertTrue(alarm.removeQrCode("milk"))
		assertTrue(alarm.shouldUseQr)
		assertFalse(alarm.matchesQr("milk"))
		assertTrue(alarm.removeQrCode("tea"))
		assertFalse(alarm.shouldUseQr)
		assertTrue(alarm.qrCodeKeyList.isEmpty())
	}

	@Test
	fun onlyRealFailuresAreBroken()
	{
		assertEquals(CameraVerdict.OK, cameraVerdict(null))
		assertEquals(CameraVerdict.OK, cameraVerdict(CameraState.ERROR_OTHER_RECOVERABLE_ERROR))
		assertEquals(CameraVerdict.WAIT, cameraVerdict(CameraState.ERROR_CAMERA_IN_USE))
		assertEquals(CameraVerdict.WAIT, cameraVerdict(CameraState.ERROR_MAX_CAMERAS_IN_USE))
		assertEquals(CameraVerdict.BLOCKED, cameraVerdict(CameraState.ERROR_CAMERA_DISABLED))
		assertEquals(CameraVerdict.BROKEN, cameraVerdict(CameraState.ERROR_CAMERA_FATAL_ERROR))
		assertEquals(CameraVerdict.BROKEN, cameraVerdict(CameraState.ERROR_STREAM_CONFIG))
	}

}
