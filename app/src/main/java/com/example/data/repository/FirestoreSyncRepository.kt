package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.Assignment
import com.example.data.model.CompletedChapterEntity
import com.example.data.model.Curriculum
import com.example.data.model.Flashcard
import com.example.data.model.PomodoroSession
import com.example.data.model.Priority
import com.example.data.model.QuizResult
import com.example.data.model.SeenQuestionEntity
import com.example.data.model.StudentProfile
import com.example.data.model.StudyMaterial
import com.example.data.model.SubjectProgressEntity
import com.example.data.model.TutorChatMessageEntity
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val TAG = "FirestoreSyncRepo"

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id)),
        auth = Firebase.auth
    )

    private fun activeUid(): String? = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    private fun sanitizeDocId(raw: String, fallback: String): String {
        val cleaned = raw.trim().replace(Regex("[/\\\\]"), "_").take(128)
        return cleaned.ifBlank { fallback }
    }

    private fun userDocRef(uid: String) = db.collection("users").document(sanitizeDocId(uid, "user"))

    fun observeStudentProfile(): Flow<StudentProfile?> {
        val uid = activeUid() ?: return emptyFlow()
        return userDocRef(uid)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null else documentToStudentProfile(uid, snap)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Profile snapshot listener failed", e)
            }
    }

    suspend fun fetchStudentProfile(): Result<StudentProfile?> = runCatching {
        val uid = activeUid() ?: return@runCatching null
        try {
            val snap = userDocRef(uid).get().await()
            if (!snap.exists()) null else documentToStudentProfile(uid, snap)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.GET, "users/$uid")
        }
    }

    suspend fun saveStudentProfile(profile: StudentProfile): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val path = "users/$uid"
        try {
            val docRef = userDocRef(uid)
            val existing = docRef.get().await()
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "name" to profile.name.trim().ifBlank { "SEE Scholar" }.take(100),
                "email" to profile.email.trim().take(320),
                "grade" to profile.grade.trim().ifBlank { "Grade 10 (SEE)" }.take(60),
                "curriculum" to profile.curriculum.name.take(40),
                "targetExam" to profile.targetExam.trim().take(120),
                "examDateMillis" to profile.examDateMillis,
                "dailyStudyGoalMinutes" to profile.dailyStudyGoalMinutes.coerceIn(0, 1440),
                "streakDays" to profile.streakDays.coerceIn(0, 36500),
                "points" to profile.points.coerceAtLeast(0),
                "totalStudyMinutes" to profile.totalStudyMinutes.coerceAtLeast(0),
                "preferredLearningStyle" to profile.preferredLearningStyle.trim().ifBlank { "Visual & Step-by-Step" }.take(80),
                "themePalette" to profile.themePalette.trim().ifBlank { "Claude Warm" }.take(60),
                "selectedLanguage" to profile.selectedLanguage.trim().ifBlank { "English" }.take(40),
                "voiceType" to profile.voiceType.trim().ifBlank { "Natural Warm" }.take(40),
                "voicePitch" to profile.voicePitch.coerceIn(0.25f, 3.0f).toDouble(),
                "voiceSpeed" to profile.voiceSpeed.coerceIn(0.25f, 3.0f).toDouble(),
                "friendlyChallengesEnabled" to profile.friendlyChallengesEnabled,
                "soundEffectsEnabled" to profile.soundEffectsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    fun observeSubjectProgress(): Flow<List<SubjectProgressEntity>> {
        val uid = activeUid() ?: return emptyFlow()
        return userDocRef(uid)
            .collection("subjectProgress")
            .snapshots()
            .map { querySnap ->
                querySnap.documents.mapNotNull { doc -> documentToSubjectProgress(uid, doc) }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Subject progress listener failed", e)
            }
    }

    suspend fun saveSubjectProgress(progress: SubjectProgressEntity): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val safeSubjectId = sanitizeDocId(progress.subjectId, "general")
        val path = "users/$uid/subjectProgress/$safeSubjectId"
        try {
            val docRef = userDocRef(uid).collection("subjectProgress").document(safeSubjectId)
            val existing = docRef.get().await()
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "subjectId" to safeSubjectId,
                "subjectName" to progress.subjectName.trim().ifBlank { safeSubjectId }.take(100),
                "unlockedLevel" to progress.unlockedLevel.coerceIn(1, 5),
                "currentLevel" to progress.currentLevel.coerceIn(1, 5),
                "testsCompleted" to progress.testsCompleted.coerceAtLeast(0),
                "chaptersCompleted" to progress.chaptersCompleted.coerceAtLeast(0),
                "totalQuestionsAnswered" to progress.totalQuestionsAnswered.coerceAtLeast(0),
                "totalCorrect" to progress.totalCorrect.coerceAtLeast(0),
                "bestScore" to progress.bestScore.coerceIn(0, 100),
                "averageAccuracy" to progress.averageAccuracy.coerceIn(0, 100),
                "weakTopics" to progress.weakTopics.map { it.trim().take(150) }.filter { it.isNotEmpty() }.take(50),
                "strongTopics" to progress.strongTopics.map { it.trim().take(150) }.filter { it.isNotEmpty() }.take(50),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun recordSeenQuestion(seen: SeenQuestionEntity): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val key = sanitizeDocId(seen.questionHash, "q_${System.currentTimeMillis()}")
        val path = "users/$uid/seenQuestions/$key"
        try {
            val docRef = userDocRef(uid).collection("seenQuestions").document(key)
            val existing = docRef.get().await()
            if (existing.exists()) return@runCatching
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "subjectId" to seen.subjectId.trim().ifBlank { "general" }.take(64),
                "questionHash" to seen.questionHash.trim().ifBlank { key }.take(200),
                "difficultyLevel" to seen.difficultyLevel.coerceIn(1, 5),
                "topic" to seen.topic.trim().take(180),
                "answeredCorrectly" to seen.answeredCorrectly,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun fetchSeenQuestions(): Result<List<SeenQuestionEntity>> = runCatching {
        val uid = activeUid() ?: return@runCatching emptyList()
        val path = "users/$uid/seenQuestions"
        try {
            val snap = userDocRef(uid).collection("seenQuestions").get().await()
            snap.documents.mapNotNull { doc ->
                val hash = doc.getString("questionHash")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val subjectId = doc.getString("subjectId") ?: "general"
                SeenQuestionEntity(
                    id = "${uid}_$hash",
                    userId = uid,
                    subjectId = subjectId,
                    questionHash = hash,
                    difficultyLevel = (doc.getLong("difficultyLevel")?.toInt() ?: 1).coerceIn(1, 5),
                    topic = doc.getString("topic") ?: "",
                    answeredCorrectly = doc.getBoolean("answeredCorrectly") ?: false,
                    timestamp = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                        ?: System.currentTimeMillis()
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.LIST, path)
        }
    }

    suspend fun clearSeenQuestionsForSubject(subjectId: String): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val path = "users/$uid/seenQuestions"
        try {
            val snap = userDocRef(uid).collection("seenQuestions")
                .whereEqualTo("subjectId", subjectId)
                .get()
                .await()
            if (snap.isEmpty) return@runCatching
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    fun observeCompletedChapters(): Flow<List<CompletedChapterEntity>> {
        val uid = activeUid() ?: return emptyFlow()
        return userDocRef(uid)
            .collection("completedChapters")
            .snapshots()
            .map { querySnap ->
                querySnap.documents.mapNotNull { doc ->
                    val chapterId = doc.getString("chapterId") ?: return@mapNotNull null
                    val subjectId = doc.getString("subjectId") ?: return@mapNotNull null
                    CompletedChapterEntity(
                        id = "${uid}_$chapterId",
                        userId = uid,
                        subjectId = subjectId,
                        chapterId = chapterId,
                        chapterTitle = doc.getString("chapterTitle") ?: chapterId,
                        timestamp = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                            ?: System.currentTimeMillis()
                    )
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Completed chapters listener failed", e)
            }
    }

    suspend fun saveCompletedChapter(chapter: CompletedChapterEntity): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val key = sanitizeDocId("${chapter.subjectId}_${chapter.chapterId}", "chapter")
        val path = "users/$uid/completedChapters/$key"
        try {
            val docRef = userDocRef(uid).collection("completedChapters").document(key)
            if (docRef.get().await().exists()) return@runCatching
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "subjectId" to chapter.subjectId.trim().ifBlank { "general" }.take(64),
                "chapterId" to chapter.chapterId.trim().ifBlank { key }.take(100),
                "chapterTitle" to chapter.chapterTitle.trim().ifBlank { "Chapter" }.take(200),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    fun observeQuizAttempts(): Flow<List<QuizResult>> {
        val uid = activeUid() ?: return emptyFlow()
        return userDocRef(uid)
            .collection("quizAttempts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { querySnap ->
                querySnap.documents.mapNotNull { doc ->
                    val subjectId = doc.getString("subjectId") ?: return@mapNotNull null
                    val total = (doc.getLong("totalQuestions")?.toInt() ?: 1).coerceAtLeast(1)
                    val score = (doc.getLong("score")?.toInt() ?: 0).coerceAtLeast(0)
                    val accuracy = (doc.getLong("accuracyPercent")?.toInt() ?: 0).coerceIn(0, 100)
                    @Suppress("UNCHECKED_CAST")
                    val weak = (doc.get("weakTopics") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                    @Suppress("UNCHECKED_CAST")
                    val strong = (doc.get("strongTopics") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                    QuizResult(
                        id = doc.id,
                        timestamp = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                            ?: System.currentTimeMillis(),
                        subjectId = subjectId,
                        totalQuestions = total,
                        correctAnswers = score,
                        accuracyPercentage = accuracy,
                        weakTopics = weak,
                        strongTopics = strong,
                        timeTakenSeconds = (doc.getLong("durationSeconds")?.toInt() ?: 0).coerceAtLeast(0),
                        userId = uid,
                        difficultyLevel = (doc.getLong("difficultyLevel")?.toInt() ?: 1).coerceIn(1, 5),
                        unlockedNextLevel = doc.getBoolean("unlockedNextLevel") ?: false
                    )
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Quiz attempts listener failed", e)
            }
    }

    suspend fun saveQuizAttempt(result: QuizResult): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val attemptId = sanitizeDocId(result.id, "attempt_${System.currentTimeMillis()}")
        val path = "users/$uid/quizAttempts/$attemptId"
        try {
            val docRef = userDocRef(uid).collection("quizAttempts").document(attemptId)
            if (docRef.get().await().exists()) return@runCatching
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "subjectId" to result.subjectId.trim().ifBlank { "general" }.take(64),
                "difficultyLevel" to result.difficultyLevel.coerceIn(1, 5),
                "score" to result.correctAnswers.coerceAtLeast(0),
                "totalQuestions" to result.totalQuestions.coerceIn(1, 100),
                "accuracyPercent" to result.accuracyPercentage.coerceIn(0, 100),
                "unlockedNextLevel" to result.unlockedNextLevel,
                "weakTopics" to result.weakTopics.map { it.trim().take(150) }.filter { it.isNotEmpty() }.take(50),
                "strongTopics" to result.strongTopics.map { it.trim().take(150) }.filter { it.isNotEmpty() }.take(50),
                "durationSeconds" to result.timeTakenSeconds.coerceIn(0, 86400),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    fun observeTutorMessages(): Flow<List<TutorChatMessageEntity>> {
        val uid = activeUid() ?: return emptyFlow()
        return userDocRef(uid)
            .collection("tutorMessages")
            .orderBy("timestampMillis", Query.Direction.ASCENDING)
            .snapshots()
            .map { querySnap ->
                querySnap.documents.mapNotNull { doc ->
                    val text = doc.getString("text")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    TutorChatMessageEntity(
                        id = doc.id,
                        userId = uid,
                        isUser = doc.getBoolean("isUser") ?: false,
                        text = text,
                        timestamp = doc.getLong("timestampMillis")
                            ?: doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                            ?: System.currentTimeMillis(),
                        modeName = doc.getString("mode") ?: "STEP_BY_STEP",
                        subjectId = doc.getString("subjectId")?.takeIf { it.isNotBlank() },
                        language = doc.getString("language") ?: "English"
                    )
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Tutor messages listener failed", e)
            }
    }

    suspend fun saveTutorMessage(message: TutorChatMessageEntity): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val messageId = sanitizeDocId(message.id, "msg_${System.currentTimeMillis()}")
        val path = "users/$uid/tutorMessages/$messageId"
        try {
            val docRef = userDocRef(uid).collection("tutorMessages").document(messageId)
            if (docRef.get().await().exists()) return@runCatching
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "text" to message.text.trim().ifBlank { " " }.take(30000),
                "isUser" to message.isUser,
                "mode" to message.modeName.trim().ifBlank { "STEP_BY_STEP" }.take(60),
                "subjectId" to (message.subjectId?.trim()?.take(64) ?: ""),
                "language" to message.language.trim().ifBlank { "English" }.take(40),
                "timestampMillis" to message.timestamp,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun clearTutorMessages(): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val path = "users/$uid/tutorMessages"
        try {
            val snap = userDocRef(uid).collection("tutorMessages").get().await()
            if (snap.isEmpty) return@runCatching
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    fun observeStudyMaterials(): Flow<List<StudyMaterial>> {
        val uid = activeUid() ?: return emptyFlow()
        return userDocRef(uid)
            .collection("studyMaterials")
            .snapshots()
            .map { querySnap ->
                querySnap.documents.mapNotNull { doc ->
                    val title = doc.getString("title") ?: return@mapNotNull null
                    val originalText = doc.getString("originalText") ?: return@mapNotNull null
                    @Suppress("UNCHECKED_CAST")
                    val keyPoints = (doc.get("keyPoints") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                    @Suppress("UNCHECKED_CAST")
                    val formulas = (doc.get("formulas") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                    @Suppress("UNCHECKED_CAST")
                    val tags = (doc.get("tags") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                    StudyMaterial(
                        id = doc.id,
                        subjectId = doc.getString("subjectId") ?: "see_g10_comp_math",
                        title = title,
                        originalText = originalText,
                        summary = doc.getString("summary") ?: "",
                        keyPoints = keyPoints,
                        formulas = formulas,
                        mindMapNodesJson = doc.getString("mindMapNodesJson") ?: "",
                        timestamp = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                            ?: System.currentTimeMillis(),
                        isBookmarked = doc.getBoolean("isBookmarked") ?: false,
                        tags = tags,
                        sourceName = doc.getString("sourceName") ?: "Uploaded Note",
                        curriculumCode = doc.getString("curriculumCode") ?: Curriculum.NEPAL_SEE.name
                    )
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Study materials listener failed", e)
            }
    }

    suspend fun saveStudyMaterial(material: StudyMaterial): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val matId = sanitizeDocId(material.id, "mat_${System.currentTimeMillis()}")
        val path = "users/$uid/studyMaterials/$matId"
        try {
            val docRef = userDocRef(uid).collection("studyMaterials").document(matId)
            val existing = docRef.get().await()
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "title" to material.title.trim().ifBlank { "Study Note" }.take(200),
                "subjectId" to material.subjectId.trim().ifBlank { "see_g10_comp_math" }.take(64),
                "curriculumCode" to material.curriculumCode.trim().ifBlank { Curriculum.NEPAL_SEE.name }.take(40),
                "summary" to material.summary.trim().take(10000),
                "originalText" to material.originalText.trim().ifBlank { material.title }.take(60000),
                "sourceName" to material.sourceName.trim().take(120),
                "isBookmarked" to material.isBookmarked,
                "tags" to material.tags.map { it.trim().take(60) }.filter { it.isNotEmpty() }.take(30),
                "formulas" to material.formulas.map { it.trim().take(300) }.filter { it.isNotEmpty() }.take(50),
                "keyPoints" to material.keyPoints.map { it.trim().take(500) }.filter { it.isNotEmpty() }.take(50),
                "mindMapNodesJson" to material.mindMapNodesJson.take(30000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun deleteStudyMaterial(materialId: String): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val matId = sanitizeDocId(materialId, "")
        if (matId.isBlank()) return@runCatching
        val path = "users/$uid/studyMaterials/$matId"
        try {
            userDocRef(uid).collection("studyMaterials").document(matId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    fun observeFlashcards(): Flow<List<Flashcard>> {
        val uid = activeUid() ?: return emptyFlow()
        return userDocRef(uid)
            .collection("flashcards")
            .snapshots()
            .map { querySnap ->
                querySnap.documents.mapNotNull { doc ->
                    val front = doc.getString("front") ?: return@mapNotNull null
                    val back = doc.getString("back") ?: return@mapNotNull null
                    Flashcard(
                        id = doc.id,
                        materialId = doc.getString("materialId") ?: "general",
                        subjectId = doc.getString("subjectId") ?: "see_g10_comp_math",
                        front = front,
                        back = back,
                        hint = doc.getString("hint") ?: "",
                        intervalDays = (doc.getLong("intervalDays")?.toInt() ?: 1).coerceIn(0, 3650),
                        easeFactor = (doc.getDouble("easeFactor")?.toFloat() ?: 2.5f).coerceIn(1.0f, 5.0f),
                        repetitions = (doc.getLong("repetitions")?.toInt() ?: 0).coerceAtLeast(0),
                        nextReviewTimestamp = doc.getLong("nextReviewTimestamp") ?: System.currentTimeMillis(),
                        lastReviewedTimestamp = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                            ?: 0L,
                        curriculumCode = doc.getString("curriculumCode") ?: Curriculum.NEPAL_SEE.name
                    )
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Flashcards listener failed", e)
            }
    }

    suspend fun saveFlashcard(card: Flashcard): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val fcId = sanitizeDocId(card.id, "fc_${System.currentTimeMillis()}")
        val path = "users/$uid/flashcards/$fcId"
        try {
            val docRef = userDocRef(uid).collection("flashcards").document(fcId)
            val existing = docRef.get().await()
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "materialId" to card.materialId.trim().ifBlank { "general" }.take(128),
                "subjectId" to card.subjectId.trim().ifBlank { "see_g10_comp_math" }.take(64),
                "curriculumCode" to card.curriculumCode.trim().ifBlank { Curriculum.NEPAL_SEE.name }.take(40),
                "front" to card.front.trim().ifBlank { "Question" }.take(2000),
                "back" to card.back.trim().ifBlank { "Answer" }.take(5000),
                "hint" to card.hint.trim().take(1000),
                "easeFactor" to card.easeFactor.coerceIn(1.0f, 5.0f).toDouble(),
                "intervalDays" to card.intervalDays.coerceIn(0, 3650),
                "repetitions" to card.repetitions.coerceIn(0, 10000),
                "nextReviewTimestamp" to card.nextReviewTimestamp,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    fun observeAssignments(): Flow<List<Assignment>> {
        val uid = activeUid() ?: return emptyFlow()
        return userDocRef(uid)
            .collection("assignments")
            .snapshots()
            .map { querySnap ->
                querySnap.documents.mapNotNull { doc ->
                    val title = doc.getString("title") ?: return@mapNotNull null
                    val priorityName = doc.getString("priority") ?: Priority.MEDIUM.name
                    val priority = try { Priority.valueOf(priorityName) } catch (_: Exception) { Priority.MEDIUM }
                    Assignment(
                        id = doc.id,
                        title = title,
                        subjectId = doc.getString("subjectId") ?: "see_g10_comp_math",
                        dueTimestamp = doc.getLong("dueTimestamp") ?: System.currentTimeMillis(),
                        priority = priority,
                        isCompleted = doc.getBoolean("isCompleted") ?: false,
                        notes = doc.getString("notes") ?: ""
                    )
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Assignments listener failed", e)
            }
    }

    suspend fun saveAssignment(assignment: Assignment): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val assignId = sanitizeDocId(assignment.id, "asgn_${System.currentTimeMillis()}")
        val path = "users/$uid/assignments/$assignId"
        try {
            val docRef = userDocRef(uid).collection("assignments").document(assignId)
            val existing = docRef.get().await()
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "title" to assignment.title.trim().ifBlank { "Task" }.take(200),
                "subjectId" to assignment.subjectId.trim().ifBlank { "see_g10_comp_math" }.take(64),
                "dueTimestamp" to assignment.dueTimestamp,
                "isCompleted" to assignment.isCompleted,
                "priority" to assignment.priority.name.take(30),
                "notes" to assignment.notes.trim().take(2000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun deleteAssignment(assignmentId: String): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val assignId = sanitizeDocId(assignmentId, "")
        if (assignId.isBlank()) return@runCatching
        val path = "users/$uid/assignments/$assignId"
        try {
            userDocRef(uid).collection("assignments").document(assignId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    suspend fun savePomodoroSession(session: PomodoroSession): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val sessionId = sanitizeDocId(session.id, "pom_${System.currentTimeMillis()}")
        val path = "users/$uid/pomodoroSessions/$sessionId"
        try {
            val docRef = userDocRef(uid).collection("pomodoroSessions").document(sessionId)
            if (docRef.get().await().exists()) return@runCatching
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "durationMinutes" to session.durationMinutes.coerceIn(1, 240),
                "subjectId" to session.subjectId.trim().ifBlank { "see_g10_comp_math" }.take(64),
                "modeLabel" to session.label.trim().ifBlank { "Focus Session" }.take(60),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun resetAllCloudData(): Result<Unit> = runCatching {
        val uid = activeUid() ?: return@runCatching
        val collections = listOf(
            "subjectProgress",
            "seenQuestions",
            "completedChapters",
            "quizAttempts",
            "tutorMessages",
            "studyMaterials",
            "flashcards",
            "assignments",
            "pomodoroSessions"
        )
        try {
            for (col in collections) {
                val snap = userDocRef(uid).collection(col).get().await()
                if (!snap.isEmpty) {
                    val batch = db.batch()
                    snap.documents.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw handleFirestoreError(e, OperationType.DELETE, "users/$uid")
        }
    }

    private fun documentToStudentProfile(uid: String, doc: DocumentSnapshot): StudentProfile {
        val curName = doc.getString("curriculum") ?: Curriculum.NEPAL_SEE.name
        val curriculum = try { Curriculum.valueOf(curName) } catch (_: Exception) { Curriculum.NEPAL_SEE }
        return StudentProfile(
            userId = uid,
            email = doc.getString("email") ?: "",
            name = doc.getString("name") ?: "SEE Scholar",
            grade = doc.getString("grade") ?: "Grade 10 (SEE)",
            curriculum = curriculum,
            targetExam = doc.getString("targetExam") ?: "SEE Board Examination",
            examDateMillis = doc.getLong("examDateMillis") ?: (System.currentTimeMillis() + (38L * 24 * 60 * 60 * 1000)),
            dailyStudyGoalMinutes = (doc.getLong("dailyStudyGoalMinutes")?.toInt() ?: 60).coerceIn(10, 1440),
            preferredLearningStyle = doc.getString("preferredLearningStyle") ?: "Visual & Step-by-Step",
            streakDays = (doc.getLong("streakDays")?.toInt() ?: 1).coerceAtLeast(0),
            totalStudyMinutes = (doc.getLong("totalStudyMinutes")?.toInt() ?: 0).coerceAtLeast(0),
            points = (doc.getLong("points")?.toInt() ?: 0).coerceAtLeast(0),
            themePalette = doc.getString("themePalette") ?: "Claude Warm",
            friendlyChallengesEnabled = doc.getBoolean("friendlyChallengesEnabled") ?: true,
            soundEffectsEnabled = doc.getBoolean("soundEffectsEnabled") ?: true,
            selectedLanguage = doc.getString("selectedLanguage") ?: "English",
            voiceType = doc.getString("voiceType") ?: "Natural Warm",
            voicePitch = (doc.getDouble("voicePitch")?.toFloat() ?: 1.0f).coerceIn(0.25f, 3.0f),
            voiceSpeed = (doc.getDouble("voiceSpeed")?.toFloat() ?: 1.0f).coerceIn(0.25f, 3.0f)
        )
    }

    private fun documentToSubjectProgress(uid: String, doc: DocumentSnapshot): SubjectProgressEntity? {
        val subjectId = doc.getString("subjectId") ?: doc.id
        if (subjectId.isBlank()) return null
        @Suppress("UNCHECKED_CAST")
        val weak = (doc.get("weakTopics") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        @Suppress("UNCHECKED_CAST")
        val strong = (doc.get("strongTopics") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        return SubjectProgressEntity(
            id = "${uid}_$subjectId",
            userId = uid,
            subjectId = subjectId,
            subjectName = doc.getString("subjectName") ?: subjectId,
            unlockedLevel = (doc.getLong("unlockedLevel")?.toInt() ?: 1).coerceIn(1, 5),
            currentLevel = (doc.getLong("currentLevel")?.toInt() ?: 1).coerceIn(1, 5),
            testsCompleted = (doc.getLong("testsCompleted")?.toInt() ?: 0).coerceAtLeast(0),
            chaptersCompleted = (doc.getLong("chaptersCompleted")?.toInt() ?: 0).coerceAtLeast(0),
            totalQuestionsAnswered = (doc.getLong("totalQuestionsAnswered")?.toInt() ?: 0).coerceAtLeast(0),
            totalCorrect = (doc.getLong("totalCorrect")?.toInt() ?: 0).coerceAtLeast(0),
            bestScore = (doc.getLong("bestScore")?.toInt() ?: 0).coerceIn(0, 100),
            averageAccuracy = (doc.getLong("averageAccuracy")?.toInt() ?: 0).coerceIn(0, 100),
            weakTopics = weak,
            strongTopics = strong,
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                ?: System.currentTimeMillis()
        )
    }
}
