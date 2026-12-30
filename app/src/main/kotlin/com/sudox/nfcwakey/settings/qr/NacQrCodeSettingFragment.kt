package com.sudox.nfcwakey.settings.qr

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.options.nfc.NacDeleteNfcTagDialog
import com.sudox.nfcwakey.alarm.options.nfc.NacRenameNfcTagDialog
import com.sudox.nfcwakey.qr.NacQrCodeViewModel
import com.sudox.nfcwakey.qr.NacQrScanDialog
import com.sudox.nfcwakey.qr.NacQrShowDialog
import com.sudox.nfcwakey.qr.db.NacQrCode
import com.sudox.nfcwakey.qr.isAppQr
import com.sudox.nfcwakey.qr.newQrValue
import com.sudox.nfcwakey.qr.normalizeQrValue
import com.sudox.nfcwakey.shared.NacSharedPreferences
import com.sudox.nfcwakey.view.quickToast
import com.sudox.nfcwakey.view.setupThemeColor
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Manage QR codes fragment.
 */
@AndroidEntryPoint
class NacQrCodeSettingFragment
	: Fragment(R.layout.frg_manage_qr_codes)
{

	/**
	 * Saved codes view model.
	 */
	private val qrCodeViewModel: NacQrCodeViewModel by viewModels()

	/**
	 * Saved codes.
	 */
	private var codes: List<NacQrCode> = emptyList()

	/**
	 * View is created.
	 */
	override fun onViewCreated(root: View, savedInstanceState: Bundle?)
	{
		// Super
		super.onViewCreated(root, savedInstanceState)

		// The name dialog loses its listener when the screen is rotated, so close it
		if (savedInstanceState != null)
		{
			(childFragmentManager.findFragmentByTag(NacRenameNfcTagDialog.TAG) as? DialogFragment)?.dismiss()
		}

		val sharedPreferences = NacSharedPreferences(requireContext())
		val addButton: FloatingActionButton = root.findViewById(R.id.qr_code_add)
		val list: RecyclerView = root.findViewById(R.id.qr_code_list)
		val emptyView: View = root.findViewById(R.id.qr_code_empty)
		val codeAdapter = CodeAdapter(sharedPreferences.themeColor)

		list.adapter = codeAdapter
		list.layoutManager = LinearLayoutManager(requireContext())
		list.addItemDecoration(DividerItemDecoration(requireContext(), LinearLayoutManager.VERTICAL))

		addButton.setupThemeColor(sharedPreferences)
		addButton.setOnClickListener { showAddMenu(it) }

		qrCodeViewModel.allCodes.observe(viewLifecycleOwner) {
			codes = it
			codeAdapter.submitList(it)
			emptyView.isVisible = it.isEmpty()
		}
	}

	/**
	 * Choose how to add a code.
	 */
	private fun showAddMenu(anchor: View)
	{
		val menu = PopupMenu(requireContext(), anchor)

		menu.menu.add(R.string.action_qr_scan_new).setOnMenuItemClickListener {
			scan()
			true
		}
		menu.menu.add(R.string.action_qr_create).setOnMenuItemClickListener {
			askForName { name -> save(NacQrCode(name = name, value = newQrValue()), shouldShow = true) }
			true
		}
		menu.show()
	}

	/**
	 * Scan a new code.
	 */
	private fun scan()
	{
		val dialog = NacQrScanDialog()

		dialog.onQrScanListener = object : NacQrScanDialog.OnQrScanListener
		{
			override fun onQrScanned(value: String): String?
			{
				val normalized = normalizeQrValue(value)
				val savedCode = codes.find { it.value == normalized }

				// Keep scanning when the code is already saved
				if (savedCode != null)
				{
					return getString(R.string.message_nfc_tag_already_saved, savedCode.name)
				}

				askForName { name -> save(NacQrCode(name = name, value = normalized)) }
				return null
			}

			override fun onCameraBroken()
			{
				context?.let { quickToast(it, R.string.message_qr_camera_broken) }
			}
		}

		dialog.show(childFragmentManager, NacQrScanDialog.TAG)
	}

	/**
	 * Ask for the name of a new code.
	 */
	private fun askForName(onName: (String) -> Unit)
	{
		val dialog = NacRenameNfcTagDialog()

		dialog.titleId = R.string.title_name_qr
		dialog.messageId = R.string.message_name_qr
		dialog.usedNames = codes.map { it.name }
		dialog.onRenameNfcTagListener = NacRenameNfcTagDialog.OnRenameNfcTagListener { onName(it) }
		dialog.show(childFragmentManager, NacRenameNfcTagDialog.TAG)
	}

	/**
	 * Save a new code. The list updates by itself.
	 */
	private fun save(code: NacQrCode, shouldShow: Boolean = false)
	{
		viewLifecycleOwner.lifecycleScope.launch {
			qrCodeViewModel.insert(code)

			if (shouldShow && !childFragmentManager.isStateSaved)
			{
				NacQrShowDialog.show(childFragmentManager, code)
			}
		}
	}

	/**
	 * Ask to delete a code.
	 */
	private fun delete(code: NacQrCode)
	{
		val dialog = NacDeleteNfcTagDialog()

		dialog.titleId = R.string.title_delete_qr
		dialog.messageId = R.string.message_delete_qr
		dialog.onDeleteNfcTagListener = NacDeleteNfcTagDialog.OnDeleteNfcTagListener {
			qrCodeViewModel.delete(code)
		}
		dialog.show(childFragmentManager, NacDeleteNfcTagDialog.TAG)
	}

	/**
	 * Ask for the new name of a code.
	 */
	private fun rename(code: NacQrCode, usedNames: List<String>)
	{
		val dialog = NacRenameNfcTagDialog()

		dialog.titleId = R.string.title_rename_qr
		dialog.messageId = R.string.message_name_qr
		dialog.usedNames = usedNames
		dialog.onRenameNfcTagListener = NacRenameNfcTagDialog.OnRenameNfcTagListener { name ->
			qrCodeViewModel.rename(code, name)
		}
		dialog.show(childFragmentManager, NacRenameNfcTagDialog.TAG)
	}

	private class CodeHolder(root: View) : RecyclerView.ViewHolder(root)
	{
		val nameView: TextView = root.findViewById(R.id.qr_code_name)
		val valueView: TextView = root.findViewById(R.id.qr_code_value)
		val showButton: View = root.findViewById(R.id.qr_code_show)
		val deleteButton: View = root.findViewById(R.id.qr_code_delete)
		val renameButton: View = root.findViewById(R.id.qr_code_rename)
	}

	private inner class CodeAdapter(private val nameColor: Int)
		: ListAdapter<NacQrCode, CodeHolder>(DIFF_CALLBACK)
	{

		override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CodeHolder
		{
			return CodeHolder(LayoutInflater.from(parent.context)
				.inflate(R.layout.nac_qr_code, parent, false))
		}

		override fun onBindViewHolder(holder: CodeHolder, position: Int)
		{
			val code = getItem(position)

			holder.nameView.text = code.name
			holder.nameView.setTextColor(nameColor)
			holder.valueView.text = if (isAppQr(code.value)) getString(R.string.message_qr_made_here) else code.value

			// Only the app's own QR codes can be printed
			holder.showButton.isInvisible = !isAppQr(code.value)
			holder.showButton.setOnClickListener { NacQrShowDialog.show(childFragmentManager, code) }
			holder.deleteButton.setOnClickListener { delete(code) }
			holder.renameButton.setOnClickListener { rename(code, currentList.map { it.name }) }
		}

	}

	companion object
	{

		private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<NacQrCode>()
		{
			override fun areItemsTheSame(oldItem: NacQrCode, newItem: NacQrCode) = oldItem.id == newItem.id
			override fun areContentsTheSame(oldItem: NacQrCode, newItem: NacQrCode) = oldItem == newItem
		}

	}

}
