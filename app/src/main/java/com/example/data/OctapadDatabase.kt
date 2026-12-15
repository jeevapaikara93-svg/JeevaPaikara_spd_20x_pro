package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "patches")
data class PatchEntity(
    @PrimaryKey val patchNumber: Int,
    val name: String,
    val category: String,
    val padsJson: String,
    val isModified: Boolean = false,
    val updatedAt: Long = 0L
)

@Entity(tableName = "custom_samples")
data class CustomSampleEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val filePath: String,
    val mimeType: String,
    val durationMs: Long,
    val createdAt: Long
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val currentPatchNumber: Int = 1,
    val masterVolume: Float = 0.90f,
    val bpm: Int = 120,
    val metronomeEnabled: Boolean = false
)

data class PatchSummaryRow(
    val patchNumber: Int,
    val name: String,
    val category: String,
    val isModified: Boolean
)

@Dao
interface PatchDao {
    @Query("SELECT COUNT(*) FROM patches")
    suspend fun getPatchCount(): Int

    @Query("SELECT patchNumber, name, category, isModified FROM patches ORDER BY patchNumber ASC")
    fun observeAllSummaries(): Flow<List<PatchSummaryRow>>

    @Query("SELECT * FROM patches WHERE patchNumber = :patchNumber LIMIT 1")
    fun observePatch(patchNumber: Int): Flow<PatchEntity?>

    @Query("SELECT * FROM patches WHERE patchNumber = :patchNumber LIMIT 1")
    suspend fun getPatchOnce(patchNumber: Int): PatchEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingPatches(patches: List<PatchEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePatch(patch: PatchEntity)

    @Transaction
    suspend fun seedIfNeeded(patches: List<PatchEntity>) {
        if (getPatchCount() < patches.size) {
            insertMissingPatches(patches)
        }
    }
}

@Dao
interface CustomSampleDao {
    @Query("SELECT * FROM custom_samples ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomSampleEntity>>

    @Query("SELECT * FROM custom_samples ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<CustomSampleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sample: CustomSampleEntity)

    @Query("DELETE FROM custom_samples WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsOnce(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: AppSettingsEntity)
}

@Database(
    entities = [PatchEntity::class, CustomSampleEntity::class, AppSettingsEntity::class],
    version = 1,
    exportSchema = false
)
abstract class OctapadDatabase : RoomDatabase() {
    abstract fun patchDao(): PatchDao
    abstract fun customSampleDao(): CustomSampleDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: OctapadDatabase? = null

        fun getInstance(context: Context): OctapadDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OctapadDatabase::class.java,
                    "paikara_spd20x_pro.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
