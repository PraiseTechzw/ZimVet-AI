package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface DiseaseDao {
    @Query("SELECT * FROM diseases ORDER BY isNotifiable DESC, name ASC")
    fun observeAllDiseases(): Flow<List<DiseaseEntity>>

    @Query("SELECT * FROM diseases")
    suspend fun getAllDiseasesOnce(): List<DiseaseEntity>

    @Query("SELECT COUNT(*) FROM diseases")
    suspend fun countDiseases(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(diseases: List<DiseaseEntity>)
}

@Dao
interface CaseLogDao {
    @Query("SELECT * FROM case_logs ORDER BY createdAtMillis DESC")
    fun observeAllCases(): Flow<List<CaseLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCase(caseLog: CaseLogEntity): Long

    @Query("UPDATE case_logs SET followUpNotes = :notes WHERE id = :id")
    suspend fun updateFollowUpNotes(id: Long, notes: String)

    @Query("DELETE FROM case_logs WHERE id = :id")
    suspend fun deleteCaseById(id: Long)
}

@Database(
    entities = [DiseaseEntity::class, CaseLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ZimVetDatabase : RoomDatabase() {
    abstract fun diseaseDao(): DiseaseDao
    abstract fun caseLogDao(): CaseLogDao

    companion object {
        @Volatile
        private var INSTANCE: ZimVetDatabase? = null

        fun getInstance(context: Context): ZimVetDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ZimVetDatabase::class.java,
                    "zimvet_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
