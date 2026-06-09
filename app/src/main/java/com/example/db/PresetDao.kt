package com.example.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.model.VoicePreset
import kotlinx.coroutines.flow.Flow

@Dao
interface PresetDao {
    @Query("SELECT * FROM presets")
    fun getAll(): Flow<List<VoicePreset>>

    @Query("SELECT * FROM presets WHERE isCustom = 1")
    fun getCustom(): Flow<List<VoicePreset>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: VoicePreset)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(presets: List<VoicePreset>)

    @Query("DELETE FROM presets WHERE name = :name")
    suspend fun deleteByName(name: String)
}
