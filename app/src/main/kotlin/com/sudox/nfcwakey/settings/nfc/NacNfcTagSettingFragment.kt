package com.sudox.nfcwakey.settings.nfc

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.NacAlarmViewModel
import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.alarm.options.nfc.NacDeleteNfcTagDialog
import com.sudox.nfcwakey.nfc.NacNfc
import com.sudox.nfcwakey.nfc.NacNfcTagViewModel
import com.sudox.nfcwakey.alarm.options.nfc.NacRenameNfcTagDialog
import com.sudox.nfcwakey.log.NacLog
import com.sudox.nfcwakey.nfc.db.NacNfcTag
import com.sudox.nfcwakey.nfc.removeNfcTag
import com.sudox.nfcwakey.shared.NacSharedPreferences
import com.sudox.nfcwakey.system.scheduler.NacScheduler
import com.sudox.nfcwakey.view.quickToast
import com.sudox.nfcwakey.view.setupThemeColor
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Manage NFC tag fragment.
 */
@AndroidEntryPoint
class NacNfcTagSettingFragment
	: Fragment(R.layout.frg_manage_nfc_tags),
	NacAddNfcTagDialog.OnNewNfcTagListener
{

	/**
	 * NFC tag view model.
	 */
	private val nfcTagViewModel: NacNfcTagViewModel by viewModels()

	/**
	 * Alarm view model.
	 */
	private val alarmViewModel: NacAlarmViewModel by viewModels()

	/**
	 * RecyclerView containing the NFC tags.
	 */
	private lateinit var recyclerView: RecyclerView

	/**
	 * Alarm card adapter.
	 */
	private lateinit var nfcTagAdapter: NacNfcTagAdapter

	/**
	 * View is created.
	 */
	override fun onViewCreated(root: View, savedInstanceState: Bundle?)
	{
		// Super
		super.onViewCreated(root, savedInstanceState)

		NacLog.i("Showing manage NFC tag settings")

		// Context
		val context = requireContext()
		val sharedPreferences = NacSharedPreferences(context)

		// The name dialog loses its listener when the screen is rotated, so close it
		if (savedInstanceState != null)
		{
			(childFragmentManager.findFragmentByTag(NacRenameNfcTagDialog.TAG) as? DialogFragment)?.dismiss()
		}

		// Set views
		val emptyView: View = root.findViewById(R.id.nfc_tag_empty)
		val addButton: FloatingActionButton = root.findViewById(R.id.nfc_tag_add)
		recyclerView = root.findViewById(R.id.nfc_tag_list_view)
		nfcTagAdapter = NacNfcTagAdapter(sharedPreferences)
		val dividerItemDecoration = DividerItemDecoration(
			context,
			LinearLayoutManager.VERTICAL
		)

		// Setup ListView
		recyclerView.adapter = nfcTagAdapter
		recyclerView.layoutManager = LinearLayoutManager(context)
		recyclerView.addItemDecoration(dividerItemDecoration)
		recyclerView.setHasFixedSize(true)

		// Setup the add button
		addButton.setupThemeColor(sharedPreferences)
		addButton.setOnClickListener { addNfcTag() }

		// Setup NFC tag adapter
		nfcTagAdapter.onModifyRequestListener = object: NacNfcTagAdapter.OnModifyRequestListener
		{

			/**
			 * Request to delete an NFC tag.
			 */
			override fun onDelete(position: Int, nfcTag: NacNfcTag)
			{
				// Create the dialog
				val deleteNfcTagDialog = NacDeleteNfcTagDialog()

				// Set the listener for renaming an NFC tag
				deleteNfcTagDialog.onDeleteNfcTagListener = NacDeleteNfcTagDialog.OnDeleteNfcTagListener {

					NacLog.i("Deleting NFC tag and removing it from all alarms")

					// Delete the NFC tag from the database. The observe() on the
					// LiveData will take care of updating the adapter
					nfcTagViewModel.delete(nfcTag)

					// Otherwise new alarms would need a tag that does not exist anymore
					val defaultAlarm = NacAlarm.build(sharedPreferences)

					if (defaultAlarm.removeNfcTag(nfcTag))
					{
						sharedPreferences.nfcTagId = defaultAlarm.nfcTagId
					}

					// Prepare to update any alarms that were using this NFC tag
					lifecycleScope.launch {

						// Get all alarms
						val allAlarms = alarmViewModel.getAllAlarms()

						// Attempt to remove the NFC tag from any matching alarm
						allAlarms.forEach { a ->

							// NFC tag was removed
							if (a.removeNfcTag(nfcTag))
							{
								// Update the alarm in the view model and scheduler
								alarmViewModel.update(a)
								NacScheduler.update(context, a)
							}

						}

					}

				}

				// Show the dialog
				deleteNfcTagDialog.show(childFragmentManager, NacDeleteNfcTagDialog.TAG)
			}

			/**
			 * Request to rename an NFC tag.
			 */
			override fun onRename(position: Int, nfcTag: NacNfcTag)
			{
				// Create the dialog
				val renameNfcTagDialog = NacRenameNfcTagDialog()

				// Set the list of all NFC tags
				renameNfcTagDialog.allNfcTags = nfcTagAdapter.currentList

				// Set the listener for renaming an NFC tag
				renameNfcTagDialog.onRenameNfcTagListener = NacRenameNfcTagDialog.OnRenameNfcTagListener { name ->

					NacLog.i("Renaming NFC tag")

					// Set the name of the NFC tag
					nfcTag.name = name

					// Rename the NFC tag in the database. The observe() on the
					// LiveData will take care of updating the adapter
					nfcTagViewModel.update(nfcTag)

					// Update the NFC tag in the adapter
					nfcTagAdapter.notifyItemChanged(position)

				}

				// Show the dialog
				renameNfcTagDialog.show(childFragmentManager, NacRenameNfcTagDialog.TAG)
			}

		}

		// Setup all the NFC tags
		nfcTagViewModel.allNfcTags.observe(viewLifecycleOwner) {

			// Add the item
			nfcTagAdapter.submitList(it)
			emptyView.isVisible = it.isEmpty()

		}
	}

	/**
	 * Scan a new NFC tag.
	 */
	private fun addNfcTag()
	{
		// Already open
		if (childFragmentManager.findFragmentByTag(NacAddNfcTagDialog.TAG) != null)
		{
			return
		}

		// NFC is turned off
		if (!NacNfc.isEnabled(requireContext()))
		{
			quickToast(requireContext(), R.string.message_nfc_enable_on_device_request)
			return
		}

		NacAddNfcTagDialog().show(childFragmentManager, NacAddNfcTagDialog.TAG)
	}

	/**
	 * New NFC tag was scanned. Ask for its name and save it.
	 */
	override fun onNewNfcTag(nfcId: String)
	{
		val dialog = NacRenameNfcTagDialog()

		dialog.titleId = R.string.title_name_nfc_tag
		dialog.messageId = R.string.message_name_qr
		dialog.allNfcTags = nfcTagAdapter.currentList
		dialog.onRenameNfcTagListener = NacRenameNfcTagDialog.OnRenameNfcTagListener { name ->
			NacLog.i("Adding NFC tag")
			nfcTagViewModel.insert(NacNfcTag(name, nfcId))
		}
		dialog.show(childFragmentManager, NacRenameNfcTagDialog.TAG)
	}

}
