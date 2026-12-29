package com.sudox.nfcwakey.settings.importexport

import android.content.Context
import android.content.Intent
import androidx.lifecycle.lifecycleScope
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.db.NacAlarmDatabase
import com.sudox.nfcwakey.log.NacLog
import com.sudox.nfcwakey.shared.NacSharedPreferences
import com.sudox.nfcwakey.system.NacLifecycleService
import com.sudox.nfcwakey.system.file.unzipFile
import com.sudox.nfcwakey.system.media.copyMissingMediaToDeviceEncryptedStorage
import com.sudox.nfcwakey.view.quickToast
import com.sudox.nfcwakey.view.toast
import com.sudox.nfcwakey.wakey.core.SettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * Service for importing a zip file containing shared preferences and a database.
 */
class NacImportService
	: NacLifecycleService()
{

	/**
	 * Delay finishing the service to ensure the database has enough time to import.
	 */

	/**
	 * Service is started.
	 */
	override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int
	{
		// Super
		super.onStartCommand(intent, flags, startId)

		NacLog.i("Starting import service")

		// Get the Uri
		val uri = intent?.data

		// Uri is valid
		if (uri != null)
		{
			// Open the Uri
			val inputStream = contentResolver.openInputStream(uri)

			// Import the file
			if (inputStream != null)
			{
				quickToast(this, R.string.message_import_started)
				lifecycleScope.launch {
					import(this@NacImportService, inputStream)
				}
				return START_NOT_STICKY
			}
			// Unable to open the Uri
			else
			{
				NacLog.e("Unable to import files")
				quickToast(this, R.string.error_message_unable_to_open_import_export_stream)
			}

		}

		// Stop the service
		stopThisService()

		return START_NOT_STICKY
	}

	/**
	 * Check if a file is a SQLite database. Opening any other file would replace it with an
	 * empty database.
	 */
	private fun isDatabaseFile(file: File): Boolean
	{
		val header = "SQLite format 3\u0000".toByteArray()
		val bytes = ByteArray(header.size)

		DataInputStream(file.inputStream()).use {
			if (file.length() < header.size)
			{
				return false
			}

			it.readFully(bytes)
		}

		return bytes.contentEquals(header)
	}

	/**
	 * Import the shared preferences and database files from a zip file.
	 */
	suspend fun import(context: Context, inputStream: InputStream)
	{
		// Get the shared preferences
		val sharedPreferences = NacSharedPreferences(context)

		// Keep track of the number of the number of alarms that have their media cleared
		// because the file does not exist on this device
		var clearedMediaNum = 0

		// Whether anything was imported
		var wasImported = false
		var files = emptyList<File>()

		try
		{
			NacLog.i("Unzipping import file")

			files = unzipFile(inputStream, context.filesDir).map { File(it) }

			// The database first. When it is damaged, the settings stay as they are
			files.filter { it.name.endsWith(".db") }.forEach { file ->

				if (!isDatabaseFile(file))
				{
					throw IOException("Not a database")
				}

				NacLog.i("Importing database")

				// Copy data from the imported database. Use regular context so that the
				// imported database can be opened from the regular context filesDir
				clearedMediaNum = NacAlarmDatabase.copyFromDb(context, file)
				wasImported = true
			}

			files.filter { it.name.endsWith(".csv") }.forEach { file ->
				NacLog.i("Importing shared preferences")

				val count = sharedPreferences.copyFromCsv(context, file)
				val sleepCount = SettingsStore(context.applicationContext).importCsv(file.readLines())

				if (count + sleepCount > 0)
				{
					wasImported = true
				}
			}

			// The import only has the names of the sounds
			if (wasImported)
			{
				copyMissingMediaToDeviceEncryptedStorage(context,
					NacAlarmDatabase.getInstance(context).alarmDao().getAllAlarms()
						+ NacAlarm.build(sharedPreferences))
			}
		}
		catch (e: CancellationException)
		{
			throw e
		}
		catch (e: Exception)
		{
			NacLog.e("Unable to import the file", throwable = e)
			wasImported = false
		}
		finally
		{
			files.forEach { it.delete() }
		}

		// Alarms or settings can have changed, also when a later part failed
		sharedPreferences.shouldRefreshMainActivity = true

		// Not an export of this app, or it is damaged
		if (!wasImported)
		{
			withContext(Dispatchers.Main) {
				quickToast(context, R.string.error_message_unable_to_open_import_export_stream)
			}
			stopThisService()
			return
		}

		NacLog.i("Import completed")

		// Show success message
		withContext(Dispatchers.Main) {

			// Toast number of alarms had media cleared
			if (clearedMediaNum > 0)
			{
				val message = resources.getQuantityString(
					R.plurals.import_cleared_media_due_to_not_found,
					clearedMediaNum,
					clearedMediaNum)
				toast(context, message)
			}

			// Toast import completed
			quickToast(context, R.string.message_import_completed)
		}

		// Done with the import so stop the service
		stopThisService()
	}

}