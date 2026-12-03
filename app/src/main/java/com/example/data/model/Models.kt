package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class StudyMode(val title: String, val icon: String, val description: String) {
    STEP_BY_STEP("Step-by-Step", "🎓", "Guides you through the problem with questions and reasoning, never just giving answers away."),
    BEGINNER("Explain Like I'm a Beginner", "🐣", "Explains concepts using everyday analogies, simple language, and zero jargon."),
    TEACH_ME_UNTIL_UNDERSTAND("Teach Until I Understand", "🤝", "Interactive Socratic teaching that explains one key concept at a time and checks your comprehension with mini-questions before moving to the next concept."),
    EXAM_MODE("Exam Prep", "📝", "Emphasizes marking criteria, formal definitions, and high-scoring structures."),
    QUICK_REVISION("Quick Revision", "⚡", "Bullet points, essential formulas, and high-yield summary points."),
    DEEP_LEARNING("Deep Understanding", "🔬", "First principles, proofs, conceptual intuition, and real-world applications."),
    ASK_NOTES("Ask My Notes", "📑", "Grounded strictly in your uploaded materials and revision notes.")
}

enum class Curriculum(val displayName: String, val description: String) {
    NEPAL_SEE("Nepal SEE (CDC)", "Nepal CDC Grade 9-10 Secondary Education Examination curriculum (2078)"),
    CBSE("CBSE (India)", "Central Board of Secondary Education Class 9-12 curriculum"),
    ICSE("ICSE / ISC", "Council for Indian School Certificate Examinations"),
    GCSE("GCSE / A-Levels (UK)", "General Certificate of Secondary Education & Advanced Level"),
    SAT("SAT / ACT (US)", "College readiness & reasoning examination"),
    AP("Advanced Placement (AP)", "College-level high school courses (Calculus, Physics, Bio)"),
    IB("International Baccalaureate (IB)", "IB Diploma Programme syllabus"),
    CUSTOM("Custom / College", "Customized university or regional board curriculum")
}

enum class DifficultyLevel(
    val level: Int,
    val displayName: String,
    val badgeEmoji: String,
    val description: String
) {
    BASIC(1, "Basic", "🌱", "Core definitions, formulas, and foundational concepts"),
    EASY_INTERMEDIATE(2, "Easy-Intermediate", "📘", "Standard textbook exercises and direct applications"),
    INTERMEDIATE(3, "Intermediate", "⚡", "Multi-step reasoning and SEE Group B/C problems"),
    HARD(4, "Hard", "🔥", "Analytical, higher-ability, and Group D problems"),
    EXPERT_CHALLENGE(5, "Expert Challenge", "🏆", "Topper board challenges, proofs, and multi-concept problems");

    companion object {
        fun fromLevel(level: Int): DifficultyLevel =
            entries.firstOrNull { it.level == level } ?: BASIC
    }
}

enum class QuestionFormat(val label: String) {
    MCQ("Multiple Choice"),
    SHORT_ANSWER("Short Answer"),
    LONG_ANSWER("Long Answer"),
    NUMERICAL("Numerical Problem"),
    APPLICATION("Application Based");

    companion object {
        fun fromLabelOrName(raw: String?): QuestionFormat {
            val cleaned = raw?.trim().orEmpty()
            return entries.firstOrNull {
                it.name.equals(cleaned, ignoreCase = true) ||
                    it.label.equals(cleaned, ignoreCase = true)
            } ?: MCQ
        }
    }
}

enum class MasteryLevel {
    UNTOUCHED,
    LEARNING,
    MASTERED
}

enum class QuestionType {
    MCQ,
    SHORT_ANSWER,
    NUMERICAL
}

enum class Priority {
    LOW,
    MEDIUM,
    URGENT
}

@Entity(tableName = "users")
data class UserAccount(
    @PrimaryKey val id: String,
    val email: String,
    val username: String,
    val displayName: String,
    val grade: String = "Grade 10 (SEE)",
    val curriculum: Curriculum = Curriculum.NEPAL_SEE,
    val targetExam: String = "SEE Board Examination",
    val createdTimestamp: Long = System.currentTimeMillis(),
    val lastLoginTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "subjects")
data class Subject(
    @PrimaryKey val id: String,
    val name: String,
    val code: String,
    val iconName: String,
    val colorHex: Long,
    val totalChapters: Int = 0,
    val masteredChapters: Int = 0,
    val description: String = "",
    val curriculumCode: String = "ALL",
    val gradeLevel: String = "Grade 10"
)

