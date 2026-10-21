package com.example.voicepay.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A saved payee. Contacts live only on this device; they are never sent to the server. */
@Entity(tableName = "contacts", indices = [Index(value = ["vpa"], unique = true)])
data class Contact(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val vpa: String,
)
