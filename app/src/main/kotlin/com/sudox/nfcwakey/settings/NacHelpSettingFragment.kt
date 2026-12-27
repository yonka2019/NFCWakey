package com.sudox.nfcwakey.settings

import android.annotation.SuppressLint
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import androidx.navigation.fragment.findNavController
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import com.sudox.nfcwakey.BuildConfig
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.log.NacLog
import com.sudox.nfcwakey.system.getDeviceProtectedStorageContext
import com.sudox.nfcwakey.system.sendEmail
import com.sudox.nfcwakey.view.quickToast

/**
 * Help settings.
 */
class NacHelpSettingFragment
	: NacBaseSettingFragment()
{

	/**
	 * Listener for when the shared preference changes (for debug mode/write to log).
	 */
	private lateinit var onSharedPreferenceChangeListener: SharedPreferences.OnSharedPreferenceChangeListener

	/**
	 * Address that Help emails and logs go to.
	 */
	private val address = "sudox.dev6@gmail.com"

	/**
	 * Called when creating the preferences.
	 */
	override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?)
	{
		NacLog.i("Creating help settings screen")

		// Get the device protected storage context, if available
		val deviceContext = getDeviceProtectedStorageContext(requireContext())

		// Set device protected storage as the storage location to use
		preferenceManager.setStorageDeviceProtected()

		// Inflate the XML file and add the hierarchy to the current preference
		addPreferencesFromResource(R.xml.help_preferences)

		// Set the default values on this preference that are in the "android:defaultValue"
		// attribute
		PreferenceManager.setDefaultValues(deviceContext, R.xml.help_preferences,  false)

		// Setup the preferences
		setupDebugMode()
		setupLogs()
		setupShareLogs()
		setupSendEmail()
	}

	/**
	 * Fragment started.
	 */
	override fun onStart()
	{
		// Super
		super.onStart()

		// Register change listener
		sharedPreferences!!.instance.registerOnSharedPreferenceChangeListener(onSharedPreferenceChangeListener)
	}

	/**
	 * Fragment stopped.
	 */
	override fun onStop()
	{
		// Super
		super.onStop()

		// Unregister change listener
		sharedPreferences!!.instance.unregisterOnSharedPreferenceChangeListener(onSharedPreferenceChangeListener)
	}

	/**
	 * Setup debug mode to write to logs.
	 */
	private fun setupDebugMode()
	{
		// Get the preference key
		val writeToLogkey = getString(R.string.key_app_should_write_to_log)

		// Define the shared preference change listener. It needs to be registered to work though
		onSharedPreferenceChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->

			// Wrong key, so do not care about this change
			if (key != writeToLogkey)
			{
				return@OnSharedPreferenceChangeListener
			}

			// Get the context
			val context = requireContext()

			// Close the logger
			NacLog.close()

			// Re-initialize the logger
			if (sharedPreferences!!.shouldWriteToLog)
			{
				//NacLog.i("Debug mode changed to: ${sharedPreferences!!.shouldWriteToLog}")
				NacLog.init(context, sharedPreferences!!)
				NacLog.i("Re-initializing log in app v${BuildConfig.VERSION_NAME} (Android API ${Build.VERSION.SDK_INT})")
			}
			// Delete all logs
			else
			{
				NacLog.getDirectory(context)
					.listFiles()?.forEach {
						it.delete()
					}
			}

		}
	}

	/**
	 * Setup the logs screen.
	 */
	private fun setupLogs()
	{
		val key = getString(R.string.key_settings_help_logs)
		val pref = findPreference<Preference>(key)

		pref!!.onPreferenceClickListener = Preference.OnPreferenceClickListener { _ ->
			findNavController().navigate(R.id.action_nacHelpSettingFragment_to_nacLogsFragment)
			true
		}
	}

	/**
	 * Setup send email.
	 */
	@SuppressLint("UseKtx")
	private fun setupSendEmail()
	{
		// Get the preference
		val key = getString(R.string.key_settings_help_email_suggestion)
		val pref = findPreference<Preference>(key)

		// Set the click listener
		pref!!.onPreferenceClickListener = Preference.OnPreferenceClickListener { _ ->

			NacLog.i("Preparing to send email")

			// Prepare for the email
			val context = requireContext()

			// Send email
			context.sendEmail(
				Intent.ACTION_SEND,
				type = "message/rfc822",
				subject = "NFC Wakey Alarm (Email chat)",
				to = address,
				onError = {
					quickToast(context, R.string.error_message_unable_to_email)
				}
			)

			// Return
			true
		}
	}

	/**
	 * Setup share logs.
	 */
	private fun setupShareLogs()
	{
		// Get the preference
		val key = getString(R.string.key_settings_help_email_logs)
		val pref = findPreference<Preference>(key)

		// Set the click listener
		pref!!.onPreferenceClickListener = Preference.OnPreferenceClickListener { _ ->

			// Close log so no lock files are present and all messages are flushed
			NacLog.i("Preparing to share logs")
			NacLog.close()

			// Prepare for the email
			val context = requireContext()
			val logFiles = NacLog.getDirectory(context).listFiles()

			// Send the email
			context.sendEmail(
				Intent.ACTION_SEND_MULTIPLE,
				type = "message/rfc822",
				subject = "NFC Wakey Alarm (Debug Logs)",
				to = address,
				attachmentList = logFiles,
				onError = {
					quickToast(context, R.string.error_message_unable_to_email)
				}
			)

			// Re-initialize log
			NacLog.init(context, sharedPreferences!!)

			// Return
			true
		}
	}

}
