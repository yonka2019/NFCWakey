package com.sudox.nfcwakey.settings

import android.content.Context
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import androidx.preference.PreferenceFragmentCompat
import com.sudox.nfcwakey.shared.NacSharedPreferences

/**
 * Base settings fragment.
 */
abstract class NacBaseSettingFragment
	: PreferenceFragmentCompat()
{

	/**
	 * Shared preference store.
	 */
	protected var sharedPreferences: NacSharedPreferences? = null

	/**
	 * Close the open dialogs after a rotation. They lose their listeners, so OK would save
	 * nothing.
	 */
	protected fun closeDialogsAfterRotation(savedInstanceState: Bundle?)
	{
		if (savedInstanceState != null)
		{
			childFragmentManager.fragments.filterIsInstance<DialogFragment>().forEach { it.dismiss() }
		}
	}

	/**
	 * Fragment is attached.
	 */
	override fun onAttach(context: Context)
	{
		// Super
		super.onAttach(context)

		// Set the shared preferences
		sharedPreferences = NacSharedPreferences(context)
	}

}