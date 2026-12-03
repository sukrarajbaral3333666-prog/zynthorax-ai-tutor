package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.StudyNovaDatabase
import com.example.data.model.Curriculum
import com.example.data.model.NEPAL_SEE_SEED_QUESTIONS
import com.example.data.model.OFFICIAL_NEPAL_SEE_COURSES
import com.example.data.model.QuestionFormat
import com.example.data.model.QuestionType
import com.example.data.model.QuizQuestion
import com.example.data.model.StudyMode
import com.example.data.model.isValidQuestion
import com.example.data.model.normalizedPromptHash
import com.example.data.repository.StudyNovaRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `verify zynthorax branding`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Zynthorax AI Tutor", appName)
    }

    @Test
    fun `verify study modes and curricula support`() {
        val modes = StudyMode.entries
        assertEquals(7, modes.size)
        assertNotNull(StudyMode.STEP_BY_STEP)
        assertNotNull(StudyMode.TEACH_ME_UNTIL_UNDERSTAND)
        assertNotNull(StudyMode.EXAM_MODE)

        val curricula = Curriculum.entries
        assertEquals(8, curricula.size)
    }

    @Test
    fun `verify official nepal see 7 subjects and 20 initial questions`() {
        val grade10Courses = OFFICIAL_NEPAL_SEE_COURSES.filter { it.grade == 10 }
        assertEquals(7, grade10Courses.size)

        val expectedIds = setOf(
            "see_g10_comp_math",
            "see_g10_science_tech",
            "see_g10_english",
            "see_g10_nepali",
            "see_g10_social",
            "see_g10_opt_math",
            "see_g10_comp_sci"
        )
        assertEquals(expectedIds, grade10Courses.map { it.id }.toSet())

        assertEquals(20, NEPAL_SEE_SEED_QUESTIONS.size)
        val countsBySubject = NEPAL_SEE_SEED_QUESTIONS.groupingBy { it.subjectId }.eachCount()
        assertEquals(6, countsBySubject["see_g10_comp_math"])
        assertEquals(4, countsBySubject["see_g10_science_tech"])
        assertEquals(2, countsBySubject["see_g10_english"])
        assertEquals(2, countsBySubject["see_g10_nepali"])
        assertEquals(2, countsBySubject["see_g10_social"])
        assertEquals(2, countsBySubject["see_g10_opt_math"])
        assertEquals(2, countsBySubject["see_g10_comp_sci"])
        assertTrue(NEPAL_SEE_SEED_QUESTIONS.all { it.isValidQuestion() })
    }

    @Test
    fun `verify question validation and normalized deduplication hash`() {
        val valid = QuizQuestion(
            id = "q1",
            subjectId = "see_g10_comp_math",
            topic = "Sets",
            type = QuestionType.MCQ,
            questionText = "If n(A) = 20, n(B) = 15 and n(A ∩ B) = 5, find n(A ∪ B).",
            options = listOf("25", "30", "35", "40"),
            correctOptionIndex = 1,
            explanation = "n(A ∪ B) = 20 + 15 - 5 = 30.",
            hints = listOf("Subtract the intersection once"),
            difficultyLevel = 1,
            questionFormat = QuestionFormat.MCQ,
            curriculumCode = "NEPAL_SEE"
        )
        assertTrue(valid.isValidQuestion())

        val duplicateCopy = valid.copy(
            id = "q2",
            questionText = "  If  n(A) = 20,  n(B) = 15 and n(A ∩ B) = 5, find n(A ∪ B). "
        )
        assertEquals(valid.normalizedPromptHash(), duplicateCopy.normalizedPromptHash())

        val invalidDuplicateOptions = valid.copy(options = listOf("30", "30", "25", "40"))
        assertFalse(invalidDuplicateOptions.isValidQuestion())

        val invalidOutOfBoundsIndex = valid.copy(correctOptionIndex = 4)
        assertFalse(invalidOutOfBoundsIndex.isValidQuestion())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `verify 5-level difficulty unlock and strict see curriculum scoping`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = StudyNovaDatabase.getDatabase(context, TestScope())
        val repo = StudyNovaRepository(
            dao = db.studyNovaDao(),
            context = context,
            firestoreSync = null,
            activeUserId = "test_user_see",
            isGuestMode = true
        )

        // Verify SEE materials & questions never leak CBSE Grade 11-12 calculus
        val seeMaterials = repo.getMaterialsForCurriculum(Curriculum.NEPAL_SEE).first()
        assertTrue(seeMaterials.none { it.title.contains("Calculus", ignoreCase = true) })

        val seeSubjects = repo.getSubjectsForCurriculum(Curriculum.NEPAL_SEE).first()
        assertEquals(7, seeSubjects.size)

        val seeQuestions = repo.getAllQuestions(Curriculum.NEPAL_SEE)
        assertTrue(seeQuestions.isNotEmpty())
        assertTrue(seeQuestions.none { it.topic.contains("Derivatives", ignoreCase = true) })

        // < 80% on Level 1 does NOT unlock Level 2
        val failAttempt = repo.saveQuizResult(
            subjectId = "see_g10_comp_math",
            subjectName = "Compulsory Mathematics",
            difficultyLevel = 1,
            total = 5,
            correct = 3,
            weakTopics = listOf("Sets"),
            strongTopics = listOf("Compound Interest"),
            timeSeconds = 90
        )
        assertFalse(failAttempt.unlockedNextLevel)
        assertEquals(1, db.studyNovaDao().getSubjectProgress("test_user_see", "see_g10_comp_math")?.unlockedLevel)

        // >= 80% on Level 1 unlocks Level 2
        val passAttempt = repo.saveQuizResult(
            subjectId = "see_g10_comp_math",
            subjectName = "Compulsory Mathematics",
            difficultyLevel = 1,
            total = 5,
            correct = 4,
            weakTopics = listOf(),
            strongTopics = listOf("Sets", "Mensuration"),
            timeSeconds = 75
        )
        assertTrue(passAttempt.unlockedNextLevel)
        assertEquals(2, db.studyNovaDao().getSubjectProgress("test_user_see", "see_g10_comp_math")?.unlockedLevel)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `verify nepali unlock isolation and strict non-repeating questions across levels`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = StudyNovaDatabase.getDatabase(context, TestScope())
        val repo = StudyNovaRepository(
            dao = db.studyNovaDao(),
            context = context,
            firestoreSync = null,
            activeUserId = "test_user_nepali_iso",
            isGuestMode = true
        )

        // Level 1 in Nepali must return ONLY Level 1 Nepali questions, never stealing Level 2
        val l1Questions = repo.getNextRoundQuestions(
            subjectId = "see_g10_nepali",
            isMockExam = false,
            seenQuestionIds = emptySet(),
            count = 5,
            curriculum = Curriculum.NEPAL_SEE,
            difficultyLevel = 1
        )
        assertTrue(l1Questions.isNotEmpty())
        assertTrue(l1Questions.all { it.subjectId == "see_g10_nepali" && it.difficultyLevel == 1 })

        // Passing Level 1 in Nepali unlocks Level 2 ONLY for Nepali, leaving Comp Math untouched
        val passNepaliL1 = repo.saveQuizResult(
            subjectId = "see_g10_nepali",
            subjectName = "Compulsory Nepali",
            difficultyLevel = 1,
            total = 5,
            correct = 5,
            weakTopics = emptyList(),
            strongTopics = listOf("व्याकरण: पदवर्ग पहिचान"),
            timeSeconds = 60
        )
        assertTrue(passNepaliL1.unlockedNextLevel)
        val nepaliProgress = db.studyNovaDao().getSubjectProgress("test_user_nepali_iso", "see_g10_nepali")
        assertEquals("Compulsory Nepali", nepaliProgress?.subjectName)
        assertEquals(2, nepaliProgress?.unlockedLevel)
        val mathProgress = db.studyNovaDao().getSubjectProgress("test_user_nepali_iso", "see_g10_comp_math")
        assertEquals(null, mathProgress)

        // Level 2 in Nepali must return ONLY unseen Level 2 questions (never repeating Level 1)
        val l2Questions = repo.getNextRoundQuestions(
            subjectId = "see_g10_nepali",
            isMockExam = false,
            seenQuestionIds = emptySet(),
            count = 5,
            curriculum = Curriculum.NEPAL_SEE,
            difficultyLevel = 2
        )
        assertTrue(l2Questions.isNotEmpty())
        assertTrue(l2Questions.all { it.subjectId == "see_g10_nepali" && it.difficultyLevel == 2 })
        val l1Hashes = l1Questions.map { it.normalizedPromptHash() }.toSet()
        assertTrue(l2Questions.none { it.normalizedPromptHash() in l1Hashes })

        // Re-requesting Level 2 after Level 2 seed was seen must NOT recycle old seed questions
        val l2RepeatLocal = repo.getNextRoundQuestions(
            subjectId = "see_g10_nepali",
            isMockExam = false,
            seenQuestionIds = emptySet(),
            count = 5,
            curriculum = Curriculum.NEPAL_SEE,
            difficultyLevel = 2
        )
        assertTrue(l2RepeatLocal.isEmpty())
    }
}
