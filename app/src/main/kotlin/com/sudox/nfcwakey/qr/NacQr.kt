package com.sudox.nfcwakey.qr

import android.content.Context
import android.content.pm.PackageManager
import androidx.camera.core.CameraState
import com.sudox.nfcwakey.alarm.db.NacAlarm
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Start of the link inside the QR codes that the app makes. The part after # is never
 * sent to the website.
 */
private const val APP_QR_PREFIX = "https://yonka2019.github.io/w/#"

/**
 * Start of the link behind the button of the website. Used when the phone does not open
 * the link above with this app.
 */
private const val APP_QR_BUTTON_PREFIX = "nfcwakey://stop/"

/**
 * What a camera error means for the alarm.
 */
enum class CameraVerdict
{

	/** Works, or fixes itself. */
	OK,

	/** Used by another app. CameraX keeps trying. */
	WAIT,

	/** Turned off by the user or the phone. This is NOT broken. */
	BLOCKED,

	/** Does not work. */
	BROKEN

}

/**
 * Get what a camera error means.
 *
 * @param errorCode CameraState error code, or null when there is no error.
 */
fun cameraVerdict(errorCode: Int?): CameraVerdict
{
	return when (errorCode)
	{
		null, CameraState.ERROR_OTHER_RECOVERABLE_ERROR -> CameraVerdict.OK
		CameraState.ERROR_CAMERA_IN_USE, CameraState.ERROR_MAX_CAMERAS_IN_USE -> CameraVerdict.WAIT
		CameraState.ERROR_CAMERA_DISABLED -> CameraVerdict.BLOCKED
		else -> CameraVerdict.BROKEN
	}
}

/**
 * Check if the phone has any camera.
 */
fun hasCamera(context: Context): Boolean
{
	return context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
}

/**
 * Create the content of a new QR code.
 */
fun newQrValue(): String
{
	val id = ByteArray(16).also { SecureRandom().nextBytes(it) }

	return APP_QR_PREFIX + id.toHex()
}

/**
 * Check if the QR code was made by the app.
 */
fun isAppQr(value: String): Boolean = value.startsWith(APP_QR_PREFIX)

/**
 * Get one form of a scanned value, no matter how it was scanned.
 */
fun normalizeQrValue(raw: String): String
{
	val value = raw.trim()

	return if (value.startsWith(APP_QR_BUTTON_PREFIX))
	{
		APP_QR_PREFIX + value.removePrefix(APP_QR_BUTTON_PREFIX)
	}
	else
	{
		value
	}
}

/**
 * Get the key of a code, which is what an alarm stores.
 */
fun qrKey(value: String): String
{
	return MessageDigest.getInstance("SHA-256")
		.digest(normalizeQrValue(value).toByteArray())
		.toHex()
}

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

/**
 * Keys of the codes that can dismiss the alarm.
 */
val NacAlarm.qrCodeKeyList: List<String>
	get() = qrCodeKeys.split(",").filter { it.isNotEmpty() }

/**
 * Check if a scanned value can dismiss the alarm.
 *
 * Does not read the database, so that it works before the first unlock of the phone.
 */
fun NacAlarm.matchesQr(raw: String): Boolean
{
	return shouldUseQr && (qrKey(raw) in qrCodeKeyList)
}

/**
 * Set the codes that can dismiss the alarm. No codes turns QR off.
 */
fun NacAlarm.setQrCodes(values: Collection<String>)
{
	qrCodeKeys = values.map { qrKey(it) }.distinct().joinToString(",")
	shouldUseQr = qrCodeKeys.isNotEmpty()
}

/**
 * Remove a code. Removing the last one turns QR off.
 *
 * @return True if the alarm used the code.
 */
fun NacAlarm.removeQrCode(value: String): Boolean
{
	val key = qrKey(value)

	if (key !in qrCodeKeyList)
	{
		return false
	}

	qrCodeKeys = (qrCodeKeyList - key).joinToString(",")
	shouldUseQr = shouldUseQr && qrCodeKeys.isNotEmpty()

	return true
}

/**
 * Check if a QR code has to be scanned to dismiss the alarm.
 */
fun NacAlarm.needsQr(context: Context): Boolean
{
	return shouldUseQr && qrCodeKeyList.isNotEmpty() && hasCamera(context)
}
