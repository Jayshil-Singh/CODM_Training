package com.godhades.training.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "sessions")
data class TrainingSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val exercise: String,
    val durationSeconds: Int,
    val hits: Int,
    val shots: Int,
    val bestReactionMs: Long,
    val completedAt: Long = System.currentTimeMillis()
) {
    val accuracy: Float get() = if (shots == 0) 0f else hits * 100f / shots
}

@Entity(tableName = "sensitivity_profiles")
data class SensitivityProfile(
    @PrimaryKey val name: String,
    val camera: Int,
    val firing: Int,
    val ads: Int,
    val tactical: Int,
    val sniper: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface SessionDao {
    @Insert suspend fun insert(session: TrainingSession)
    @Query("SELECT * FROM sessions ORDER BY completedAt DESC")
    fun observeAll(): Flow<List<TrainingSession>>
    @Query("SELECT COUNT(*) FROM sessions")
    fun count(): Flow<Int>
    @Query("SELECT COALESCE(SUM(durationSeconds), 0) FROM sessions")
    fun totalSeconds(): Flow<Int>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProfile(profile: SensitivityProfile)
    @Query("SELECT * FROM sensitivity_profiles ORDER BY updatedAt DESC")
    fun observeProfiles(): Flow<List<SensitivityProfile>>
    @Query("DELETE FROM sensitivity_profiles WHERE name = :name")
    suspend fun deleteProfile(name: String)
    @Query("DELETE FROM sessions")
    suspend fun clear()
}

@Database(entities = [TrainingSession::class, SensitivityProfile::class], version = 2, exportSchema = false)
abstract class TrainingDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    companion object {
        @Volatile private var INSTANCE: TrainingDatabase? = null
        fun get(context: Context): TrainingDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext, TrainingDatabase::class.java, "god_hades_training.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
    }
}
