package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_events")
data class SavedEvent(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val eventType: String, // "ORQUESTRA", "CARRETA", "FIESTA"
    val selectedSongName: String, // Name of song or custom file path
    val audioFilePath: String? = null, // URI string for imported files
    val nominalPowerWatts: Double = 50000.0, // Watts: 2k, 5k, 10k, 20k, 50k, 100k, 1M, 10M
    val volume: Float = 0.8f,
    val bassGain: Float = 1.0f,
    val midGain: Float = 1.0f,
    val trebleGain: Float = 1.0f,
    val showLights: Boolean = true,
    val showSmoke: Boolean = true,
    val carretaDesignIndex: Int = 0,
    val isNightMode: Boolean = true,
    val savedAt: Long = System.currentTimeMillis()
)

@Dao
interface SavedEventDao {
    @Query("SELECT * FROM saved_events ORDER BY savedAt DESC")
    fun getAllEvents(): Flow<List<SavedEvent>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: SavedEvent): Long

    @Delete
    suspend fun deleteEvent(event: SavedEvent)

    @Query("SELECT * FROM saved_events WHERE id = :id")
    suspend fun getEventById(id: Int): SavedEvent?
}
