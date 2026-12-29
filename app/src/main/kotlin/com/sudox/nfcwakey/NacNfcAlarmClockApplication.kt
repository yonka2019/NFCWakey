package com.sudox.nfcwakey

import android.app.Application
import android.os.Build
import androidx.camera.camera2.Camera2Config
import androidx.camera.core.CameraXConfig
import com.sudox.nfcwakey.log.NacLog
import com.sudox.nfcwakey.shared.NacSharedPreferences
import dagger.hilt.android.HiltAndroidApp

/**
 * NFC Wakey Alarm application.
 */
@HiltAndroidApp
class NacNfcAlarmClockApplication
	: Application(),
	CameraXConfig.Provider
{

	/**
	 * CameraX finds this by itself in its manifest, but not before the first unlock after a
	 * restart, when an alarm can already ring.
	 */
	override fun getCameraXConfig(): CameraXConfig
	{
		return Camera2Config.defaultConfig()
	}

	/**
	 * Application is created.
	 */
	override fun onCreate()
	{
		// Super
		super.onCreate()

		// Move the shared preference to device protected storage
		NacSharedPreferences.moveToDeviceProtectedStorage(this)

		// Create shared preferences
		val sharedPreferences = NacSharedPreferences(this)

		// Initialize logger
		NacLog.init(this, sharedPreferences)
		NacLog.i("Starting app v${BuildConfig.VERSION_NAME} (Android API ${Build.VERSION.SDK_INT})")
	}

}