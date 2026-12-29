package com.sudox.nfcwakey.qr.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Saved QR code or product barcode.
 */
@Entity(tableName = "qr_code",
	indices = [Index(value = ["value"], unique = true)])
data class NacQrCode(

	/**
	 * Unique ID.
	 */
	@PrimaryKey(autoGenerate = true)
	@ColumnInfo(name = "id")
	val id: Long = 0,

	/**
	 * Name.
	 */
	@ColumnInfo(name = "name")
	val name: String = "",

	/**
	 * Content of the code.
	 */
	@ColumnInfo(name = "value")
	val value: String = ""

)
