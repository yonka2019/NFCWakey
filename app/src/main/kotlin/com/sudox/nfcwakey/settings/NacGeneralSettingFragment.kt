package com.sudox.nfcwakey.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.InputType
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.util.UnstableApi
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.fragment.findNavController
import androidx.preference.EditTextPreference
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.alarm.options.NacAlarmOptionsDialog
import com.sudox.nfcwakey.alarm.options.dismissoptions.NacDismissOptionsDialog
import com.sudox.nfcwakey.alarm.options.name.NacNameDialog
import com.sudox.nfcwakey.alarm.options.sinric.NacSinricService
import com.sudox.nfcwakey.alarm.options.snoozeoptions.NacSnoozeOptionsDialog
import com.sudox.nfcwakey.card.NacCardPreference
import com.sudox.nfcwakey.log.NacLog
import com.sudox.nfcwakey.nfc.NacNfcTagViewModel
import com.sudox.nfcwakey.system.addMediaInfo
import com.sudox.nfcwakey.system.daysToValue
import com.sudox.nfcwakey.system.getDeviceProtectedStorageContext
import com.sudox.nfcwakey.system.getMediaArtist
import com.sudox.nfcwakey.system.getMediaPath
import com.sudox.nfcwakey.system.getMediaTitle
import com.sudox.nfcwakey.system.getMediaType
import com.sudox.nfcwakey.system.getRecursivelyPlayMedia
import com.sudox.nfcwakey.system.getShuffleMedia
import com.sudox.nfcwakey.system.media.buildLocalMediaPath
import com.sudox.nfcwakey.view.quickToast
import com.sudox.nfcwakey.view.toast
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * General settings fragment.
 */
