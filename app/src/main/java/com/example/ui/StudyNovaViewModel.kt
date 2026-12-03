package com.example.ui

import android.app.Application
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.StudyNovaDatabase
import com.example.data.model.Assignment
import com.example.data.model.ChatMessage
import com.example.data.model.Curriculum
import com.example.data.model.DailyStudyRecommendation
import com.example.data.model.DifficultyLevel
import com.example.data.model.Flashcard
import com.example.data.model.PomodoroSession
import com.example.data.model.Priority
import com.example.data.model.QuizQuestion
import com.example.data.model.QuizResult
import com.example.data.model.StudentProfile
import com.example.data.model.StudyMaterial
import com.example.data.model.StudyMode
import com.example.data.model.Subject
import com.example.data.model.SubjectProgressEntity
import com.example.data.model.TutorChatMessageEntity
import com.example.data.remote.GeminiService
import com.example.data.repository.FirestoreSyncRepository
import com.example.data.repository.StudyNovaRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

enum class MainTab {
    HOME,
    TUTOR,
    MATERIALS,
    PRACTICE,
    PLANNER
}

enum class SubScreen {
    NONE,
    NOTE_DETAIL,
    QUIZ_SESSION,
    FLASHCARD_REVIEW,
    PROFILE_SETTINGS,
    FEATURES_DIRECTORY,
    COLLABORATION,
    ADMIN_DASHBOARD,
    SEE_CURRICULUM_EXPLORER,
    CURRICULUM_AUDIT
}

enum class PomodoroMode(val minutes: Int, val label: String) {
    FOCUS(25, "Deep Focus"),
    SHORT_BREAK(5, "Short Break"),
    LONG_BREAK(15, "Long Break")
}

data class ActiveQuizState(
    val title: String = "Diagnostic Quiz",
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val isSubmitted: Boolean = false,
    val score: Int = 0,
    val hintsRevealed: Int = 0,
    val userAnswers: MutableMap<Int, Int> = mutableMapOf(),
    val isCompleted: Boolean = false,
    val weakTopicsDetected: List<String> = emptyList(),
    val strongTopicsDetected: List<String> = emptyList(),
    val timeElapsedSeconds: Int = 0,
    val roundNumber: Int = 1,
    val subjectId: String? = null,
    val subjectName: String = "",
    val difficultyLevel: Int = 1,
    val unlockedNextLevel: Boolean = false,
    val lastQuizResult: QuizResult? = null,
    val isMockExam: Boolean = false,
    val seenQuestionIds: Set<String> = emptySet(),
    val cumulativeScore: Int = 0,
    val cumulativeTotal: Int = 0,
    val isLoadingNewQuestions: Boolean = false,
    val autoAdvanceEnabled: Boolean = false,
    val newTopicsIntroduced: List<String> = emptyList()
)

