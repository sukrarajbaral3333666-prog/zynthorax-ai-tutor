package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.data.model.Curriculum
import com.example.data.model.DifficultyLevel
import com.example.data.model.QuestionFormat
import com.example.data.model.QuestionType
import com.example.data.model.QuizQuestion
import com.example.data.model.StudyMode
import com.example.data.model.isNearDuplicatePrompt
import com.example.data.model.isValidQuestion
import com.example.data.model.normalizedPromptHash
import com.example.data.model.withZigzaggedOptions
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID

object GeminiService {
    private const val TAG = "GeminiService"
    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    private val materialAnalysisSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "summary" to Schema.string(description = "2-3 concise summary sentences"),
                "keyPoints" to Schema.array(
                    items = Schema.string(),
                    description = "5 high-yield key takeaways"
                ),
                "formulas" to Schema.array(
                    items = Schema.string(),
                    description = "Important formulas, definitions, or rules"
                ),
                "mindMap" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "id" to Schema.string(),
                            "label" to Schema.string(),
                            "parentId" to Schema.string(nullable = true),
                            "depth" to Schema.integer()
                        )
                    ),
                    description = "Mind map hierarchy starting from root depth 0"
                ),
                "flashcards" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "front" to Schema.string(),
                            "back" to Schema.string(),
                            "hint" to Schema.string()
                        )
                    ),
                    description = "3-5 active recall flashcards"
                )
            )
        )
    }

    private val quizSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "topic" to Schema.string(description = "Specific chapter/topic within the active syllabus"),
                            "questionFormat" to Schema.enumeration(
                                values = listOf("MCQ", "SHORT_ANSWER", "LONG_ANSWER", "NUMERICAL", "APPLICATION"),
                                description = "Pedagogical classification of the question"
                            ),
                            "questionText" to Schema.string(description = "Clear self-contained question stem"),
                            "options" to Schema.array(
                                items = Schema.string(),
                                description = "Exactly 4 distinct plausible answer choices with only 1 correct choice"
                            ),
                            "correctOptionIndex" to Schema.integer(description = "0-based index (0..3) of the single correct option"),
                            "explanation" to Schema.string(description = "Complete step-by-step worked solution"),
                            "hints" to Schema.array(
                                items = Schema.string(),
                                description = "2 progressive hints without giving away the answer"
                            ),
                            "modelSolution" to Schema.string(description = "Concise exam marking-scheme answer")
                        )
                    )
                )
            )
        )
    }

    private fun materialConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = materialAnalysisSchema
        temperature = 0.35f
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun quizConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = quizSchema
        temperature = 0.72f
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryMaterialModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = materialConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackMaterialModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = materialConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = quizConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = quizConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun createTutorModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemPrompt) },
        generationConfig = generationConfig {
            temperature = 0.6f
            topP = 0.95f
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    suspend fun askTutorStream(
        userMessage: String,
        mode: StudyMode,
        subjectName: String?,
        curriculum: Curriculum,
        grade: String,
        notesContext: String? = null,
        language: String = "English",
        bitmap: Bitmap? = null,
        onStreamingChunk: (String) -> Unit = {}
    ): String = withContext(Dispatchers.IO) {
        val systemPrompt = buildSystemPrompt(
            mode = mode,
            subject = subjectName,
            curriculum = curriculum,
            grade = grade,
            notesContext = notesContext,
            language = language
        )
        val primaryTutor = createTutorModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallbackTutor = createTutorModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

        val effectivePrompt = when {
            userMessage.isNotBlank() -> userMessage.trim()
            bitmap != null -> "Please analyze this uploaded textbook or homework image. Extract any equations, questions, or diagrams, and provide a clear step-by-step explanation in $language."
            else -> "Hello! Can you help me review key concepts for this subject?"
        }

        val inputContent: Content = content {
            if (bitmap != null) {
                image(bitmap)
            }
            text(effectivePrompt)
        }

        val reply = runWithFallback(primaryTutor, fallbackTutor) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamingChunk(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (reply.isBlank()) {
            throw IllegalStateException("Zynthorax AI Tutor received an empty response. Please try again.")
        }
        reply
    }

    suspend fun analyzeStudyMaterial(
        text: String,
        subject: String,
        curriculum: Curriculum = Curriculum.NEPAL_SEE,
        grade: String = "Grade 10 (SEE)"
    ): MaterialAnalysisResult = withContext(Dispatchers.IO) {
        val clippedText = text.trim().take(24_000)
        val scopeNote = if (curriculum == Curriculum.NEPAL_SEE) {
            "Align with official Nepal CDC Grade 10 SEE ($grade) syllabus. Do not introduce Grade 11-12 topics like calculus."
        } else {
            "Align with ${curriculum.displayName} ($grade)."
        }

        val prompt = """
            You are Zynthorax AI Tutor's academic note analyzer. $scopeNote
            Analyze the following study material for the subject '$subject':
            ---
            $clippedText
            ---
            Produce a structured summary, 5 high-yield key points, key formulas/definitions, a hierarchical mindMap array, and 3-5 active recall flashcards.
        """.trimIndent()

        val jsonString = runWithFallback(primaryMaterialModel, fallbackMaterialModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI analysis returned empty JSON output.")
        }

        parseAnalysisJson(jsonString, subject)
    }

    private fun parseAnalysisJson(jsonStr: String, subject: String): MaterialAnalysisResult {
        val obj = JSONObject(jsonStr)
        val summary = obj.optString("summary", "Summary of $subject material.")
        val keyPoints = mutableListOf<String>()
        val keyArray = obj.optJSONArray("keyPoints")
        if (keyArray != null) {
            for (i in 0 until keyArray.length()) {
                val item = keyArray.optString(i).trim()
                if (item.isNotEmpty()) keyPoints.add(item)
            }
        }
        val formulas = mutableListOf<String>()
        val formArray = obj.optJSONArray("formulas")
        if (formArray != null) {
            for (i in 0 until formArray.length()) {
                val item = formArray.optString(i).trim()
                if (item.isNotEmpty()) formulas.add(item)
            }
        }
        val mindMap = obj.optJSONArray("mindMap")?.toString() ?: "[]"
        val flashcards = mutableListOf<FlashcardData>()
        val fcArray = obj.optJSONArray("flashcards")
        if (fcArray != null) {
            for (i in 0 until fcArray.length()) {
                val cardObj = fcArray.optJSONObject(i) ?: continue
                val front = cardObj.optString("front").trim()
                val back = cardObj.optString("back").trim()
                val hint = cardObj.optString("hint").trim()
                if (front.isNotEmpty() && back.isNotEmpty()) {
                    flashcards.add(FlashcardData(front = front, back = back, hint = hint))
                }
            }
        }
        return MaterialAnalysisResult(
            summary = summary,
            keyPoints = keyPoints,
            formulas = formulas,
            mindMapNodesJson = mindMap,
            flashcards = flashcards
        )
    }

    suspend fun generateQuizQuestions(
        subjectId: String,
        subjectName: String,
        curriculum: Curriculum,
        grade: String,
        difficultyLevel: Int = 1,
        topicsCovered: List<String> = emptyList(),
        chapterCatalog: List<String> = emptyList(),
        seenHashes: Set<String> = emptySet(),
        seenPromptsSample: List<String> = emptyList(),
        count: Int = 5
    ): List<QuizQuestion> = withContext(Dispatchers.IO) {
        val levelInfo = DifficultyLevel.fromLevel(difficultyLevel)
        val collected = mutableListOf<QuizQuestion>()
        val runningHashes = seenHashes.toMutableSet()
        val runningPrompts = seenPromptsSample.toMutableList()
        val runningTopics = topicsCovered.toMutableList()

        // Allow up to 2 passes (initial + 1 top-up) if near-duplicate filtering removes candidates
        for (attempt in 0..1) {
            val remainingNeeded = count - collected.size
            if (remainingNeeded <= 0) break

            val requestedCount = (remainingNeeded + 3).coerceIn(remainingNeeded, 10)
            val variationToken = UUID.randomUUID().toString().take(8)

            val curriculumRule = if (curriculum == Curriculum.NEPAL_SEE) {
                """
                CRITICAL CURRICULUM SCOPE (NEPAL CDC GRADE 10 SEE):
                - Strictly follow Nepal CDC Grade 10 SEE syllabus for '$subjectName'.
                - NEVER include Grade 11 or Grade 12 topics (such as derivatives, integrals, limits, or advanced college topics).
                - Match authentic SEE exam marking groups (Group A: 1m, Group B: 2m, Group C: 4m, Group D: 5m).
                """.trimIndent()
            } else {
                "Follow ${curriculum.displayName} ($grade) official syllabus strictly for '$subjectName'."
            }

            val languageRule = if (subjectId.equals("see_g10_nepali", ignoreCase = true) ||
                subjectName.contains("Nepali", ignoreCase = true)
            ) {
                """
                LANGUAGE REQUIREMENT FOR NEPALI:
                - Write the topic, questionText, all 4 options, hints, explanation, and modelSolution in clean, natural Devanagari Nepali (देवनागरी लिपि) matching CDC Nepal SEE Grade 10 Compulsory Nepali standards (व्याकरण, बोध, शब्दभण्डार, साहित्य).
                """.trimIndent()
            } else ""

            val availableFreshChapters = chapterCatalog.filter { ch ->
                runningTopics.none { covered ->
                    covered.contains(ch, ignoreCase = true) || ch.contains(covered, ignoreCase = true)
                }
            }
            val prioritizedChapters = (availableFreshChapters.ifEmpty { chapterCatalog })
                .shuffled()
                .take(8)
            val chapterScopeText = if (prioritizedChapters.isNotEmpty()) {
                "Rotate questions across these syllabus chapters/units (pick different chapters for different questions): ${prioritizedChapters.joinToString("; ")}."
            } else ""

            val excludeTopicsText = if (runningTopics.isNotEmpty()) {
                "Avoid repeating these recently tested topics/subtopics: ${runningTopics.distinct().takeLast(20).joinToString(", ")}."
            } else ""

            val excludeQuestionsText = if (runningPrompts.isNotEmpty()) {
                "STRICT NON-REPETITION — Do NOT repeat, translate, paraphrase, or merely swap numbers in any of these already-seen questions:\n- ${runningPrompts.takeLast(35).joinToString("\n- ")}"
            } else ""

            val prompt = """
                You are Zynthorax AI Tutor's official exam question generator (Batch #$variationToken).
                Generate $requestedCount brand-new, non-repeating, curriculum-verified questions for subject '$subjectName' ($subjectId).
                $curriculumRule
                $languageRule

                TARGET DIFFICULTY LEVEL: Level ${levelInfo.level}/5 — ${levelInfo.displayName} (${levelInfo.description}).
                $chapterScopeText
                $excludeTopicsText
                $excludeQuestionsText

                VARIETY & QUALITY RULES:
                1. Cover genuinely DIFFERENT subtopics, concepts, problem types, and formats (MCQ, SHORT_ANSWER, LONG_ANSWER, NUMERICAL, APPLICATION) — still provide 4 clear choices so the student can answer interactively.
                2. NEVER fake variety by changing only numbers or rewording an earlier question. Each question must test a fresh concept, theorem, grammar rule, historical fact, or real-world application.
                3. Every question MUST have 4 distinct, unambiguous choices and EXACTLY ONE mathematically/factually correct choice.
                4. Set correctOptionIndex accurately (0..3) and vary it across 0, 1, 2, 3.
                5. Write a complete, step-by-step explanation and 2 helpful hints for every question.
            """.trimIndent()

            val jsonString = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                if (collected.isNotEmpty()) break
                throw IllegalStateException("AI question generator returned an empty response.")
            }

            val parsed = parseQuestionsJson(
                jsonStr = jsonString,
                subjectId = subjectId,
                curriculumCode = curriculum.name,
                difficultyLevel = levelInfo.level,
                seenHashes = runningHashes,
                recentPrompts = runningPrompts,
                zigzagOffset = collected.size
            )
            for (q in parsed) {
                if (collected.size >= count) break
                collected.add(q)
                runningHashes.add(q.normalizedPromptHash())
                runningPrompts.add(q.questionText)
                runningTopics.add(q.topic)
            }
        }

        if (collected.isEmpty()) {
            throw IllegalStateException("Generated questions did not pass validation or were duplicates. Please tap Retry.")
        }
        collected.toList()
    }

    private fun parseQuestionsJson(
        jsonStr: String,
        subjectId: String,
        curriculumCode: String,
        difficultyLevel: Int,
        seenHashes: Set<String>,
        recentPrompts: List<String>,
        zigzagOffset: Int = 0
    ): List<QuizQuestion> {
        val obj = JSONObject(jsonStr)
        val arr = obj.optJSONArray("questions") ?: JSONArray()
        val result = mutableListOf<QuizQuestion>()
        val localHashes = seenHashes.toMutableSet()
        val localPrompts = recentPrompts.toMutableList()
        val diffLabel = DifficultyLevel.fromLevel(difficultyLevel).displayName

        for (i in 0 until arr.length()) {
            val qObj = arr.optJSONObject(i) ?: continue
            val topic = qObj.optString("topic", "Core Syllabus Topic").trim().ifBlank { "Core Syllabus Topic" }
            val text = qObj.optString("questionText", "").trim()
            val explanation = qObj.optString("explanation", "").trim()
            val modelSolution = qObj.optString("modelSolution", explanation).trim()
            val format = QuestionFormat.fromLabelOrName(qObj.optString("questionFormat", "MCQ"))

            val optsArr = qObj.optJSONArray("options") ?: JSONArray()
            val options = mutableListOf<String>()
            for (j in 0 until optsArr.length()) {
                val opt = optsArr.optString(j, "").trim()
                if (opt.isNotEmpty()) options.add(opt)
            }
            val correctIdx = qObj.optInt("correctOptionIndex", -1)

            val hintsArr = qObj.optJSONArray("hints") ?: JSONArray()
            val hints = mutableListOf<String>()
            for (k in 0 until hintsArr.length()) {
                val hint = hintsArr.optString(k, "").trim()
                if (hint.isNotEmpty()) hints.add(hint)
            }

            val qType = when (format) {
                QuestionFormat.NUMERICAL -> QuestionType.NUMERICAL
                QuestionFormat.SHORT_ANSWER, QuestionFormat.LONG_ANSWER -> QuestionType.SHORT_ANSWER
                else -> QuestionType.MCQ
            }
            val (marks, examGroup) = when (difficultyLevel) {
                1 -> 1 to "Group A"
                2 -> 2 to "Group B"
                3, 4 -> 4 to "Group C"
                else -> 5 to "Group D"
            }

            val candidate = QuizQuestion(
                id = "ai_q_${UUID.randomUUID().toString().take(8)}",
                subjectId = subjectId,
                topic = topic,
                type = qType,
                questionText = text,
                options = options,
                correctOptionIndex = correctIdx,
                explanation = explanation,
                hints = hints.ifEmpty { listOf("Recall the core chapter definition or formula.") },
                difficulty = diffLabel,
                marks = marks,
                examGroup = examGroup,
                modelSolution = modelSolution,
                curriculumCode = curriculumCode,
                difficultyLevel = difficultyLevel,
                questionFormat = format
            )

            if (!candidate.isValidQuestion()) {
                Log.w(TAG, "Discarding invalid AI question: $text")
                continue
            }

            val hash = candidate.normalizedPromptHash()
            if (hash in localHashes || isNearDuplicatePrompt(text, localPrompts)) {
                Log.d(TAG, "Skipping duplicate/paraphrased AI question: $text")
                continue
            }
            localHashes.add(hash)
            localPrompts.add(text)
            result.add(candidate.withZigzaggedOptions(zigzagOffset + result.size))
        }
        return result
    }

    fun loadScaledBitmapFromUri(context: Context, uri: Uri, maxDimension: Int = 1280): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val width = boundsOpts.outWidth
            val height = boundsOpts.outHeight
            if (width <= 0 || height <= 0) return null

            var sampleSize = 1
            while (width / sampleSize > maxDimension || height / sampleSize > maxDimension) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            // Verify encoded payload stays safely below 20 MB limit
            val out = ByteArrayOutputStream()
            decoded.compress(Bitmap.CompressFormat.JPEG, 85, out)
            if (out.size() > 18 * 1024 * 1024) {
                val scale = 0.5f
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(256),
                    (decoded.height * scale).toInt().coerceAtLeast(256),
                    true
                )
            } else {
                decoded
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode bitmap from URI", e)
            null
        }
    }

    private fun buildSystemPrompt(
        mode: StudyMode,
        subject: String?,
        curriculum: Curriculum,
        grade: String,
        notesContext: String?,
        language: String
    ): String {
        val curriculumGuardrail = if (curriculum == Curriculum.NEPAL_SEE) {
            "CURRICULUM BOUNDARY: Nepal CDC Grade 10 SEE ($grade). Stay strictly within Grade 10 SEE scope. NEVER explain Grade 11-12 calculus (limits, derivatives, integrals) unless the student specifically indicates optional post-SEE preview."
        } else {
            "CURRICULUM BOUNDARY: ${curriculum.displayName} ($grade)."
        }

        val base = """
            You are Zynthorax AI Tutor — a warm, encouraging, crystal-clear personal study tutor.
            Subject Context: ${subject ?: "General Academic Studies"}
            $curriculumGuardrail

            CRITICAL MULTILINGUAL REQUIREMENT:
            The student's selected language is '$language'.
            Generate your entire explanation naturally and fluently in '$language' while keeping mathematical equations and standard scientific symbols readable.

            FORMATTING & STRUCTURE:
            - Use clean Markdown headings (e.g. '### 🌟 Overview', '### 🔍 Step-by-Step Solution', '### 💡 Exam Tip').
            - Support step-by-step explanations, simple beginner analogies, worked examples, quick revision points, and follow-up practice questions.
            - Write equations cleanly with standard symbols (x², √x, ±, ·, ÷, π, θ, Δ) on their own lines where helpful.
            - End with a short check-in question or quick practice prompt in '$language'.
        """.trimIndent()

        val modePrompt = when (mode) {
            StudyMode.STEP_BY_STEP -> """
                CURRENT MODE: Step-by-Step Guided Tutor.
                - Start with a concise 1-sentence overview.
                - Break the problem into numbered logical steps (Given, Key Formula, Substitution, Answer).
                - Point out common exam mistakes and finish with a quick practice check question.
            """.trimIndent()
            StudyMode.BEGINNER -> """
                CURRENT MODE: Simple / Beginner Explanation.
                - Explain with everyday analogies and simple words in $language. Avoid unexplained jargon.
            """.trimIndent()
            StudyMode.TEACH_ME_UNTIL_UNDERSTAND -> """
                CURRENT MODE: Interactive Socratic Teaching.
                - Explain ONE small concept at a time with a concrete example, then ask a short comprehension question before proceeding.
            """.trimIndent()
            StudyMode.EXAM_MODE -> """
                CURRENT MODE: Exam Preparation & Scoring Mastery.
                - Format clearly with SEE/Board marking-scheme keywords, step-marking cues, and common pitfalls.
            """.trimIndent()
            StudyMode.QUICK_REVISION -> """
                CURRENT MODE: Quick Revision Summary.
                - Provide ultra-concise bullet points, essential formulas, definitions, and 1 quick practice check.
            """.trimIndent()
            StudyMode.DEEP_LEARNING -> """
                CURRENT MODE: Deep Conceptual Understanding.
                - Explain the first principles, derivation intuition, and real-world applications.
            """.trimIndent()
            StudyMode.ASK_NOTES -> """
                CURRENT MODE: Ask My Notes (Grounded Retrieval).
                User Study Notes Context:
                === USER NOTES START ===
                ${notesContext ?: "No custom notes uploaded yet; rely on the active curriculum principles."}
                === USER NOTES END ===
                - Ground your explanation in the student's uploaded notes whenever relevant and cite which topic/note it comes from.
            """.trimIndent()
        }

        return "$base\n\n$modePrompt"
    }
}

data class MaterialAnalysisResult(
    val summary: String,
    val keyPoints: List<String>,
    val formulas: List<String>,
    val mindMapNodesJson: String,
    val flashcards: List<FlashcardData>
)

data class FlashcardData(
    val front: String,
    val back: String,
    val hint: String
)
