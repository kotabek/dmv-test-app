package com.camototest.data.seed

import kotlinx.serialization.Serializable

@Serializable
data class BankDto(
    val schemaVersion: Int = 1,
    val bankVersion: String = "unknown",
    val passingScorePercent: Int = 80,
    val categories: List<CategoryDto> = emptyList(),
    val questions: List<QuestionDto> = emptyList(),
)

@Serializable
data class CategoryDto(
    val id: String,
    val name: String,
    val handbook: String,
    val description: String? = null,
)

@Serializable
data class QuestionDto(
    val id: String,
    val category: String,
    val handbook: String,
    val difficulty: String,
    val style: String = "direct",
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val handbookRef: HandbookRefDto? = null,
    val tags: List<String> = emptyList(),
    val source: SourceDto? = null,
)

@Serializable
data class HandbookRefDto(
    val section: String? = null,
    val page: Int? = null,
)

@Serializable
data class SourceDto(
    val type: String = "handbook_derived",
    val ref: String? = null,
)