class StudyNovaViewModel @JvmOverloads constructor(
    application: Application,
    private val firestoreSync: FirestoreSyncRepository? = null,
    private val firebaseUser: FirebaseUser? = null,
    private val isGuestMode: Boolean = firebaseUser == null
) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    private val activeUserId: String =
        firebaseUser?.uid?.takeIf { !isGuestMode && it.isNotBlank() } ?: "guest_see"
    private val repository: StudyNovaRepository
    private var tts: TextToSpeech? = null

    // Navigation state
    private val _currentTab = MutableStateFlow(MainTab.HOME)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _subScreen = MutableStateFlow(SubScreen.NONE)
    val subScreen: StateFlow<SubScreen> = _subScreen.asStateFlow()

    // Data streams
    private val _subjects = MutableStateFlow<List<Subject>>(emptyList())
    val subjects: StateFlow<List<Subject>> = _subjects.asStateFlow()

    private val _materials = MutableStateFlow<List<StudyMaterial>>(emptyList())
    val materials: StateFlow<List<StudyMaterial>> = _materials.asStateFlow()

    private val _flashcards = MutableStateFlow<List<Flashcard>>(emptyList())
    val flashcards: StateFlow<List<Flashcard>> = _flashcards.asStateFlow()

    private val _assignments = MutableStateFlow<List<Assignment>>(emptyList())
    val assignments: StateFlow<List<Assignment>> = _assignments.asStateFlow()

    private val _quizResults = MutableStateFlow<List<QuizResult>>(emptyList())
    val quizResults: StateFlow<List<QuizResult>> = _quizResults.asStateFlow()

    private val _pomodoroSessions = MutableStateFlow<List<PomodoroSession>>(emptyList())
    val pomodoroSessions: StateFlow<List<PomodoroSession>> = _pomodoroSessions.asStateFlow()

    private val _profile = MutableStateFlow(StudentProfile())
    val profile: StateFlow<StudentProfile> = _profile.asStateFlow()

    private val _recommendations = MutableStateFlow<List<DailyStudyRecommendation>>(emptyList())
    val recommendations: StateFlow<List<DailyStudyRecommendation>> = _recommendations.asStateFlow()

    // Subject Progression & Chapter Mastery
    private val _subjectProgressMap = MutableStateFlow<Map<String, SubjectProgressEntity>>(emptyMap())
    val subjectProgressMap: StateFlow<Map<String, SubjectProgressEntity>> = _subjectProgressMap.asStateFlow()

    private val _selectedDifficultyBySubject = MutableStateFlow<Map<String, Int>>(emptyMap())
    val selectedDifficultyBySubject: StateFlow<Map<String, Int>> = _selectedDifficultyBySubject.asStateFlow()

    private val _completedChapterIds = MutableStateFlow<Set<String>>(emptySet())
    val completedChapterIds: StateFlow<Set<String>> = _completedChapterIds.asStateFlow()

    // Active Selection State
    private val _selectedMaterial = MutableStateFlow<StudyMaterial?>(null)
    val selectedMaterial: StateFlow<StudyMaterial?> = _selectedMaterial.asStateFlow()

    // Tutor Chat State
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _tutorMode = MutableStateFlow(StudyMode.STEP_BY_STEP)
    val tutorMode: StateFlow<StudyMode> = _tutorMode.asStateFlow()

    private val _selectedTutorSubject = MutableStateFlow<Subject?>(null)
    val selectedTutorSubject: StateFlow<Subject?> = _selectedTutorSubject.asStateFlow()

    private val _isTutorGenerating = MutableStateFlow(false)
    val isTutorGenerating: StateFlow<Boolean> = _isTutorGenerating.asStateFlow()

    private val _tutorError = MutableStateFlow<String?>(null)
    val tutorError: StateFlow<String?> = _tutorError.asStateFlow()

    private var lastPendingTutorMessage: Pair<String, String?>? = null

    private val _isTtsSpeaking = MutableStateFlow(false)
    val isTtsSpeaking: StateFlow<Boolean> = _isTtsSpeaking.asStateFlow()

    // Active Quiz State
    private val _activeQuiz = MutableStateFlow<ActiveQuizState?>(null)
    val activeQuiz: StateFlow<ActiveQuizState?> = _activeQuiz.asStateFlow()
    private val _quizGenerationError = MutableStateFlow<String?>(null)
    val quizGenerationError: StateFlow<String?> = _quizGenerationError.asStateFlow()
    private var quizTimerJob: Job? = null
    private var quizLoadJob: Job? = null

    // Flashcard Review State
    private val _activeDeck = MutableStateFlow<List<Flashcard>>(emptyList())
    val activeDeck: StateFlow<List<Flashcard>> = _activeDeck.asStateFlow()

    private val _deckIndex = MutableStateFlow(0)
    val deckIndex: StateFlow<Int> = _deckIndex.asStateFlow()

    private val _isCardFlipped = MutableStateFlow(false)
    val isCardFlipped: StateFlow<Boolean> = _isCardFlipped.asStateFlow()

    // Pomodoro Timer State
    private val _pomodoroMode = MutableStateFlow(PomodoroMode.FOCUS)
    val pomodoroMode: StateFlow<PomodoroMode> = _pomodoroMode.asStateFlow()

    private val _remainingSeconds = MutableStateFlow(25 * 60)
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning: StateFlow<Boolean> = _isTimerRunning.asStateFlow()

    private val _ambientSound = MutableStateFlow("Gentle Rain")
    val ambientSound: StateFlow<String> = _ambientSound.asStateFlow()

    private var pomodoroTimerJob: Job? = null

    // Search & Filter
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterSubjectId = MutableStateFlow<String?>(null)
    val filterSubjectId: StateFlow<String?> = _filterSubjectId.asStateFlow()

    // Global snackbar/notification message
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isPublicGuestMode = MutableStateFlow(isGuestMode || firebaseUser == null)
    val isPublicGuestMode: StateFlow<Boolean> = _isPublicGuestMode.asStateFlow()

    // All Features & Capabilities Directory
    val allFeatures: List<com.example.data.model.AppFeatureItem> = listOf(
        com.example.data.model.AppFeatureItem("feat_tutor_step", "Step-by-Step AI Tutor", "🎓", "AI Tutoring", "Pedagogical guidance that coaches you with steps and formulas rather than rote answers."),
        com.example.data.model.AppFeatureItem("feat_tutor_beginner", "Explain Like I'm a Beginner", "🐣", "AI Tutoring", "Intuitive real-world analogies with zero dry jargon."),
        com.example.data.model.AppFeatureItem("feat_tutor_exam", "Exam Mode & Marking Schemes", "📝", "Exam Prep", "Marking breakdowns, keywords, and high-scoring answer structures."),
        com.example.data.model.AppFeatureItem("feat_tutor_quick", "Quick Revision Flash Summary", "⚡", "Revision", "High-yield formulas, dates, and bulleted recaps."),
        com.example.data.model.AppFeatureItem("feat_tutor_deep", "Deep Conceptual Intuition", "🔬", "Understanding", "First-principles explanations, geometric intuition, and derivations."),
        com.example.data.model.AppFeatureItem("feat_tutor_notes", "Ask My Notes (RAG)", "📑", "Smart Library", "Questions answered strictly grounded in your uploaded textbook notes."),
        com.example.data.model.AppFeatureItem("feat_voice_tts", "Voice Study & Speech Audio", "🎙️", "Accessibility", "Text-to-Speech audio reading and voice input recognition."),
        com.example.data.model.AppFeatureItem("feat_ocr_scan", "Textbook Page OCR Scanner", "📷", "Smart Library", "Camera OCR text extraction from printed textbook pages and diagrams."),
        com.example.data.model.AppFeatureItem("feat_doc_import", "PDF & Document Importer", "📄", "Smart Library", "Import digital syllabus notes and textbook chapters."),
        com.example.data.model.AppFeatureItem("feat_mind_map", "Interactive Mind Map Canvas", "🧠", "Visualization", "Hierarchical concept trees generated automatically from notes."),
        com.example.data.model.AppFeatureItem("feat_formula_sheet", "Auto Formula Sheets & Cheat Sheets", "📐", "Formulas", "Extracts key mathematical formulas with one-tap clipboard copy."),
        com.example.data.model.AppFeatureItem("feat_flashcards_srs", "Spaced Repetition Flashcards", "🗂️", "Memory", "Interactive 3D flip cards with SuperMemo/Leitner intervals."),
        com.example.data.model.AppFeatureItem("feat_quiz_diagnostic", "Adaptive Diagnostic Tests", "🎯", "Assessment", "5-level progressive difficulty with non-repeating questions."),
        com.example.data.model.AppFeatureItem("feat_quiz_mock", "Full Timed Mock Examinations", "⏱️", "Assessment", "Simulates actual SEE exam conditions with countdown timers."),
        com.example.data.model.AppFeatureItem("feat_pomodoro_timer", "Pomodoro Focus Timer", "⏳", "Productivity", "Customizable 25/5/15 intervals with animated progress ring."),
        com.example.data.model.AppFeatureItem("feat_ambient_sounds", "Ambient Focus Soundscapes", "🎧", "Productivity", "Gentle Rain, Library Atmosphere, and Alpha Focus Waves."),
        com.example.data.model.AppFeatureItem("feat_homework_tracker", "Assignment & Homework Planner", "📋", "Planning", "Deadlines, priority chips (Urgent/Medium/Low), and reminders."),
        com.example.data.model.AppFeatureItem("feat_exam_countdown", "Exam Countdown Clock", "📅", "Planning", "Live days-remaining tracker for SEE and board exams."),
        com.example.data.model.AppFeatureItem("feat_adaptive_planner", "AI Adaptive Study Recommendations", "🤖", "Planning", "Adjusts future study priorities dynamically based on quiz scores."),
        com.example.data.model.AppFeatureItem("feat_analytics_charts", "Weekly Study Charts & Analytics", "📊", "Analytics", "Canvas-drawn study distribution and subject mastery tracking."),
        com.example.data.model.AppFeatureItem("feat_curricula", "Custom Curricula Support", "🏛️", "Syllabus", "Nepal SEE (CDC), CBSE, ICSE, GCSE, SAT, AP, IB, and Custom syllabi."),
        com.example.data.model.AppFeatureItem("feat_curriculum_audit", "Curriculum Coverage & Verification Audit", "✅", "Syllabus", "Official CDC Nepal Grade 10 & NCERT textbook coverage audit with specification grids."),
        com.example.data.model.AppFeatureItem("feat_collab_groups", "Study Pods & Peer Discussions", "👥", "Collaboration", "Subject study groups, moderated Q&A forums, and teacher assignments."),
        com.example.data.model.AppFeatureItem("feat_admin_console", "Admin Console & Service Health", "⚙️", "Administration", "System health monitoring, Firebase AI Logic status, and telemetry."),
        com.example.data.model.AppFeatureItem("feat_themes", "Customizable Color Themes", "🎨", "Customization", "Claude Warm, Claude Charcoal, Indigo Classic, Emerald Focus, Sunset Amber, Midnight Scholar."),
        com.example.data.model.AppFeatureItem("feat_privacy_anxiety", "Stress-Free Private Mode", "🛡️", "Well-being", "Option to disable leaderboards and competitive challenges."),
        com.example.data.model.AppFeatureItem("feat_data_export", "Full Data Ownership & Export", "💾", "Data", "Cloud Firestore + local Room persistence with one-click reset.")
    )

    init {
        val database = StudyNovaDatabase.getDatabase(application, viewModelScope)
        repository = StudyNovaRepository(
            dao = database.studyNovaDao(),
            context = application,
            firestoreSync = firestoreSync,
            activeUserId = activeUserId,
            isGuestMode = isGuestMode || firebaseUser == null
        )

        tts = TextToSpeech(application, this)

        val initProf = repository.getStudentProfile()
        _profile.value = if (isGuestMode || firebaseUser == null) {
            initProf.copy(
                name = if (initProf.name == "SEE Scholar") "Guest SEE Student" else initProf.name,
                grade = "Grade 10 (SEE)",
                curriculum = Curriculum.NEPAL_SEE,
                targetExam = "SEE Board Examination"
            )
        } else {
            initProf
        }
        _recommendations.value = repository.getDailyRecommendations(_profile.value.curriculum)

        if (firebaseUser != null && !isGuestMode) {
            viewModelScope.launch {
                val hydrated = repository.hydrateSignedInProfile(firebaseUser)
                _profile.value = hydrated
                applyVoiceSettings()
            }
            repository.startCloudSync(viewModelScope, firebaseUser) { cloudProf ->
                _profile.value = cloudProf
                applyVoiceSettings()
            }
        }

        _profile.onEach { prof ->
            _recommendations.value = repository.getDailyRecommendations(prof.curriculum)
        }.launchIn(viewModelScope)

        viewModelScope.launch {
            _profile.collect { prof ->
                repository.getSubjectsForCurriculum(prof.curriculum).collect { list ->
                    _subjects.value = list
                    if (_selectedTutorSubject.value == null || !list.any { it.id == _selectedTutorSubject.value?.id }) {
                        _selectedTutorSubject.value = list.firstOrNull()
                    }
                }
            }
        }

        viewModelScope.launch {
            _profile.collect { prof ->
                repository.getMaterialsForCurriculum(prof.curriculum).collect { list ->
                    _materials.value = list
                }
            }
        }

        viewModelScope.launch {
            _profile.collect { prof ->
                repository.getFlashcardsForCurriculum(prof.curriculum).collect { list ->
                    _flashcards.value = list
                }
            }
        }

        repository.allAssignments.onEach { _assignments.value = it }.launchIn(viewModelScope)
        repository.allQuizResults.onEach { _quizResults.value = it }.launchIn(viewModelScope)
        repository.allPomodoroSessions.onEach { _pomodoroSessions.value = it }.launchIn(viewModelScope)

        repository.subjectProgress.onEach { list ->
            val map = list.associateBy { it.subjectId }
            _subjectProgressMap.value = map
            val updatedSelections = _selectedDifficultyBySubject.value.toMutableMap()
            list.forEach { prog ->
                val currentSel = updatedSelections[prog.subjectId]
                if (currentSel == null || currentSel > prog.unlockedLevel) {
                    updatedSelections[prog.subjectId] = prog.currentLevel.coerceIn(1, prog.unlockedLevel.coerceIn(1, 5))
                }
            }
            _selectedDifficultyBySubject.value = updatedSelections
        }.launchIn(viewModelScope)

        repository.completedChapters.onEach { list ->
            _completedChapterIds.value = list.map { it.chapterId }.toSet()
        }.launchIn(viewModelScope)

        repository.tutorMessages.onEach { entities ->
            if (_isTutorGenerating.value) return@onEach
            val converted = entities.map { entity ->
                ChatMessage(
                    id = entity.id,
                    isUser = entity.isUser,
                    text = entity.text,
                    timestamp = entity.timestamp,
                    mode = StudyMode.entries.firstOrNull { it.name == entity.modeName } ?: StudyMode.STEP_BY_STEP,
                    steps = entity.steps,
                    subjectId = entity.subjectId,
                    language = entity.language,
                    isVoiceGenerated = entity.isVoiceGenerated
                )
            }
            if (converted.isEmpty() && _chatMessages.value.isEmpty()) {
                _chatMessages.value = listOf(defaultGreetingMessage())
            } else if (converted.isNotEmpty()) {
                val trailingErrors = _chatMessages.value.filter { it.isError }
                _chatMessages.value = converted + trailingErrors
            }
        }.launchIn(viewModelScope)

        viewModelScope.launch {
            repository.ensureComprehensiveQuestions()
        }
    }

    private fun defaultGreetingMessage(): ChatMessage {
        return ChatMessage(
            isUser = false,
            text = "Hello ${_profile.value.name}! 🌟 I am your **Zynthorax AI Tutor**.\n\nChoose your preferred language, study mode, and ${_profile.value.curriculum.displayName} subject above, then ask any question or scan a textbook page!",
            mode = _tutorMode.value,
            language = _profile.value.selectedLanguage
        )
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            setupTtsEngine()
        }
    }

    private fun setupTtsEngine() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isTtsSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _isTtsSpeaking.value = false
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isTtsSpeaking.value = false
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _isTtsSpeaking.value = false
            }
        })
        applyVoiceSettings()
    }

    fun applyVoiceSettings() {
        val prof = _profile.value
        val langName = prof.selectedLanguage
        val targetLocale = when (langName.lowercase()) {
            "nepali" -> Locale.forLanguageTag("ne-NP")
            "hindi" -> Locale.forLanguageTag("hi-IN")
            "spanish" -> Locale.forLanguageTag("es-ES")
            "french" -> Locale.forLanguageTag("fr-FR")
            "german" -> Locale.forLanguageTag("de-DE")
            "japanese" -> Locale.forLanguageTag("ja-JP")
            "chinese", "mandarin" -> Locale.forLanguageTag("zh-CN")
            "arabic" -> Locale.forLanguageTag("ar-SA")
            "portuguese" -> Locale.forLanguageTag("pt-BR")
            "italian" -> Locale.forLanguageTag("it-IT")
            "russian" -> Locale.forLanguageTag("ru-RU")
            else -> Locale.US
        }

        try {
            val availability = tts?.isLanguageAvailable(targetLocale)
            if (availability == TextToSpeech.LANG_AVAILABLE ||
                availability == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                availability == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE) {
                tts?.language = targetLocale
            } else {
                tts?.language = Locale.US
            }
        } catch (_: Exception) {
            tts?.language = Locale.US
        }

        val (pitchMod, speedMod) = when (prof.voiceType) {
            "Academic Coach" -> Pair(0.92f, 0.95f)
            "Energetic Spark" -> Pair(1.20f, 1.10f)
            "Calm & Deep" -> Pair(0.85f, 0.90f)
            else -> Pair(1.0f, 1.0f)
        }

        val effPitch = (prof.voicePitch * pitchMod).coerceIn(0.5f, 2.0f)
        val effSpeed = (prof.voiceSpeed * speedMod).coerceIn(0.5f, 2.0f)

        tts?.setPitch(effPitch)
        tts?.setSpeechRate(effSpeed)
    }

    fun updateAssistantLanguage(newLanguage: String) {
        val updated = _profile.value.copy(selectedLanguage = newLanguage)
        _profile.value = updated
        viewModelScope.launch {
            repository.saveStudentProfile(updated)
        }
        applyVoiceSettings()
        showToast("Assistant language set to $newLanguage 🌐")
    }

    fun updateVoiceType(newType: String, pitch: Float = _profile.value.voicePitch, speed: Float = _profile.value.voiceSpeed) {
        val updated = _profile.value.copy(
            voiceType = newType,
            voicePitch = pitch,
            voiceSpeed = speed
        )
        _profile.value = updated
        viewModelScope.launch {
            repository.saveStudentProfile(updated)
        }
        applyVoiceSettings()
        showToast("Voice style set to $newType 🎙️")
    }

    fun previewVoice() {
        val sampleText = when (_profile.value.selectedLanguage.lowercase()) {
            "nepali" -> "नमस्ते! म तपाईंको जिन्थोरक्स एआई शिक्षक हुँ। सिक्नको लागि म तयार छु।"
            "hindi" -> "नमस्ते! मैं आपका ज़िन्थोरैक्स एआई ट्यूटर हूँ। आइए एक साथ पढ़ाई करें।"
            "spanish" -> "¡Hola! Soy tu tutor Zynthorax AI. Estoy listo para ayudarte a estudiar."
            "french" -> "Bonjour ! Je suis votre tuteur Zynthorax AI. Prêt pour apprendre ensemble ?"
            "german" -> "Hallo! Ich bin dein Zynthorax AI Tutor. Lass uns gemeinsam lernen!"
            else -> "Hello! I am your Zynthorax AI Tutor. Let's master your concepts step by step!"
        }
        speakText(sampleText)
    }

    fun clearChatMessages() {
        _tutorError.value = null
        lastPendingTutorMessage = null
        viewModelScope.launch {
            repository.clearTutorMessages()
            _chatMessages.value = listOf(defaultGreetingMessage())
        }
        showToast("New chat started! Select settings or ask your first question 🎓")
    }

    fun applyOnboardingCurriculum(curriculum: Curriculum, grade: String, targetExam: String) {
        val updated = _profile.value.copy(
            curriculum = curriculum,
            grade = grade.ifBlank { "Grade 10 (SEE)" },
            targetExam = targetExam.ifBlank { "SEE Board Examination" }
        )
        _profile.value = updated
        viewModelScope.launch {
            repository.saveStudentProfile(updated)
        }
    }

    fun openSeeCurriculum() {
        _subScreen.value = SubScreen.SEE_CURRICULUM_EXPLORER
    }

    fun setTab(tab: MainTab) {
        _currentTab.value = tab
        _subScreen.value = SubScreen.NONE
    }

    fun navigateTo(sub: SubScreen) {
        _subScreen.value = sub
    }

    fun handleBack(): Boolean {
        if (_subScreen.value != SubScreen.NONE) {
            _subScreen.value = SubScreen.NONE
            return true
        }
        if (_currentTab.value != MainTab.HOME) {
            _currentTab.value = MainTab.HOME
            return true
        }
        return false
    }

    fun logout(credentialManager: CredentialManager? = null, onComplete: () -> Unit = {}) {
        repository.stopCloudSync()
        stopSpeaking()
        stopPomodoroTimer()
        quizTimerJob?.cancel()
        quizLoadJob?.cancel()
        _subScreen.value = SubScreen.NONE
        _currentTab.value = MainTab.HOME

        viewModelScope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager?.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("ZynthoraxAuth", "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onComplete()
                }
            }
        }
    }

    fun toggleChatRawView(messageId: String) {
        _chatMessages.value = _chatMessages.value.map { msg ->
            if (msg.id == messageId) msg.copy(isRawView = !msg.isRawView) else msg
        }
    }

    // Material details
    fun openMaterial(material: StudyMaterial) {
        _selectedMaterial.value = material
        _subScreen.value = SubScreen.NOTE_DETAIL
    }

    fun toggleBookmark(material: StudyMaterial) {
        viewModelScope.launch {
            repository.toggleBookmark(material)
        }
    }

    fun deleteMaterial(material: StudyMaterial) {
        viewModelScope.launch {
            repository.deleteMaterial(material)
            if (_selectedMaterial.value?.id == material.id) {
                _subScreen.value = SubScreen.NONE
            }
            showToast("Material removed from library")
        }
    }

    private fun inferSubjectId(text: String, preferredSubjectId: String?): String {
        if (!preferredSubjectId.isNullOrBlank()) return preferredSubjectId
        val lower = text.lowercase()
        return if (_profile.value.curriculum == Curriculum.NEPAL_SEE) {
            when {
                lower.contains("optional math") || lower.contains("trigonometr") || lower.contains("matrix") || lower.contains("vector") -> "see_g10_opt_math"
                lower.contains("computer") || lower.contains("qbasic") || lower.contains("sql") || lower.contains("database") || lower.contains("c programming") -> "see_g10_comp_sci"
                lower.contains("नेपाली") || lower.contains("व्याकरण") || lower.contains("nepali") -> "see_g10_nepali"
                lower.contains("social") || lower.contains("constitution") || lower.contains("saarc") || lower.contains("history") -> "see_g10_social"
                lower.contains("english") || lower.contains("grammar") || lower.contains("essay") || lower.contains("poem") -> "see_g10_english"
                lower.contains("science") || lower.contains("force") || lower.contains("gravity") || lower.contains("pressure") || lower.contains("acid") || lower.contains("cell") -> "see_g10_science_tech"
                lower.contains("math") || lower.contains("set") || lower.contains("venn") || lower.contains("interest") || lower.contains("cylinder") -> "see_g10_comp_math"
                else -> _selectedTutorSubject.value?.id ?: _subjects.value.firstOrNull()?.id ?: "see_g10_comp_math"
            }
        } else {
            when {
                lower.contains("derivative") || lower.contains("integral") || lower.contains("math") || lower.contains("calculus") -> "math"
                lower.contains("force") || lower.contains("energy") || lower.contains("physics") || lower.contains("momentum") -> "physics"
                lower.contains("cell") || lower.contains("biology") || lower.contains("genetics") || lower.contains("dna") -> "biology"
                lower.contains("acid") || lower.contains("reaction") || lower.contains("chemistry") || lower.contains("mole") -> "chemistry"
                lower.contains("literature") || lower.contains("poetry") || lower.contains("drama") || lower.contains("english") -> "english"
                lower.contains("algorithm") || lower.contains("program") || lower.contains("computer") || lower.contains("database") -> "cs"
                lower.contains("history") || lower.contains("war") || lower.contains("revolution") || lower.contains("empire") -> "history"
                else -> _selectedTutorSubject.value?.id ?: _subjects.value.firstOrNull()?.id ?: "math"
            }
        }
    }

    fun addStudyNote(title: String, subjectId: String, content: String, tags: List<String> = emptyList()) {
        viewModelScope.launch {
            val (created, warning) = repository.addMaterialFromText(
                title = title,
                subjectId = subjectId,
                content = content,
                curriculumCode = _profile.value.curriculum.name,
                grade = _profile.value.grade,
                tags = tags
            )
            _selectedMaterial.value = created
            _subScreen.value = SubScreen.NOTE_DETAIL
            showToast(
                warning ?: "Study note analyzed! Flashcards & Mind Map generated ✨"
            )
        }
    }

    fun importPdfDocument(uri: Uri, preferredSubjectId: String? = null) {
        viewModelScope.launch {
            try {
                showToast("Scanning and rendering PDF document (CamScanner mode)... 📄")
                val result = com.example.util.PdfScannerUtil.processPdfUri(getApplication(), uri)
                val cleanTitle = result.fileName.removeSuffix(".pdf").removeSuffix(".PDF")
                    .replace("_", " ")
                    .replace("-", " ")
                    .ifBlank { "Scanned Syllabus Chapter" }

                val detectedSub = inferSubjectId("$cleanTitle ${result.extractedText}", preferredSubjectId)
                val tags = listOf("PDF Import", "CamScanner", "${result.pageCount} Pages", "Scanned Notes")
                val (created, warning) = repository.addMaterialFromText(
                    title = cleanTitle,
                    subjectId = detectedSub,
                    content = result.extractedText,
                    curriculumCode = _profile.value.curriculum.name,
                    grade = _profile.value.grade,
                    tags = tags,
                    sourceName = "CamScanner PDF (${result.fileName})"
                )
                _selectedMaterial.value = created
                _subScreen.value = SubScreen.NOTE_DETAIL
                showToast(
                    warning ?: "Imported ${result.pageCount} pages from ${result.fileName}! 📄✨"
                )
            } catch (e: Exception) {
                Log.e("ZynthoraxViewModel", "Error importing PDF", e)
                showToast("Unable to process PDF. Please check the file and try again.")
            }
        }
    }

    fun scanCameraPageToNote(imageUri: Uri, preferredSubjectId: String? = null) {
        viewModelScope.launch {
            try {
                showToast("Processing camera textbook scan with OCR... 📷")
                val subId = inferSubjectId("", preferredSubjectId)
                val title = "Camera Scan Note (${System.currentTimeMillis() % 10000})"
                val bitmap = GeminiService.loadScaledBitmapFromUri(getApplication(), imageUri)
                val extractedPrompt = if (bitmap != null) {
                    val ocrRes = repository.askAiTutorStream(
                        message = "Extract and structure all readable definitions, formulas, and key points from this textbook page image clearly.",
                        mode = StudyMode.QUICK_REVISION,
                        subjectName = _subjects.value.firstOrNull { it.id == subId }?.name,
                        curriculum = _profile.value.curriculum,
                        grade = _profile.value.grade,
                        language = _profile.value.selectedLanguage,
                        bitmap = bitmap
                    )
                    ocrRes.getOrNull()?.takeIf { it.isNotBlank() }
                        ?: "Textbook page captured via camera scanner."
                } else {
                    "Textbook page captured via camera scanner."
                }

                val (created, warning) = repository.addMaterialFromText(
                    title = title,
                    subjectId = subId,
                    content = extractedPrompt,
                    curriculumCode = _profile.value.curriculum.name,
                    grade = _profile.value.grade,
                    tags = listOf("Camera Scan", "OCR", "Textbook Page"),
                    sourceName = "Camera Scanner"
                )
                _selectedMaterial.value = created
                _subScreen.value = SubScreen.NOTE_DETAIL
                showToast(warning ?: "Camera page scanned and saved to library! 📷")
            } catch (e: Exception) {
                Log.e("ZynthoraxViewModel", "Error scanning camera page", e)
                showToast("Failed to process scanned image.")
            }
        }
    }

    // Tutor actions
    fun setTutorMode(mode: StudyMode) {
        _tutorMode.value = mode
    }

    fun setTutorSubject(subject: Subject?) {
        _selectedTutorSubject.value = subject
    }

    fun sendTutorMessage(text: String, imageUri: String? = null) {
        if (text.isBlank() && imageUri.isNullOrBlank()) return
        if (_isTutorGenerating.value) return

        val effectiveText = text.ifBlank { "Please analyze this uploaded homework / textbook problem image step by step:" }
        lastPendingTutorMessage = effectiveText to imageUri
        _tutorError.value = null

        val currentSub = _selectedTutorSubject.value
        val currentMode = _tutorMode.value
        val language = _profile.value.selectedLanguage
        val notesCtx = if (currentMode == StudyMode.ASK_NOTES) {
            _selectedMaterial.value?.originalText
                ?: _materials.value.firstOrNull { currentSub == null || it.subjectId == currentSub.id }?.originalText
                ?: _materials.value.firstOrNull()?.originalText
        } else null

        val userMsgId = UUID.randomUUID().toString()
        val userMsg = ChatMessage(
            id = userMsgId,
            isUser = true,
            text = effectiveText,
            mode = currentMode,
            subjectId = currentSub?.id,
            language = language,
            imageUri = imageUri
        )

        val streamingId = UUID.randomUUID().toString()
        val streamingPlaceholder = ChatMessage(
            id = streamingId,
            isUser = false,
            text = "",
            mode = currentMode,
            subjectId = currentSub?.id,
            language = language
        )

        _chatMessages.value = _chatMessages.value.filterNot { it.isError } + userMsg + streamingPlaceholder
        _isTutorGenerating.value = true

        viewModelScope.launch {
            repository.saveTutorMessage(
                TutorChatMessageEntity(
                    id = userMsgId,
                    userId = activeUserId,
                    isUser = true,
                    text = effectiveText,
                    timestamp = userMsg.timestamp,
                    modeName = currentMode.name,
                    subjectId = currentSub?.id,
                    language = language
                )
            )

            val bitmap = if (!imageUri.isNullOrBlank()) {
                GeminiService.loadScaledBitmapFromUri(getApplication(), Uri.parse(imageUri))
            } else null

            val result = repository.askAiTutorStream(
                message = effectiveText,
                mode = currentMode,
                subjectName = currentSub?.name,
                curriculum = _profile.value.curriculum,
                grade = _profile.value.grade,
                notesContext = notesCtx,
                language = language,
                bitmap = bitmap,
                onStreamingChunk = { accumulated ->
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == streamingId) msg.copy(text = accumulated) else msg
                    }
                }
            )

            _isTutorGenerating.value = false
            result.onSuccess { finalText ->
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == streamingId) msg.copy(text = finalText, isError = false) else msg
                }
                repository.saveTutorMessage(
                    TutorChatMessageEntity(
                        id = streamingId,
                        userId = activeUserId,
                        isUser = false,
                        text = finalText,
                        timestamp = System.currentTimeMillis(),
                        modeName = currentMode.name,
                        subjectId = currentSub?.id,
                        language = language
                    )
                )
            }.onFailure { err ->
                val msgText = err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not reach Zynthorax AI right now. Check your internet connection and tap Retry."
                _tutorError.value = msgText
                _chatMessages.value = _chatMessages.value.filterNot { it.id == streamingId } + ChatMessage(
                    isUser = false,
                    text = msgText,
                    mode = currentMode,
                    subjectId = currentSub?.id,
                    language = language,
                    isError = true
                )
            }
        }
    }

    fun retryLastTutorMessage() {
        val pending = lastPendingTutorMessage ?: return
        _chatMessages.value = _chatMessages.value.filterNot { it.isError }
        _tutorError.value = null
        sendTutorMessage(pending.first, pending.second)
    }

    fun simplifyExplanation(originalText: String) {
        val snippet = originalText.take(160).replace("\n", " ").trim()
        sendTutorMessage("Can you explain this much more simply with everyday analogies and zero jargon?\n\"$snippet...\"")
    }

    fun generateQuizForExplanation(originalText: String) {
        val snippet = originalText.take(160).replace("\n", " ").trim()
        sendTutorMessage("Can you test my understanding of this with a quick multiple-choice question and 4 options?\n\"$snippet...\"")
    }

    fun saveTutorResponseToNotes(message: ChatMessage) {
        viewModelScope.launch {
            val subId = message.subjectId ?: inferSubjectId(message.text, _selectedTutorSubject.value?.id)
            val title = "Tutor Note: ${message.mode.title} (${System.currentTimeMillis() % 10000})"
            val (_, warning) = repository.addMaterialFromText(
                title = title,
                subjectId = subId,
                content = message.text,
                curriculumCode = _profile.value.curriculum.name,
                grade = _profile.value.grade,
                tags = listOf("Zynthorax AI", message.mode.title, "Saved Explanation"),
                sourceName = "Zynthorax AI Tutor"
            )
            showToast(warning ?: "Saved explanation to your personal study library!")
        }
    }

    fun speakText(text: String) {
        if (_isTtsSpeaking.value) {
            tts?.stop()
            _isTtsSpeaking.value = false
        } else {
            applyVoiceSettings()
            val clean = text
                .replace(Regex("```[\\s\\S]*?```"), "Code block omitted for speech.")
                .replace(Regex("#+"), "")
                .replace("*", "")
                .replace("$", "")
                .replace("\\", "")
                .replace(Regex("\\[(.*?)\\]\\(.*?\\)"), "$1")
                .trim()
            val utteranceId = "UTTERANCE_${System.currentTimeMillis()}"
            val res = tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (res == TextToSpeech.SUCCESS) {
                _isTtsSpeaking.value = true
            }
        }
    }

    fun stopSpeaking() {
        tts?.stop()
        _isTtsSpeaking.value = false
    }

    // Flashcard deck practice
    fun startFlashcardReview(subjectId: String?) {
        val cards = if (subjectId != null) {
            _flashcards.value.filter { it.subjectId == subjectId }
        } else {
            _flashcards.value
        }
        if (cards.isEmpty()) {
            showToast("No flashcards found for this deck yet. Generate some from notes!")
            return
        }
        _activeDeck.value = cards.shuffled()
        _deckIndex.value = 0
        _isCardFlipped.value = false
        _subScreen.value = SubScreen.FLASHCARD_REVIEW
    }

    fun flipCard() {
        _isCardFlipped.value = !_isCardFlipped.value
    }

    fun rateFlashcard(rating: Int) {
        val currentCards = _activeDeck.value
        val idx = _deckIndex.value
        if (idx in currentCards.indices) {
            val card = currentCards[idx]
            viewModelScope.launch {
                repository.updateFlashcardReview(card, rating)
            }
        }
        if (idx + 1 < currentCards.size) {
            _deckIndex.value = idx + 1
            _isCardFlipped.value = false
        } else {
            showToast("Review complete! Great spaced repetition session 🎉")
            _subScreen.value = SubScreen.NONE
        }
    }

    // Difficulty Level Selection & Chapter Completion
    fun selectSubjectDifficulty(subjectId: String, level: Int) {
        val prog = _subjectProgressMap.value[subjectId]
        val maxUnlocked = (prog?.unlockedLevel ?: 1).coerceIn(1, 5)
        if (level > maxUnlocked) {
            showToast("Score ≥ 80% on Level ${level - 1} to unlock ${DifficultyLevel.fromLevel(level).displayName}!")
            return
        }
        val subName = _subjects.value.firstOrNull { it.id == subjectId }?.name ?: subjectId
        _selectedDifficultyBySubject.value = _selectedDifficultyBySubject.value + (subjectId to level)
        viewModelScope.launch {
            repository.setSubjectDifficultyLevel(subjectId, subName, level)
        }
    }

    fun markChapterCompleted(subjectId: String, subjectName: String, chapterId: String, chapterTitle: String) {
        viewModelScope.launch {
            repository.markChapterCompleted(subjectId, subjectName, chapterId, chapterTitle)
            _profile.value = repository.getStudentProfile()
            showToast("Chapter completed: $chapterTitle (+25 XP) ✅")
        }
    }

    private fun resolveSubjectDisplay(subjectId: String?): String {
        if (subjectId.isNullOrBlank()) return "SEE Mixed Practice"
        return _subjects.value.firstOrNull { it.id.equals(subjectId, ignoreCase = true) }?.name
            ?: when (subjectId.lowercase()) {
                "mixed_mock" -> "SEE Mixed Practice"
                "see_g10_comp_math" -> "Compulsory Mathematics"
                "see_g10_science_tech" -> "Science and Technology"
                "see_g10_english" -> "Compulsory English"
                "see_g10_nepali" -> "Compulsory Nepali"
                "see_g10_social" -> "Social Studies and Values"
                "see_g10_opt_math" -> "Optional I - Additional Mathematics"
                "see_g10_comp_sci" -> "Optional II - Computer Science"
                "english" -> "English Literature"
                "math" -> "Mathematics"
                "physics" -> "Physics"
                "chemistry" -> "Chemistry"
                "biology" -> "Biology"
                "cs" -> "Computer Science"
                "history" -> "History & Social Studies"
                else -> subjectId.replaceFirstChar { it.uppercase() }
            }
    }

    // Quiz / Exam session
    fun startQuiz(subjectId: String?, isMockExam: Boolean = false, difficultyLevel: Int? = null) {
        quizLoadJob?.cancel()
        quizTimerJob?.cancel()
        _quizGenerationError.value = null

        val normalizedSubjectId = subjectId?.trim()?.takeIf { it.isNotBlank() }
        val targetLevel = (
            difficultyLevel
                ?: normalizedSubjectId?.let { _selectedDifficultyBySubject.value[it] ?: _subjectProgressMap.value[it]?.currentLevel }
                ?: 1
            ).coerceIn(1, 5)
        val count = if (isMockExam) 10 else 5
        val subjectDisplay = when {
            normalizedSubjectId != null -> resolveSubjectDisplay(normalizedSubjectId)
            isMockExam -> "SEE Full Mock Exam"
            else -> "SEE Mixed Practice"
        }
        val levelName = DifficultyLevel.fromLevel(targetLevel).displayName
        val title = if (isMockExam) {
            "Full Mock Exam: $subjectDisplay"
        } else {
            "$subjectDisplay • L$targetLevel $levelName"
        }

        _activeQuiz.value = ActiveQuizState(
            title = title,
            questions = emptyList(),
            currentIndex = 0,
            subjectId = normalizedSubjectId,
            subjectName = subjectDisplay,
            difficultyLevel = targetLevel,
            isMockExam = isMockExam,
            roundNumber = 1,
            isLoadingNewQuestions = true
        )
        _subScreen.value = SubScreen.QUIZ_SESSION

        quizLoadJob = viewModelScope.launch {
            val batchResult = repository.fetchOrGenerateRoundBatch(
                subjectId = normalizedSubjectId,
                subjectName = subjectDisplay,
                isMockExam = isMockExam,
                seenQuestionIds = emptySet(),
                seenTopics = emptySet(),
                count = count,
                curriculum = _profile.value.curriculum,
                grade = _profile.value.grade,
                difficultyLevel = if (isMockExam && difficultyLevel == null) null else targetLevel
            )
            batchResult.onSuccess { batch ->
                _activeQuiz.value = ActiveQuizState(
                    title = title,
                    questions = batch.questions,
                    currentIndex = 0,
                    subjectId = normalizedSubjectId,
                    subjectName = subjectDisplay,
                    difficultyLevel = targetLevel,
                    isMockExam = isMockExam,
                    roundNumber = 1,
                    seenQuestionIds = batch.questions.map { it.id }.toSet(),
                    isLoadingNewQuestions = false,
                    newTopicsIntroduced = batch.questions.map { it.topic }.distinct()
                )
                startQuizTimer()
                batch.offlineNotice?.let { showToast(it) }
            }.onFailure { err ->
                _activeQuiz.value = _activeQuiz.value?.copy(isLoadingNewQuestions = false)
                _quizGenerationError.value = err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not prepare fresh non-repeating questions right now. Check your connection and tap Retry."
            }
        }
    }

    fun retryQuizLoad() {
        val current = _activeQuiz.value ?: return
        if (current.questions.isEmpty()) {
            startQuiz(current.subjectId, current.isMockExam, current.difficultyLevel)
        } else {
            continueQuizWithNewQuestions(true)
        }
    }

    private fun startQuizTimer() {
        quizTimerJob?.cancel()
        quizTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val current = _activeQuiz.value ?: break
                if (current.isCompleted) break
                _activeQuiz.value = current.copy(timeElapsedSeconds = current.timeElapsedSeconds + 1)
            }
        }
    }

    fun selectQuizOption(index: Int) {
        val current = _activeQuiz.value ?: return
        if (current.isSubmitted) return
        _activeQuiz.value = current.copy(selectedOptionIndex = index)
    }

    fun submitQuizAnswer() {
        val current = _activeQuiz.value ?: return
        val selected = current.selectedOptionIndex ?: return
        val q = current.questions.getOrNull(current.currentIndex) ?: return

        val isCorrect = selected == q.correctOptionIndex
        val newScore = if (isCorrect) current.score + 1 else current.score
        current.userAnswers[current.currentIndex] = selected

        _activeQuiz.value = current.copy(
            isSubmitted = true,
            score = newScore
        )
    }

    fun nextQuizQuestion() {
        val current = _activeQuiz.value ?: return
        if (current.currentIndex + 1 < current.questions.size) {
            _activeQuiz.value = current.copy(
                currentIndex = current.currentIndex + 1,
                selectedOptionIndex = null,
                isSubmitted = false,
                hintsRevealed = 0
            )
        } else {
            quizTimerJob?.cancel()
            val total = current.questions.size
            val correct = current.score
            val weak = mutableListOf<String>()
            val strong = mutableListOf<String>()

            current.questions.forEachIndexed { idx, q ->
                val userChoice = current.userAnswers[idx]
                if (userChoice != q.correctOptionIndex) {
                    weak.add(q.topic)
                } else {
                    strong.add(q.topic)
                }
            }

            _activeQuiz.value = current.copy(
                isCompleted = true,
                weakTopicsDetected = weak.distinct(),
                strongTopicsDetected = strong.distinct()
            )

            viewModelScope.launch {
                val subId = current.subjectId?.takeIf { it.isNotBlank() } ?: "mixed_mock"
                val subName = when {
                    !current.subjectId.isNullOrBlank() -> current.subjectName.ifBlank { resolveSubjectDisplay(subId) }
                    current.isMockExam -> "SEE Full Mock Exam"
                    else -> "SEE Mixed Practice"
                }
                val saved = repository.saveQuizResult(
                    subjectId = subId,
                    subjectName = subName,
                    difficultyLevel = current.difficultyLevel,
                    total = total,
                    correct = correct,
                    weakTopics = weak.distinct(),
                    strongTopics = strong.distinct(),
                    timeSeconds = current.timeElapsedSeconds
                )
                val unlocked = saved.unlockedNextLevel && !current.subjectId.isNullOrBlank()
                _activeQuiz.value = _activeQuiz.value?.copy(
                    unlockedNextLevel = unlocked,
                    lastQuizResult = saved
                )
                _profile.value = repository.getStudentProfile()
                if (unlocked) {
                    val nextLvl = (current.difficultyLevel + 1).coerceAtMost(5)
                    val nextLabel = DifficultyLevel.fromLevel(nextLvl).displayName
                    _selectedDifficultyBySubject.value = _selectedDifficultyBySubject.value + (subId to nextLvl)
                    showToast("🎉 Congratulations! Passed Level ${current.difficultyLevel} of $subName — Level $nextLvl ($nextLabel) unlocked!")
                }
            }
        }
    }

    fun continueQuizWithNewQuestions(differentTopics: Boolean = true) {
        val current = _activeQuiz.value ?: return
        quizLoadJob?.cancel()
        _quizGenerationError.value = null
        quizLoadJob = viewModelScope.launch {
            _activeQuiz.value = current.copy(isLoadingNewQuestions = true)
            val seenIds = current.seenQuestionIds + current.questions.map { it.id }.toSet()
            val seenTopics = if (differentTopics) current.questions.map { it.topic }.toSet() else emptySet()
            val targetLevel = if (current.unlockedNextLevel) {
                (current.difficultyLevel + 1).coerceAtMost(5)
            } else {
                current.difficultyLevel
            }
            val subjectDisplay = when {
                !current.subjectId.isNullOrBlank() -> resolveSubjectDisplay(current.subjectId)
                current.isMockExam -> "SEE Full Mock Exam"
                else -> "SEE Mixed Practice"
            }

            val batchResult = repository.fetchOrGenerateRoundBatch(
                subjectId = current.subjectId,
                subjectName = subjectDisplay,
                isMockExam = current.isMockExam,
                seenQuestionIds = seenIds,
                seenTopics = seenTopics,
                count = if (current.isMockExam) 10 else 5,
                curriculum = _profile.value.curriculum,
                grade = _profile.value.grade,
                difficultyLevel = targetLevel
            )

            batchResult.onSuccess { batch ->
                val nextRound = current.roundNumber + 1
                val baseTitle = if (current.isMockExam) {
                    "Full Mock Exam: $subjectDisplay"
                } else {
                    "$subjectDisplay • L$targetLevel ${DifficultyLevel.fromLevel(targetLevel).displayName}"
                }

                _activeQuiz.value = ActiveQuizState(
                    title = "$baseTitle (Round $nextRound)",
                    questions = batch.questions,
                    currentIndex = 0,
                    selectedOptionIndex = null,
                    isSubmitted = false,
                    score = 0,
                    hintsRevealed = 0,
                    userAnswers = mutableMapOf(),
                    isCompleted = false,
                    weakTopicsDetected = emptyList(),
                    strongTopicsDetected = emptyList(),
                    timeElapsedSeconds = 0,
                    roundNumber = nextRound,
                    subjectId = current.subjectId,
                    subjectName = subjectDisplay,
                    difficultyLevel = targetLevel,
                    isMockExam = current.isMockExam,
                    seenQuestionIds = seenIds + batch.questions.map { it.id },
                    cumulativeScore = current.cumulativeScore + current.score,
                    cumulativeTotal = current.cumulativeTotal + current.questions.size,
                    isLoadingNewQuestions = false,
                    autoAdvanceEnabled = current.autoAdvanceEnabled,
                    newTopicsIntroduced = batch.questions.map { it.topic }.distinct()
                )
                startQuizTimer()
                showToast(batch.offlineNotice ?: "Round $nextRound started with fresh non-repeating questions! 🎯")
            }.onFailure { err ->
                _activeQuiz.value = _activeQuiz.value?.copy(isLoadingNewQuestions = false)
                _quizGenerationError.value = err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not generate new unseen questions for Level $targetLevel. Check your connection and tap Retry."
            }
        }
    }

    fun appendMoreQuestionsToQuiz(count: Int = 5) {
        val current = _activeQuiz.value ?: return
        quizLoadJob?.cancel()
        _quizGenerationError.value = null
        quizLoadJob = viewModelScope.launch {
            _activeQuiz.value = current.copy(isLoadingNewQuestions = true)
            val seenIds = current.seenQuestionIds + current.questions.map { it.id }.toSet()
            val seenTopics = current.questions.map { it.topic }.toSet()
            val subjectDisplay = when {
                !current.subjectId.isNullOrBlank() -> resolveSubjectDisplay(current.subjectId)
                current.isMockExam -> "SEE Full Mock Exam"
                else -> "SEE Mixed Practice"
            }

            val batchResult = repository.fetchOrGenerateRoundBatch(
                subjectId = current.subjectId,
                subjectName = subjectDisplay,
                isMockExam = current.isMockExam,
                seenQuestionIds = seenIds,
                seenTopics = seenTopics,
                count = count,
                curriculum = _profile.value.curriculum,
                grade = _profile.value.grade,
                difficultyLevel = current.difficultyLevel
            )

            batchResult.onSuccess { batch ->
                val nextIndex = current.questions.size
                val combined = current.questions + batch.questions

                _activeQuiz.value = current.copy(
                    questions = combined,
                    currentIndex = nextIndex,
                    selectedOptionIndex = null,
                    isSubmitted = false,
                    hintsRevealed = 0,
                    isCompleted = false,
                    isLoadingNewQuestions = false,
                    seenQuestionIds = seenIds + batch.questions.map { it.id },
                    newTopicsIntroduced = batch.questions.map { it.topic }.distinct()
                )
                startQuizTimer()
                showToast(batch.offlineNotice ?: "Added ${batch.questions.size} fresh non-repeating questions! 🚀")
            }.onFailure { err ->
                _activeQuiz.value = _activeQuiz.value?.copy(isLoadingNewQuestions = false)
                _quizGenerationError.value = err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not generate more unseen questions right now. Check your connection and tap Retry."
            }
        }
    }

    fun generateAiQuestionsForQuiz() {
        val current = _activeQuiz.value ?: return
        quizLoadJob?.cancel()
        _quizGenerationError.value = null
        quizLoadJob = viewModelScope.launch {
            _activeQuiz.value = current.copy(isLoadingNewQuestions = true)
            val coveredTopics = current.questions.map { it.topic }
            val fallbackSubject = _subjects.value.shuffled().firstOrNull()
            val targetSubjectId = current.subjectId?.takeIf { it.isNotBlank() }
                ?: fallbackSubject?.id
                ?: "see_g10_comp_math"
            val targetSubjectName = resolveSubjectDisplay(targetSubjectId)
            val targetLevel = if (current.unlockedNextLevel) {
                (current.difficultyLevel + 1).coerceAtMost(5)
            } else {
                current.difficultyLevel
            }

            val result = repository.generateAiQuizQuestions(
                subjectId = targetSubjectId,
                subjectName = targetSubjectName,
                curriculum = _profile.value.curriculum,
                grade = _profile.value.grade,
                difficultyLevel = targetLevel,
                topicsCovered = coveredTopics,
                count = 5
            )

            result.onSuccess { aiQuestions ->
                val nextRound = current.roundNumber + 1
                _activeQuiz.value = ActiveQuizState(
                    title = "AI Adaptive L$targetLevel: $targetSubjectName (Round $nextRound)",
                    questions = aiQuestions,
                    currentIndex = 0,
                    selectedOptionIndex = null,
                    isSubmitted = false,
                    score = 0,
                    hintsRevealed = 0,
                    userAnswers = mutableMapOf(),
                    isCompleted = false,
                    roundNumber = nextRound,
                    subjectId = targetSubjectId,
                    subjectName = targetSubjectName,
                    difficultyLevel = targetLevel,
                    isMockExam = current.isMockExam,
                    seenQuestionIds = current.seenQuestionIds + aiQuestions.map { it.id },
                    cumulativeScore = current.cumulativeScore + current.score,
                    cumulativeTotal = current.cumulativeTotal + current.questions.size,
                    isLoadingNewQuestions = false,
                    autoAdvanceEnabled = current.autoAdvanceEnabled,
                    newTopicsIntroduced = aiQuestions.map { it.topic }.distinct()
                )
                startQuizTimer()
                showToast("AI created ${aiQuestions.size} fresh non-repeating questions for $targetSubjectName! 🤖")
            }.onFailure { err ->
                _activeQuiz.value = _activeQuiz.value?.copy(isLoadingNewQuestions = false)
                _quizGenerationError.value = err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not generate new AI questions right now. Please check your connection and retry."
            }
        }
    }

    fun dismissQuizGenerationError() {
        _quizGenerationError.value = null
    }

    fun toggleAutoAdvance(enabled: Boolean) {
        val current = _activeQuiz.value ?: return
        _activeQuiz.value = current.copy(autoAdvanceEnabled = enabled)
    }

    fun revealQuizHint() {
        val current = _activeQuiz.value ?: return
        _activeQuiz.value = current.copy(hintsRevealed = current.hintsRevealed + 1)
    }

    // Pomodoro Timer
    fun setPomodoroMode(mode: PomodoroMode) {
        _pomodoroMode.value = mode
        _remainingSeconds.value = mode.minutes * 60
        stopPomodoroTimer()
    }

    fun togglePomodoroTimer() {
        if (_isTimerRunning.value) {
            stopPomodoroTimer()
        } else {
            startPomodoroTimer()
        }
    }

    private fun startPomodoroTimer() {
        _isTimerRunning.value = true
        pomodoroTimerJob?.cancel()
        pomodoroTimerJob = viewModelScope.launch {
            while (_remainingSeconds.value > 0) {
                delay(1000)
                _remainingSeconds.value -= 1
            }
            _isTimerRunning.value = false
            onPomodoroComplete()
        }
    }

    private fun stopPomodoroTimer() {
        _isTimerRunning.value = false
        pomodoroTimerJob?.cancel()
    }

    fun resetPomodoroTimer() {
        stopPomodoroTimer()
        _remainingSeconds.value = _pomodoroMode.value.minutes * 60
    }

    fun setAmbientSound(sound: String) {
        _ambientSound.value = sound
    }

    private fun onPomodoroComplete() {
        val duration = _pomodoroMode.value.minutes
        val label = _pomodoroMode.value.label
        val subId = _selectedTutorSubject.value?.id ?: _subjects.value.firstOrNull()?.id ?: "general"
        viewModelScope.launch {
            repository.savePomodoroSession(duration, subId, label)
            _profile.value = repository.getStudentProfile()
            showToast("Focus session complete! +${duration * 2} XP added 🏆")
        }
    }

    // Assignment actions
    fun addAssignment(title: String, subjectId: String, dueMillis: Long, priority: Priority, notes: String) {
        viewModelScope.launch {
            repository.addAssignment(title, subjectId, dueMillis, priority, notes)
            showToast("Homework task added to planner!")
        }
    }

    fun toggleAssignment(assignment: Assignment) {
        viewModelScope.launch {
            repository.toggleAssignment(assignment)
        }
    }

    fun deleteAssignment(assignment: Assignment) {
        viewModelScope.launch {
            repository.deleteAssignment(assignment)
        }
    }

    // Profile & settings
    fun updateProfile(
        name: String,
        grade: String,
        curriculum: Curriculum,
        targetExam: String,
        examDateMillis: Long,
        dailyGoalMinutes: Int,
        learningStyle: String,
        themePalette: String,
        challengesEnabled: Boolean,
        soundsEnabled: Boolean,
        language: String
    ) {
        val updated = _profile.value.copy(
            name = name,
            grade = grade,
            curriculum = curriculum,
            targetExam = targetExam,
            examDateMillis = examDateMillis,
            dailyStudyGoalMinutes = dailyGoalMinutes,
            preferredLearningStyle = learningStyle,
            themePalette = themePalette,
            friendlyChallengesEnabled = challengesEnabled,
            soundEffectsEnabled = soundsEnabled,
            selectedLanguage = language
        )
        _profile.value = updated
        viewModelScope.launch {
            repository.saveStudentProfile(updated)
        }
        showToast("Profile settings saved!")
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.resetAllUserData()
            _profile.value = repository.getStudentProfile()
            _chatMessages.value = listOf(defaultGreetingMessage())
            showToast("All user data successfully cleared")
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterSubject(id: String?) {
        _filterSubjectId.value = id
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        repository.stopCloudSync()
        tts?.shutdown()
        pomodoroTimerJob?.cancel()
        quizTimerJob?.cancel()
        quizLoadJob?.cancel()
    }
}
