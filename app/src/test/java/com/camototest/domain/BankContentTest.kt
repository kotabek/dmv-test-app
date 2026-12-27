package com.camototest.domain

import com.camototest.data.seed.BankDto
import com.camototest.data.seed.QuestionDto
import com.camototest.domain.model.Difficulty
import com.camototest.domain.model.QuestionStyle
import com.camototest.domain.usecase.QuestionSelector
import java.io.File
import kotlin.random.Random
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Parses the real `data/questions.json` with the app's own DTOs on the JVM.
 *
 * This covers everything about the bank that does not need SQLite: the invariants
 * DATA_MODEL.md §1 says the app may rely on, the scope split, and the fact that the selector
 * cannot pull a DL600 question into a motorcycle set. The Room-level equivalents live in
 * `androidTest/.../BankSeedingTest.kt` and run on a device.
 */
class BankContentTest {

    private val json = Json { ignoreUnknownKeys = true }

    private val bank: BankDto by lazy {
        val candidates = listOf(
            File("../data/questions.json"),
            File("data/questions.json"),
            File(System.getProperty("user.dir"), "../data/questions.json"),
        )
        val file = candidates.firstOrNull { it.isFile }
        assertNotNull(
            "questions.json not found; looked in ${candidates.map { it.absolutePath }}",
            file,
        )
        json.decodeFromString<BankDto>(file!!.readText())
    }

    private fun QuestionDto.toCandidate() = QuestionSelector.Candidate(
        id = id,
        categoryId = category,
        timesSeen = 0,
        timesWrong = 0,
        mastered = false,
    )

    @Test
    fun theBankHasTheDocumentedShape() {
        assertEquals(2, bank.schemaVersion)
        assertEquals(1021, bank.questions.size)
        assertEquals(33, bank.categories.size)
        assertEquals(80, bank.passingScorePercent)
    }

    @Test
    fun theHandbookSplitMatchesTheSpec() {
        assertEquals(480, bank.questions.count { it.handbook == "DL665" })
        assertEquals(541, bank.questions.count { it.handbook == "DL600" })
        assertEquals(19, bank.questions.count { it.source?.type == "dmv_sample_test" })
    }

    @Test
    fun idsAreUniqueAndWellFormed() {
        val pattern = Regex("^CA-MC-[0-9]{4}$")
        assertEquals(1021, bank.questions.map { it.id }.toSet().size)
        bank.questions.forEach {
            assertTrue("bad id ${it.id}", pattern.matches(it.id))
        }
    }

    @Test
    fun everyQuestionIsAnswerable() {
        bank.questions.forEach { q ->
            assertTrue("${q.id}: wrong option count", q.options.size in 3..4)
            assertEquals("${q.id}: duplicate options", q.options.size, q.options.toSet().size)
            assertTrue("${q.id}: correctIndex out of range", q.correctIndex in q.options.indices)
            assertTrue("${q.id}: blank question", q.question.isNotBlank())
            assertTrue("${q.id}: blank explanation", q.explanation.isNotBlank())
            assertTrue("${q.id}: no handbook section", !q.handbookRef?.section.isNullOrBlank())
        }
    }

    @Test
    fun enumsParseAndNeverSilentlyFallBack() {
        bank.questions.forEach { q ->
            assertTrue(
                "${q.id}: unknown difficulty '${q.difficulty}'",
                Difficulty.entries.any { it.wireId == q.difficulty },
            )
            assertTrue(
                "${q.id}: unknown style '${q.style}'",
                QuestionStyle.entries.any { it.wireId == q.style },
            )
            assertTrue(
                "${q.id}: unknown handbook '${q.handbook}'",
                q.handbook == "DL665" || q.handbook == "DL600",
            )
        }
    }

    /**
     * DATA_MODEL.md §1: a question's handbook always equals its category's handbook, so
     * scoping by category and scoping by handbook can never disagree.
     */
    @Test
    fun everyQuestionAgreesWithItsCategory() {
        val categoryHandbook = bank.categories.associate { it.id to it.handbook }
        bank.questions.forEach { q ->
            val expected = categoryHandbook[q.category]
            assertNotNull("${q.id}: orphan category '${q.category}'", expected)
            assertEquals("${q.id}: handbook disagrees with its category", expected, q.handbook)
        }
    }

    /** ANDROID_APP_SPEC.md §3.2 AC 5, at the selection layer. */
    @Test
    fun aMotorcycleSetNeverContainsACarQuestion() {
        val byId = bank.questions.associateBy { it.id }
        val motorcyclePool = bank.questions
            .filter { it.handbook == "DL665" }
            .map { it.toCandidate() }
        assertEquals(480, motorcyclePool.size)

        repeat(25) { seed ->
            val picked = QuestionSelector.select(motorcyclePool, 25, Random(seed))
            assertEquals(25, picked.size)
            assertEquals("duplicate pick at seed=$seed", 25, picked.toSet().size)
            picked.forEach { id ->
                assertEquals(
                    "DL600 leaked into a motorcycle exam at seed=$seed",
                    "DL665",
                    byId.getValue(id).handbook,
                )
            }
        }
    }

    @Test
    fun a25QuestionExamSpreadsAcrossCategories() {
        val pool = bank.questions.filter { it.handbook == "DL665" }.map { it.toCandidate() }
        val byId = bank.questions.associateBy { it.id }
        val categories = QuestionSelector.select(pool, 25, Random(3))
            .map { byId.getValue(it).category }
            .toSet()
        // 18 DL665 categories over 25 slots: most round to 1 or 2, so expect broad spread.
        assertTrue("only ${categories.size} categories represented", categories.size >= 10)
    }

    @Test
    fun theTrickyPoolIsBigEnoughToPractise() {
        val tricky = bank.questions.filter { it.style != "direct" }
        assertTrue("only ${tricky.size} non-direct questions", tricky.size >= 100)
    }
}
