package com.sudox.nfcwakey.alarm.options.alarmscreen

import android.content.Context
import android.content.res.TypedArray
import android.util.AttributeSet
import androidx.fragment.app.FragmentManager
import androidx.preference.Preference
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.activealarm.NacAlarmScreen

/**
 * Preference for the look of the alarm screen.
 */
class NacAlarmScreenPreference @JvmOverloads constructor(
	context: Context,
	attrs: AttributeSet? = null,
	style: Int = 0
) : Preference(context, attrs, style)
{

	/**
	 * Index of the screen.
	 */
	private var screenIndex = 0

	/**
	 * Constructor.
	 */
	init
	{
		layoutResource = R.layout.nac_preference
	}

	/**
	 * Get the name of the screen.
	 */
	override fun getSummary(): CharSequence = context.getString(NacAlarmScreen.from(screenIndex).titleId)

	/**
	 * Get the default value.
	 */
	override fun onGetDefaultValue(a: TypedArray, index: Int): Any = a.getInteger(index, 0)

	/**
	 * Set the initial preference value.
	 */
	public override fun onSetInitialValue(defaultValue: Any?)
	{
		screenIndex = getPersistedInt((defaultValue as? Int) ?: screenIndex)
	}

	/**
	 * Show the dialog.
	 */
	fun showDialog(manager: FragmentManager)
	{
		val dialog = NacAlarmScreenDialog()

		dialog.defaultSelectedIndex = screenIndex
		dialog.onAlarmScreenSelected = { which ->
			screenIndex = which
			persistInt(which)
			notifyChanged()
		}
		dialog.show(manager, NacAlarmScreenDialog.TAG)
	}

}
