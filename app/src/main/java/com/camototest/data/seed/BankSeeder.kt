package com.camototest.data.seed

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.camototest.data.local.AppDatabase
import com.camototest.data.local.CategoryEntity
import com.camototest.data.local.QuestionEntity
import com.camototest.data.prefs.SettingsStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream

/**
 * DATA_MODEL.md §4. Seeding is idempotent, runs off the main thread, and never touches
 * progress tables.
 */
@Singleton
class BankSeeder @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val settings: SettingsStore,
) {
    data class BankInfo(
        val bankVersion: String,
        val questionCount: Int,
        val dl665Count: Int,
        val dl600Count: Int,
        val officialCount: Int,
    )

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    /** Returns true when the database is ready to query. */
    suspend fun seedIfNeeded(): Unit = withContext(Dispatchers.IO) {
        val assetVersion = readBankVersionCheaply()
        val seededVersion = settings.seededBankVersion()
        val rowCount = db.questionDao().count()

        if (rowCount > 0 && assetVersion != null && assetVersion == seededVersion) return@withContext

        val bank = parseAsset()

        if (bank.schemaVersion > SUPPORTED_SCHEMA_VERSION) {
            // The user keeps a working older bank rather than a crash. DATA_MODEL.md §4.2.
            Log.w(
                TAG,
                "Asset schemaVersion ${bank.schemaVersion} is newer than supported " +
                    "$SUPPORTED_SCHEMA_VERSION; skipping re-seed.",
            )
            return@withContext
        }

        val categories = bank.categories.mapIndexed { index, dto ->
            CategoryEntity(
                id = dto.id,
                name = dto.name,
                handbook = dto.handbook,
                description = dto.description,
                sortOrder = index,
            )
        }
        val questions = bank.questions.map { dto ->
            QuestionEntity(
                id = dto.id,
                categoryId = dto.category,
                handbook = dto.handbook,
                difficulty = dto.difficulty,
                style = dto.style,
                question = dto.question,
                optionsJson = json.encodeToString(dto.options),
                correctIndex = dto.correctIndex,
                explanation = dto.explanation,
                handbookSection = dto.handbookRef?.section,
                handbookPage = dto.handbookRef?.page,
                tagsJson = json.encodeToString(dto.tags),
                sourceType = dto.source?.type ?: "handbook_derived",
                sourceRef = dto.source?.ref,
            )
        }

        db.withTransaction {
            // Content tables only. question_stats, exam_attempts and exam_answers are never
            // touched here (DATA_MODEL.md §4.2).
            db.categoryDao().upsertAll(categories)
            db.questionDao().upsertAll(questions)
            db.statsDao().pruneOrphans()
        }
        settings.setSeededBankVersion(bank.bankVersion)
    }

    suspend fun bankInfo(): BankInfo = withContext(Dispatchers.IO) {
        val bank = parseAsset()
        BankInfo(
            bankVersion = bank.bankVersion,
            questionCount = bank.questions.size,
            dl665Count = bank.questions.count { it.handbook == "DL665" },
            dl600Count = bank.questions.count { it.handbook == "DL600" },
            officialCount = bank.questions.count { it.source?.type == "dmv_sample_test" },
        )
    }

    @OptIn(ExperimentalSerializationApi::class)
    private fun parseAsset(): BankDto =
        context.assets.open(ASSET_NAME).buffered().use { json.decodeFromStream<BankDto>(it) }

    /**
     * `bankVersion` is the second key in the document, so the first kilobyte is always enough.
     * This avoids parsing 850 KB of JSON on every cold start just to learn that nothing
     * changed. Falls back to a full parse if the probe misses.
     */
    private fun readBankVersionCheaply(): String? {
        val head = runCatching {
            context.assets.open(ASSET_NAME).use { stream ->
                val buffer = ByteArray(1024)
                val read = stream.read(buffer)
                if (read <= 0) "" else String(buffer, 0, read, Charsets.UTF_8)
            }
        }.getOrNull() ?: return null
        return BANK_VERSION_REGEX.find(head)?.groupValues?.getOrNull(1)
            ?: runCatching { parseAsset().bankVersion }.getOrNull()
    }

    private companion object {
        const val TAG = "BankSeeder"
        const val ASSET_NAME = "questions.json"
        const val SUPPORTED_SCHEMA_VERSION = 2
        val BANK_VERSION_REGEX = Regex("\"bankVersion\"\\s*:\\s*\"([^\"]+)\"")
    }
}
