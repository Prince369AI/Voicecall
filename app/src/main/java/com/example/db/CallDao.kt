package com.example.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.model.Call
import kotlinx.coroutines.flow.Flow

@Dao
interface CallDao {
    @Query("SELECT * FROM calls ORDER BY startTime DESC")
    fun getAll(): Flow<List<Call>>

    @Query("SELECT * FROM calls WHERE direction = :direction ORDER BY startTime DESC")
    fun getByDirection(direction: String): Flow<List<Call>>

    @Query("SELECT * FROM calls WHERE type = :type ORDER BY startTime DESC")
    fun getByType(type: String): Flow<List<Call>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(call: Call): Long

    @Update
    suspend fun update(call: Call)

    @Query("DELETE FROM calls")
    suspend fun deleteAll()

    @Delete
    suspend fun delete(call: Call)
}
