package com.qrmaster.pro.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "qr_entries")
data class QrEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val payload: String,
    val kind: String,
    val createdAt: Long = System.currentTimeMillis(),
    val scanned: Boolean = false,
    val favorite: Boolean = false
)