@AndroidEntryPoint
class NacGeneralSettingFragment
	: NacBaseSettingFragment()
{

	/**
	 * Settings navigation controller.
	 */
	val navController by lazy {
		(requireActivity().supportFragmentManager.findFragmentById(R.id.settings_media_content) as NavHostFragment).navController
	}

	/**
	 * NFC tag view model.
	 */
	private val nfcTagViewModel: NacNfcTagViewModel by viewModels()

	/**
	 * Ask for the camera, to scan QR codes. When denied, the scanner asks again.
	 */
	private val requestCamera =
		registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

	/**
	 * Called when the preference is created.
	 */
	override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?)
	{
		NacLog.i("Creating general settings screen")

		// Get the device protected storage context, if available
		val deviceContext = getDeviceProtectedStorageContext(requireContext())

		// Set device protected storage as the storage location to use
		preferenceManager.setStorageDeviceProtected()

		// Inflate the XML file and add the hierarchy to the current preference
		addPreferencesFromResource(R.xml.general_preferences)

		// Set the default values on this preference that are in the "android:defaultValue"
		// attribute
		PreferenceManager.setDefaultValues(deviceContext, R.xml.general_preferences,  false)

		// Setup the preferences
		setupDefaultAlarmCard()
		setupSinric()
	}

	/**
	 * Called after the view is created.
	 */
	override fun onViewCreated(view: View, savedInstanceState: Bundle?)
	{
		// Super
		super.onViewCreated(view, savedInstanceState)

		closeDialogsAfterRotation(savedInstanceState)

		// Set the observer for the media picker
		findNavController().currentBackStackEntry
			?.savedStateHandle
			?.getLiveData<Bundle>("YOYOYO")
			?.observe(viewLifecycleOwner) { result ->

				NacLog.i("Saving shared preference media info")

				// Get the preference
				val context = requireContext()
				val key = getString(R.string.key_default_alarm_card)
				val pref = findPreference<NacCardPreference>(key)!!

				// Save the media info for this preference
				sharedPreferences!!.mediaPath = result.getMediaPath()
				sharedPreferences!!.mediaArtist = result.getMediaArtist()
				sharedPreferences!!.mediaTitle = result.getMediaTitle()
				sharedPreferences!!.mediaType	= result.getMediaType()
				sharedPreferences!!.localMediaPath = buildLocalMediaPath(
					context,
					sharedPreferences!!.mediaArtist,
					sharedPreferences!!.mediaTitle,
					sharedPreferences!!.mediaType)
				sharedPreferences!!.shouldShuffleMedia = result.getShuffleMedia()
				sharedPreferences!!.recursivelyPlayMedia = result.getRecursivelyPlayMedia()

				// Card is initialized
				if (pref.isCardInitialized())
				{
					// Update the card
					pref.card.alarm!!.mediaPath = sharedPreferences!!.mediaPath
					pref.card.alarm!!.mediaArtist = sharedPreferences!!.mediaArtist
					pref.card.alarm!!.mediaTitle = sharedPreferences!!.mediaTitle
					pref.card.alarm!!.mediaType = sharedPreferences!!.mediaType
					pref.card.setMediaButton()
				}
				// Card has not been initialized so setting any properties would fail
				else
				{
					// Update the card once the card is bound
					pref.onCardViewHolderBoundListener = NacCardPreference.OnCardViewHolderBoundListener {
						pref.card.alarm!!.mediaPath = sharedPreferences!!.mediaPath
						pref.card.alarm!!.mediaArtist = sharedPreferences!!.mediaArtist
						pref.card.alarm!!.mediaTitle = sharedPreferences!!.mediaTitle
						pref.card.alarm!!.mediaType = sharedPreferences!!.mediaType
						pref.card.setMediaButton()
					}
				}

			}
	}

	/**
	 * Fragment is paused.
	 */
	override fun onPause()
	{
		// Super
		super.onPause()

		// Close the alarm option dialogs on a rotation. This page would not get their result
		if (requireActivity().isChangingConfigurations)
		{
			var i = 0
			while (navController.popBackStack() && i < 3)
			{
				i++
			}
		}
	}

	/**
	 * Show or hide the Sinric Pro icon of the default alarm card, after a key is saved.
	 */
	private fun refreshDefaultCardSinricLater()
	{
		view?.post {
			val pref = findPreference<NacCardPreference>(getString(R.string.key_default_alarm_card))

			if (pref?.isCardInitialized() == true)
			{
				pref.card.refreshSinricButton()
			}
		}
	}

	/**
	 * Setup the Sinric Pro keys and the test.
	 */
	private fun setupSinric()
	{
		val notSet = getString(R.string.label_sinric_not_set)

		// App Key and Device ID: show the value
		listOf(R.string.key_sinric_app_key, R.string.key_sinric_device_id).forEach { keyId ->

			findPreference<EditTextPreference>(getString(keyId))?.apply {
				summaryProvider = Preference.SummaryProvider<EditTextPreference> { p ->
					p.text?.trim()?.ifEmpty { null } ?: notSet
				}
				setOnBindEditTextListener { it.isSingleLine = true }
				setOnPreferenceChangeListener { _, _ -> refreshDefaultCardSinricLater(); true }
			}

		}

		// App Secret: never show it, only whether it is set
		findPreference<EditTextPreference>(getString(R.string.key_sinric_app_secret))?.apply {
			summaryProvider = Preference.SummaryProvider<EditTextPreference> { p ->
				if (p.text.isNullOrBlank()) notSet else getString(R.string.label_sinric_set)
			}
			setOnBindEditTextListener {
				it.isSingleLine = true
				it.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
			}
			setOnPreferenceChangeListener { _, _ -> refreshDefaultCardSinricLater(); true }
		}

		// Test: on, then off, now. Runs in the service, so leaving the screen or
		// locking the phone does not stop it
		findPreference<Preference>(getString(R.string.key_sinric_test))?.setOnPreferenceClickListener {

			val context = requireContext().applicationContext

			NacSinricService.startTest(context)
			toast(context, R.string.message_sinric_testing)
			true
		}
	}

	/**
	 * Save the NFC tags of the default alarm.
	 */
	private fun saveDefaultNfc(pref: NacCardPreference, alarm: NacAlarm)
	{
		NacLog.i("Saving default alarm NFC options")

		sharedPreferences!!.nfcTagId = alarm.nfcTagId
		sharedPreferences!!.shouldUseNfcTagDismissOrder = alarm.shouldUseNfcTagDismissOrder
		sharedPreferences!!.nfcTagDismissOrder = alarm.nfcTagDismissOrder

		// Update the default alarm card
		pref.card.alarm?.nfcTagId = alarm.nfcTagId
		pref.card.alarm?.shouldUseNfcTagDismissOrder = alarm.shouldUseNfcTagDismissOrder
		pref.card.alarm?.nfcTagDismissOrder = alarm.nfcTagDismissOrder

		// A new tag could have been saved
		lifecycleScope.launch {
			pref.allNfcTags = nfcTagViewModel.getAllNfcTags()
		}
	}

	/**
	 * Save the QR codes of the default alarm.
	 */
	private fun saveDefaultQr(pref: NacCardPreference, alarm: NacAlarm)
	{
		NacLog.i("Saving default alarm QR options. shouldUseQr=${alarm.shouldUseQr}")

		sharedPreferences!!.shouldUseQr = alarm.shouldUseQr
		sharedPreferences!!.qrCodeKeys = alarm.qrCodeKeys

		// Refresh the button of the default alarm card
		pref.card.alarm?.shouldUseQr = alarm.shouldUseQr
		pref.card.alarm?.qrCodeKeys = alarm.qrCodeKeys
		pref.card.refreshQrButton()

		// Ask for the camera now, not when an alarm already rings
		if (alarm.shouldUseQr && (ContextCompat.checkSelfPermission(requireContext(),
				Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED))
		{
			requestCamera.launch(Manifest.permission.CAMERA)
		}
	}

	/**
	 * Setup the default alarm card.
	 *
	 * Note: Only actions that open up a dialog are here, otherwise, the simple stuff is
	 *       handled in NacCardPreference
	 */
	@OptIn(UnstableApi::class)
	private fun setupDefaultAlarmCard()
	{
		// Get the preference
		val key = getString(R.string.key_default_alarm_card)
		val pref = findPreference<NacCardPreference>(key)!!

		// Set the list of NFC tags
		lifecycleScope.launch {
			pref.allNfcTags = nfcTagViewModel.getAllNfcTags()
		}

		// Media
		pref.onCardMediaClickedListener = NacCardPreference.OnCardMediaClickedListener { alarm ->

			// Create a bundle with the media info
			val mediaBundle = Bundle()
				.addMediaInfo(
					alarm.mediaPath,
					alarm.mediaArtist,
					alarm.mediaTitle,
					alarm.mediaType,
					alarm.shouldShuffleMedia,
					alarm.shouldRecursivelyPlayMedia)

			// Navigate to the media picker
			findNavController().navigate(R.id.action_nacGeneralSettingFragment_to_nacAlarmMainMediaPickerFragment2, mediaBundle)

		}

		// Name
		pref.onCardNameClickedListener = NacCardPreference.OnCardNameClickedListener { alarm ->

			NacLog.i("Showing shared preference name dialog")

			// Show the name dialog
			NacNameDialog.create(
				alarm.name,
				onNameEnteredListener = {

					NacLog.i("Saving default alarm name")

					// Save the name
					sharedPreferences!!.name = it

					// Refresh the views
					pref.card.alarm?.name = it
					pref.card.refreshNameViews()

				})
				.show(childFragmentManager, NacNameDialog.TAG)

		}

		// Dismiss options
		pref.onCardDismissOptionsClickedListener = NacCardPreference.OnCardDismissOptionsClickedListener { alarm ->

			NacLog.i("Showing shared preference dismiss options dialog")

			// Show the dismiss options dialog
			NacDismissOptionsDialog.create(
				alarm,
				onSaveAlarmListener = { a ->

					NacLog.i("Saving default alarm dismiss options")

					// Save the changes
					sharedPreferences!!.shouldAutoDismiss = a.shouldAutoDismiss
					sharedPreferences!!.autoDismissTime = a.autoDismissTime
					sharedPreferences!!.canDismissEarly = a.canDismissEarly
					sharedPreferences!!.shouldShowDismissEarlyNotification = a.shouldShowDismissEarlyNotification
					sharedPreferences!!.dismissEarlyTime = a.dismissEarlyTime
					sharedPreferences!!.shouldDeleteAfterDismissed = a.shouldDeleteAfterDismissed
					sharedPreferences!!.shouldVolumeDismiss = a.shouldVolumeDismiss

				})
				.show(childFragmentManager, NacDismissOptionsDialog.TAG)

		}

		// Snooze options
		pref.onCardSnoozeOptionsClickedListener = NacCardPreference.OnCardSnoozeOptionsClickedListener { alarm ->

			NacLog.i("Showing shared preference snooze options dialog")

			// Show the snooze options dialog
			NacSnoozeOptionsDialog.create(
				alarm,
				onSaveAlarmListener = { a ->

					NacLog.i("Saving default alarm snooze options")

					// Save the changes
					sharedPreferences!!.shouldAutoSnooze = a.shouldAutoSnooze
					sharedPreferences!!.autoSnoozeTime = a.autoSnoozeTime
					sharedPreferences!!.maxSnooze = a.maxSnooze
					sharedPreferences!!.snoozeDuration = a.snoozeDuration
					sharedPreferences!!.snoozeDecrease = a.snoozeDecrease
					sharedPreferences!!.shouldEasySnooze = a.shouldEasySnooze
					sharedPreferences!!.shouldVolumeSnooze = a.shouldVolumeSnooze

				})
				.show(childFragmentManager, NacSnoozeOptionsDialog.TAG)

		}

		// QR on or off
		pref.onCardUseQrChangedListener = NacCardPreference.OnCardUseQrChangedListener { alarm ->
			saveDefaultQr(pref, alarm)
			quickToast(requireContext(), if (alarm.shouldUseQr) R.string.message_qr_required else R.string.message_qr_optional)
		}

		// NFC tags
		pref.onCardNfcTagsClickedListener = NacCardPreference.OnCardNfcTagsClickedListener { alarm ->
			NacAlarmOptionsDialog.quickNavigate(navController, R.id.nacScanNfcTagDialog2, alarm)
				?.observe(this) { a -> saveDefaultNfc(pref, a) }
		}

		// QR codes
		pref.onCardQrCodesClickedListener = NacCardPreference.OnCardQrCodesClickedListener { alarm ->
			NacAlarmOptionsDialog.quickNavigate(navController, R.id.nacQrDialog2, alarm)
				?.observe(this) { a -> saveDefaultQr(pref, a) }
		}

		// TODO: Repeat, vibrate, and flashlight long click listener

		// Alarm options
		pref.onCardAlarmOptionsClickedListener = NacCardPreference.OnCardAlarmOptionsClickedListener { alarm ->

			NacLog.i("Showing shared preference alarm options dialog")

			// Show the alarm options dialog
			NacAlarmOptionsDialog.navigate(navController, alarm)
				?.observe(this) { a ->

					// Check which destination this alarm update came from
					when (navController.currentDestination?.id)
					{

						// Repeat
						R.id.nacRepeatOptionsDialog -> {
							NacLog.i("Saving default alarm repeat options")
							sharedPreferences!!.shouldRepeat = true
							sharedPreferences!!.repeatFrequency = a.repeatFrequency
							sharedPreferences!!.repeatFrequencyUnits = a.repeatFrequencyUnits
							sharedPreferences!!.repeatFrequencyDaysToRunBeforeStarting = a.repeatFrequencyDaysToRunBeforeStarting.daysToValue()
							sharedPreferences!!.repeatFrequencyExcludeStartDateTime = a.excludeStartDateTime
							sharedPreferences!!.repeatFrequencyExcludeEndDateTime = a.excludeEndDateTime

							// Weekly frequency unit
							if (a.repeatFrequencyUnits == 4)
							{
								// Days are empty
								if (a.days.isEmpty())
								{
									sharedPreferences!!.days = a.days.daysToValue()
								}
							}
							// Every other frequency unit
							else
							{
								sharedPreferences!!.days = a.days.daysToValue()
							}
						}

						// Vibrate
						R.id.nacVibrateOptionsDialog -> {
							NacLog.i("Saving default alarm vibrate options")
							sharedPreferences!!.vibrateDuration = a.vibrateDuration
							sharedPreferences!!.vibrateWaitTime = a.vibrateWaitTime
							sharedPreferences!!.shouldVibratePattern = a.shouldVibratePattern
							sharedPreferences!!.vibrateRepeatPattern = a.vibrateRepeatPattern
							sharedPreferences!!.vibrateWaitTimeAfterPattern = a.vibrateWaitTimeAfterPattern
						}

						// NFC
						R.id.nacScanNfcTagDialog -> saveDefaultNfc(pref, a)

						// QR
						R.id.nacQrDialog -> saveDefaultQr(pref, a)

						// Flashlight
						R.id.nacFlashlightOptionsDialog -> {
							NacLog.i("Saving default alarm flashlight options")
							sharedPreferences!!.flashlightStrengthLevel = a.flashlightStrengthLevel
							sharedPreferences!!.shouldBlinkFlashlight = a.shouldBlinkFlashlight
							sharedPreferences!!.flashlightOnDuration = a.flashlightOnDuration
							sharedPreferences!!.flashlightOffDuration = a.flashlightOffDuration
						}

						// Audio source
						R.id.nacAudioSourceDialog -> {
							NacLog.i("Saving default alarm audio source options")
							sharedPreferences!!.audioSource = a.audioSource
							sharedPreferences!!.shouldPlayAudioThroughSpeakersAndBluetooth = a.shouldPlayAudioThroughSpeakersAndBluetooth
						}

						// Text-to-speech
						R.id.nacTextToSpeechDialog -> {
							NacLog.i("Saving default alarm TTS options")
							sharedPreferences!!.shouldSayCurrentTime = a.shouldSayCurrentTime
							sharedPreferences!!.shouldSayAlarmName = a.shouldSayName
							sharedPreferences!!.ttsFrequency = a.ttsFrequency
							sharedPreferences!!.ttsSpeechRate = a.ttsSpeechRate
							sharedPreferences!!.ttsVoice = a.ttsVoice

							// The note about no sound depends on it
							pref.card.alarm?.shouldSayCurrentTime = a.shouldSayCurrentTime
							pref.card.alarm?.shouldSayName = a.shouldSayName
							pref.card.setMediaButton()
						}

						// Upcoming reminder
						R.id.nacUpcomingReminderDialog -> {
							NacLog.i("Saving default alarm reminder options")
							sharedPreferences!!.shouldShowReminder = a.shouldShowReminder
							sharedPreferences!!.timeToShowReminder = a.timeToShowReminder
							sharedPreferences!!.reminderFrequency = a.reminderFrequency
							sharedPreferences!!.shouldUseTtsForReminder = a.shouldUseTts && a.shouldUseTtsForReminder
						}

						// Sinric Pro
						R.id.nacSinricDialog -> {
							NacLog.i("Saving default alarm Sinric Pro options")
							sharedPreferences!!.shouldUseSinric = a.shouldUseSinric
							sharedPreferences!!.timeToRunSinric = a.timeToRunSinric

							// Refresh the Sinric Pro icon of the default alarm card
							pref.card.alarm?.shouldUseSinric = a.shouldUseSinric
							pref.card.refreshSinricButton()
						}

						// Volume
						R.id.nacVolumeOptionsDialog -> {
							NacLog.i("Saving default alarm volume options")
							sharedPreferences!!.shouldGraduallyIncreaseVolume = a.shouldGraduallyIncreaseVolume
							sharedPreferences!!.graduallyIncreaseVolumeWaitTime = a.graduallyIncreaseVolumeWaitTime
							sharedPreferences!!.shouldRestrictVolume = a.shouldRestrictVolume
						}

						// Unknown
						else -> {}

					}

				}

		}
	}

}
