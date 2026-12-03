package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import com.example.data.local.StudyNovaDao
import com.example.data.model.Assignment
import com.example.data.model.COMPREHENSIVE_SEED_QUESTIONS
import com.example.data.model.CompletedChapterEntity
import com.example.data.model.Curriculum
import com.example.data.model.DailyStudyRecommendation
import com.example.data.model.Flashcard
import com.example.data.model.NEPAL_SEE_SEED_QUESTIONS
import com.example.data.model.OFFICIAL_NEPAL_SEE_COURSES
import com.example.data.model.PomodoroSession
import com.example.data.model.Priority
import com.example.data.model.QuizQuestion
import com.example.data.model.QuizResult
import com.example.data.model.SeenQuestionEntity
import com.example.data.model.StudentProfile
import com.example.data.model.StudyMaterial
import com.example.data.model.StudyMode
import com.example.data.model.Subject
import com.example.data.model.SubjectProgressEntity
import com.example.data.model.TutorChatMessageEntity
import com.example.data.model.isValidQuestion
import com.example.data.model.normalizedPromptHash
import com.example.data.model.selectStrictlyUnseenQuestions
import com.example.data.model.withZigzaggedOptions
import com.example.data.remote.GeminiService
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import java.util.UUID

data class QuizRoundBatch(
    val questions: List<QuizQuestion>,
    val offlineNotice: String? = null
)

