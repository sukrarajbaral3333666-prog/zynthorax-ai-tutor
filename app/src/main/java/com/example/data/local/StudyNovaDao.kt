package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Assignment
import com.example.data.model.CompletedChapterEntity
import com.example.data.model.Flashcard
import com.example.data.model.PomodoroSession
import com.example.data.model.QuizQuestion
import com.example.data.model.QuizResult
import com.example.data.model.SeenQuestionEntity
import com.example.data.model.StudyMaterial
import com.example.data.model.Subject
import com.example.data.model.SubjectProgressEntity
import com.example.data.model.TutorChatMessageEntity
import com.example.data.model.UserAccount
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyNovaDao {

    // Users
    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserAccount?

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getUserByUsername(username: String): UserAccount?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserAccount?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserAccount)

    @Update
    suspend fun updateUser(user: UserAccount)

    @Query("SELECT * FROM users ORDER BY lastLoginTimestamp DESC")
    suspend fun getAllUsers(): List<UserAccount>

    // Subjects
    @Query("SELECT * FROM subjects")
    fun getAllSubjects(): Flow<List<Subject>>

    @Query("SELECT * FROM subjects WHERE curriculumCode = :curriculumCode OR curriculumCode = 'ALL'")
    fun getSubjectsByCurriculum(curriculumCode: String): Flow<List<Subject>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<Subject>)

    @Update
    suspend fun updateSubject(subject: Subject)

    @Query("DELETE FROM subjects")
    suspend fun clearAllSubjects()

    // Study Materials / Notes
    @Query("SELECT * FROM study_materials ORDER BY timestamp DESC")
    fun getAllMaterials(): Flow<List<StudyMaterial>>

    @Query("SELECT * FROM study_materials WHERE curriculumCode = :curriculumCode OR curriculumCode = 'ALL' ORDER BY timestamp DESC")
    fun getMaterialsByCurriculum(curriculumCode: String): Flow<List<StudyMaterial>>

    @Query("SELECT * FROM study_materials WHERE subjectId = :subjectId ORDER BY timestamp DESC")
    fun getMaterialsBySubject(subjectId: String): Flow<List<StudyMaterial>>

    @Query("SELECT * FROM study_materials WHERE (curriculumCode = :curriculumCode OR curriculumCode = 'ALL') AND subjectId = :subjectId ORDER BY timestamp DESC")
    fun getMaterialsByCurriculumAndSubject(curriculumCode: String, subjectId: String): Flow<List<StudyMaterial>>

    @Query("SELECT * FROM study_materials WHERE id = :id")
    suspend fun getMaterialById(id: String): StudyMaterial?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaterial(material: StudyMaterial)

    @Update
    suspend fun updateMaterial(material: StudyMaterial)

    @Delete
    suspend fun deleteMaterial(material: StudyMaterial)

    // Flashcards
    @Query("SELECT * FROM flashcards ORDER BY nextReviewTimestamp ASC")
    fun getAllFlashcards(): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE curriculumCode = :curriculumCode OR curriculumCode = 'ALL' ORDER BY nextReviewTimestamp ASC")
    fun getFlashcardsByCurriculum(curriculumCode: String): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE subjectId = :subjectId")
    fun getFlashcardsBySubject(subjectId: String): Flow<List<Flashcard>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcards(cards: List<Flashcard>)

    @Update
    suspend fun updateFlashcard(card: Flashcard)

    @Delete
    suspend fun deleteFlashcard(card: Flashcard)

    // Quiz Questions
    @Query("SELECT * FROM quiz_questions WHERE LOWER(subjectId) = LOWER(:subjectId)")
    suspend fun getQuestionsBySubject(subjectId: String): List<QuizQuestion>

    @Query("SELECT * FROM quiz_questions WHERE (curriculumCode = :curriculumCode OR curriculumCode = 'ALL') AND LOWER(subjectId) = LOWER(:subjectId)")
    suspend fun getQuestionsByCurriculumAndSubject(curriculumCode: String, subjectId: String): List<QuizQuestion>

    @Query("SELECT * FROM quiz_questions")
    suspend fun getAllQuestions(): List<QuizQuestion>

    @Query("SELECT * FROM quiz_questions WHERE curriculumCode = :curriculumCode OR curriculumCode = 'ALL'")
    suspend fun getQuestionsByCurriculum(curriculumCode: String): List<QuizQuestion>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuizQuestion>)

    // Quiz Results
    @Query("SELECT * FROM quiz_results ORDER BY timestamp DESC")
    fun getAllQuizResults(): Flow<List<QuizResult>>

    @Query("SELECT * FROM quiz_results WHERE userId = :userId ORDER BY timestamp DESC")
    fun getQuizResultsForUser(userId: String): Flow<List<QuizResult>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizResult(result: QuizResult)

    // Subject Progress (5 Difficulty Levels)
    @Query("SELECT * FROM subject_progress WHERE userId = :userId")
    fun getSubjectProgressForUser(userId: String): Flow<List<SubjectProgressEntity>>

    @Query("SELECT * FROM subject_progress WHERE userId = :userId AND subjectId = :subjectId LIMIT 1")
    suspend fun getSubjectProgress(userId: String, subjectId: String): SubjectProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubjectProgress(progress: SubjectProgressEntity)

    // Seen Questions Deduplication
    @Query("SELECT questionHash FROM seen_questions WHERE userId = :userId AND LOWER(subjectId) = LOWER(:subjectId)")
    suspend fun getSeenQuestionHashes(userId: String, subjectId: String): List<String>

    @Query("SELECT questionHash FROM seen_questions WHERE userId = :userId")
    suspend fun getAllSeenQuestionHashes(userId: String): List<String>

    @Query("SELECT topic FROM seen_questions WHERE userId = :userId AND LOWER(subjectId) = LOWER(:subjectId) ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentSeenTopics(userId: String, subjectId: String, limit: Int = 30): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeenQuestions(items: List<SeenQuestionEntity>)

    @Query("DELETE FROM seen_questions WHERE userId = :userId AND LOWER(subjectId) = LOWER(:subjectId)")
    suspend fun clearSeenQuestionsForSubject(userId: String, subjectId: String)

    // Completed Chapters
    @Query("SELECT * FROM completed_chapters WHERE userId = :userId ORDER BY timestamp DESC")
    fun getCompletedChaptersForUser(userId: String): Flow<List<CompletedChapterEntity>>

    @Query("SELECT * FROM completed_chapters WHERE userId = :userId AND subjectId = :subjectId")
    suspend fun getCompletedChaptersBySubject(userId: String, subjectId: String): List<CompletedChapterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletedChapter(chapter: CompletedChapterEntity)

    // Tutor Chat Messages
    @Query("SELECT * FROM tutor_messages WHERE userId = :userId ORDER BY timestamp ASC")
    fun getTutorMessagesForUser(userId: String): Flow<List<TutorChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTutorMessage(message: TutorChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTutorMessages(messages: List<TutorChatMessageEntity>)

    @Query("DELETE FROM tutor_messages WHERE userId = :userId")
    suspend fun clearTutorMessagesForUser(userId: String)

    // Assignments
    @Query("SELECT * FROM assignments ORDER BY dueTimestamp ASC")
    fun getAllAssignments(): Flow<List<Assignment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssignment(assignment: Assignment)

    @Update
    suspend fun updateAssignment(assignment: Assignment)

    @Delete
    suspend fun deleteAssignment(assignment: Assignment)

    // Pomodoro Sessions
    @Query("SELECT * FROM pomodoro_sessions ORDER BY timestamp DESC")
    fun getAllPomodoroSessions(): Flow<List<PomodoroSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPomodoroSession(session: PomodoroSession)

    // Clear helpers
    @Query("DELETE FROM study_materials")
    suspend fun clearAllMaterials()

    @Query("DELETE FROM flashcards")
    suspend fun clearAllFlashcards()

    @Query("DELETE FROM assignments")
    suspend fun clearAllAssignments()

    @Query("DELETE FROM quiz_results")
    suspend fun clearAllQuizResults()

    @Query("DELETE FROM pomodoro_sessions")
    suspend fun clearAllPomodoroSessions()

    @Query("DELETE FROM subject_progress WHERE userId = :userId")
    suspend fun clearSubjectProgressForUser(userId: String)

    @Query("DELETE FROM seen_questions WHERE userId = :userId")
    suspend fun clearSeenQuestionsForUser(userId: String)

    @Query("DELETE FROM completed_chapters WHERE userId = :userId")
    suspend fun clearCompletedChaptersForUser(userId: String)
}
