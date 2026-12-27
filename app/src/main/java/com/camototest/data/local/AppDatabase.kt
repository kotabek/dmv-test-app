package com.camototest.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        QuestionEntity::class,
        CategoryEntity::class,
        QuestionStatsEntity::class,
        StudyDayEntity::class,
        ExamAttemptEntity::class,
        ExamAnswerEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun questionDao(): QuestionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun statsDao(): StatsDao
    abstract fun examDao(): ExamDao

    companion object {
        const val NAME = "camoto.db"
    }
}
