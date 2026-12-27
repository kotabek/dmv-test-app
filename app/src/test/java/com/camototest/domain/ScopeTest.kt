package com.camototest.domain

import com.camototest.domain.model.ExamType
import com.camototest.domain.model.Handbook
import com.camototest.domain.model.StudyScope
import org.junit.Assert.assertEquals
import org.junit.Test

/** DATA_MODEL.md §5 step 0 — the single most likely bug in the whole app. */
class ScopeTest {

    @Test
    fun `a motorcycle exam draws only from DL665`() {
        assertEquals(listOf(Handbook.DL665), ExamType.MOTORCYCLE.handbooks)
    }

    @Test
    fun `a car exam draws only from DL600`() {
        assertEquals(listOf(Handbook.DL600), ExamType.CAR.handbooks)
    }

    @Test
    fun `a combined exam draws from both`() {
        assertEquals(listOf(Handbook.DL665, Handbook.DL600), ExamType.COMBINED.handbooks)
    }

    @Test
    fun `motorcycle-only scope permits no other exam type`() {
        assertEquals(
            listOf(ExamType.MOTORCYCLE),
            StudyScope.MOTORCYCLE_ONLY.allowedExamTypes,
        )
        assertEquals(listOf(Handbook.DL665), StudyScope.MOTORCYCLE_ONLY.handbooks)
    }

    @Test
    fun `combined scope permits all three exam types`() {
        assertEquals(
            listOf(ExamType.MOTORCYCLE, ExamType.CAR, ExamType.COMBINED),
            StudyScope.MOTORCYCLE_AND_CAR.allowedExamTypes,
        )
    }
}
