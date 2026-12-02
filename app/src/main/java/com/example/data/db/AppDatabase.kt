package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AssessmentSessionEntity::class,
        SessionNameSnapshotEntity::class,
        RecognitionAttemptEntity::class,
        NameLearningProgressEntity::class,
        GameScoreRecordEntity::class,
        SpeedBlitzRecordEntity::class
    ],
    version = 9,
    exportSchema = false
)
@TypeConverters(RoomTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun assessmentDao(): AssessmentDao
    abstract fun learningProgressDao(): LearningProgressDao
    abstract fun gameScoreDao(): GameScoreDao
    abstract fun speedBlitzDao(): SpeedBlitzDao

    companion object {
        const val SCHEMA_VERSION = 8
        private const val DB_NAME = "asma_ul_husna_local.db"

        /**
         * Explicit migration from v1 to v2 dropping the removed personal_reflections table.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `personal_reflections`")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
