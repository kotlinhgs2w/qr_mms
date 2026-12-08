package com.qrmaster.pro.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface QrDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: QrEntry): Long
    @Query("SELECT * FROM qr_entries ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<QrEntry>>
    @Query("SELECT * FROM qr_entries WHERE favorite = 1 ORDER BY createdAt DESC")
    fun observeFavorites(): Flow<List<QrEntry>>
    @Query("UPDATE qr_entries SET favorite = :value WHERE id = :id")
    suspend fun setFavorite(id: Long, value: Boolean)
    @Query("DELETE FROM qr_entries WHERE id = :id")
    suspend fun delete(id: Long)
    @Query("DELETE FROM qr_entries")
    suspend fun clear()
}

@Database(entities = [QrEntry::class], version = 1, exportSchema = false)
abstract class QrDatabase : RoomDatabase() {
    abstract fun dao(): QrDao
    companion object {
        @Volatile private var instance: QrDatabase? = null
        fun get(context: Context): QrDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, QrDatabase::class.java, "qr-master.db")
                .build().also { instance = it }
        }
    }
}