@Entity(tableName = "study_materials")
data class StudyMaterial(
    @PrimaryKey val id: String,
    val subjectId: String,
    val title: String,
    val originalText: String,
    val summary: String,
    val keyPoints: List<String>,
    val formulas: List<String>,
    val mindMapNodesJson: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isBookmarked: Boolean = false,
    val tags: List<String> = emptyList(),
    val sourceName: String = "Textbook Note",
    val curriculumCode: String = "ALL"
)

@Entity(tableName = "flashcards")
data class Flashcard(
    @PrimaryKey val id: String,
    val materialId: String,
    val subjectId: String,
    val front: String,
    val back: String,
    val hint: String = "",
    val intervalDays: Int = 1,
    val easeFactor: Float = 2.5f,
    val repetitions: Int = 0,
    val nextReviewTimestamp: Long = System.currentTimeMillis(),
    val lastReviewedTimestamp: Long = 0L,
    val curriculumCode: String = "ALL"
)

@Entity(tableName = "quiz_questions")
data class QuizQuestion(
    @PrimaryKey val id: String,
    val subjectId: String,
    val topic: String,
    val type: QuestionType,
    val questionText: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val explanation: String,
    val hints: List<String>,
    val difficulty: String = "Medium",
    val marks: Int = 1,
    val examGroup: String = "Group A", // "Group A" (1m), "Group B" (2m), "Group C" (4m), "Group D" (5m)
    val scoringRubric: List<String> = emptyList(),
    val modelSolution: String = "",
    val curriculumCode: String = "ALL",
    val difficultyLevel: Int = 1,
    val questionFormat: QuestionFormat = QuestionFormat.MCQ,
    val chapterId: String = ""
)

@Entity(tableName = "quiz_results")
data class QuizResult(
    @PrimaryKey val id: String,
    val timestamp: Long = System.currentTimeMillis(),
    val subjectId: String,
    val totalQuestions: Int,
    val correctAnswers: Int,
    val accuracyPercentage: Int,
    val weakTopics: List<String>,
    val strongTopics: List<String>,
    val timeTakenSeconds: Int,
    val userId: String = "guest_see",
    val difficultyLevel: Int = 1,
    val unlockedNextLevel: Boolean = false
)

@Entity(tableName = "subject_progress")
data class SubjectProgressEntity(
    @PrimaryKey val id: String, // "${userId}_${subjectId}"
    val userId: String,
    val subjectId: String,
    val subjectName: String = "",
    val unlockedLevel: Int = 1,
    val currentLevel: Int = 1,
    val testsCompleted: Int = 0,
    val chaptersCompleted: Int = 0,
    val totalQuestionsAnswered: Int = 0,
    val totalCorrect: Int = 0,
    val bestScore: Int = 0,
    val averageAccuracy: Int = 0,
    val weakTopics: List<String> = emptyList(),
    val strongTopics: List<String> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "seen_questions")
data class SeenQuestionEntity(
    @PrimaryKey val id: String, // "${userId}_${questionHash}"
    val userId: String,
    val subjectId: String,
    val questionHash: String,
    val difficultyLevel: Int = 1,
    val topic: String = "",
    val answeredCorrectly: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "completed_chapters")
data class CompletedChapterEntity(
    @PrimaryKey val id: String, // "${userId}_${chapterId}"
    val userId: String,
    val subjectId: String,
    val chapterId: String,
    val chapterTitle: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "tutor_messages")
data class TutorChatMessageEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val isUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val modeName: String = StudyMode.STEP_BY_STEP.name,
    val subjectId: String? = null,
    val language: String = "English",
    val steps: List<String> = emptyList(),
    val isVoiceGenerated: Boolean = false
)

@Entity(tableName = "assignments")
data class Assignment(
    @PrimaryKey val id: String,
    val title: String,
    val subjectId: String,
    val dueTimestamp: Long,
    val priority: Priority,
    val isCompleted: Boolean = false,
    val notes: String = ""
)

@Entity(tableName = "pomodoro_sessions")
data class PomodoroSession(
    @PrimaryKey val id: String,
    val timestamp: Long = System.currentTimeMillis(),
    val durationMinutes: Int,
    val subjectId: String,
    val label: String,
    val wasCompleted: Boolean = true
)

