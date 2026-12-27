package com.sudox.nfcwakey.settings.preference

import android.content.Context
import android.util.AttributeSet
import androidx.preference.PreferenceViewHolder
import com.google.android.material.checkbox.MaterialCheckBox
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.shared.NacSharedPreferences
import com.sudox.nfcwakey.view.setupCheckBoxColor

/**
 * Preference with a checkbox button.
 *
 * @param context Context.
 * @param attrs Attribute set.
 */
class NacCheckboxPreference(
	context: Context,
	attrs: AttributeSet?
) : NacCompoundButtonPreference(context, attrs, R.layout.nac_preference_checkbox)
{

	/**
	 * Called when the view holder is bound.
	 */
	override fun onBindViewHolder(holder: PreferenceViewHolder)
	{
		// Super
		super.onBindViewHolder(holder)

		// Create the shared preferences
		val shared = NacSharedPreferences(context)

		// Setup the color
		(compoundButton as MaterialCheckBox).setupCheckBoxColor(shared)
	}

}