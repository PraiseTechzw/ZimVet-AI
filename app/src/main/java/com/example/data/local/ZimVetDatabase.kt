package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

    @Update
    suspend fun updateCase(caseLog: CaseLogEntity)

    @Query("UPDATE case_logs SET followUpNotes = :notes WHERE id = :id")
    suspend fun updateFollowUpNotes(id: Long, notes: String)

    @Query("UPDATE case_logs SET isPendingSync = :isPending WHERE id = :id")
    suspend fun updateSyncStatus(id: Long, isPending: Boolean)

    @Query("DELETE FROM case_logs WHERE id = :id")
    suspend fun deleteCaseById(id: Long)
}

@Database(
    entities = [DiseaseEntity::class, CaseLogEntity::class],
    version = 2,
    exportSchema = false
)
abstract class ZimVetDatabase : RoomDatabase() {
    abstract fun diseaseDao(): DiseaseDao
    abstract fun caseLogDao(): CaseLogDao

    companion object {
        @Volatile
        private var INSTANCE: ZimVetDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE case_logs ADD COLUMN isPendingSync INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        fun getInstance(context: Context): ZimVetDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ZimVetDatabase::class.java,
                    "zimvet_offline.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
