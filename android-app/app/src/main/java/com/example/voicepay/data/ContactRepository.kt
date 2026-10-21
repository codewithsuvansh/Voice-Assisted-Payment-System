package com.example.voicepay.data

import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.flow.Flow

class ContactRepository(private val dao: ContactDao) {
    fun observeAll(): Flow<List<Contact>> = dao.observeAll()

    suspend fun getAll(): List<Contact> = dao.getAll()

    /** Returns false if a contact with this UPI ID already exists. */
    suspend fun add(name: String, vpa: String): Boolean =
        try {
            dao.insert(Contact(name = name.trim(), vpa = vpa.trim()))
            true
        } catch (e: SQLiteConstraintException) {
            false
        }

    suspend fun delete(contact: Contact) = dao.delete(contact)
}
