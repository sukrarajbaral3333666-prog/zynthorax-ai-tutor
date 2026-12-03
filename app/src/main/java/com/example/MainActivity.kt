package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.Curriculum
import com.example.data.model.StudyMode
import com.example.data.repository.FirestoreSyncRepository
import com.example.ui.MainTab
import com.example.ui.StudyNovaViewModel
import com.example.ui.SubScreen
import com.example.ui.components.StudyNovaBottomNav
import com.example.ui.components.StudyNovaTopBar
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CollaborationScreen
import com.example.ui.screens.CurriculumAuditScreen
import com.example.ui.screens.FeaturesDirectoryScreen
import com.example.ui.screens.FlashcardReviewScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MaterialsScreen
import com.example.ui.screens.NoteDetailScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.QuizSessionScreen
import com.example.ui.screens.SeeCurriculumExplorerScreen
import com.example.ui.screens.TutorScreen
import com.example.ui.theme.StudyNovaTheme
import com.example.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val credentialManager = remember(context) { CredentialManager.create(context) }
            val firestoreSync = remember(context) { FirestoreSyncRepository(context.applicationContext) }

            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            var isGuestSeeMode by remember { mutableStateOf(false) }
            var pendingOnboarding by remember { mutableStateOf<Triple<Curriculum, String, String>?>(null) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                    if (auth.currentUser != null) {
                        isGuestSeeMode = false
                    }
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            val sessionKey = currentUser?.uid ?: if (isGuestSeeMode) "guest_see" else null

            if (sessionKey == null) {
                StudyNovaTheme(themePalette = "Claude Warm") {
                    AuthScreen(
                        onAuthSuccess = { curriculum, grade, targetExam ->
                            pendingOnboarding = Triple(curriculum, grade, targetExam)
                            currentUser = Firebase.auth.currentUser
                        },
                        onExploreSeeCurriculum = {
                            isGuestSeeMode = true
                        }
                    )
                }
            } else {
                key(sessionKey) {
                    val userSnapshot = currentUser
                    val guestSnapshot = userSnapshot == null
                    val viewModel: StudyNovaViewModel = viewModel(
                        key = sessionKey,
                        factory = viewModelFactory {
                            initializer {
                                StudyNovaViewModel(
                                    application = application,
                                    firestoreSync = firestoreSync,
                                    firebaseUser = userSnapshot,
                                    isGuestMode = guestSnapshot
                                )
                            }
                        }
                    )

                    LaunchedEffect(sessionKey, pendingOnboarding) {
                        val onboarding = pendingOnboarding
                        if (onboarding != null && !guestSnapshot) {
                            viewModel.applyOnboardingCurriculum(
                                curriculum = onboarding.first,
                                grade = onboarding.second,
                                targetExam = onboarding.third
                            )
                            pendingOnboarding = null
                        }
                    }

                    LaunchedEffect(sessionKey, guestSnapshot) {
                        if (guestSnapshot) {
                            viewModel.openSeeCurriculum()
                        }
                    }

                    val profile by viewModel.profile.collectAsStateWithLifecycle()
                    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
                    val subScreen by viewModel.subScreen.collectAsStateWithLifecycle()
                    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
                    val isGuestMode by viewModel.isPublicGuestMode.collectAsStateWithLifecycle()
                    val snackbarHostState = remember { SnackbarHostState() }

                    LaunchedEffect(toastMessage) {
                        toastMessage?.let { msg ->
                            snackbarHostState.showSnackbar(msg)
                            viewModel.clearToast()
                        }
                    }

                    StudyNovaTheme(themePalette = profile.themePalette) {
                        BackHandler(enabled = subScreen != SubScreen.NONE || currentTab != MainTab.HOME) {
                            viewModel.handleBack()
                        }

                        val showBars = subScreen == SubScreen.NONE

                        Scaffold(
                            topBar = {
                                if (showBars) {
                                    StudyNovaTopBar(
                                        profile = profile,
                                        onProfileClick = { viewModel.navigateTo(SubScreen.PROFILE_SETTINGS) }
                                    )
                                }
                            },
                            bottomBar = {
                                if (showBars) {
                                    StudyNovaBottomNav(
                                        currentTab = currentTab,
                                        onTabSelected = { viewModel.setTab(it) }
                                    )
                                }
                            },
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            modifier = Modifier.fillMaxSize()
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                                    .consumeWindowInsets(innerPadding)
                            ) {
                                AnimatedContent(
                                    targetState = Pair(currentTab, subScreen),
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "screen_transition"
                                ) { (_, currentSub) ->
                                    when (currentSub) {
                                        SubScreen.NOTE_DETAIL -> {
                                            val mat by viewModel.selectedMaterial.collectAsStateWithLifecycle()
                                            mat?.let { selectedMat ->
                                                NoteDetailScreen(
                                                    material = selectedMat,
                                                    onBack = { viewModel.handleBack() },
                                                    onToggleBookmark = { viewModel.toggleBookmark(selectedMat) },
                                                    onAskNotesInTutor = {
                                                        viewModel.setTutorMode(StudyMode.ASK_NOTES)
                                                        viewModel.setTab(MainTab.TUTOR)
                                                    },
                                                    onPracticeFlashcards = {
                                                        viewModel.startFlashcardReview(selectedMat.subjectId)
                                                    },
                                                    onStartQuiz = { subId ->
                                                        viewModel.startQuiz(subId, false)
                                                    },
                                                    onToast = { viewModel.showToast(it) }
                                                )
                                            }
                                        }

                                        SubScreen.QUIZ_SESSION -> {
                                            val quizState by viewModel.activeQuiz.collectAsStateWithLifecycle()
                                            val quizGenError by viewModel.quizGenerationError.collectAsStateWithLifecycle()
                                            quizState?.let { activeQ ->
                                                QuizSessionScreen(
                                                    state = activeQ,
                                                    quizGenerationError = quizGenError,
                                                    onSelectOption = { viewModel.selectQuizOption(it) },
                                                    onSubmitAnswer = { viewModel.submitQuizAnswer() },
                                                    onNextQuestion = { viewModel.nextQuizQuestion() },
                                                    onRevealHint = { viewModel.revealQuizHint() },
                                                    onContinueWithNewQuestions = { viewModel.continueQuizWithNewQuestions(it) },
                                                    onAppendMoreQuestions = { viewModel.appendMoreQuestionsToQuiz() },
                                                    onGenerateAiQuestions = { viewModel.generateAiQuestionsForQuiz() },
                                                    onRetryInitialLoad = { viewModel.retryQuizLoad() },
                                                    onDismissError = { viewModel.dismissQuizGenerationError() },
                                                    onToggleAutoAdvance = { viewModel.toggleAutoAdvance(it) },
                                                    onBack = { viewModel.handleBack() }
                                                )
                                            }
                                        }

                                        SubScreen.FLASHCARD_REVIEW -> {
                                            val deck by viewModel.activeDeck.collectAsStateWithLifecycle()
                                            val idx by viewModel.deckIndex.collectAsStateWithLifecycle()
                                            val isFlipped by viewModel.isCardFlipped.collectAsStateWithLifecycle()

                                            FlashcardReviewScreen(
                                                cards = deck,
                                                currentIndex = idx,
                                                isFlipped = isFlipped,
                                                onFlip = { viewModel.flipCard() },
                                                onRate = { viewModel.rateFlashcard(it) },
                                                onBack = { viewModel.handleBack() }
                                            )
                                        }

                                        SubScreen.FEATURES_DIRECTORY -> {
                                            FeaturesDirectoryScreen(
                                                features = viewModel.allFeatures,
                                                onLaunchFeature = { feature ->
                                                    when {
                                                        feature.id.startsWith("feat_tutor_") -> {
                                                            when (feature.id) {
                                                                "feat_tutor_step" -> viewModel.setTutorMode(StudyMode.STEP_BY_STEP)
                                                                "feat_tutor_beginner" -> viewModel.setTutorMode(StudyMode.BEGINNER)
                                                                "feat_tutor_exam" -> viewModel.setTutorMode(StudyMode.EXAM_MODE)
                                                                "feat_tutor_quick" -> viewModel.setTutorMode(StudyMode.QUICK_REVISION)
                                                                "feat_tutor_deep" -> viewModel.setTutorMode(StudyMode.DEEP_LEARNING)
                                                                "feat_tutor_notes" -> viewModel.setTutorMode(StudyMode.ASK_NOTES)
                                                            }
                                                            viewModel.setTab(MainTab.TUTOR)
                                                        }
                                                        feature.id.contains("quiz") -> viewModel.setTab(MainTab.PRACTICE)
                                                        feature.id.contains("flashcard") -> viewModel.startFlashcardReview(null)
                                                        feature.id.contains("audit") -> viewModel.navigateTo(SubScreen.CURRICULUM_AUDIT)
                                                        feature.id.contains("curricula") || feature.id.contains("see") -> viewModel.navigateTo(SubScreen.SEE_CURRICULUM_EXPLORER)
                                                        feature.id.contains("collab") -> viewModel.navigateTo(SubScreen.COLLABORATION)
                                                        feature.id.contains("admin") -> viewModel.navigateTo(SubScreen.ADMIN_DASHBOARD)
                                                        feature.id.contains("pomodoro") || feature.id.contains("ambient") || feature.id.contains("homework") || feature.id.contains("analytics") -> viewModel.setTab(MainTab.PLANNER)
                                                        feature.id.contains("ocr") || feature.id.contains("doc") || feature.id.contains("mind_map") || feature.id.contains("formula") -> viewModel.setTab(MainTab.MATERIALS)
                                                        else -> viewModel.setTab(MainTab.HOME)
                                                    }
                                                },
                                                onBack = { viewModel.handleBack() }
                                            )
                                        }

                                        SubScreen.PROFILE_SETTINGS -> {
                                            ProfileSettingsScreen(
                                                profile = profile,
                                                onSaveProfile = { name, grade, curriculum, exam, examDate, goal, style, theme, challenges, sounds, lang ->
                                                    viewModel.updateProfile(
                                                        name, grade, curriculum, exam, examDate, goal, style, theme, challenges, sounds, lang
                                                    )
                                                },
                                                onClearAllData = { viewModel.clearAllData() },
                                                onBack = { viewModel.handleBack() },
                                                onToast = { viewModel.showToast(it) },
                                                onNavigateSub = { viewModel.navigateTo(it) },
                                                onLogout = {
                                                    viewModel.logout(credentialManager) {
                                                        isGuestSeeMode = false
                                                        currentUser = null
                                                    }
                                                }
                                            )
                                        }

                                        SubScreen.COLLABORATION -> {
                                            CollaborationScreen(
                                                onBack = { viewModel.handleBack() },
                                                onToast = { viewModel.showToast(it) }
                                            )
                                        }

                                        SubScreen.ADMIN_DASHBOARD -> {
                                            AdminDashboardScreen(
                                                onBack = { viewModel.handleBack() },
                                                onToast = { viewModel.showToast(it) }
                                            )
                                        }

                                        SubScreen.SEE_CURRICULUM_EXPLORER -> {
                                            val completedChapters by viewModel.completedChapterIds.collectAsStateWithLifecycle()
                                            SeeCurriculumExplorerScreen(
                                                isGuestMode = isGuestMode,
                                                completedChapterIds = completedChapters,
                                                onBack = { viewModel.handleBack() },
                                                onAskInTutor = { _, _, prompt ->
                                                    viewModel.setTab(MainTab.TUTOR)
                                                    viewModel.sendTutorMessage(prompt)
                                                },
                                                onStartChapterQuiz = { subjectId, _, _ ->
                                                    viewModel.startQuiz(subjectId, false)
                                                },
                                                onMarkChapterCompleted = { subjectId, subjectName, chapterId, chapterTitle ->
                                                    viewModel.markChapterCompleted(subjectId, subjectName, chapterId, chapterTitle)
                                                },
                                                onRequireLogin = {
                                                    viewModel.logout(credentialManager) {
                                                        isGuestSeeMode = false
                                                        currentUser = null
                                                    }
                                                },
                                                onToast = { viewModel.showToast(it) }
                                            )
                                        }

                                        SubScreen.CURRICULUM_AUDIT -> {
                                            CurriculumAuditScreen(
                                                currentCurriculum = profile.curriculum,
                                                onBack = { viewModel.handleBack() },
                                                onExploreCurriculum = {
                                                    viewModel.navigateTo(SubScreen.SEE_CURRICULUM_EXPLORER)
                                                },
                                                onStartPractice = { subId ->
                                                    viewModel.startQuiz(subId, false)
                                                },
                                                onAskTutor = { prompt ->
                                                    viewModel.setTab(MainTab.TUTOR)
                                                    viewModel.sendTutorMessage(prompt)
                                                }
                                            )
                                        }

                                        SubScreen.NONE -> {
                                            when (currentTab) {
                                                MainTab.HOME -> {
                                                    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
                                                    val recs by viewModel.recommendations.collectAsStateWithLifecycle()
                                                    val progressMap by viewModel.subjectProgressMap.collectAsStateWithLifecycle()

                                                    HomeScreen(
                                                        profile = profile,
                                                        subjects = subjects,
                                                        recommendations = recs,
                                                        subjectProgress = progressMap,
                                                        isGuestMode = isGuestMode,
                                                        onNavigateTab = { viewModel.setTab(it) },
                                                        onNavigateSub = { viewModel.navigateTo(it) },
                                                        onStartPracticeSubject = { subId ->
                                                            viewModel.startQuiz(subId, false)
                                                        }
                                                    )
                                                }

                                                MainTab.TUTOR -> {
                                                    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
                                                    val mode by viewModel.tutorMode.collectAsStateWithLifecycle()
                                                    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
                                                    val selectedSub by viewModel.selectedTutorSubject.collectAsStateWithLifecycle()
                                                    val isGenerating by viewModel.isTutorGenerating.collectAsStateWithLifecycle()
                                                    val isSpeaking by viewModel.isTtsSpeaking.collectAsStateWithLifecycle()
                                                    val currentProfile by viewModel.profile.collectAsStateWithLifecycle()

                                                    TutorScreen(
                                                        messages = messages,
                                                        currentMode = mode,
                                                        subjects = subjects,
                                                        selectedSubject = selectedSub,
                                                        curriculum = currentProfile.curriculum,
                                                        isGenerating = isGenerating,
                                                        isSpeaking = isSpeaking,
                                                        selectedLanguage = currentProfile.selectedLanguage,
                                                        selectedVoiceType = currentProfile.voiceType,
                                                        voicePitch = currentProfile.voicePitch,
                                                        voiceSpeed = currentProfile.voiceSpeed,
                                                        onModeSelected = { viewModel.setTutorMode(it) },
                                                        onSubjectSelected = { viewModel.setTutorSubject(it) },
                                                        onLanguageSelected = { viewModel.updateAssistantLanguage(it) },
                                                        onVoiceSettingsChanged = { type, pitch, speed -> viewModel.updateVoiceType(type, pitch, speed) },
                                                        onPreviewVoice = { viewModel.previewVoice() },
                                                        onClearChat = { viewModel.clearChatMessages() },
                                                        onSendMessage = { text, imgUri -> viewModel.sendTutorMessage(text, imgUri) },
                                                        onRetryLastMessage = { viewModel.retryLastTutorMessage() },
                                                        onToggleSpeech = { viewModel.speakText(it) },
                                                        onToggleRaw = { viewModel.toggleChatRawView(it) },
                                                        onSimplifyClick = { viewModel.simplifyExplanation(it) },
                                                        onQuizClick = { viewModel.generateQuizForExplanation(it) },
                                                        onSaveToNotes = { viewModel.saveTutorResponseToNotes(it) },
                                                        onToast = { viewModel.showToast(it) }
                                                    )
                                                }

                                                MainTab.MATERIALS -> {
                                                    val materials by viewModel.materials.collectAsStateWithLifecycle()
                                                    val subjects by viewModel.subjects.collectAsStateWithLifecycle()

                                                    MaterialsScreen(
                                                        materials = materials,
                                                        subjects = subjects,
                                                        onOpenMaterial = { viewModel.openMaterial(it) },
                                                        onToggleBookmark = { viewModel.toggleBookmark(it) },
                                                        onDeleteMaterial = { viewModel.deleteMaterial(it) },
                                                        onAddMaterial = { title, subId, content, tags ->
                                                            viewModel.addStudyNote(title, subId, content, tags)
                                                        },
                                                        onImportPdf = { uri -> viewModel.importPdfDocument(uri) },
                                                        onScanCameraPage = { uri -> viewModel.scanCameraPageToNote(uri) },
                                                        onStartQuiz = { subId ->
                                                            viewModel.startQuiz(subId, false)
                                                        }
                                                    )
                                                }

                                                MainTab.PRACTICE -> {
                                                    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
                                                    val flashcards by viewModel.flashcards.collectAsStateWithLifecycle()
                                                    val quizResults by viewModel.quizResults.collectAsStateWithLifecycle()
                                                    val progressMap by viewModel.subjectProgressMap.collectAsStateWithLifecycle()
                                                    val diffSelections by viewModel.selectedDifficultyBySubject.collectAsStateWithLifecycle()

                                                    PracticeScreen(
                                                        subjects = subjects,
                                                        flashcards = flashcards,
                                                        quizResults = quizResults,
                                                        subjectProgress = progressMap,
                                                        selectedDifficultyBySubject = diffSelections,
                                                        onSelectDifficulty = { subId, level ->
                                                            viewModel.selectSubjectDifficulty(subId, level)
                                                        },
                                                        onStartQuiz = { subId, isMock, level ->
                                                            viewModel.startQuiz(subId, isMock, level)
                                                        },
                                                        onStartFlashcardReview = { subId ->
                                                            viewModel.startFlashcardReview(subId)
                                                        },
                                                        onOpenCoverageAudit = {
                                                            viewModel.navigateTo(SubScreen.CURRICULUM_AUDIT)
                                                        }
                                                    )
                                                }

                                                MainTab.PLANNER -> {
                                                    val assignments by viewModel.assignments.collectAsStateWithLifecycle()
                                                    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
                                                    val pomodoroMode by viewModel.pomodoroMode.collectAsStateWithLifecycle()
                                                    val remainingSecs by viewModel.remainingSeconds.collectAsStateWithLifecycle()
                                                    val isRunning by viewModel.isTimerRunning.collectAsStateWithLifecycle()
                                                    val ambientSound by viewModel.ambientSound.collectAsStateWithLifecycle()

                                                    PlannerScreen(
                                                        assignments = assignments,
                                                        subjects = subjects,
                                                        pomodoroMode = pomodoroMode,
                                                        remainingSeconds = remainingSecs,
                                                        isTimerRunning = isRunning,
                                                        ambientSound = ambientSound,
                                                        onSelectPomodoroMode = { viewModel.setPomodoroMode(it) },
                                                        onToggleTimer = { viewModel.togglePomodoroTimer() },
                                                        onResetTimer = { viewModel.resetPomodoroTimer() },
                                                        onSelectAmbientSound = { viewModel.setAmbientSound(it) },
                                                        onToggleAssignment = { viewModel.toggleAssignment(it) },
                                                        onDeleteAssignment = { viewModel.deleteAssignment(it) },
                                                        onAddAssignment = { title, subId, due, priority, notes ->
                                                            viewModel.addAssignment(title, subId, due, priority, notes)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