data class MindMapNode(
    val id: String,
    val label: String,
    val parentId: String? = null,
    val depth: Int = 0,
    val details: String = ""
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val mode: StudyMode = StudyMode.STEP_BY_STEP,
    val steps: List<String> = emptyList(),
    val subjectId: String? = null,
    val language: String = "English",
    val isVoiceGenerated: Boolean = false,
    val isRawView: Boolean = false,
    val imageUri: String? = null,
    val isError: Boolean = false
)

data class StudentProfile(
    val userId: String = "guest_see",
    val email: String = "",
    val name: String = "SEE Scholar",
    val grade: String = "Grade 10 (SEE)",
    val curriculum: Curriculum = Curriculum.NEPAL_SEE,
    val targetExam: String = "SEE Board Examination",
    val examDateMillis: Long = System.currentTimeMillis() + (38L * 24 * 60 * 60 * 1000),
    val dailyStudyGoalMinutes: Int = 60,
    val preferredLearningStyle: String = "Visual & Step-by-Step",
    val streakDays: Int = 1,
    val totalStudyMinutes: Int = 0,
    val points: Int = 0,
    val level: Int = 1,
    val xp: Int = 0,
    val themePalette: String = "Claude Warm",
    val friendlyChallengesEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val selectedLanguage: String = "English",
    val voiceType: String = "Natural Warm",
    val voicePitch: Float = 1.0f,
    val voiceSpeed: Float = 1.0f,
    val country: String = "Nepal",
    val educationBoard: String = "Nepal CDC (SEE)",
    val profileAvatarEmoji: String = "🧑‍🎓",
    val twoFactorEnabled: Boolean = false,
    val subscriptionTier: String = "Zynthorax Free",
    val aiQuestionsRemainingToday: Int = 100,
    val activeSessionCount: Int = 1
)

data class StudyGroupItem(
    val id: String,
    val name: String,
    val subject: String,
    val description: String,
    val memberCount: Int,
    val isJoined: Boolean = false,
    val recentActivity: String = "Active now"
)

data class GroupDiscussionMessage(
    val id: String,
    val author: String,
    val avatarEmoji: String,
    val messageText: String,
    val timestampFormatted: String,
    val isVerifiedTeacher: Boolean = false
)

data class AppNotificationItem(
    val id: String,
    val title: String,
    val message: String,
    val category: String,
    val timestampFormatted: String,
    val isRead: Boolean = false
)

data class SubscriptionPlanInfo(
    val tierName: String,
    val priceLabel: String,
    val isCurrent: Boolean,
    val features: List<String>,
    val aiQuotaLimit: String
)

data class DashboardWidgetConfig(
    val id: String,
    val title: String,
    val isVisible: Boolean = true
)

data class LanguageOption(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val flagEmoji: String,
    val localeTag: String
)

val SUPPORTED_ASSISTANT_LANGUAGES = listOf(
    LanguageOption("en", "English", "English", "🇺🇸", "en-US"),
    LanguageOption("ne", "Nepali", "नेपाली", "🇳🇵", "ne-NP"),
    LanguageOption("es", "Spanish", "Español", "🇪🇸", "es-ES"),
    LanguageOption("hi", "Hindi", "हिन्दी", "🇮🇳", "hi-IN"),
    LanguageOption("fr", "French", "Français", "🇫🇷", "fr-FR"),
    LanguageOption("de", "German", "Deutsch", "🇩🇪", "de-DE"),
    LanguageOption("ja", "Japanese", "日本語", "🇯🇵", "ja-JP"),
    LanguageOption("zh", "Chinese", "中文 (Mandarin)", "🇨🇳", "zh-CN"),
    LanguageOption("ar", "Arabic", "العربية", "🇸🇦", "ar-SA"),
    LanguageOption("pt", "Portuguese", "Português", "🇧🇷", "pt-BR"),
    LanguageOption("it", "Italian", "Italiano", "🇮🇹", "it-IT"),
    LanguageOption("ru", "Russian", "Русский", "🇷🇺", "ru-RU")
)

val SUPPORTED_VOICE_TYPES = listOf(
    "Natural Warm",
    "Academic Coach",
    "Energetic Spark",
    "Calm & Deep"
)

data class DailyStudyRecommendation(
    val id: String,
    val subjectId: String,
    val subjectName: String,
    val topicTitle: String,
    val estimatedMinutes: Int,
    val reason: String,
    val actionType: String,
    val urgencyLevel: Priority
)

data class AppFeatureItem(
    val id: String,
    val name: String,
    val iconEmoji: String,
    val category: String,
    val description: String,
    val tags: List<String> = emptyList()
)
