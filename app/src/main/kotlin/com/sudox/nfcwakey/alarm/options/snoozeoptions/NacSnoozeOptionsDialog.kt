package com.sudox.nfcwakey.alarm.options.snoozeoptions

import android.view.View
import android.widget.AdapterView
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.isVisible
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputLayout
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.alarm.db.calcSnoozeLengths
import com.sudox.nfcwakey.alarm.options.NacGenericAlarmOptionsDialog
import com.sudox.nfcwakey.system.toBundle
import com.sudox.nfcwakey.view.calcAlpha
import com.sudox.nfcwakey.view.quickToast
import com.sudox.nfcwakey.view.setTextFromIndex
import com.sudox.nfcwakey.view.setupInputLayoutColor
import com.sudox.nfcwakey.view.setupSwitchColor

/**
 * Snooze options.
 */
class NacSnoozeOptionsDialog
	: NacGenericAlarmOptionsDialog()
{

	/**
	 * Layout resource ID.
	 */
	override val layoutId = R.layout.dlg_snooze_options

	/**
	 * Auto snooze switch.
	 */
	private lateinit var autoSnoozeSwitch: SwitchCompat

	/**
	 * Auto snooze minutes input layout.
	 */
	private lateinit var autoSnoozeMinutesInputLayout: TextInputLayout

	/**
	 * Auto snooze seconds input layout.
	 */
	private lateinit var autoSnoozeSecondsInputLayout: TextInputLayout

	/**
	 * Easy snooze switch.
	 */
	private lateinit var easySnoozeSwitch: SwitchCompat

	/**
	 * Volume snooze switch.
	 */
	private lateinit var volumeSnoozeSwitch: SwitchCompat

	/**
	 * Bars that show how long each snooze is, and their description.
	 */
	private lateinit var barsView: NacSnoozeBarsView
	private lateinit var barsDescription: View

	/**
	 * Selected auto snooze time.
	 */
	private var selectedAutoSnoozeTime: Int = 0

	/**
	 * Selected max snooze.
	 */
	private var selectedMaxSnooze: Int = 0

	/**
	 * Selected snooze duration time.
	 */
	private var selectedSnoozeDurationTime: Int = 0

	/**
	 * Selected decrease of each snooze. [Units: sec]
	 */
	private var selectedSnoozeDecrease: Int = 0

	/**
	 * Called when the Ok button is clicked.
	 */
	override fun onOkClicked(alarm: NacAlarm)
	{
		// Update the alarm
		alarm.shouldAutoSnooze = autoSnoozeSwitch.isChecked
		alarm.autoSnoozeTime = selectedAutoSnoozeTime
		alarm.maxSnooze = selectedMaxSnooze
		alarm.snoozeDuration = selectedSnoozeDurationTime
		alarm.snoozeDecrease = selectedSnoozeDecrease
		alarm.shouldEasySnooze = easySnoozeSwitch.isChecked
		alarm.shouldVolumeSnooze = volumeSnoozeSwitch.isChecked
	}

	/**
	 * Called when the alarm should be saved.
	 */
	override fun onSaveAlarm(alarm: NacAlarm)
	{
		onSaveAlarmListener?.onSaveAlarm(alarm)
	}

	/**
	 * Setup the usability of the auto snooze views.
	 */
	private fun setAutoSnoozeUsability()
	{
		// Get the state and calculate the alpha
		val state = autoSnoozeSwitch.isChecked
		val alpha = calcAlpha(state)

		// Setup the usablity of the dropdowns
		autoSnoozeMinutesInputLayout.alpha = alpha
		autoSnoozeSecondsInputLayout.alpha = alpha
		autoSnoozeMinutesInputLayout.isEnabled = state
		autoSnoozeSecondsInputLayout.isEnabled = state
	}

	/**
	 * Setup all alarm options.
	 */
	override fun setupAlarmOptions(alarm: NacAlarm)
	{
		// Set the default selected values
		val defaultAutoSnoozeTime = alarm.autoSnoozeTime.takeIf { it > 0 } ?: 300
		val defaultSnoozeDuration = alarm.snoozeDuration.takeIf { it > 0 } ?: 300
		selectedAutoSnoozeTime = defaultAutoSnoozeTime
		selectedMaxSnooze = alarm.maxSnooze
		selectedSnoozeDurationTime = defaultSnoozeDuration
		selectedSnoozeDecrease = alarm.snoozeDecrease

		// Setup the views
		setupAutoSnooze(alarm.shouldAutoSnooze, defaultAutoSnoozeTime)
		setAutoSnoozeUsability()
		setupMaxSnooze(alarm.maxSnooze)
		setupSnoozeDuration(defaultSnoozeDuration)
		setupSnoozeDecrease(alarm.snoozeDecrease)
		setupBars()
		setupEasySnooze(alarm.shouldEasySnooze)
		setupVolumeSnooze(alarm.shouldVolumeSnooze, alarm.shouldVolumeDismiss)
	}

	/**
	 * Setup the auto snooze views.
	 */
	private fun setupAutoSnooze(defaultState: Boolean, defaultTime: Int)
	{
		// Get the views
		val container: View = dialog!!.findViewById(R.id.auto_snooze_container)
		val minutesAutoCompleteTextView: MaterialAutoCompleteTextView = dialog!!.findViewById(R.id.auto_snooze_minutes_dropdown_menu)
		val secondsAutoCompleteTextView: MaterialAutoCompleteTextView = dialog!!.findViewById(R.id.auto_snooze_seconds_dropdown_menu)
		autoSnoozeSwitch = dialog!!.findViewById(R.id.auto_snooze_switch)
		autoSnoozeMinutesInputLayout = dialog!!.findViewById(R.id.auto_snooze_minutes_input_layout)
		autoSnoozeSecondsInputLayout = dialog!!.findViewById(R.id.auto_snooze_seconds_input_layout)

		// Setup the switch
		autoSnoozeSwitch.isChecked = defaultState
		autoSnoozeSwitch.setupSwitchColor(sharedPreferences)

		// Setup the minutes and seconds. 0-30 minutes
		setupMinutesAndSecondsOption(
			autoSnoozeMinutesInputLayout,
			autoSnoozeSecondsInputLayout,
			minutesAutoCompleteTextView,
			secondsAutoCompleteTextView,
			numMinutes = 31,
			shouldUseShortUnits = true,
			startIndices = NacAlarm.calcAutoSnoozeIndex(defaultTime),
			onTimeChanged = { minIndex, secIndex ->

				// Update the selected time
				val newMin = NacAlarm.calcAutoSnoozeFromMinutesIndex(minIndex)
				val newSec = NacAlarm.calcAutoSnoozeFromSecondsIndex(secIndex)
				selectedAutoSnoozeTime = newMin + newSec

			})

		// Set the layout click listener to handle changing the switch state
		container.setOnClickListener {

			// Toggle the switch and set the usability of the views the switch controls
			autoSnoozeSwitch.toggle()
			setAutoSnoozeUsability()

		}
	}

	/**
	 * Setup the bars.
	 */
	private fun setupBars()
	{
		barsView = dialog!!.findViewById(R.id.snooze_bars)
		barsDescription = dialog!!.findViewById(R.id.snooze_bars_description)

		barsView.setThemeColor(sharedPreferences.themeColor)
		updateBars()
	}

	/**
	 * Setup the max snooze views.
	 */
	private fun setupMaxSnooze(default: Int)
	{
		// Get the views
		val inputLayout: TextInputLayout = dialog!!.findViewById(R.id.max_snooze_input_layout)
		val autoCompleteTextView: MaterialAutoCompleteTextView = dialog!!.findViewById(R.id.max_snooze_dropdown_menu)

		// Setup the input layouts
		inputLayout.setupInputLayoutColor(requireContext(), sharedPreferences)

		// Build the items for the dropdown menu
		// None, 1-10, Unlimited
		val allItems: Array<String> = mutableListOf<String>()
			.apply {
				add(resources.getString(R.string.none))
				repeat(10) { i ->
					add("${i+1}")
				}
				add(resources.getString(R.string.word_unlimited))
			}.toTypedArray()

		// Set the default selected items in the text views
		val index = NacAlarm.calcMaxSnoozeIndex(default)
		autoCompleteTextView.setSimpleItems(allItems)
		autoCompleteTextView.setTextFromIndex(index)

		// Set the textview listeners
		autoCompleteTextView.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
			selectedMaxSnooze = NacAlarm.calcMaxSnooze(position)
			updateBars()
		}
	}

	/**
	 * Setup the views of how much shorter each snooze gets.
	 */
	private fun setupSnoozeDecrease(default: Int)
	{
		// Get the views
		val minutesInputLayout: TextInputLayout = dialog!!.findViewById(R.id.snooze_decrease_minutes_input_layout)
		val minutesAutoCompleteTextView: MaterialAutoCompleteTextView = dialog!!.findViewById(R.id.snooze_decrease_minutes_dropdown_menu)
		val secondsInputLayout: TextInputLayout = dialog!!.findViewById(R.id.snooze_decrease_seconds_input_layout)
		val secondsAutoCompleteTextView: MaterialAutoCompleteTextView = dialog!!.findViewById(R.id.snooze_decrease_seconds_dropdown_menu)

		// Setup the minutes and seconds. 0-30 minutes. Both 0 is off
		setupMinutesAndSecondsOption(
			minutesInputLayout,
			secondsInputLayout,
			minutesAutoCompleteTextView,
			secondsAutoCompleteTextView,
			numMinutes = MAX_DECREASE_MINUTES + 1,
			shouldUseShortUnits = true,
			canBeZero = true,
			startIndices = Pair((default / 60).coerceIn(0, MAX_DECREASE_MINUTES), default % 60),
			onTimeChanged = { minIndex, secIndex ->
				selectedSnoozeDecrease = minIndex * 60 + secIndex
				updateBars()
			})
	}

	/**
	 * Setup the snooze duration views.
	 */
	private fun setupSnoozeDuration(default: Int)
	{
		// Get the views
		val minutesInputLayout: TextInputLayout = dialog!!.findViewById(R.id.snooze_duration_minutes_input_layout)
		val minutesAutoCompleteTextView: MaterialAutoCompleteTextView = dialog!!.findViewById(R.id.snooze_duration_minutes_dropdown_menu)
		val secondsInputLayout: TextInputLayout = dialog!!.findViewById(R.id.snooze_duration_seconds_input_layout)
		val secondsAutoCompleteTextView: MaterialAutoCompleteTextView = dialog!!.findViewById(R.id.snooze_duration_seconds_dropdown_menu)

		// Setup the minutes and seconds. 0-90 minutes
		setupMinutesAndSecondsOption(
			minutesInputLayout,
			secondsInputLayout,
			minutesAutoCompleteTextView,
			secondsAutoCompleteTextView,
			numMinutes = 91,
			shouldUseShortUnits = true,
			startIndices = NacAlarm.calcSnoozeDurationIndex(default),
			onTimeChanged = { minIndex, secIndex ->

				// Update the selected time
				val newMin = NacAlarm.calcSnoozeDurationFromMinutesIndex(minIndex)
				val newSec = NacAlarm.calcSnoozeDurationFromSecondsIndex(secIndex)
				selectedSnoozeDurationTime = newMin + newSec
				updateBars()

			})
	}

	/**
	 * Setup easy snooze.
	 */
	private fun setupEasySnooze(default: Boolean)
	{
		// Get the views
		val container: View = dialog!!.findViewById(R.id.easy_snooze_container)
		easySnoozeSwitch = dialog!!.findViewById(R.id.easy_snooze_switch)

		// Setup the checkbox
		easySnoozeSwitch.isChecked = default
		easySnoozeSwitch.setupSwitchColor(sharedPreferences)

		// Easy snooze listener
		container.setOnClickListener {
			easySnoozeSwitch.isChecked = !easySnoozeSwitch.isChecked
		}
	}

	/**
	 * Setup volume snooze.
	 */
	private fun setupVolumeSnooze(defaultSnooze: Boolean, defaultDismiss: Boolean)
	{
		// Get the views
		val container: View = dialog!!.findViewById(R.id.volume_snooze_container)
		volumeSnoozeSwitch = dialog!!.findViewById(R.id.volume_snooze_switch)

		// Setup the checkbox
		volumeSnoozeSwitch.isChecked = defaultSnooze
		volumeSnoozeSwitch.setupSwitchColor(sharedPreferences)

		// Volume snooze listener
		container.setOnClickListener {
			volumeSnoozeSwitch.toggle()
		}

		// Show toast if volume dismiss and snooze are both enabled
		volumeSnoozeSwitch.setOnCheckedChangeListener { _, state ->
			if (state && defaultDismiss)
			{
				quickToast(requireContext(), R.string.message_volume_dismiss_priority)
			}
		}
	}

	/**
	 * Show how long each snooze is with the selected options.
	 */
	private fun updateBars()
	{
		val lengths = calcSnoozeLengths(selectedSnoozeDurationTime, selectedSnoozeDecrease, selectedMaxSnooze)

		barsView.isVisible = lengths.isNotEmpty()
		barsDescription.isVisible = lengths.isNotEmpty()
		barsView.setLengths(lengths)
	}

	companion object
	{

		/**
		 * Most minutes that each snooze can get shorter by.
		 */
		private const val MAX_DECREASE_MINUTES = 30

		/**
		 * Dialog name.
		 */
		const val TAG = "NacSnoozeOptionsDialog"

		/**
		 * Create a dialog that can be shown easily.
		 */
		fun create(
			alarm: NacAlarm,
			onSaveAlarmListener: (NacAlarm) -> Unit = {}
		): NacSnoozeOptionsDialog
		{
			// Create the dialog
			val dialog = NacSnoozeOptionsDialog()

			// Add the alarm to the dialog
			dialog.arguments = alarm.toBundle()

			// Set the listener to save the alarm
			dialog.onSaveAlarmListener = OnSaveAlarmListener { a ->
				onSaveAlarmListener(a)
			}

			return dialog
		}

	}

}