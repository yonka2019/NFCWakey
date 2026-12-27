package com.sudox.nfcwakey.statistics

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.NacAlarmViewModel
import com.sudox.nfcwakey.log.NacLog
import com.sudox.nfcwakey.shared.NacSharedPreferences
import com.sudox.nfcwakey.statistics.db.NacAlarmStatistic
import com.sudox.nfcwakey.statistics.ui.StatisticsScreen
import com.sudox.nfcwakey.system.NacCalendar
import com.sudox.nfcwakey.system.file.zipFiles
import com.sudox.nfcwakey.system.sendEmail
import com.sudox.nfcwakey.view.quickToast
import com.sudox.nfcwakey.wakey.ui.theme.WakeyTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.io.File

/**
 * Statistics tab.
 */
@AndroidEntryPoint
class NacStatisticsFragment
	: Fragment()
{

	/**
	 * Alarm view model.
	 */
	private val alarmViewModel: NacAlarmViewModel by viewModels()

	/**
	 * Statistic view model.
	 */
	private val statisticViewModel: NacAlarmStatisticViewModel by viewModels()

	/**
	 * What the screen shows. Null until it is loaded.
	 */
	private var uiState by mutableStateOf<NacStatisticsUiState?>(null)

	/**
	 * Cleanup the CSV files.
	 */
	private fun cleanupCsvFiles(allFiles: List<String>)
	{
		NacLog.i("Cleaning up any remaining CSV files")

		// Get the directory where files are created
		val directory = requireContext().filesDir

		// Iterate over each file
		for (filename in allFiles)
		{
			// Build the path to the file name
			val path = "${directory}/${filename}"
			val file = File(path)

			// Delete the file
			file.delete()
		}
	}

	/**
	 * Export all statistics to files.
	 */
	private suspend fun exportAllStatistics(timestamp: String): List<String>
	{
		// Get all the statistics
		val allCreated = statisticViewModel.getAllCreatedStatistics()
		val allDeleted = statisticViewModel.getAllDeletedStatistics()
		val allDismissed = statisticViewModel.getAllDismissedStatistics()
		val allMissed = statisticViewModel.getAllMissedStatistics()
		val allSnoozed = statisticViewModel.getAllSnoozedStatistics()

		NacLog.i("Exporting all statistics")

		// Created
		val createdFilename = writeToFile(
			R.string.label_created_statistic,
			R.string.label_created_statistic_header,
			timestamp,
			allCreated)

		// Deleted
		val deletedFilename = writeToFile(
			R.string.label_deleted_statistic,
			R.string.label_deleted_statistic_header,
			timestamp,
			allDeleted)

		// Dismissed
		val dismissedFilename = writeToFile(
			R.string.label_dismissed_statistic,
			R.string.label_dismissed_statistic_header,
			timestamp,
			allDismissed)

		// Missed
		val missedFilename = writeToFile(
			R.string.label_missed_statistic,
			R.string.label_missed_statistic_header,
			timestamp,
			allMissed)

		// Snoozed
		val snoozedFilename = writeToFile(
			R.string.label_snoozed_statistic,
			R.string.label_snoozed_statistic_header,
			timestamp,
			allSnoozed)

		// Return the list of all files that were created
		return listOf(createdFilename, deletedFilename, dismissedFilename,
			missedFilename, snoozedFilename)
	}

	/**
	 * Email all the statistics.
	 */
	private fun emailStatistics()
	{
		NacLog.i("Email button clicked")

		lifecycleScope.launch {

			// Get the current timestamp
			val emailTimestamp = NacCalendar.getTimestamp("yyyy-MM-dd HH:mm:SS")
			val timestamp = emailTimestamp.replace(" ", "_").replace(":", "")

			// Export all files
			val allFiles = exportAllStatistics(timestamp)

			// Zip all files into a nice email attachment
			val attachment = zipFiles(timestamp, allFiles)

			// Cleanup the CSV files
			cleanupCsvFiles(allFiles)

			// Send the email
			sendEmail(attachment, emailTimestamp)

		}
	}

	/**
	 * Load the statistics.
	 */
	private suspend fun loadStatistics()
	{
		val sharedPreferences = NacSharedPreferences(requireContext())

		uiState = statisticViewModel.loadUiState(
			alarmViewModel.count(),
			sharedPreferences.statisticsCelebratedBest)
	}

	/**
	 * Create the view.
	 */
	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View
	{
		NacLog.i("Showing statistics")

		// Application context: the listener can be called while the view goes away
		val sharedPreferences = NacSharedPreferences(requireContext().applicationContext)

		return ComposeView(requireContext()).apply {
			setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
			setContent {
				WakeyTheme {
					StatisticsScreen(
						state = uiState,
						accent = Color(sharedPreferences.themeColor),
						onEmail = ::emailStatistics,
						onReset = ::showResetDialog,
						onCelebrated = { sharedPreferences.statisticsCelebratedBest = it })
				}
			}
		}
	}

	/**
	 * Called when the fragment is resumed. An alarm might have run in the meantime.
	 */
	override fun onResume()
	{
		super.onResume()

		viewLifecycleOwner.lifecycleScope.launch { loadStatistics() }
	}

	/**
	 * Reset statistics.
	 */
	private fun resetStatistics()
	{
		NacLog.i("Reseting all statistics")

		viewLifecycleOwner.lifecycleScope.launch {
			statisticViewModel.deleteAll()
			NacSharedPreferences(requireContext()).statisticsCelebratedBest = 0
			loadStatistics()
		}
	}

	/**
	 * Ask before the statistics are reset.
	 */
	private fun showResetDialog()
	{
		val dialog = AreYouSureResetStatisticsDialog()

		// Reset statistics on button click in dialog
		dialog.onResetStatisticsListener = AreYouSureResetStatisticsDialog.OnResetStatisticsListener {
			resetStatistics()
		}

		// Show the dialog
		dialog.show(childFragmentManager, AreYouSureResetStatisticsDialog.TAG)
	}

	/**
	 * Send an email.
	 */
	private fun sendEmail(attachment: String, timestamp: String)
	{
		// Get the subject of the email
		val context = requireContext()
		val title = getString(R.string.message_statistics_email_subject)
		val subject = "$title $timestamp"

		NacLog.i("Sending email with attachment=$attachment")

		// Send the email
		context.sendEmail(
			Intent.ACTION_SEND,
			type = "application/zip",
			subject = subject,
			attachment = File(attachment),
			onError = {
				quickToast(context, R.string.error_message_unable_to_email_statistics)
			}
		)
	}

	/**
	 * Write data to a file.
	 */
	private fun <T: NacAlarmStatistic> writeToFile(
		nameId: Int,
		headerId: Int,
		timestamp: String,
		rows: List<T>
	): String
	{
		// Build the filename
		val name = getString(nameId)
		val filename = "${name}_${timestamp}.csv"

		// Creating the csv file
		requireContext().openFileOutput(filename, Context.MODE_PRIVATE).use { output ->

			// Get the header
			val header = getString(headerId)

			// Check if there are rows of data
			if (rows.isNotEmpty())
			{
				// Get the header line
				val line = "${header}\n"

				// Write the header to the file
				output.write(line.toByteArray())
			}

			// Iterate over each statistic
			for (stat in rows)
			{
				// Convert the statistic to a CSV format and add a newline to
				// the end
				val line = "${stat.toCsvFormat()}\n"

				// Write to the file
				output.write(line.toByteArray())
			}

		}

		// Return the file name
		return filename
	}

	/**
	 * Zip files.
	 */
	private fun zipFiles(timestamp: String, allFiles: List<String>): String
	{
		NacLog.i("Zipping statistics files")

		// Get the directory for app specific files
		val directory = requireContext().filesDir

		// Build the zip file name
		val subject = getString(R.string.message_statistics_email_subject)
		val name = subject.lowercase().replace(" ", "_")
		val zipFileName = "${name}_${timestamp}.zip"

		// Create the zip file
		requireContext().openFileOutput(zipFileName, Context.MODE_PRIVATE).use { fileOutput ->

			// Zip the files
			zipFiles(fileOutput, allFiles.map { File("${directory}/${it}") })

		}

		// Path to the zip file
		return "${directory}/${zipFileName}"
	}

}
