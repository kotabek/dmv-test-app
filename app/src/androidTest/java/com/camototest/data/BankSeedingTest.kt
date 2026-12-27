package com.camototest.data

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.camototest.data.local.AppDatabase
import com.camototest.data.prefs.SettingsStore
import com.camototest.data.repository.QuestionRepository
import com.camototest.data.repository.wireIds
import com.camototest.data.seed.BankSeeder
import com.camototest.domain.model.Handbook
import com.camototest.domain.model.StudyScope
import com.camototest.domain.model.StyleFilter
import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Milestone 2 exit criteria (ANDROID_APP_SPEC.md §7): all 1,021 questions load, and a
 * DL665-scoped query returns exactly 480.
 */
@RunWith(AndroidJUnit4::class)
class BankSeedingTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var seeder: BankSeeder
    private lateinit var repository: QuestionRepository

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        seeder = BankSeeder(context, db, SettingsStore(context))
        repository = QuestionRepository(db.questionDao(), db.categoryDao(), Json { ignoreUnknownKeys = true })
        runBlocking { seeder.seedIfNeeded() }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun theWholeBankLoads() = runBlocking {
        assertEquals(1021, db.questionDao().count())
        assertEquals(33, db.categoryDao().getAll().size)
    }

    @Test
    fun scopedCountsMatchTheBank() = runBlocking {
        assertEquals(480, db.questionDao().countInScope(listOf("DL665")))
        assertEquals(541, db.questionDao().countInScope(listOf("DL600")))
        assertEquals(1021, db.questionDao().countInScope(listOf("DL665", "DL600")))
    }

    @Test
    fun seedingIsIdempotent() = runBlocking {
        val before = db.questionDao().count()
        seeder.seedIfNeeded()
        seeder.seedIfNeeded()
        assertEquals(before, db.questionDao().count())
        assertEquals(1021, db.questionDao().allIds().toSet().size)
    }

    /** The single easiest thing to get wrong (ANDROID_APP_SPEC.md §3.2 AC 5). */
    @Test
    fun aMotorcycleSetContainsNoCarQuestions() = runBlocking {
        repeat(10) { seed ->
            val set = repository.buildSet(
                handbooks = StudyScope.MOTORCYCLE_ONLY.wireIds(),
                categoryIds = null,
                styleFilter = StyleFilter.ALL,
                size = 25,
                random = Random(seed),
            )
            assertEquals(25, set.size)
            assertEquals(25, set.map { it.id }.toSet().size)
            assertTrue(
                "DL600 leaked into a motorcycle set",
                set.all { it.handbook == Handbook.DL665 },
            )
        }
    }

    @Test
    fun trickyFilterExcludesDirectQuestions() = runBlocking {
        val set = repository.buildSet(
            handbooks = StudyScope.MOTORCYCLE_AND_CAR.wireIds(),
            categoryIds = null,
            styleFilter = StyleFilter.TRICKY,
            size = 40,
            random = Random(99),
        )
        assertTrue(set.isNotEmpty())
        assertTrue(set.all { it.isTricky })
    }

    @Test
    fun everyQuestionHasAValidCorrectIndexAndThreeOptions() = runBlocking {
        val sample = repository.buildSet(
            handbooks = StudyScope.MOTORCYCLE_AND_CAR.wireIds(),
            categoryIds = null,
            styleFilter = StyleFilter.ALL,
            size = 1021,
            random = Random(1),
        )
        assertEquals(1021, sample.size)
        sample.forEach { question ->
            assertEquals(3, question.options.size)
            assertTrue(question.correctIndex in question.options.indices)
            assertEquals(question.options.size, question.options.toSet().size)
            assertTrue(question.explanation.isNotBlank())
        }
    }
}
