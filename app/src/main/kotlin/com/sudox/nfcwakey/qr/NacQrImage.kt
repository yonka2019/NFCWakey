package com.sudox.nfcwakey.qr

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.print.PrintHelper
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.qr.db.NacQrCode
import java.io.File

/**
 * Create a picture of a QR code, one pixel per cell. Scale it without a filter.
 */
fun createQrBitmap(value: String): Bitmap
{
	val matrix = encodeQr(value)
	val pixels = IntArray(matrix.width * matrix.height) { i ->
		if (matrix[i % matrix.width, i / matrix.width]) Color.BLACK else Color.WHITE
	}

	return Bitmap.createBitmap(pixels, matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
}

/**
 * Create a picture of a QR code with its name under it.
 */
private fun createQrPage(code: NacQrCode): Bitmap
{
	val size = 1200
	val page = createBitmap(size, size + 200)
	val canvas = Canvas(page)
	val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
		color = Color.BLACK
		textAlign = Paint.Align.CENTER
		textSize = 72f
	}

	canvas.drawColor(Color.WHITE)
	canvas.drawBitmap(createQrBitmap(code.value), null, Rect(0, 0, size, size), null)
	canvas.drawText(
		TextUtils.ellipsize(code.name, text, size - 100f, TextUtils.TruncateAt.END).toString(),
		size / 2f, size + 80f, text)

	return page
}

/**
 * Print a QR code.
 */
fun printQr(activity: Activity, code: NacQrCode)
{
	PrintHelper(activity)
		.apply { scaleMode = PrintHelper.SCALE_MODE_FIT }
		.printBitmap("${activity.getString(R.string.app_name)} QR", createQrPage(code))
}

/**
 * Share a QR code as a picture.
 */
fun shareQr(context: Context, code: NacQrCode)
{
	// Always the same file, so that pictures do not pile up
	val file = File(context.filesDir, "qr_code.png")

	file.outputStream().use { createQrPage(code).compress(Bitmap.CompressFormat.PNG, 100, it) }

	val uri = FileProvider.getUriForFile(context, "com.sudox.nfcwakey.fileprovider", file)
	val intent = Intent(Intent.ACTION_SEND)
		.setType("image/png")
		.putExtra(Intent.EXTRA_STREAM, uri)
		.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

	// Lets the share sheet show the picture
	intent.clipData = android.content.ClipData.newRawUri(null, uri)

	context.startActivity(Intent.createChooser(intent, null))
}
