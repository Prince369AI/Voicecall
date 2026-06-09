package com.example.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.Call
import com.example.model.Contact
import com.example.model.VoicePreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Call::class, Contact::class, VoicePreset::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun callDao(): CallDao
    abstract fun contactDao(): ContactDao
    abstract fun presetDao(): PresetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "voice_call_db"
                )
                    .addCallback(DatabaseCallback(context.applicationContext))
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val context: Context
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        database.presetDao().insertAll(VoicePreset.defaultPresets())
                        
                        // Populate with elegant default caller data so the app has content immediately
                        val sampleContacts = listOf(
                            Contact("1", "Jane Doe", "+15550244675", "jane.doe@example.com", isVoiceCallUser = true, isOnline = true),
                            Contact("2", "Alex Smith", "+15559876543", "alex@example.com", isVoiceCallUser = true, isOnline = false),
                            Contact("3", "Mom", "+15555551212", "", isVoiceCallUser = false, isOnline = false),
                            Contact("4", "David Miller", "+15551234567", "david@example.com", isVoiceCallUser = true, isOnline = true)
                        )
                        database.contactDao().insertAll(sampleContacts)
                        
                        val sampleCalls = listOf(
                            Call(callerId = "Jane Doe", calleeId = "You", type = "CARRIER", direction = "INCOMING", status = "ENDED", startTime = System.currentTimeMillis() - 7200000, endTime = System.currentTimeMillis() - 7140000, effectUsed = "Chipmunk"),
                            Call(callerId = "You", calleeId = "Mom", type = "CARRIER", direction = "OUTGOING", status = "ENDED", startTime = System.currentTimeMillis() - 3600000, endTime = System.currentTimeMillis() - 3400000, effectUsed = "Normal"),
                            Call(callerId = "Alex Smith", calleeId = "You", type = "CARRIER", direction = "MISSED", status = "ENDED", startTime = System.currentTimeMillis() - 172800000, endTime = 0L)
                        )
                        for (call in sampleCalls) {
                            database.callDao().insert(call)
                        }
                    }
                }
            }
        }
    }
}
