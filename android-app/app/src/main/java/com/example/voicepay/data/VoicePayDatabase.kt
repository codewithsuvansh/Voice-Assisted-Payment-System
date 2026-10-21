package com.example.voicepay.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.voicepay.payment.Vpa

@Database(entities = [Contact::class], version = 1, exportSchema = false)
abstract class VoicePayDatabase : RoomDatabase() {
    abstract fun contactDao(): ContactDao

    companion object {
        /**
         * Sample contacts for trying the app. Their UPI IDs use the non-existent
         * "@example" handle, so they can never receive real money, and the real
         * payment path refuses them outright (see PayViewModel.confirmPayment).
         */
        val SAMPLE_CONTACTS = listOf(
            "Ramesh" to "ramesh${Vpa.SAMPLE_HANDLE}",
            "Sunita" to "sunita${Vpa.SAMPLE_HANDLE}",
            "Anil" to "anil${Vpa.SAMPLE_HANDLE}",
            "Priya" to "priya${Vpa.SAMPLE_HANDLE}",
        )

        fun create(context: Context): VoicePayDatabase =
            Room.databaseBuilder(context, VoicePayDatabase::class.java, "voicepay.db")
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        SAMPLE_CONTACTS.forEach { (name, vpa) ->
                            val values = ContentValues().apply {
                                put("name", name)
                                put("vpa", vpa)
                            }
                            db.insert("contacts", SQLiteDatabase.CONFLICT_IGNORE, values)
                        }
                    }
                })
                .build()
    }
}
