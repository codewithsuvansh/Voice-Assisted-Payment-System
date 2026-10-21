package com.example.voicepay.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Contact>>

    @Query("SELECT * FROM contacts ORDER BY name COLLATE NOCASE")
    suspend fun getAll(): List<Contact>

    /** Throws SQLiteConstraintException if the UPI ID is already saved. */
    @Insert
    suspend fun insert(contact: Contact): Long

    @Delete
    suspend fun delete(contact: Contact)
}
