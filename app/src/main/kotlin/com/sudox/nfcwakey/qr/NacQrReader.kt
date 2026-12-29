package com.sudox.nfcwakey.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Reads QR codes and product barcodes from camera pictures. Not thread safe.
 */
class NacQrReader
{

	private val reader = MultiFormatReader().apply {
		setHints(mapOf(
			DecodeHintType.TRY_HARDER to true,
			DecodeHintType.ALSO_INVERTED to true,
			// No UPC-A, so that the same product is always read as EAN-13. No formats
			// without a checksum, since they are misread too easily
			DecodeHintType.POSSIBLE_FORMATS to listOf(
				BarcodeFormat.QR_CODE,
				BarcodeFormat.DATA_MATRIX,
				BarcodeFormat.AZTEC,
				BarcodeFormat.PDF_417,
				BarcodeFormat.EAN_13,
				BarcodeFormat.EAN_8,
				BarcodeFormat.UPC_E,
				BarcodeFormat.CODE_128)))
	}

	/**
	 * Whether to rotate the next picture. Barcodes are only read along the rows of the
	 * picture, so every second picture is rotated.
	 */
	private var shouldRotate = false

	/**
	 * Read one picture.
	 *
	 * @param luma Brightness of each pixel.
	 *
	 * @return The content of the code, or null when there is none in the picture.
	 */
	fun read(luma: ByteArray, width: Int, height: Int, rowStride: Int): String?
	{
		val source = if (shouldRotate)
		{
			PlanarYUVLuminanceSource(rotate(luma, width, height, rowStride),
				height, width, 0, 0, height, width, false)
		}
		else
		{
			PlanarYUVLuminanceSource(luma, rowStride, height, 0, 0, width, height, false)
		}

		shouldRotate = !shouldRotate

		return try
		{
			reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
				.takeIf { it.isNotBlank() }
		}
		catch (_: ReaderException)
		{
			null
		}
		finally
		{
			reader.reset()
		}
	}

	/**
	 * Rotate a picture by 90 degrees and drop the padding of each row.
	 */
	private fun rotate(luma: ByteArray, width: Int, height: Int, rowStride: Int): ByteArray
	{
		val out = ByteArray(width * height)

		for (y in 0 until height)
		{
			for (x in 0 until width)
			{
				out[x * height + (height - 1 - y)] = luma[y * rowStride + x]
			}
		}

		return out
	}

}

/**
 * Create a QR code, one cell per module, with the white border it needs.
 */
fun encodeQr(text: String): BitMatrix
{
	return QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, mapOf(
		EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
		EncodeHintType.MARGIN to 4))
}