class StudyNovaRepository(
    private val dao: StudyNovaDao,
    private val context: Context,
    private val firestoreSync: FirestoreSyncRepository? = null,
    val activeUserId: String = "guest_see",
    val isGuestMode: Boolean = activeUserId == "guest_see"
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("zynthorax_prefs_$activeUserId", Context.MODE_PRIVATE)

    // Subjects
    val allSubjects: Flow<List<Subject>> = dao.getAllSubjects()
    fun getSubjectsForCurriculum(curriculum: Curriculum): Flow<List<Subject>> =
        dao.getSubjectsByCurriculum(curriculum.name)

    // Study Materials
    val allMaterials: Flow<List<StudyMaterial>> = dao.getAllMaterials()
    fun getMaterialsForCurriculum(curriculum: Curriculum): Flow<List<StudyMaterial>> =
        dao.getMaterialsByCurriculum(curriculum.name)

    fun getMaterialsBySubject(subjectId: String): Flow<List<StudyMaterial>> =
        dao.getMaterialsBySubject(subjectId)

    fun getMaterialsByCurriculumAndSubject(curriculum: Curriculum, subjectId: String): Flow<List<StudyMaterial>> =
        dao.getMaterialsByCurriculumAndSubject(curriculum.name, subjectId)

    // Flashcards
    val allFlashcards: Flow<List<Flashcard>> = dao.getAllFlashcards()
    fun getFlashcardsForCurriculum(curriculum: Curriculum): Flow<List<Flashcard>> =
        dao.getFlashcardsByCurriculum(curriculum.name)

    fun getFlashcardsBySubject(subjectId: String): Flow<List<Flashcard>> =
        dao.getFlashcardsBySubject(subjectId)

    // Assignments
    val allAssignments: Flow<List<Assignment>> = dao.getAllAssignments()

    // Quiz Results
    val allQuizResults: Flow<List<QuizResult>> = dao.getQuizResultsForUser(activeUserId)

    // Subject Progress (5 Difficulty Levels)
    val subjectProgress: Flow<List<SubjectProgressEntity>> = dao.getSubjectProgressForUser(activeUserId)

    // Completed Chapters
    val completedChapters: Flow<List<CompletedChapterEntity>> = dao.getCompletedChaptersForUser(activeUserId)

    // Tutor Chat History
    val tutorMessages: Flow<List<TutorChatMessageEntity>> = dao.getTutorMessagesForUser(activeUserId)

    // Pomodoro Sessions
    val allPomodoroSessions: Flow<List<PomodoroSession>> = dao.getAllPomodoroSessions()

    private val syncJobs = mutableListOf<Job>()

    fun startCloudSync(
        scope: CoroutineScope,
        firebaseUser: FirebaseUser?,
        onCloudProfileUpdated: (StudentProfile) -> Unit
    ) {
        stopCloudSync()
        val sync = firestoreSync ?: return
        if (isGuestMode || firebaseUser == null) return

        syncJobs += sync.observeStudentProfile().onEach { cloudProfile ->
            if (cloudProfile != null) {
                saveStudentProfileLocalOnly(cloudProfile)
                onCloudProfileUpdated(cloudProfile)
            }
        }.launchIn(scope)

        syncJobs += sync.observeSubjectProgress().onEach { list ->
            list.forEach { dao.upsertSubjectProgress(it) }
        }.launchIn(scope)

        syncJobs += sync.observeCompletedChapters().onEach { list ->
            list.forEach { dao.insertCompletedChapter(it) }
        }.launchIn(scope)

        syncJobs += sync.observeQuizAttempts().onEach { list ->
            list.forEach { dao.insertQuizResult(it) }
        }.launchIn(scope)

        syncJobs += sync.observeTutorMessages().onEach { list ->
            if (list.isNotEmpty()) {
                dao.insertTutorMessages(list)
            }
        }.launchIn(scope)

        syncJobs += sync.observeStudyMaterials().onEach { list ->
            list.forEach { dao.insertMaterial(it) }
        }.launchIn(scope)

        syncJobs += sync.observeFlashcards().onEach { list ->
            if (list.isNotEmpty()) dao.insertFlashcards(list)
        }.launchIn(scope)

        syncJobs += sync.observeAssignments().onEach { list ->
            list.forEach { dao.insertAssignment(it) }
        }.launchIn(scope)
    }

    fun stopCloudSync() {
        syncJobs.forEach { it.cancel() }
        syncJobs.clear()
    }

    suspend fun hydrateSignedInProfile(user: FirebaseUser): StudentProfile {
        val sync = firestoreSync
        val cloudProfile = if (sync != null && !isGuestMode) {
            sync.fetchStudentProfile().getOrNull()
        } else null

        if (cloudProfile != null) {
            saveStudentProfileLocalOnly(cloudProfile)
            val seen = sync?.fetchSeenQuestions()?.getOrNull().orEmpty()
            if (seen.isNotEmpty()) {
                dao.insertSeenQuestions(seen)
            }
            return cloudProfile
        }

        val currentLocal = getStudentProfile()
        val initialProfile = currentLocal.copy(
            userId = user.uid,
            email = user.email.orEmpty(),
            name = user.displayName?.takeIf { it.isNotBlank() } ?: currentLocal.name,
            grade = if (currentLocal.grade.isBlank()) "Grade 10 (SEE)" else currentLocal.grade,
            curriculum = currentLocal.curriculum,
            targetExam = currentLocal.targetExam.ifBlank { "SEE Board Examination" }
        )
        saveStudentProfileLocalOnly(initialProfile)
        sync?.saveStudentProfile(initialProfile)
        return initialProfile
    }

    suspend fun ensureComprehensiveQuestions() {
        val existing = dao.getAllQuestions()
        val seeCount = existing.count { it.curriculumCode == "NEPAL_SEE" }
        if (seeCount < NEPAL_SEE_SEED_QUESTIONS.size) {
            dao.insertQuestions(NEPAL_SEE_SEED_QUESTIONS)
        }
        val cbseCount = existing.count { it.curriculumCode == "CBSE" || it.curriculumCode == "ALL" }
        if (cbseCount < COMPREHENSIVE_SEED_QUESTIONS.size) {
            dao.insertQuestions(COMPREHENSIVE_SEED_QUESTIONS)
        }
    }

    suspend fun getQuestionsForSubject(
        subjectId: String,
        curriculum: Curriculum = Curriculum.NEPAL_SEE
    ): List<QuizQuestion> {
        ensureComprehensiveQuestions()
        val normalized = subjectId.trim().lowercase()
        val curCode = curriculum.name
        val questions = dao.getQuestionsByCurriculumAndSubject(curCode, normalized)
            .filter { it.subjectId.equals(normalized, ignoreCase = true) && it.isValidQuestion() }
        val pool = if (questions.isNotEmpty()) {
            questions
        } else {
            val allSeed = COMPREHENSIVE_SEED_QUESTIONS + NEPAL_SEE_SEED_QUESTIONS
            allSeed.filter {
                it.subjectId.equals(normalized, ignoreCase = true) &&
                    (it.curriculumCode == curCode || it.curriculumCode == "ALL") &&
                    it.isValidQuestion()
            }
        }
        return pool.withZigzaggedOptions()
    }

    suspend fun getAllQuestions(curriculum: Curriculum = Curriculum.NEPAL_SEE): List<QuizQuestion> {
        ensureComprehensiveQuestions()
        val curCode = curriculum.name
        val list = dao.getQuestionsByCurriculum(curCode).filter { it.isValidQuestion() }
        val pool = if (list.isNotEmpty()) {
            list
        } else {
            val allSeed = COMPREHENSIVE_SEED_QUESTIONS + NEPAL_SEE_SEED_QUESTIONS
            allSeed.filter { (it.curriculumCode == curCode || it.curriculumCode == "ALL") && it.isValidQuestion() }
        }
        return pool.withZigzaggedOptions()
    }

    private fun getChapterCatalogForSubject(subjectId: String, curriculum: Curriculum): List<String> {
        if (curriculum == Curriculum.NEPAL_SEE) {
            val course = OFFICIAL_NEPAL_SEE_COURSES.firstOrNull {
                it.id.equals(subjectId, ignoreCase = true)
            }
            if (course != null) {
                return course.units.flatMap { unit ->
                    unit.chapters.map { ch -> "${unit.title}: ${ch.title}" }
                }
            }
        }
        return emptyList()
    }

    private suspend fun getLocalQuestionPool(subjectId: String?, curriculum: Curriculum): List<QuizQuestion> {
        ensureComprehensiveQuestions()
        val curCode = curriculum.name
        val allSeed = COMPREHENSIVE_SEED_QUESTIONS + NEPAL_SEE_SEED_QUESTIONS
        val rawPool = if (!subjectId.isNullOrBlank()) {
            val normalized = subjectId.trim().lowercase()
            val dbQuestions = dao.getQuestionsByCurriculumAndSubject(curCode, normalized)
                .filter { it.subjectId.equals(normalized, ignoreCase = true) && it.isValidQuestion() }
            val seedQuestions = allSeed.filter {
                it.subjectId.equals(normalized, ignoreCase = true) &&
                    (it.curriculumCode == curCode || it.curriculumCode == "ALL") &&
                    it.isValidQuestion()
            }
            (dbQuestions + seedQuestions).distinctBy { it.normalizedPromptHash() }
        } else {
            val dbQuestions = dao.getQuestionsByCurriculum(curCode).filter { it.isValidQuestion() }
            val seedQuestions = allSeed.filter {
                (it.curriculumCode == curCode || it.curriculumCode == "ALL") && it.isValidQuestion()
            }
            (dbQuestions + seedQuestions).distinctBy { it.normalizedPromptHash() }
        }
        return rawPool
    }

    /**
     * Fetches strictly unseen questions for the exact requested subject & difficulty level.
     * Never repeats questions the student has already seen across any previous round or level.
     * Automatically calls GeminiService to generate fresh questions whenever unseen local questions
     * are fewer than [count].
     */
    suspend fun fetchOrGenerateRoundBatch(
        subjectId: String?,
        subjectName: String,
        isMockExam: Boolean,
        seenQuestionIds: Set<String>,
        seenTopics: Set<String> = emptySet(),
        count: Int = 5,
        curriculum: Curriculum = Curriculum.NEPAL_SEE,
        grade: String = "Grade 10 (SEE)",
        difficultyLevel: Int? = null
    ): Result<QuizRoundBatch> {
        return try {
            val curCode = curriculum.name
            val normalizedSubject = subjectId?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            val rawPool = getLocalQuestionPool(normalizedSubject, curriculum)
            val allUserSeenHashes = dao.getAllSeenQuestionHashes(activeUserId).toSet()

            val unseenPool = rawPool.filter {
                it.id !in seenQuestionIds && it.normalizedPromptHash() !in allUserSeenHashes
            }

            // Strictly match exact difficulty level for subject-level quizzes so Level 1
            // never steals Level 2..5 seed questions and Level 2..5 stay distinct.
            val candidatePool = when {
                normalizedSubject != null && difficultyLevel != null ->
                    unseenPool.filter { it.difficultyLevel == difficultyLevel }
                difficultyLevel != null && !isMockExam ->
                    unseenPool.filter { it.difficultyLevel == difficultyLevel }
                else -> unseenPool
            }

            val localPicked = selectStrictlyUnseenQuestions(
                pool = candidatePool,
                count = count,
                excludeIds = seenQuestionIds,
                excludeHashes = allUserSeenHashes,
                excludeTopics = seenTopics
            )

            val finalQuestions = localPicked.toMutableList()
            val needed = count - finalQuestions.size
            var offlineNotice: String? = null

            if (needed > 0) {
                try {
                    val targetSubjectId: String
                    val targetSubjectName: String
                    if (normalizedSubject != null) {
                        targetSubjectId = normalizedSubject
                        targetSubjectName = subjectName
                    } else {
                        val subjectsForCur = dao.getSubjectsByCurriculum(curCode).first()
                        val underUsedSubject = subjectsForCur
                            .shuffled()
                            .minByOrNull { sub -> finalQuestions.count { it.subjectId.equals(sub.id, ignoreCase = true) } }
                        targetSubjectId = underUsedSubject?.id
                            ?: if (curriculum == Curriculum.NEPAL_SEE) "see_g10_comp_math" else "math"
                        targetSubjectName = underUsedSubject?.name ?: subjectName
                    }

                    val effectiveLevel = difficultyLevel ?: if (isMockExam) (1..5).random() else 1
                    val existingForTarget = getLocalQuestionPool(targetSubjectId, curriculum)
                    val targetSeenHashes = (
                        allUserSeenHashes +
                            finalQuestions.map { it.normalizedPromptHash() }
                        ).toSet()
                    val seenPromptsSample = existingForTarget
                        .filter { it.normalizedPromptHash() in targetSeenHashes }
                        .takeLast(40)
                        .map { it.questionText }
                    val recentSeenTopics = dao.getRecentSeenTopics(activeUserId, targetSubjectId, 30)
                    val combinedCoveredTopics = (seenTopics + recentSeenTopics + finalQuestions.map { it.topic }).distinct()
                    val chapterCatalog = getChapterCatalogForSubject(targetSubjectId, curriculum)

                    val batchToGenerate = maxOf(needed, 5)
                    val aiGenerated = GeminiService.generateQuizQuestions(
                        subjectId = targetSubjectId,
                        subjectName = targetSubjectName,
                        curriculum = curriculum,
                        grade = grade,
                        difficultyLevel = effectiveLevel,
                        topicsCovered = combinedCoveredTopics,
                        chapterCatalog = chapterCatalog,
                        seenHashes = targetSeenHashes,
                        seenPromptsSample = seenPromptsSample,
                        count = batchToGenerate
                    )

                    if (aiGenerated.isNotEmpty()) {
                        dao.insertQuestions(aiGenerated)
                        val takenFromAi = aiGenerated
                            .filter { q ->
                                q.normalizedPromptHash() !in targetSeenHashes &&
                                    finalQuestions.none { it.normalizedPromptHash() == q.normalizedPromptHash() }
                            }
                            .take(needed)
                        finalQuestions.addAll(takenFromAi)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (aiErr: Exception) {
                    if (finalQuestions.isEmpty()) {
                        return Result.failure(aiErr)
                    }
                    offlineNotice = "Loaded ${finalQuestions.size} unseen syllabus question(s). Connect to internet for more AI questions."
                }
            }

            if (finalQuestions.isEmpty()) {
                return Result.failure(
                    IllegalStateException("No unseen questions available right now. Check your connection and tap Retry.")
                )
            }

            val zigzagged = finalQuestions.take(count).withZigzaggedOptions()
            recordQuestionsSeen(
                defaultSubjectKey = normalizedSubject ?: "mock_${curCode.lowercase()}",
                questions = zigzagged,
                answeredCorrectly = false
            )
            Result.success(QuizRoundBatch(questions = zigzagged, offlineNotice = offlineNotice))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Local-only strict non-repeating selector (never recycles already seen questions).
     */
    suspend fun getNextRoundQuestions(
        subjectId: String?,
        isMockExam: Boolean,
        seenQuestionIds: Set<String>,
        seenTopics: Set<String> = emptySet(),
        count: Int = 5,
        curriculum: Curriculum = Curriculum.NEPAL_SEE,
        difficultyLevel: Int? = null
    ): List<QuizQuestion> {
        val curCode = curriculum.name
        val normalizedSubject = subjectId?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        val rawPool = getLocalQuestionPool(normalizedSubject, curriculum)
        val allUserSeenHashes = dao.getAllSeenQuestionHashes(activeUserId).toSet()

        val unseenPool = rawPool.filter {
            it.id !in seenQuestionIds && it.normalizedPromptHash() !in allUserSeenHashes
        }
        val orderedPool = when {
            normalizedSubject != null && difficultyLevel != null ->
                unseenPool.filter { it.difficultyLevel == difficultyLevel }
            difficultyLevel != null && !isMockExam ->
                unseenPool.filter { it.difficultyLevel == difficultyLevel }
            else -> unseenPool
        }

        val chosen = selectStrictlyUnseenQuestions(
            pool = orderedPool,
            count = count,
            excludeIds = seenQuestionIds,
            excludeHashes = allUserSeenHashes,
            excludeTopics = seenTopics
        )

        recordQuestionsSeen(
            defaultSubjectKey = normalizedSubject ?: "mock_${curCode.lowercase()}",
            questions = chosen,
            answeredCorrectly = false
        )
        return chosen
    }

    suspend fun generateAiQuizQuestions(
        subjectId: String,
        subjectName: String,
        curriculum: Curriculum,
        grade: String,
        difficultyLevel: Int = 1,
        topicsCovered: List<String> = emptyList(),
        count: Int = 5
    ): Result<List<QuizQuestion>> {
        return try {
            val normalizedSubject = subjectId.trim().lowercase()
            val existingForSubject = getLocalQuestionPool(normalizedSubject, curriculum)
            val allUserSeenHashes = dao.getAllSeenQuestionHashes(activeUserId).toSet()
            val seenHashes = (
                dao.getSeenQuestionHashes(activeUserId, normalizedSubject) +
                    allUserSeenHashes
                ).toSet()
            val samplePrompts = existingForSubject
                .filter { it.normalizedPromptHash() in seenHashes }
                .takeLast(40)
                .map { it.questionText }
            val recentSeenTopics = dao.getRecentSeenTopics(activeUserId, normalizedSubject, 30)
            val combinedCoveredTopics = (topicsCovered + recentSeenTopics).distinct()
            val chapterCatalog = getChapterCatalogForSubject(normalizedSubject, curriculum)

            val generated = GeminiService.generateQuizQuestions(
                subjectId = normalizedSubject,
                subjectName = subjectName,
                curriculum = curriculum,
                grade = grade,
                difficultyLevel = difficultyLevel,
                topicsCovered = combinedCoveredTopics,
                chapterCatalog = chapterCatalog,
                seenHashes = seenHashes,
                seenPromptsSample = samplePrompts,
                count = count
            )

            dao.insertQuestions(generated)
            val selected = generated.take(count)
            recordQuestionsSeen(normalizedSubject, selected, answeredCorrectly = false)
            Result.success(selected)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun recordQuestionsSeen(
        defaultSubjectKey: String,
        questions: List<QuizQuestion>,
        answeredCorrectly: Boolean
    ) {
        if (questions.isEmpty()) return
        val entities = questions.map { q ->
            val hash = q.normalizedPromptHash()
            val subKey = q.subjectId.trim().lowercase().ifBlank { defaultSubjectKey }
            SeenQuestionEntity(
                id = "${activeUserId}_$hash",
                userId = activeUserId,
                subjectId = subKey,
                questionHash = hash,
                difficultyLevel = q.difficultyLevel.coerceIn(1, 5),
                topic = q.topic,
                answeredCorrectly = answeredCorrectly
            )
        }
        dao.insertSeenQuestions(entities)
        if (!isGuestMode) {
            entities.forEach { firestoreSync?.recordSeenQuestion(it) }
        }
    }

    suspend fun addMaterialFromText(
        title: String,
        subjectId: String,
        content: String,
        curriculumCode: String = getStudentProfile().curriculum.name,
        grade: String = getStudentProfile().grade,
        tags: List<String> = emptyList(),
        sourceName: String = "Uploaded Note"
    ): Pair<StudyMaterial, String?> {
        val curriculum = try { Curriculum.valueOf(curriculumCode) } catch (_: Exception) { Curriculum.NEPAL_SEE }
        var aiWarning: String? = null
        val analysis = try {
            GeminiService.analyzeStudyMaterial(content, subjectId, curriculum, grade)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            aiWarning = e.localizedMessage ?: "Saved note locally; AI summarization could not connect right now."
            null
        }

        val matId = UUID.randomUUID().toString()
        val material = StudyMaterial(
            id = matId,
            subjectId = subjectId,
            title = title.ifBlank { "Study Note - ${System.currentTimeMillis() % 1000}" },
            originalText = content,
            summary = analysis?.summary ?: content.trim().take(240),
            keyPoints = analysis?.keyPoints ?: emptyList(),
            formulas = analysis?.formulas ?: emptyList(),
            mindMapNodesJson = analysis?.mindMapNodesJson ?: "",
            tags = tags,
            sourceName = sourceName,
            curriculumCode = curriculum.name
        )
        dao.insertMaterial(material)
        if (!isGuestMode) {
            firestoreSync?.saveStudyMaterial(material)
        }

        val flashcards = analysis?.flashcards.orEmpty().map { fc ->
            Flashcard(
                id = UUID.randomUUID().toString(),
                materialId = matId,
                subjectId = subjectId,
                front = fc.front,
                back = fc.back,
                hint = fc.hint,
                curriculumCode = curriculum.name
            )
        }
        if (flashcards.isNotEmpty()) {
            dao.insertFlashcards(flashcards)
            if (!isGuestMode) {
                flashcards.forEach { firestoreSync?.saveFlashcard(it) }
            }
        }

        return material to aiWarning
    }

    suspend fun toggleBookmark(material: StudyMaterial) {
        val updated = material.copy(isBookmarked = !material.isBookmarked, timestamp = System.currentTimeMillis())
        dao.updateMaterial(updated)
        if (!isGuestMode) {
            firestoreSync?.saveStudyMaterial(updated)
        }
    }

    suspend fun deleteMaterial(material: StudyMaterial) {
        dao.deleteMaterial(material)
        if (!isGuestMode) {
            firestoreSync?.deleteStudyMaterial(material.id)
        }
    }

    suspend fun updateFlashcardReview(card: Flashcard, rating: Int) {
        val newInterval = when (rating) {
            1 -> 1
            2 -> (card.intervalDays * 1.2f).toInt().coerceAtLeast(1)
            3 -> (card.intervalDays * 2.0f).toInt().coerceAtLeast(2)
            else -> (card.intervalDays * 2.5f).toInt().coerceAtLeast(4)
        }
        val nextReview = System.currentTimeMillis() + (newInterval.toLong() * 24 * 60 * 60 * 1000)
        val updated = card.copy(
            intervalDays = newInterval,
            repetitions = card.repetitions + 1,
            lastReviewedTimestamp = System.currentTimeMillis(),
            nextReviewTimestamp = nextReview
        )
        dao.updateFlashcard(updated)
        if (!isGuestMode) {
            firestoreSync?.saveFlashcard(updated)
        }
    }

    suspend fun setSubjectDifficultyLevel(subjectId: String, subjectName: String, level: Int) {
        val existing = dao.getSubjectProgress(activeUserId, subjectId)
            ?: SubjectProgressEntity(
                id = "${activeUserId}_$subjectId",
                userId = activeUserId,
                subjectId = subjectId,
                subjectName = subjectName
            )
        val clamped = level.coerceIn(1, existing.unlockedLevel.coerceIn(1, 5))
        val updated = existing.copy(
            subjectName = subjectName.ifBlank { existing.subjectName },
            currentLevel = clamped,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertSubjectProgress(updated)
        if (!isGuestMode) {
            firestoreSync?.saveSubjectProgress(updated)
        }
    }

    suspend fun markChapterCompleted(
        subjectId: String,
        subjectName: String,
        chapterId: String,
        chapterTitle: String
    ) {
        val chapterEntity = CompletedChapterEntity(
            id = "${activeUserId}_$chapterId",
            userId = activeUserId,
            subjectId = subjectId,
            chapterId = chapterId,
            chapterTitle = chapterTitle
        )
        dao.insertCompletedChapter(chapterEntity)
        if (!isGuestMode) {
            firestoreSync?.saveCompletedChapter(chapterEntity)
        }

        val completedCount = dao.getCompletedChaptersBySubject(activeUserId, subjectId).size
        val existing = dao.getSubjectProgress(activeUserId, subjectId)
            ?: SubjectProgressEntity(
                id = "${activeUserId}_$subjectId",
                userId = activeUserId,
                subjectId = subjectId,
                subjectName = subjectName
            )
        val updatedProgress = existing.copy(
            subjectName = subjectName.ifBlank { existing.subjectName },
            chaptersCompleted = completedCount,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertSubjectProgress(updatedProgress)
        if (!isGuestMode) {
            firestoreSync?.saveSubjectProgress(updatedProgress)
        }

        val profile = getStudentProfile()
        saveStudentProfile(profile.copy(points = profile.points + 25))
    }

    suspend fun saveQuizResult(
        subjectId: String,
        subjectName: String = subjectId,
        difficultyLevel: Int = 1,
        total: Int,
        correct: Int,
        weakTopics: List<String>,
        strongTopics: List<String>,
        timeSeconds: Int
    ): QuizResult {
        val accuracy = if (total > 0) (correct * 100) / total else 0
        val existing = dao.getSubjectProgress(activeUserId, subjectId)
            ?: SubjectProgressEntity(
                id = "${activeUserId}_$subjectId",
                userId = activeUserId,
                subjectId = subjectId,
                subjectName = subjectName
            )

        val shouldUnlockNext = accuracy >= 80 &&
            difficultyLevel >= existing.unlockedLevel &&
            existing.unlockedLevel < 5
        val newUnlocked = if (shouldUnlockNext) (difficultyLevel + 1).coerceAtMost(5) else existing.unlockedLevel
        val newCurrent = if (shouldUnlockNext) newUnlocked else difficultyLevel.coerceIn(1, newUnlocked)

        val newTotalAnswered = existing.totalQuestionsAnswered + total
        val newTotalCorrect = existing.totalCorrect + correct
        val newAverage = if (newTotalAnswered > 0) (newTotalCorrect * 100) / newTotalAnswered else accuracy
        val mergedWeak = (existing.weakTopics + weakTopics).distinct().filter { it !in strongTopics }.take(15)
        val mergedStrong = (existing.strongTopics + strongTopics).distinct().take(15)

        val updatedProgress = existing.copy(
            subjectName = subjectName.ifBlank { existing.subjectName },
            unlockedLevel = newUnlocked,
            currentLevel = newCurrent,
            testsCompleted = existing.testsCompleted + 1,
            totalQuestionsAnswered = newTotalAnswered,
            totalCorrect = newTotalCorrect,
            bestScore = maxOf(existing.bestScore, accuracy),
            averageAccuracy = newAverage,
            weakTopics = mergedWeak,
            strongTopics = mergedStrong,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertSubjectProgress(updatedProgress)
        if (!isGuestMode) {
            firestoreSync?.saveSubjectProgress(updatedProgress)
        }

        val result = QuizResult(
            id = UUID.randomUUID().toString(),
            subjectId = subjectId,
            totalQuestions = total,
            correctAnswers = correct,
            accuracyPercentage = accuracy,
            weakTopics = weakTopics,
            strongTopics = strongTopics,
            timeTakenSeconds = timeSeconds,
            userId = activeUserId,
            difficultyLevel = difficultyLevel,
            unlockedNextLevel = shouldUnlockNext
        )
        dao.insertQuizResult(result)
        if (!isGuestMode) {
            firestoreSync?.saveQuizAttempt(result)
        }

        val profile = getStudentProfile()
        saveStudentProfile(
            profile.copy(
                points = profile.points + (correct * 15) + if (shouldUnlockNext) 50 else 10,
                totalStudyMinutes = profile.totalStudyMinutes + (timeSeconds / 60).coerceAtLeast(2)
            )
        )
        return result
    }

    suspend fun saveTutorMessage(entity: TutorChatMessageEntity) {
        dao.insertTutorMessage(entity)
        if (!isGuestMode) {
            firestoreSync?.saveTutorMessage(entity)
        }
    }

    suspend fun clearTutorMessages() {
        dao.clearTutorMessagesForUser(activeUserId)
        if (!isGuestMode) {
            firestoreSync?.clearTutorMessages()
        }
    }

    suspend fun savePomodoroSession(durationMinutes: Int, subjectId: String, label: String) {
        val session = PomodoroSession(
            id = UUID.randomUUID().toString(),
            durationMinutes = durationMinutes,
            subjectId = subjectId,
            label = label
        )
        dao.insertPomodoroSession(session)
        if (!isGuestMode) {
            firestoreSync?.savePomodoroSession(session)
        }

        val profile = getStudentProfile()
        saveStudentProfile(
            profile.copy(
                totalStudyMinutes = profile.totalStudyMinutes + durationMinutes,
                points = profile.points + (durationMinutes * 2)
            )
        )
    }

    suspend fun addAssignment(title: String, subjectId: String, dueMillis: Long, priority: Priority, notes: String) {
        val item = Assignment(
            id = UUID.randomUUID().toString(),
            title = title,
            subjectId = subjectId,
            dueTimestamp = dueMillis,
            priority = priority,
            notes = notes
        )
        dao.insertAssignment(item)
        if (!isGuestMode) {
            firestoreSync?.saveAssignment(item)
        }
    }

    suspend fun toggleAssignment(assignment: Assignment) {
        val updated = assignment.copy(isCompleted = !assignment.isCompleted)
        dao.updateAssignment(updated)
        if (!isGuestMode) {
            firestoreSync?.saveAssignment(updated)
        }
    }

    suspend fun deleteAssignment(assignment: Assignment) {
        dao.deleteAssignment(assignment)
        if (!isGuestMode) {
            firestoreSync?.deleteAssignment(assignment.id)
        }
    }

    suspend fun askAiTutorStream(
        message: String,
        mode: StudyMode,
        subjectName: String?,
        curriculum: Curriculum,
        grade: String,
        notesContext: String? = null,
        language: String = "English",
        bitmap: Bitmap? = null,
        onStreamingChunk: (String) -> Unit = {}
    ): Result<String> {
        return try {
            val reply = GeminiService.askTutorStream(
                userMessage = message,
                mode = mode,
                subjectName = subjectName,
                curriculum = curriculum,
                grade = grade,
                notesContext = notesContext,
                language = language,
                bitmap = bitmap,
                onStreamingChunk = onStreamingChunk
            )
            Result.success(reply)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getStudentProfile(): StudentProfile {
        val name = prefs.getString("user_name", "SEE Scholar") ?: "SEE Scholar"
        val email = prefs.getString("user_email", "") ?: ""
        val grade = prefs.getString("user_grade", "Grade 10 (SEE)") ?: "Grade 10 (SEE)"
        val curName = prefs.getString("user_curriculum", Curriculum.NEPAL_SEE.name) ?: Curriculum.NEPAL_SEE.name
        val curriculum = try { Curriculum.valueOf(curName) } catch (_: Exception) { Curriculum.NEPAL_SEE }
        val targetExam = prefs.getString("user_target_exam", "SEE Board Examination") ?: "SEE Board Examination"
        val examDateMillis = prefs.getLong("user_exam_date", System.currentTimeMillis() + (38L * 24 * 60 * 60 * 1000))
        val dailyGoal = prefs.getInt("user_daily_goal", 60)
        val style = prefs.getString("user_style", "Visual & Step-by-Step") ?: "Visual & Step-by-Step"
        val streak = prefs.getInt("user_streak", 1)
        val minutes = prefs.getInt("user_minutes", 0)
        val points = prefs.getInt("user_points", 0)
        val theme = prefs.getString("user_theme", "Claude Warm") ?: "Claude Warm"
        val challenges = prefs.getBoolean("user_challenges", true)
        val sounds = prefs.getBoolean("user_sounds", true)
        val language = prefs.getString("user_lang", "English") ?: "English"
        val voiceType = prefs.getString("user_voice_type", "Natural Warm") ?: "Natural Warm"
        val voicePitch = prefs.getFloat("user_voice_pitch", 1.0f)
        val voiceSpeed = prefs.getFloat("user_voice_speed", 1.0f)

        return StudentProfile(
            userId = activeUserId,
            email = email,
            name = name,
            grade = grade,
            curriculum = curriculum,
            targetExam = targetExam,
            examDateMillis = examDateMillis,
            dailyStudyGoalMinutes = dailyGoal,
            preferredLearningStyle = style,
            streakDays = streak,
            totalStudyMinutes = minutes,
            points = points,
            themePalette = theme,
            friendlyChallengesEnabled = challenges,
            soundEffectsEnabled = sounds,
            selectedLanguage = language,
            voiceType = voiceType,
            voicePitch = voicePitch,
            voiceSpeed = voiceSpeed
        )
    }

    fun saveStudentProfileLocalOnly(profile: StudentProfile) {
        prefs.edit()
            .putString("user_name", profile.name)
            .putString("user_email", profile.email)
            .putString("user_grade", profile.grade)
            .putString("user_curriculum", profile.curriculum.name)
            .putString("user_target_exam", profile.targetExam)
            .putLong("user_exam_date", profile.examDateMillis)
            .putInt("user_daily_goal", profile.dailyStudyGoalMinutes)
            .putString("user_style", profile.preferredLearningStyle)
            .putInt("user_streak", profile.streakDays)
            .putInt("user_minutes", profile.totalStudyMinutes)
            .putInt("user_points", profile.points)
            .putString("user_theme", profile.themePalette)
            .putBoolean("user_challenges", profile.friendlyChallengesEnabled)
            .putBoolean("user_sounds", profile.soundEffectsEnabled)
            .putString("user_lang", profile.selectedLanguage)
            .putString("user_voice_type", profile.voiceType)
            .putFloat("user_voice_pitch", profile.voicePitch)
            .putFloat("user_voice_speed", profile.voiceSpeed)
            .apply()
    }

    suspend fun saveStudentProfile(profile: StudentProfile) {
        saveStudentProfileLocalOnly(profile)
        if (!isGuestMode) {
            firestoreSync?.saveStudentProfile(profile.copy(userId = activeUserId))
        }
    }

    fun getDailyRecommendations(curriculum: Curriculum = Curriculum.NEPAL_SEE): List<DailyStudyRecommendation> {
        return if (curriculum == Curriculum.NEPAL_SEE) {
            listOf(
                DailyStudyRecommendation(
                    id = "rec_see_1",
                    subjectId = "see_g10_comp_math",
                    subjectName = "Compulsory Mathematics",
                    topicTitle = "Sets: 3-Set Venn Diagram Survey Problems (Group D)",
                    estimatedMinutes = 25,
                    reason = "CDC Model Specification Grid • Tested in Group D (5 marks)",
                    actionType = "Review & Practice",
                    urgencyLevel = Priority.URGENT
                ),
                DailyStudyRecommendation(
                    id = "rec_see_2",
                    subjectId = "see_g10_science_tech",
                    subjectName = "Science and Technology",
                    topicTitle = "Force & Gravity: Free Fall & Variation of g (Group C)",
                    estimatedMinutes = 20,
                    reason = "High SEE examination weightage (6 marks in Unit 1)",
                    actionType = "Practice Test",
                    urgencyLevel = Priority.MEDIUM
                ),
                DailyStudyRecommendation(
                    id = "rec_see_3",
                    subjectId = "see_g10_english",
                    subjectName = "Compulsory English",
                    topicTitle = "Grammar Transformation: Voice & Question Tags (Group A/B)",
                    estimatedMinutes = 15,
                    reason = "CDC Grammar Syllabus • 11 marks guaranteed",
                    actionType = "Quick Revision",
                    urgencyLevel = Priority.LOW
                ),
                DailyStudyRecommendation(
                    id = "rec_see_4",
                    subjectId = "see_g10_nepali",
                    subjectName = "Compulsory Nepali",
                    topicTitle = "नेपाली व्याकरण: पदवर्ग पहिचान र वाच्य परिवर्तन",
                    estimatedMinutes = 20,
                    reason = "SEE बोर्ड परीक्षा अभ्यास • समूह 'क' र 'ख'",
                    actionType = "Practice Test",
                    urgencyLevel = Priority.MEDIUM
                )
            )
        } else {
            listOf(
                DailyStudyRecommendation(
                    id = "rec_1",
                    subjectId = "math",
                    subjectName = "Mathematics",
                    topicTitle = "Calculus: Chain Rule & Implicit Differentiation",
                    estimatedMinutes = 25,
                    reason = "High-yield senior secondary exam topic",
                    actionType = "Review & Practice",
                    urgencyLevel = Priority.URGENT
                ),
                DailyStudyRecommendation(
                    id = "rec_2",
                    subjectId = "physics",
                    subjectName = "Physics",
                    topicTitle = "Newton's 2nd Law & Momentum Collisions",
                    estimatedMinutes = 20,
                    reason = "Core mechanics formulas & collision problems",
                    actionType = "Practice Test",
                    urgencyLevel = Priority.MEDIUM
                ),
                DailyStudyRecommendation(
                    id = "rec_3",
                    subjectId = "chemistry",
                    subjectName = "Chemistry",
                    topicTitle = "Electronegativity Trends & Lewis Structures",
                    estimatedMinutes = 15,
                    reason = "Spaced repetition review due today",
                    actionType = "Quick Revision",
                    urgencyLevel = Priority.LOW
                )
            )
        }
    }

    suspend fun resetAllUserData() {
        dao.clearAllMaterials()
        dao.clearAllFlashcards()
        dao.clearAllAssignments()
        dao.clearAllQuizResults()
        dao.clearAllPomodoroSessions()
        dao.clearSubjectProgressForUser(activeUserId)
        dao.clearSeenQuestionsForUser(activeUserId)
        dao.clearCompletedChaptersForUser(activeUserId)
        dao.clearTutorMessagesForUser(activeUserId)
        prefs.edit().clear().apply()
        if (!isGuestMode) {
            firestoreSync?.resetAllCloudData()
        }
    }
}
