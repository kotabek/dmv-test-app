package com.camototest.di

import android.content.Context
import androidx.room.Room
import com.camototest.data.local.AppDatabase
import com.camototest.data.local.CategoryDao
import com.camototest.data.local.ExamDao
import com.camototest.data.local.QuestionDao
import com.camototest.data.local.StatsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import kotlinx.serialization.json.Json

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json { ignoreUnknownKeys = true }

    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemDefaultZone()

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .build()

    @Provides fun provideQuestionDao(db: AppDatabase): QuestionDao = db.questionDao()

    @Provides fun provideCategoryDao(db: AppDatabase): CategoryDao = db.categoryDao()

    @Provides fun provideStatsDao(db: AppDatabase): StatsDao = db.statsDao()

    @Provides fun provideExamDao(db: AppDatabase): ExamDao = db.examDao()
}
