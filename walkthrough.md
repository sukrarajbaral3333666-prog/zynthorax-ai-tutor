# Zynthorax AI Tutor — Security & Verification Walkthrough

## Architecture & Upgrade Summary
- **Rebranding**: Migrated all user-facing branding, launcher artwork, strings, notifications, AI system prompts, auth/settings dialogs, and tests to **Zynthorax AI Tutor** while preserving `applicationId = "com.example"` and signing configurations.
- **Official Nepal CDC Grade 10 SEE Curriculum**: All 7 SEE Grade 10 subjects (`see_g10_comp_math`, `see_g10_science_tech`, `see_g10_english`, `see_g10_nepali`, `see_g10_social`, `see_g10_opt_math`, `see_g10_comp_sci`), 20 initial seed quiz questions (`6+4+2+2+2+2+2`), and 13 chapter exercises are strictly curriculum-scoped so higher-grade/other-board content never leaks into Nepal SEE views.
- **5-Level Difficulty Progression & Non-Repeating AI Question Engine**: Each subject maintains independent levels `1..5` (`Basic` → `Expert Challenge`) unlocking at `>= 80%` accuracy, backed by `Firebase.ai` (`gemini-4-hydrogen` / `gemini-3.5-flash-lite`), `Schema.obj(...)` structured output, `isValidQuestion()` validation, and SHA-256 `normalizedPromptHash()` deduplication in Room and Firestore.

---

# Security Summary

1. **Authentication & Session Scoping**:
   - Replaced legacy demo credential login with Jetpack `CredentialManager` Google Sign-In (`GetSignInWithGoogleOption` for interactive sign-in, `GetGoogleIdOption` for silent startup sign-in, single option per `GetCredentialRequest`) using `R.string.default_web_client_id`, plus an explicit **Explore Nepal SEE Curriculum (Free Guest)** mode that keeps cloud sync disabled.
   - Sign-out detaches cloud sync and clears active auth inside `withContext(NonCancellable)` before `Firebase.auth.signOut()`, while `MainActivity` gates authenticated screens behind `FirebaseAuth` state and keys the `StudyNovaViewModel` instance (`key = sessionKey`) to prevent cross-account listener/data leakage.
   - Confirmed zero occurrences in `app/src/main/` of `signInAnonymously`, `signInWithEmailAndPassword`, hardcoded Web Client IDs, or direct `BuildConfig.GEMINI_API_KEY` calls.

2. **Firebase App Check & AI Logic**:
   - `configureAppCheck(this, intent)` executes in `MainActivity.onCreate()` before `setContent` and ViewModel creation, initializing `Firebase.appCheck` with `DebugAppCheckProviderFactory` (with optional debug token support) for debug/CI or `PlayIntegrityAppCheckProviderFactory` for release builds.
   - All generative tutor streaming, structured question generation, note summarization, OCR/multimodal image analysis, and flashcards use Firebase AI Logic (`Firebase.ai`) exclusively.

3. **Zero-Trust Cloud Firestore Security Rules & Code-to-Rules Parity**:
   - Named database (`R.string.firestore_database_id` = `ai-studio-android-107098b2-93ab-4cc5-83cb-aa22f52f59ac`) is initialized consistently via `FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))`.
   - `firestore.rules` denies all access by default (`match /{document=**} { allow read, write: if false; }`), restricts `/users/{userId}` (`allow list: if false`) and all 9 subcollections (`subjectProgress`, `seenQuestions`, `completedChapters`, `quizAttempts`, `tutorMessages`, `studyMaterials`, `flashcards`, `assignments`, `pomodoroSessions`) strictly to `request.auth.uid == userId`, blocks `@DocumentId` `"id"` key injection, validates field schemas/string sizes/integer ranges (`unlockedLevel` and `currentLevel` in `1..5`, `accuracyPercent` in `0..100`), enforces `createdAt` immutability on updates, and requires server timestamps (`<= request.time`).
   - `FirestoreSyncRepository` mirrors every field, path, `FieldValue.serverTimestamp()`, `ServerTimestampBehavior.ESTIMATE`, immutable `createdAt`, `CancellationException` re-throw, and `handleFirestoreError(...)` wrapping.

---

## PoC Verification

| Check | Scope | Command / Tool | Result |
| --- | --- | --- | --- |
| Firestore Rules Unit Tests | Unauthenticated denial, owner CRUD, cross-user denial, `@DocumentId` rejection, timestamp/difficulty bounds, all 9 subcollections | `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js` | **PASS (5/5 tests)** |
| Android JVM & Robolectric Tests | Zynthorax branding, 7 study modes, 8 curricula, 7 SEE subjects & 20 seed questions, `isValidQuestion` + `normalizedPromptHash`, Room 5-level `>= 80%` unlock & SEE scoping | `JAVA_TOOL_OPTIONS="-Drobolectric.offline=true -Drobolectric.dependency.dir=/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7" gradle :app:testDebugUnitTest` | **PASS (8/8 tests: 5 Robolectric + 3 JVM)** |
| Static Security & Parity Audit | Forbidden auth/key/parameterless Firestore patterns in `app/src/main` | `grep -rnE ... app/src/main` | **PASS (0 matches)** |
| Full Android Build | APK compilation with KSP, Compose, Firebase Auth/Firestore/AI Logic/App Check | `compile_applet` | **PASS (`Build succeeded - the applet is compiled`)** |
