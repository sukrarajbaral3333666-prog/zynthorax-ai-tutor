package com.example.data.model

import java.security.MessageDigest

fun QuizQuestion.normalizedPromptHash(): String {
    val normalized = "${subjectId.trim().lowercase()}::${
        questionText.trim().lowercase().replace(Regex("\\s+"), " ")
    }"
    return try {
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray())
        digest.joinToString("") { "%02x".format(it) }.take(32)
    } catch (_: Exception) {
        normalized.hashCode().toUInt().toString(16)
    }
}

private val STEM_STOPWORDS = setOf(
    "the", "is", "are", "was", "were", "what", "which", "when", "where", "who",
    "whom", "whose", "why", "how", "in", "on", "at", "to", "for", "of", "and",
    "or", "an", "a", "from", "with", "by", "as", "into", "that", "this", "these",
    "those", "following", "correct", "find", "value", "calculate", "determine",
    "select", "choose", "given", "below", "if", "then", "than", "one", "two"
)

fun String.normalizedStemTokens(): Set<String> {
    return Regex("[\\p{L}]+")
        .findAll(lowercase())
        .map { it.value }
        .filter { it.length >= 2 && it !in STEM_STOPWORDS }
        .toSet()
}

fun isNearDuplicatePrompt(candidateText: String, recentPrompts: List<String>): Boolean {
    val normCandidate = candidateText.trim().lowercase().replace(Regex("\\s+"), " ")
    if (normCandidate.isBlank()) return true
    val candTokens = normCandidate.normalizedStemTokens()
    for (prev in recentPrompts) {
        val normPrev = prev.trim().lowercase().replace(Regex("\\s+"), " ")
        if (normCandidate == normPrev) return true
        val prevTokens = normPrev.normalizedStemTokens()
        if (candTokens.size >= 5 && prevTokens.size >= 5) {
            val intersection = candTokens.count { it in prevTokens }
            val union = candTokens.size + prevTokens.size - intersection
            if (union > 0 && (intersection.toDouble() / union.toDouble()) >= 0.72) {
                return true
            }
        }
    }
    return false
}

fun QuizQuestion.isValidQuestion(): Boolean {
    if (questionText.isBlank() || explanation.isBlank()) return false
    if (options.size != 4) return false
    val trimmedOptions = options.map { it.trim() }
    if (trimmedOptions.any { it.isBlank() }) return false
    if (trimmedOptions.toSet().size != 4) return false
    if (correctOptionIndex !in 0..3) return false
    return true
}

/**
 * Zigzags or shuffles the 4 options of a QuizQuestion so the correct answer is
 * distributed across options (A, B, C, D) in a varied sequence rather than
 * always being in the first option (index 0).
 */
fun QuizQuestion.withZigzaggedOptions(zigzagIndex: Int = -1): QuizQuestion {
    if (options.size < 2) return this
    val originalCorrect = options.getOrNull(correctOptionIndex) ?: return this

    val targetIndex = if (zigzagIndex >= 0) {
        val sequence = intArrayOf(1, 2, 3, 0, 2, 1, 3, 0)
        sequence[zigzagIndex % sequence.size] % options.size
    } else {
        (0 until options.size).random()
    }

    val otherOptions = options.filterIndexed { index, _ -> index != correctOptionIndex }.shuffled()
    val newOptions = ArrayList<String>(options.size)
    var otherIdx = 0
    for (i in 0 until options.size) {
        if (i == targetIndex) {
            newOptions.add(originalCorrect)
        } else {
            if (otherIdx < otherOptions.size) {
                newOptions.add(otherOptions[otherIdx++])
            } else {
                newOptions.add("Alternative choice")
            }
        }
    }

    return this.copy(
        options = newOptions,
        correctOptionIndex = targetIndex
    )
}

/**
 * Zigzags an entire list of questions so each question's correct option is in a different zigzagged position.
 */
fun List<QuizQuestion>.withZigzaggedOptions(): List<QuizQuestion> {
    return this.mapIndexed { index, question ->
        question.withZigzaggedOptions(index)
    }
}

/**
 * Selects strictly unseen questions prioritizing fresh topics and zigzagging answer positions.
 * Never recycles questions whose IDs or normalized hashes are in the exclusion sets.
 */
fun selectStrictlyUnseenQuestions(
    pool: List<QuizQuestion>,
    count: Int,
    excludeIds: Set<String> = emptySet(),
    excludeHashes: Set<String> = emptySet(),
    excludeTopics: Set<String> = emptySet()
): List<QuizQuestion> {
    if (pool.isEmpty() || count <= 0) return emptyList()
    val unseen = pool.filter {
        it.id !in excludeIds && it.normalizedPromptHash() !in excludeHashes
    }
    if (unseen.isEmpty()) return emptyList()

    val newTopicQuestions = unseen.filter { it.topic !in excludeTopics }
    val sameTopicQuestions = unseen.filter { it.topic in excludeTopics }

    val selected = mutableListOf<QuizQuestion>()
    val usedTopics = mutableSetOf<String>()
    val usedHashes = mutableSetOf<String>()

    fun tryAddFromList(list: List<QuizQuestion>, strictDifferentTopics: Boolean) {
        for (q in list.shuffled()) {
            if (selected.size >= count) break
            val h = q.normalizedPromptHash()
            if (h in usedHashes) continue
            if (strictDifferentTopics) {
                if (q.topic !in usedTopics) {
                    selected.add(q)
                    usedHashes.add(h)
                    usedTopics.add(q.topic)
                }
            } else {
                selected.add(q)
                usedHashes.add(h)
            }
        }
    }

    tryAddFromList(newTopicQuestions, strictDifferentTopics = true)
    tryAddFromList(sameTopicQuestions, strictDifferentTopics = true)
    tryAddFromList(newTopicQuestions, strictDifferentTopics = false)
    tryAddFromList(sameTopicQuestions, strictDifferentTopics = false)

    return selected.withZigzaggedOptions()
}

/**
 * Selects a set of questions prioritizing DIFFERENT topics and strictly excluding questions already seen.
 * Guarantees NO duplicate questions in the returned set.
 */
fun selectQuestionsWithDifferentTopics(
    pool: List<QuizQuestion>,
    count: Int,
    excludeIds: Set<String> = emptySet(),
    excludeTopics: Set<String> = emptySet()
): List<QuizQuestion> {
    if (pool.isEmpty()) return emptyList()

    // 1. Separate questions into unseen and seen
    val unseenQuestions = pool.filter { it.id !in excludeIds }

    // If unseen questions exist, prioritize them first.
    // If not enough unseen questions exist to satisfy count, use unseen first, then fill from least recently seen.
    val candidatePool = if (unseenQuestions.isNotEmpty()) unseenQuestions else pool.shuffled()

    // 2. Prioritize questions with topics not yet seen in this session
    val newTopicQuestions = candidatePool.filter { it.topic !in excludeTopics }
    val sameTopicQuestions = candidatePool.filter { it.topic in excludeTopics }

    val selected = mutableListOf<QuizQuestion>()
    val usedTopics = mutableSetOf<String>()
    val usedIds = mutableSetOf<String>()

    fun tryAddFromList(list: List<QuizQuestion>, strictDifferentTopics: Boolean) {
        val shuffledList = list.shuffled()
        for (q in shuffledList) {
            if (selected.size >= count) break
            if (q.id in usedIds) continue
            if (strictDifferentTopics) {
                if (q.topic !in usedTopics) {
                    selected.add(q)
                    usedIds.add(q.id)
                    usedTopics.add(q.topic)
                }
            } else {
                selected.add(q)
                usedIds.add(q.id)
            }
        }
    }

    // Step 1: Pick questions with completely fresh topics
    tryAddFromList(newTopicQuestions, strictDifferentTopics = true)

    // Step 2: Pick other unseen questions with different topics
    if (selected.size < count) {
        tryAddFromList(sameTopicQuestions, strictDifferentTopics = true)
    }

    // Step 3: If still under count, fill from remaining candidate pool without topic constraint
    if (selected.size < count) {
        tryAddFromList(newTopicQuestions, strictDifferentTopics = false)
    }
    if (selected.size < count) {
        tryAddFromList(sameTopicQuestions, strictDifferentTopics = false)
    }

    // Step 4: If still under count (unseen pool was smaller than requested count),
    // fill from the rest of the pool, strictly avoiding duplicate IDs!
    if (selected.size < count) {
        val remainingPool = pool.filter { it.id !in usedIds }.shuffled()
        for (q in remainingPool) {
            if (selected.size >= count) break
            selected.add(q)
            usedIds.add(q.id)
        }
    }

    // Ensure all questions have zigzagged options before returning
    return selected.take(count).withZigzaggedOptions()
}

/**
 * Comprehensive seed bank of 108+ questions spanning 7 subjects and 50+ diverse topics.
 * Option distribution is naturally zigzagged across A, B, C, D (indices 0, 1, 2, 3)
 * so correct answers are never all placed in the first option.
 */
val COMPREHENSIVE_SEED_QUESTIONS = listOf(
    // =========================================================================
    // ----------------- MATHEMATICS (15 Questions) ----------------------------
    // =========================================================================
    QuizQuestion(
        id = "q_math_1",
        subjectId = "math",
        topic = "Calculus: Differentiation",
        type = QuestionType.MCQ,
        questionText = "What is the first derivative of f(x) = 3x⁴ - 5x² + 7 with respect to x?",
        options = listOf("12x³ - 10x + 7", "12x³ - 10x", "4x³ - 5x", "12x⁴ - 10x²"),
        correctOptionIndex = 1, // B
        explanation = "Using the power rule d/dx[xⁿ] = n·xⁿ⁻¹: d/dx[3x⁴] = 12x³, d/dx[-5x²] = -10x, and derivative of constant 7 is 0. Result = 12x³ - 10x.",
        hints = listOf("Apply the power rule to each term independently", "The derivative of any constant number is 0"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_math_2",
        subjectId = "math",
        topic = "Calculus: Chain Rule",
        type = QuestionType.MCQ,
        questionText = "If y = sin(3x²), what is dy/dx?",
        options = listOf("cos(3x²)", "6x · sin(3x²)", "6x · cos(3x²)", "-6x · cos(3x²)"),
        correctOptionIndex = 2, // C
        explanation = "By the Chain Rule: dy/dx = cos(3x²) · d/dx(3x²) = 6x · cos(3x²).",
        hints = listOf("Let u = 3x², so y = sin(u)", "dy/dx = (dy/du) · (du/dx)"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_math_3",
        subjectId = "math",
        topic = "Calculus: Integration by Substitution",
        type = QuestionType.MCQ,
        questionText = "What is the indefinite integral ∫ 2x · e^(x²) dx?",
        options = listOf("2e^(x²) + C", "x² · e^(x²) + C", "e^(2x) + C", "e^(x²) + C"),
        correctOptionIndex = 3, // D
        explanation = "Let substitution u = x², so du = 2x dx. The integral becomes ∫ e^u du = e^u + C = e^(x²) + C.",
        hints = listOf("Notice that 2x is the exact derivative of the exponent x²", "Substitute u = x² and du = 2x dx"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_math_4",
        subjectId = "math",
        topic = "Linear Algebra: Determinants",
        type = QuestionType.MCQ,
        questionText = "What is the determinant of the 2x2 matrix [[4, 2], [3, 5]]?",
        options = listOf("14", "26", "7", "20"),
        correctOptionIndex = 0, // A
        explanation = "For a 2x2 matrix [[a, b], [c, d]], det = ad - bc. Here: (4 · 5) - (2 · 3) = 20 - 6 = 14.",
        hints = listOf("Calculate the product of main diagonal minus anti-diagonal", "ad - bc = 4*5 - 2*3"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_math_5",
        subjectId = "math",
        topic = "Trigonometry: Pythagorean Identities",
        type = QuestionType.MCQ,
        questionText = "Which fundamental trigonometric identity equals sec²(θ)?",
        options = listOf("1 - cos²(θ)", "1 + tan²(θ)", "cot²(θ) - 1", "sin²(θ) + cos²(θ)"),
        correctOptionIndex = 1, // B
        explanation = "Dividing sin²(θ) + cos²(θ) = 1 by cos²(θ) yields tan²(θ) + 1 = sec²(θ).",
        hints = listOf("Divide the unit circle identity sin²θ + cos²θ = 1 by cos²θ", "Involves tangent squared"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_math_6",
        subjectId = "math",
        topic = "Calculus: Limits & L'Hôpital's Rule",
        type = QuestionType.MCQ,
        questionText = "Evaluate the limit: lim (x -> 0) [sin(5x) / x].",
        options = listOf("0", "1", "5", "Undefined"),
        correctOptionIndex = 2, // C
        explanation = "Because direct substitution gives 0/0, using L'Hôpital's rule or standard trigonometric limit lim(u->0)[sin(u)/u] = 1: lim [5·cos(5x) / 1] = 5·1 = 5.",
        hints = listOf("Recall lim (u->0) sin(u)/u = 1", "Multiply and divide the argument by 5"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_math_7",
        subjectId = "math",
        topic = "Algebra: Quadratic Discriminant",
        type = QuestionType.MCQ,
        questionText = "For quadratic ax² + bx + c = 0, what does a discriminant b² - 4ac < 0 indicate about the roots?",
        options = listOf("Two equal real roots", "Two distinct real roots", "Infinitely many roots", "Two complex conjugate non-real roots"),
        correctOptionIndex = 3, // D
        explanation = "When Δ = b² - 4ac < 0, the square root involves a negative number, yielding two distinct complex conjugate roots.",
        hints = listOf("Consider what happens when taking the square root of a negative value", "Square root of a negative number produces imaginary unit i"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_math_8",
        subjectId = "math",
        topic = "Probability: Combinations",
        type = QuestionType.MCQ,
        questionText = "In how many ways can a committee of 3 students be selected from a class of 7 students?",
        options = listOf("35", "210", "42", "21"),
        correctOptionIndex = 0, // A
        explanation = "Using combinations formula C(n, r) = n! / (r! · (n-r)!): 7! / (3! · 4!) = (7 · 6 · 5) / (3 · 2 · 1) = 35.",
        hints = listOf("Order of selection does not matter in a committee, so use combinations C(7,3)", "7*6*5 divided by 6"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_math_9",
        subjectId = "math",
        topic = "Linear Algebra: Matrix Multiplication",
        type = QuestionType.MCQ,
        questionText = "If matrix A has dimensions 3x4 and matrix B has dimensions 4x2, what are the dimensions of product AB?",
        options = listOf("4x4", "3x2", "2x3", "Multiplication is undefined"),
        correctOptionIndex = 1, // B
        explanation = "Matrix multiplication (m x k) · (k x n) requires matching inner dimensions k and produces an (m x n) result. Here (3x4)·(4x2) = 3x2.",
        hints = listOf("Inner dimensions must match, outer dimensions determine resulting matrix size", "Outer dimensions are 3 and 2"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_math_10",
        subjectId = "math",
        topic = "Calculus: Definite Integrals & Area",
        type = QuestionType.MCQ,
        questionText = "What is the value of definite integral ∫ from 0 to 2 of (3x² + 2) dx?",
        options = listOf("10", "8", "12", "14"),
        correctOptionIndex = 2, // C
        explanation = "Antiderivative F(x) = x³ + 2x. Evaluating F(2) - F(0): (2³ + 2(2)) - (0) = 8 + 4 = 12.",
        hints = listOf("Integrate 3x² to get x³, and integrate 2 to get 2x", "Plug in upper bound 2 and lower bound 0"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_math_11",
        subjectId = "math",
        topic = "Statistics: Standard Deviation",
        type = QuestionType.MCQ,
        questionText = "What statistical measure represents the square root of the variance of a dataset?",
        options = listOf("Interquartile range", "Mean absolute deviation", "Median", "Standard deviation"),
        correctOptionIndex = 3, // D
        explanation = "By definition, standard deviation σ is the square root of the variance σ² = Σ(x - μ)² / N.",
        hints = listOf("Measures dispersion in the original units of measurement", "Direct square root of variance"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_math_12",
        subjectId = "math",
        topic = "Calculus: Critical Points & Optimization",
        type = QuestionType.MCQ,
        questionText = "At which x-value does the function f(x) = x³ - 3x have a local maximum?",
        options = listOf("x = -1", "x = 1", "x = 0", "x = 3"),
        correctOptionIndex = 0, // A
        explanation = "f'(x) = 3x² - 3 = 0 => x = ±1. Second derivative f''(x) = 6x. At x = -1, f''(-1) = -6 < 0 (concave down), confirming local maximum.",
        hints = listOf("Find f'(x) = 0, then use second derivative test f''(x)", "Negative second derivative indicates local maximum"),
        difficulty = "Hard"
    ),
    QuizQuestion(
        id = "q_math_13",
        subjectId = "math",
        topic = "Trigonometry: Double Angle Formula",
        type = QuestionType.MCQ,
        questionText = "What is the equivalent expression for sin(2θ)?",
        options = listOf("cos²(θ) - sin²(θ)", "2 · sin(θ) · cos(θ)", "2 · sin(θ)", "sin²(θ) · cos²(θ)"),
        correctOptionIndex = 1, // B
        explanation = "The double-angle identity states sin(2θ) = 2 · sin(θ) · cos(θ).",
        hints = listOf("Recall sin(A + B) = sin A cos B + cos A sin B with A = B = θ", "Product of 2, sine, and cosine"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_math_14",
        subjectId = "math",
        topic = "Vectors: Dot Product",
        type = QuestionType.MCQ,
        questionText = "If two non-zero vectors u and v are orthogonal (perpendicular), what is their dot product u · v?",
        options = listOf("1", "-1", "0", "||u|| · ||v||"),
        correctOptionIndex = 2, // C
        explanation = "u · v = ||u|| · ||v|| · cos(θ). When perpendicular, θ = 90° and cos(90°) = 0, so u · v = 0.",
        hints = listOf("cos(90 degrees) = 0", "Orthogonal vectors have dot product equal to zero"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_math_15",
        subjectId = "math",
        topic = "Series: Geometric Progression",
        type = QuestionType.MCQ,
        questionText = "What is the infinite sum of geometric series 1 + 1/2 + 1/4 + 1/8 + ...?",
        options = listOf("1.5", "Infinity", "4", "2"),
        correctOptionIndex = 3, // D
        explanation = "For |r| < 1, sum S = a / (1 - r). Here a = 1, r = 1/2. S = 1 / (1 - 1/2) = 1 / (0.5) = 2.",
        hints = listOf("Formula for sum of infinite geometric series is S = a / (1 - r)", "First term a = 1, common ratio r = 0.5"),
        difficulty = "Easy"
    ),

    // =========================================================================
    // ----------------- PHYSICS (15 Questions) --------------------------------
    // =========================================================================
    QuizQuestion(
        id = "q_phys_1",
        subjectId = "physics",
        topic = "Classical Mechanics: Newton's Laws",
        type = QuestionType.MCQ,
        questionText = "A net external force of 30 N acts on an object with mass 6 kg. What is the acceleration produced?",
        options = listOf("180 m/s²", "5 m/s²", "0.2 m/s²", "36 m/s²"),
        correctOptionIndex = 1, // B
        explanation = "Newton's Second Law states F_net = m · a. Rearranging: a = F / m = 30 N / 6 kg = 5 m/s².",
        hints = listOf("Apply F = m · a", "Divide 30 N by 6 kg"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_phys_2",
        subjectId = "physics",
        topic = "Thermodynamics: First Law",
        type = QuestionType.MCQ,
        questionText = "In a thermodynamic system, if 500 J of heat is added and the system performs 200 J of work on surroundings, what is the change in internal energy ΔU?",
        options = listOf("700 J", "-300 J", "300 J", "250 J"),
        correctOptionIndex = 2, // C
        explanation = "First Law of Thermodynamics: ΔU = Q - W. Here Q = +500 J and W = +200 J. ΔU = 500 - 200 = 300 J.",
        hints = listOf("ΔU = Q - W (Heat added minus work done by system)", "500 J minus 200 J"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_phys_3",
        subjectId = "physics",
        topic = "Electromagnetism: Faraday's Law",
        type = QuestionType.MCQ,
        questionText = "According to Faraday's Law of Electromagnetic Induction, an electromotive force (EMF) is induced when there is a time variation in what quantity?",
        options = listOf("Electrostatic potential", "Current density", "Charge magnitude", "Magnetic flux"),
        correctOptionIndex = 3, // D
        explanation = "Faraday's Law states induced EMF ε = -dΦ_B/dt, where Φ_B is the magnetic flux passing through a conducting loop.",
        hints = listOf("Magnetic field lines passing through an area", "ε = -dΦ/dt"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_phys_4",
        subjectId = "physics",
        topic = "Optics: Snell's Law",
        type = QuestionType.MCQ,
        questionText = "When a light ray enters from air (n1 = 1.0) into glass (n2 = 1.5) at an angle, how does the ray behave relative to the normal?",
        options = listOf("Bends toward the normal", "Bends away from the normal", "Continues undeflected", "Reflects completely at all angles"),
        correctOptionIndex = 0, // A
        explanation = "When entering an optically denser medium (higher index of refraction), light slows down and bends toward the normal line (n1 sin θ1 = n2 sin θ2).",
        hints = listOf("Glass is optically denser than air", "Speed decreases, pulling angle closer to normal"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_phys_5",
        subjectId = "physics",
        topic = "Modern Physics: Photoelectric Effect",
        type = QuestionType.MCQ,
        questionText = "In the photoelectric effect, what parameter of incident light determines the maximum kinetic energy of emitted photoelectrons?",
        options = listOf("Light intensity", "Light frequency", "Beam cross-sectional area", "Exposure duration"),
        correctOptionIndex = 1, // B
        explanation = "Einstein's photoelectric equation states K_max = h·f - Φ. Increasing frequency f increases individual photon energy and photoelectron kinetic energy. Intensity only increases emission rate.",
        hints = listOf("Energy of a single photon is E = h·f", "Intensity increases electron count, not individual electron energy"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_phys_6",
        subjectId = "physics",
        topic = "Waves: Doppler Effect",
        type = QuestionType.MCQ,
        questionText = "When an ambulance with sounding siren approaches a stationary observer, what does the observer perceive regarding frequency and wavelength?",
        options = listOf("Lower frequency and longer wavelength", "Higher frequency and unchanged wavelength", "Higher frequency and shorter observed wavelength", "Unchanged frequency"),
        correctOptionIndex = 2, // C
        explanation = "As the source moves toward the observer, wave crests bunch together in front of it, shortening observed wavelength and increasing perceived frequency (pitch).",
        hints = listOf("Sound wavefronts are compressed in front of moving source", "Compressed wavefronts mean higher pitch"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_phys_7",
        subjectId = "physics",
        topic = "Classical Mechanics: Work-Energy Theorem",
        type = QuestionType.MCQ,
        questionText = "A 2 kg cart accelerates from rest to 6 m/s. What net work was done on the cart?",
        options = listOf("12 J", "24 J", "72 J", "36 J"),
        correctOptionIndex = 3, // D
        explanation = "Work-Energy Theorem: W_net = ΔK = (1/2)·m·v² - 0 = (1/2) · 2 kg · (6 m/s)² = 36 J.",
        hints = listOf("W_net = 1/2 m v²", "Half of 2 is 1, times 6 squared (36)"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_phys_8",
        subjectId = "physics",
        topic = "Electromagnetism: Coulomb's Law",
        type = QuestionType.MCQ,
        questionText = "If the distance between two point electric charges is doubled, by what factor does electrostatic force change?",
        options = listOf("Decreases to 1/4 of original", "Decreases to 1/2 of original", "Doubles", "Increases by 4x"),
        correctOptionIndex = 0, // A
        explanation = "Coulomb's Law states F = k·|q1·q2| / r². Since force is inversely proportional to r², doubling distance multiplies force by 1/(2²) = 1/4.",
        hints = listOf("Inverse-square law dependence on distance r", "1 / (2²) = 1/4"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_phys_9",
        subjectId = "physics",
        topic = "Circuits: Ohm's Law & Power",
        type = QuestionType.MCQ,
        questionText = "A resistor connected across a 12 V battery draws a current of 3 A. What is the electrical power dissipated by this resistor?",
        options = listOf("4 W", "36 W", "15 W", "108 W"),
        correctOptionIndex = 1, // B
        explanation = "Electrical power P = V · I = 12 V · 3 A = 36 W (also P = I²R or V²/R).",
        hints = listOf("P = V · I", "Multiply voltage 12 V by current 3 A"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_phys_10",
        subjectId = "physics",
        topic = "Thermodynamics: Carnot Cycle",
        type = QuestionType.MCQ,
        questionText = "What is the maximum theoretical efficiency of a Carnot heat engine operating between hot reservoir Th = 500 K and cold reservoir Tc = 300 K?",
        options = listOf("60%", "20%", "40%", "80%"),
        correctOptionIndex = 2, // C
        explanation = "Carnot efficiency η = 1 - (Tc / Th) = 1 - (300 / 500) = 1 - 0.60 = 0.40 (40%).",
        hints = listOf("η = 1 - (Tc / Th)", "1 - 3/5 = 2/5 = 40%"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_phys_11",
        subjectId = "physics",
        topic = "Mechanics: Circular Motion",
        type = QuestionType.MCQ,
        questionText = "In uniform circular motion with radius r and tangential speed v, what is the direction and magnitude of centripetal acceleration?",
        options = listOf("Radially outward, v / r", "Tangential to motion, v² / r", "Radially inward, v / r²", "Radially inward toward circle center, v² / r"),
        correctOptionIndex = 3, // D
        explanation = "Centripetal acceleration is directed radially inward toward the center of curvature with magnitude a_c = v² / r.",
        hints = listOf("Center-seeking acceleration directed inward", "Magnitude formula is v² / r"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_phys_12",
        subjectId = "physics",
        topic = "Special Relativity: Time Dilation",
        type = QuestionType.MCQ,
        questionText = "According to Einstein's Special Relativity, how does an observer measuring a clock moving at relativistic speed perceive its time passage compared to a stationary clock?",
        options = listOf("Moving clock runs slower (ticks at longer intervals)", "Moving clock runs faster", "Moving clock ticks at identical rate", "Moving clock ticks backward in time"),
        correctOptionIndex = 0, // A
        explanation = "Time dilation Δt = γ·Δt₀ where Lorentz factor γ > 1 causes stationary observers to see moving clocks ticking slower ('moving clocks run slow').",
        hints = listOf("Time dilation factor γ = 1 / sqrt(1 - v²/c²)", "Moving reference frames experience slowed time relative to stationary observer"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_phys_13",
        subjectId = "physics",
        topic = "Mechanics: Gravitational Potential Energy",
        type = QuestionType.MCQ,
        questionText = "Near Earth's surface, lifting a 5 kg object vertically upward by 4 meters increases its gravitational potential energy by approximately how much? (Take g = 9.8 m/s²)",
        options = listOf("20 J", "196 J", "49 J", "98 J"),
        correctOptionIndex = 1, // B
        explanation = "ΔU_g = m · g · h = 5 kg · 9.8 m/s² · 4 m = 196 J.",
        hints = listOf("U = m · g · h", "5 * 9.8 * 4 = 20 * 9.8 = 196"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_phys_14",
        subjectId = "physics",
        topic = "Waves: Constructive Interference",
        type = QuestionType.MCQ,
        questionText = "In Young's double-slit experiment, constructive interference (bright fringe) occurs when the path difference between two coherent waves equals what?",
        options = listOf("(m + 1/2) · λ", "λ / 4", "m · λ (an integer multiple of wavelength)", "m · λ / 2 where m is odd"),
        correctOptionIndex = 2, // C
        explanation = "Constructive interference occurs when wave crests align perfectly, requiring path difference Δx = m · λ (m = 0, ±1, ±2...).",
        hints = listOf("Full wave cycles must match up for crest-to-crest addition", "Whole integer multiple of wavelength λ"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_phys_15",
        subjectId = "physics",
        topic = "Classical Mechanics: Conservation of Linear Momentum",
        type = QuestionType.MCQ,
        questionText = "In an isolated system experiencing a completely inelastic collision between two bodies, which statement is true?",
        options = listOf("Kinetic energy is conserved but momentum is lost", "Both kinetic energy and momentum are conserved", "Momentum is lost to friction", "Linear momentum is conserved, but kinetic energy is not conserved"),
        correctOptionIndex = 3, // D
        explanation = "Momentum is always conserved in any isolated collision (no external net force). In a completely inelastic collision, the bodies stick together and maximum kinetic energy is dissipated as thermal energy and deformation.",
        hints = listOf("Momentum is always conserved in isolated collisions", "Inelastic collisions lose kinetic energy to heat/deformation"),
        difficulty = "Medium"
    ),

    // =========================================================================
    // ----------------- CHEMISTRY (15 Questions) ------------------------------
    // =========================================================================
    QuizQuestion(
        id = "q_chem_1",
        subjectId = "chemistry",
        topic = "Chemical Bonding: Hybridization",
        type = QuestionType.MCQ,
        questionText = "What is the orbital hybridization and molecular geometry of methane (CH4)?",
        options = listOf("sp² hybridization and trigonal planar", "sp³ hybridization and tetrahedral", "sp hybridization and linear", "sp³d hybridization and trigonal bipyramidal"),
        correctOptionIndex = 1, // B
        explanation = "Carbon in methane has 4 single bonds (steric number = 4) and 0 lone pairs, giving sp³ hybridization with bond angles of 109.5° in tetrahedral geometry.",
        hints = listOf("Carbon forms 4 identical single covalent bonds", "Steric number 4 corresponds to sp³"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_chem_2",
        subjectId = "chemistry",
        topic = "Physical Chemistry: Le Chatelier's Principle",
        type = QuestionType.MCQ,
        questionText = "For the exothermic Haber process: N2(g) + 3H2(g) ⇌ 2NH3(g) + Heat, what happens to equilibrium when temperature is increased?",
        options = listOf("Equilibrium shifts right, increasing NH3 yield", "Equilibrium constant K remains unchanged", "Equilibrium shifts left, decreasing NH3 yield", "Reaction halts entirely"),
        correctOptionIndex = 2, // C
        explanation = "Treating heat as a product in exothermic reactions: increasing temperature shifts equilibrium toward reactants (left) to absorb added heat, lowering NH3 yield.",
        hints = listOf("Heat is on the product side in exothermic reactions", "Adding heat shifts equilibrium in endothermic direction (reverse)"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_chem_3",
        subjectId = "chemistry",
        topic = "Inorganic Chemistry: Periodic Trends",
        type = QuestionType.MCQ,
        questionText = "Which element on the periodic table has the highest electronegativity according to the Pauling scale?",
        options = listOf("Oxygen (O)", "Chlorine (Cl)", "Cesium (Cs)", "Fluorine (F)"),
        correctOptionIndex = 3, // D
        explanation = "Fluorine has the highest electronegativity (value of 3.98 on Pauling scale) due to high effective nuclear charge and compact atomic radius.",
        hints = listOf("Halogen in period 2", "Most non-metallic reactive halogen element"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_chem_4",
        subjectId = "chemistry",
        topic = "Acid-Base Chemistry: pH Calculations",
        type = QuestionType.MCQ,
        questionText = "What is the pH of a 0.001 M aqueous hydrochloric acid (HCl) solution at 25°C?",
        options = listOf("pH = 3", "pH = 1", "pH = 11", "pH = 7"),
        correctOptionIndex = 0, // A
        explanation = "HCl is a strong monoprotic acid that fully dissociates: [H⁺] = 0.001 M = 10⁻³ M. pH = -log10[H⁺] = -log10(10⁻³) = 3.",
        hints = listOf("pH = -log[H⁺]", "0.001 is 10 to the power of negative 3"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_chem_5",
        subjectId = "chemistry",
        topic = "Organic Chemistry: Functional Groups",
        type = QuestionType.MCQ,
        questionText = "Which organic functional group is characterized by a carbonyl group bonded directly to a hydroxyl group (-COOH)?",
        options = listOf("Ester", "Carboxylic acid", "Aldehyde", "Amide"),
        correctOptionIndex = 1, // B
        explanation = "Carboxylic acids contain the -COOH group (carbonyl C=O bonded to -OH), as seen in acetic acid (ethanoic acid).",
        hints = listOf("Found in vinegar (acetic acid)", "Carbonyl plus hydroxyl group"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_chem_6",
        subjectId = "chemistry",
        topic = "Thermochemistry: Hess's Law",
        type = QuestionType.MCQ,
        questionText = "According to Hess's Law of Constant Heat Summation, the overall enthalpy change of a reaction depends on what?",
        options = listOf("The specific intermediate steps and catalytic path", "The initial reactants and final products only", "The state of products and reactants only", "The rate of reaction at room temperature"),
        correctOptionIndex = 2, // C
        explanation = "Enthalpy is a state function; hence, the total enthalpy change ΔH depends solely on the initial reactants and final products, regardless of the pathway taken.",
        hints = listOf("Enthalpy H is a state function", "Path independent"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_chem_7",
        subjectId = "chemistry",
        topic = "Electrochemistry: Galvanic Cells",
        type = QuestionType.MCQ,
        questionText = "In a standard galvanic (voltaic) electrochemical cell, at which electrode does oxidation occur?",
        options = listOf("Cathode", "Salt bridge", "Electrolyte solution", "Anode"),
        correctOptionIndex = 3, // D
        explanation = "Remember the mnemonic 'An Ox, Red Cat': Oxidation always occurs at the Anode, while Reduction occurs at the Cathode.",
        hints = listOf("Remember mnemonic: An Ox, Red Cat", "Anode = Oxidation"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_chem_8",
        subjectId = "chemistry",
        topic = "Chemical Kinetics: Reaction Rates",
        type = QuestionType.MCQ,
        questionText = "How does an added chemical catalyst increase the rate of a chemical reaction?",
        options = listOf("By providing an alternative reaction pathway with lower activation energy", "By increasing the total enthalpy of products", "By raising temperature of the system", "By shifting chemical equilibrium toward products"),
        correctOptionIndex = 0, // A
        explanation = "A catalyst lowers the activation energy barrier Ea by providing an alternative mechanism, increasing the fraction of collisions with sufficient energy to react.",
        hints = listOf("Catalysts lower the energy barrier without being consumed", "Activation energy Ea is reduced"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_chem_9",
        subjectId = "chemistry",
        topic = "Ideal Gas Law: Gas Calculations",
        type = QuestionType.MCQ,
        questionText = "At Standard Temperature and Pressure (STP: 0°C, 1 atm), what volume does exactly 1 mole of an ideal gas occupy?",
        options = listOf("11.2 liters", "22.4 liters", "44.8 liters", "1.0 liter"),
        correctOptionIndex = 1, // B
        explanation = "Under STP conditions (273.15 K, 1 atm), V = nRT/P = (1 · 0.08206 · 273.15) / 1 ≈ 22.4 liters/mole.",
        hints = listOf("Standard molar volume of an ideal gas", "Between 20 and 25 liters"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_chem_10",
        subjectId = "chemistry",
        topic = "Organic Chemistry: SN1 vs SN2 Mechanisms",
        type = QuestionType.MCQ,
        questionText = "Which factor strongly favors a bimolecular nucleophilic substitution (SN2) reaction over an SN1 reaction?",
        options = listOf("Tertiary alkyl halide substrate", "Polar protic solvent that stabilizes carbocations", "Primary alkyl halide substrate with minimal steric hindrance", "Formation of a stable carbocation intermediate"),
        correctOptionIndex = 2, // C
        explanation = "SN2 proceeds via backside attack in a single concerted transition state, which is fastest with unhindered primary (1°) alkyl halides. Tertiary halides block backside attack.",
        hints = listOf("SN2 involves backside attack requiring low steric crowding", "Primary halides are least sterically hindered"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_chem_11",
        subjectId = "chemistry",
        topic = "Solutions: Colligative Properties",
        type = QuestionType.MCQ,
        questionText = "Which of the following is a colligative property of a solution that depends only on the number of solute particles, not their chemical identity?",
        options = listOf("Viscosity", "Boiling point elevation", "Color intensity", "Electrical conductivity"),
        correctOptionIndex = 1, // B
        explanation = "The 4 colligative properties are: Vapor pressure lowering, Boiling point elevation, Freezing point depression, and Osmotic pressure.",
        hints = listOf("Depends on particle count (van 't Hoff factor)", "Includes boiling point elevation and freezing point depression"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_chem_12",
        subjectId = "chemistry",
        topic = "Inorganic Chemistry: Coordination Complexes",
        type = QuestionType.MCQ,
        questionText = "In the transition metal coordination complex [Co(NH3)6]³⁺, what role do the ammonia (NH3) molecules play?",
        options = listOf("Lewis bases acting as ligands", "Lewis acids acting as central ions", "Counter-ions balancing charge", "Inert solvents"),
        correctOptionIndex = 0, // A
        explanation = "Ammonia molecules donate electron lone pairs to the vacant d-orbitals of Co³⁺, acting as Lewis bases (ligands) forming coordinate covalent bonds.",
        hints = listOf("Ligands donate electron pairs to transition metal", "Electron pair donor = Lewis base"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_chem_13",
        subjectId = "chemistry",
        topic = "Atomic Structure: Quantum Numbers",
        type = QuestionType.MCQ,
        questionText = "What orbital shape is represented by azimuthal (angular momentum) quantum number l = 1?",
        options = listOf("Spherical s-orbital", "Dumbbell-shaped p-orbital", "Cloverleaf d-orbital", "Complex f-orbital"),
        correctOptionIndex = 1, // B
        explanation = "Quantum numbers correspond to orbital types: l=0 is s (spherical), l=1 is p (dumbbell), l=2 is d (cloverleaf), and l=3 is f.",
        hints = listOf("l = 0 is s orbital, l = 1 is next", "Dumbbell with nodal plane"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_chem_14",
        subjectId = "chemistry",
        topic = "Organic Chemistry: Aromaticity & Hückel's Rule",
        type = QuestionType.MCQ,
        questionText = "According to Hückel's Rule, a planar cyclic conjugated ring system is aromatic if it contains how many π (pi) electrons?",
        options = listOf("2n π electrons", "4n π electrons", "4n + 2 π electrons (where n is a non-negative integer)", "n² π electrons"),
        correctOptionIndex = 2, // C
        explanation = "Hückel's Rule requires (4n + 2) π electrons (e.g., n=1 gives 6 π electrons, like benzene) for special aromatic stability.",
        hints = listOf("Benzene has 6 pi electrons (4(1) + 2)", "Formula is 4n + 2"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_chem_15",
        subjectId = "chemistry",
        topic = "Redox Chemistry: Oxidation Numbers",
        type = QuestionType.MCQ,
        questionText = "What is the oxidation state of Manganese (Mn) in potassium permanganate (KMnO4)?",
        options = listOf("+4", "+2", "+6", "+7"),
        correctOptionIndex = 3, // D
        explanation = "In KMnO4: K is +1, each O is -2 (total -8). For neutral molecule: (+1) + Mn + (-8) = 0 => Mn = +7.",
        hints = listOf("K is +1, each oxygen is -2", "Sum must equal 0: 1 + Mn + 4(-2) = 0"),
        difficulty = "Medium"
    ),

    // =========================================================================
    // ----------------- COMPUTER SCIENCE (15 Questions) -----------------------
    // =========================================================================
    QuizQuestion(
        id = "q_cs_1",
        subjectId = "cs",
        topic = "Data Structures: Hash Tables",
        type = QuestionType.MCQ,
        questionText = "What is the average-case time complexity for key lookup and insertion in a well-balanced Hash Table?",
        options = listOf("O(log n)", "O(1) constant time", "O(n) linear time", "O(n log n)"),
        correctOptionIndex = 1, // B
        explanation = "With a uniform hash function and appropriate load factor, hash table lookups and insertions operate in O(1) average time.",
        hints = listOf("Direct hashing maps key to array bucket index", "Average case takes constant operations"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_cs_2",
        subjectId = "cs",
        topic = "Algorithms: Sorting Complexities",
        type = QuestionType.MCQ,
        questionText = "Which sorting algorithm guarantees O(n log n) worst-case time complexity through divide-and-conquer?",
        options = listOf("Quicksort", "Bubble Sort", "Merge Sort", "Insertion Sort"),
        correctOptionIndex = 2, // C
        explanation = "Merge Sort always divides the array in half and merges sorted sub-arrays in O(n) time, guaranteeing O(n log n) in best, average, and worst cases.",
        hints = listOf("Quicksort worst case can degrade to O(n²)", "Divide-and-conquer with guaranteed O(n log n) splitting and merging"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_cs_3",
        subjectId = "cs",
        topic = "Data Structures: Binary Search Trees",
        type = QuestionType.MCQ,
        questionText = "In a standard Binary Search Tree (BST), which tree traversal order visits nodes in strictly ascending sorted order?",
        options = listOf("Pre-order traversal", "Post-order traversal", "Level-order traversal", "In-order traversal (Left, Root, Right)"),
        correctOptionIndex = 3, // D
        explanation = "In-order traversal visits left subtree, current node, then right subtree. Since all left keys are smaller and right keys are larger, this produces sorted ascending order.",
        hints = listOf("Visits Left subtree, Current Root, Right subtree", "Produces sorted values"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_cs_4",
        subjectId = "cs",
        topic = "Operating Systems: Concurrency & Deadlocks",
        type = QuestionType.MCQ,
        questionText = "Which of the following is NOT one of the four necessary Coffman conditions for system deadlock?",
        options = listOf("Preemptive resource scheduling", "Mutual exclusion", "Hold and wait", "Circular wait"),
        correctOptionIndex = 0, // A
        explanation = "The 4 Coffman conditions are: Mutual Exclusion, Hold & Wait, No Preemption, and Circular Wait. If preemption is allowed, deadlock cannot occur.",
        hints = listOf("Preemption breaks deadlocks rather than causing them", "Look for the condition that allows interrupting resource holds"),
        difficulty = "Hard"
    ),
    QuizQuestion(
        id = "q_cs_5",
        subjectId = "cs",
        topic = "Computer Networks: Transport Layer",
        type = QuestionType.MCQ,
        questionText = "Which transport layer protocol provides reliable, connection-oriented data transfer with three-way handshaking?",
        options = listOf("UDP", "TCP (Transmission Control Protocol)", "ICMP", "IP"),
        correctOptionIndex = 1, // B
        explanation = "TCP ensures reliable delivery through sequence numbers, acknowledgments, and SYN-SYN/ACK-ACK three-way handshake.",
        hints = listOf("Used by HTTP, HTTPS, and SSH", "Contrasts with connectionless UDP"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_cs_6",
        subjectId = "cs",
        topic = "Algorithms: Graph Traversal",
        type = QuestionType.MCQ,
        questionText = "Which graph algorithm finds the single-source shortest path in a weighted graph with non-negative edge weights?",
        options = listOf("Depth First Search (DFS)", "Kruskal's Algorithm", "Dijkstra's Algorithm", "Bellman-Ford (for all negative weights)"),
        correctOptionIndex = 2, // C
        explanation = "Dijkstra's algorithm uses a priority queue (min-heap) to compute the shortest paths from a source to all vertices in O((V + E) log V) time with non-negative weights.",
        hints = listOf("Uses a priority queue (min-heap)", "Greedy algorithm named after Edsger Dijkstra"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_cs_7",
        subjectId = "cs",
        topic = "Databases: ACID Transactions",
        type = QuestionType.MCQ,
        questionText = "In relational database transactions, what does the 'I' in the ACID acronym stand for?",
        options = listOf("Indexing", "Integrity", "Idempotency", "Isolation"),
        correctOptionIndex = 3, // D
        explanation = "ACID stands for Atomicity, Consistency, Isolation, and Durability. Isolation ensures concurrent transactions do not interfere with one another.",
        hints = listOf("Transactions execute concurrently without interference", "Atomicity, Consistency, ..., Durability"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_cs_8",
        subjectId = "cs",
        topic = "Software Architecture: Object-Oriented Principles",
        type = QuestionType.MCQ,
        questionText = "Which OOP principle states that software entities should be open for extension, but closed for modification?",
        options = listOf("Open/Closed Principle (OCP)", "Single Responsibility Principle (SRP)", "Liskov Substitution Principle (LSP)", "Interface Segregation Principle (ISP)"),
        correctOptionIndex = 0, // A
        explanation = "The Open/Closed Principle (the 'O' in SOLID) encourages designing systems with abstractions so new behavior can be added without modifying existing tested code.",
        hints = listOf("The 'O' in the SOLID principles acronym", "Open for extension, closed for modification"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_cs_9",
        subjectId = "cs",
        topic = "Operating Systems: Virtual Memory & Paging",
        type = QuestionType.MCQ,
        questionText = "What system event occurs when a process attempts to access a virtual memory page that is currently not mapped into physical RAM?",
        options = listOf("Segmentation fault", "Page fault", "Bus error", "Stack overflow"),
        correctOptionIndex = 1, // B
        explanation = "A Page Fault is a hardware interrupt triggered by the MMU, prompting the OS to fetch the missing page from disk (swap/pagefile) into physical RAM.",
        hints = listOf("Hardware interrupt handled by the OS memory manager", "Missing page fetched from secondary storage"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_cs_10",
        subjectId = "cs",
        topic = "Algorithms: Dynamic Programming",
        type = QuestionType.MCQ,
        questionText = "What are the two fundamental properties required for a problem to be solved using Dynamic Programming?",
        options = listOf("NP-Completeness and Greedy Choice", "Static typing and Pointers", "Optimal substructure and overlapping subproblems", "Recursion and random distribution"),
        correctOptionIndex = 2, // C
        explanation = "Dynamic programming is applicable when a problem exhibits Optimal Substructure (optimal solution formed from sub-solutions) and Overlapping Subproblems (subproblems recur repeatedly).",
        hints = listOf("Requires breaking into recurring sub-instances that can be memoized", "Optimal substructure and overlapping subproblems"),
        difficulty = "Hard"
    ),
    QuizQuestion(
        id = "q_cs_11",
        subjectId = "cs",
        topic = "Computer Networks: DNS Resolution",
        type = QuestionType.MCQ,
        questionText = "What is the primary role of the Domain Name System (DNS) in the Internet protocol suite?",
        options = listOf("Encrypting application data between client and server", "Allocating dynamic private IP addresses on local Wi-Fi", "Managing firewall security rules", "Translating human-readable domain names into machine IP addresses"),
        correctOptionIndex = 3, // D
        explanation = "DNS acts as the phonebook of the Internet, translating human-friendly domain names (e.g., example.com) into numerical IP addresses (e.g., 93.184.216.34).",
        hints = listOf("Phonebook of the Internet", "Translates URLs to numerical IP addresses"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_cs_12",
        subjectId = "cs",
        topic = "Data Structures: Heaps & Priority Queues",
        type = QuestionType.MCQ,
        questionText = "In a Binary Min-Heap containing n elements, what is the time complexity to extract the minimum element and restore heap properties?",
        options = listOf("O(log n)", "O(1)", "O(n)", "O(n log n)"),
        correctOptionIndex = 0, // A
        explanation = "Extracting the root takes O(1), but moving the last element to the root and sift-down (heapify) takes O(h) = O(log n) time where h is the tree height.",
        hints = listOf("Height of a balanced binary heap of n elements is log₂(n)", "Requires heapifying down the tree"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_cs_13",
        subjectId = "cs",
        topic = "Algorithms: Binary Search",
        type = QuestionType.MCQ,
        questionText = "What prerequisite must be satisfied before Binary Search can be executed on a dataset?",
        options = listOf("Elements must be stored as a linked list", "Dataset must be sorted in order", "Dataset must contain only unique integers", "Array size must be an exact power of two"),
        correctOptionIndex = 1, // B
        explanation = "Binary Search compares target with middle element and halves the search space; it requires monotonic ordering (sorted data) to know which half to discard.",
        hints = listOf("Requires sorted or ordered elements", "Cannot eliminate half the array if unordered"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_cs_14",
        subjectId = "cs",
        topic = "Operating Systems: Processes vs Threads",
        type = QuestionType.MCQ,
        questionText = "What key resource do multiple threads within the same parent process share by default?",
        options = listOf("Individual stack memory", "Individual CPU registers", "Virtual address space and heap memory", "Thread control blocks"),
        correctOptionIndex = 2, // C
        explanation = "Threads within a process share the same virtual address space, heap memory, open files, and global variables, but maintain their own private stack and registers.",
        hints = listOf("Shared memory space allows fast communication between threads", "Heap memory and global variables are shared"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_cs_15",
        subjectId = "cs",
        topic = "Databases: SQL Joins",
        type = QuestionType.MCQ,
        questionText = "Which SQL JOIN clause returns all records from the left table and matched records from the right table, with NULLs for unmatched right rows?",
        options = listOf("INNER JOIN", "CROSS JOIN", "RIGHT JOIN", "LEFT JOIN (or LEFT OUTER JOIN)"),
        correctOptionIndex = 3, // D
        explanation = "A LEFT OUTER JOIN preserves all rows from the left table regardless of whether there is a corresponding match in the right table.",
        hints = listOf("Preserves every row from table A (left table)", "Leaves unmatched columns filled with NULL"),
        difficulty = "Easy"
    ),

    // =========================================================================
    // ----------------- BIOLOGY (15 Questions) --------------------------------
    // =========================================================================
    QuizQuestion(
        id = "q_bio_1",
        subjectId = "biology",
        topic = "Cellular Biology: Organelles",
        type = QuestionType.MCQ,
        questionText = "Which cellular organelle is responsible for generating the majority of cellular ATP via oxidative phosphorylation?",
        options = listOf("Ribosome", "Mitochondria", "Golgi apparatus", "Endoplasmic reticulum"),
        correctOptionIndex = 1, // B
        explanation = "The mitochondrion is known as the powerhouse of the cell, carrying out the citric acid cycle and electron transport chain on its inner cristae to produce ATP.",
        hints = listOf("Known as the cell's energetic powerhouse", "Contains cristae and inner mitochondrial matrix"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_bio_2",
        subjectId = "biology",
        topic = "Molecular Genetics: Central Dogma",
        type = QuestionType.MCQ,
        questionText = "In molecular biology, what process describes the synthesis of RNA from a DNA template strand?",
        options = listOf("Translation", "Replication", "Transcription", "Transformation"),
        correctOptionIndex = 2, // C
        explanation = "Transcription is the synthesis of complementary RNA (mRNA) from a DNA template catalyzed by RNA polymerase. Translation converts mRNA into polypeptide.",
        hints = listOf("Carried out by RNA Polymerase enzyme", "Transcribes genetic code into messenger RNA"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_bio_3",
        subjectId = "biology",
        topic = "Physiology: Human Circulation",
        type = QuestionType.MCQ,
        questionText = "Which chamber of the human heart receives deoxygenated blood returning from systemic body tissues?",
        options = listOf("Left atrium", "Left ventricle", "Right ventricle", "Right atrium"),
        correctOptionIndex = 3, // D
        explanation = "Deoxygenated blood from the superior and inferior vena cava enters the right atrium, which pumps it into the right ventricle toward the pulmonary artery.",
        hints = listOf("Receives venous blood from superior and inferior vena cava", "Right side handles deoxygenated blood"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_bio_4",
        subjectId = "biology",
        topic = "Ecology: Energy Flow & Trophic Levels",
        type = QuestionType.MCQ,
        questionText = "Approximately what percentage of energy is transferred from one trophic level to the next in a typical ecological food chain?",
        options = listOf("10%", "50%", "90%", "1%"),
        correctOptionIndex = 0, // A
        explanation = "Lindeman's 10% Law of Ecology states that only about 10% of energy at any trophic level is transferred to the next level; the rest is lost as metabolic heat and waste.",
        hints = listOf("Known as the 10 percent ecological rule", "Most energy is dissipated as metabolic heat"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_bio_5",
        subjectId = "biology",
        topic = "Cellular Biology: Mitosis vs Meiosis",
        type = QuestionType.MCQ,
        questionText = "How many daughter cells and what chromosome ploidy are produced at the completion of normal human Meiosis?",
        options = listOf("2 diploid cells (2n)", "4 haploid cells (n)", "4 diploid cells (2n)", "2 haploid cells (n)"),
        correctOptionIndex = 1, // B
        explanation = "Meiosis consists of two successive cell divisions (Meiosis I and II) without an intervening S phase, resulting in 4 genetically unique haploid (n = 23) gametes.",
        hints = listOf("Produces gametes (sperm or egg cells)", "Ploidy is halved to haploid, producing 4 cells"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_bio_6",
        subjectId = "biology",
        topic = "Genetics: Mendelian Inheritance",
        type = QuestionType.MCQ,
        questionText = "In a monohybrid cross between two heterozygous pea plants (Bb x Bb) where B is dominant for purple flowers and b is recessive for white, what is the expected phenotypic ratio?",
        options = listOf("1 Purple : 1 White", "1 Purple : 2 Intermediate : 1 White", "3 Purple : 1 White", "4 Purple : 0 White"),
        correctOptionIndex = 2, // C
        explanation = "The genotypic outcome is 1 BB : 2 Bb : 1 bb. Since B is fully dominant, BB and Bb produce purple flowers (3/4), while bb produces white flowers (1/4) = 3:1.",
        hints = listOf("BB and Bb both exhibit the dominant purple phenotype", "Classical Mendelian 3:1 phenotypic ratio"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_bio_7",
        subjectId = "biology",
        topic = "Physiology: Nervous System & Action Potentials",
        type = QuestionType.MCQ,
        questionText = "During the rapid depolarization phase of a neuronal action potential, which ion channels open rapidly to cause the membrane potential to surge toward +40 mV?",
        options = listOf("Voltage-gated Potassium (K⁺) channels", "Ligand-gated Chloride (Cl⁻) channels", "Calcium (Ca²⁺) leak channels", "Voltage-gated Sodium (Na⁺) channels"),
        correctOptionIndex = 3, // D
        explanation = "Upon reaching threshold potential (~ -55 mV), voltage-gated Na⁺ channels open rapidly, allowing Na⁺ ions to rush down their electrochemical gradient into the neuron.",
        hints = listOf("Influx of positive sodium ions", "Rapid influx of Na⁺"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_bio_8",
        subjectId = "biology",
        topic = "Plant Biology: Photosynthesis",
        type = QuestionType.MCQ,
        questionText = "In oxygenic photosynthesis, where does the photolysis of water molecules occur to release oxygen gas (O2)?",
        options = listOf("Photosystem II in the thylakoid membrane", "Calvin cycle in the stroma", "Mitochondrial matrix", "Guard cell vacuole"),
        correctOptionIndex = 0, // A
        explanation = "In the light-dependent reactions, the Oxygen-Evolving Complex attached to Photosystem II (P680) in thylakoid membranes splits 2H2O into 4H⁺, 4e⁻, and O2.",
        hints = listOf("Associated with Photosystem II (P680)", "Thylakoid light-dependent reaction splits water"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_bio_9",
        subjectId = "biology",
        topic = "Endocrinology: Blood Glucose Regulation",
        type = QuestionType.MCQ,
        questionText = "Which pancreatic hormone is secreted by beta cells of the Islets of Langerhans to facilitate cellular glucose uptake and lower blood sugar?",
        options = listOf("Glucagon", "Insulin", "Epinephrine", "Cortisol"),
        correctOptionIndex = 1, // B
        explanation = "Beta cells secrete insulin in response to elevated blood glucose, stimulating muscle and adipose cells to insert GLUT4 transporters and store glucose as glycogen.",
        hints = listOf("Produced by beta cells; deficient in Type 1 diabetes", "Contrasts with glucagon from alpha cells"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_bio_10",
        subjectId = "biology",
        topic = "Cell Biology: Cell Membrane Transport",
        type = QuestionType.MCQ,
        questionText = "The Sodium-Potassium pump (Na⁺/K⁺-ATPase) is an example of active transport that pumps which ions across the plasma membrane?",
        options = listOf("2 Na⁺ out and 3 K⁺ in", "3 Na⁺ in and 2 K⁺ out", "3 Na⁺ out and 2 K⁺ in", "1 Na⁺ out and 1 K⁺ in"),
        correctOptionIndex = 2, // C
        explanation = "Using the energy of 1 ATP, the pump moves 3 Na⁺ ions out of the cell and 2 K⁺ ions into the cell, both against their concentration gradients, maintaining resting potential.",
        hints = listOf("3 Sodium out, 2 Potassium in", "Maintains negative inside resting potential"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_bio_11",
        subjectId = "biology",
        topic = "Evolution: Natural Selection",
        type = QuestionType.MCQ,
        questionText = "According to Charles Darwin's theory of evolution by natural selection, what does evolutionary 'fitness' specifically refer to?",
        options = listOf("Physical strength, speed, and body mass", "Longevity and lifespan of an individual", "Intellectual adaptability to new environments", "Differential reproductive success and contribution of viable offspring to next generation"),
        correctOptionIndex = 3, // D
        explanation = "Biological fitness is strictly measured by reproductive success: the relative ability of an organism to survive and pass viable genes to fertile offspring in the next generation.",
        hints = listOf("Relative genetic contribution to gene pool of subsequent generation", "Reproductive success"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_bio_12",
        subjectId = "biology",
        topic = "Molecular Biology: DNA Structure",
        type = QuestionType.MCQ,
        questionText = "Which nitrogenous base forms three hydrogen bonds with Cytosine in the Watson-Crick DNA double helix?",
        options = listOf("Guanine", "Adenine", "Thymine", "Uracil"),
        correctOptionIndex = 0, // A
        explanation = "According to Chargaff's rules, Guanine pairs with Cytosine via 3 hydrogen bonds (G≡C), while Adenine pairs with Thymine via 2 hydrogen bonds (A=T).",
        hints = listOf("Forms 3 hydrogen bonds with Cytosine", "Purine base that pairs with C"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_bio_13",
        subjectId = "biology",
        topic = "Physiology: Renal Filtration",
        type = QuestionType.MCQ,
        questionText = "What functional microscopic structural unit of the human kidney is responsible for filtering blood and producing urine?",
        options = listOf("Alveolus", "Nephron", "Hepatocyte", "Villus"),
        correctOptionIndex = 1, // B
        explanation = "The nephron (comprising Bowman's capsule, glomerulus, loop of Henle, and tubules) is the functional filtration and reabsorption unit of the kidney.",
        hints = listOf("Contains glomerulus and loop of Henle", "Over one million in each human kidney"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_bio_14",
        subjectId = "biology",
        topic = "Plant Physiology: Vascular Tissues",
        type = QuestionType.MCQ,
        questionText = "Which specialized vascular plant tissue transports sugars and organic nutrients produced during photosynthesis from source leaves to sink tissues?",
        options = listOf("Xylem", "Cortex", "Phloem", "Epidermis"),
        correctOptionIndex = 2, // C
        explanation = "Phloem transports sucrose and organic sap via sieve tube elements and companion cells through the pressure-flow mechanism. Xylem transports water and minerals.",
        hints = listOf("Transports photosynthetic sugars (sucrose)", "Contrasts with water-conducting xylem"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_bio_15",
        subjectId = "biology",
        topic = "Immunology: Adaptive Immunity",
        type = QuestionType.MCQ,
        questionText = "Which class of lymphocytes matures in the bone marrow and differentiates into plasma cells that secrete circulating antibodies?",
        options = listOf("Cytotoxic T cells (CD8⁺)", "Natural Killer (NK) cells", "Helper T cells (CD4⁺)", "B lymphocytes (B cells)"),
        correctOptionIndex = 3, // D
        explanation = "B cells originate and mature in bone marrow. When activated by antigens (often with T helper cell assistance), they proliferate into antibody-secreting plasma cells.",
        hints = listOf("B cells mature into antibody factories", "Contrasts with T cells which mature in thymus"),
        difficulty = "Medium"
    ),

    // =========================================================================
    // ----------------- ENGLISH LITERATURE (18 Questions) ---------------------
    // ALL questions here are purely about English literature, rhetoric, poetry,
    // and grammar — STRICTLY NO SCIENCE OR OTHER SUBJECTS!
    // =========================================================================
    QuizQuestion(
        id = "q_eng_1",
        subjectId = "english",
        topic = "Literary Devices: Figurative Language",
        type = QuestionType.MCQ,
        questionText = "Which figure of speech makes an explicit comparison between two dissimilar things using the connector words 'like' or 'as'?",
        options = listOf("Metaphor", "Simile", "Personification", "Hyperbole"),
        correctOptionIndex = 1, // B
        explanation = "A simile explicitly compares two different things using connective words such as 'like' or 'as' (e.g., 'Her eyes shone like stars'). In contrast, a metaphor asserts identity directly.",
        hints = listOf("Uses explicit connector words 'like' or 'as'", "Contrasted with direct metaphors"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_eng_2",
        subjectId = "english",
        topic = "Poetic Forms: Sonnets",
        type = QuestionType.MCQ,
        questionText = "A traditional Shakespearean (English) sonnet consists of how many total lines, and what is its standard rhythmic meter?",
        options = listOf("12 lines in trochaic tetrameter", "16 lines in dactylic hexameter", "14 lines in iambic pentameter", "10 lines in spondaic trimeter"),
        correctOptionIndex = 2, // C
        explanation = "A Shakespearean sonnet contains 14 lines written in iambic pentameter (10 syllables per line: unstressed/stressed), arranged into three quatrains and a concluding rhyming couplet (ABAB CDCD EFEF GG).",
        hints = listOf("Always 14 lines with an ABAB CDCD EFEF GG rhyme scheme", "10 syllables per line with unstressed/stressed rhythm"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_eng_3",
        subjectId = "english",
        topic = "Narrative Techniques: Dramatic Irony",
        type = QuestionType.MCQ,
        questionText = "What literary term describes a situation where the audience or reader understands crucial information that the characters in the story do not yet know?",
        options = listOf("Situational irony", "Verbal irony", "Foreshadowing", "Dramatic irony"),
        correctOptionIndex = 3, // D
        explanation = "Dramatic irony occurs when the audience possesses knowledge of events, truths, or intentions that the characters remain ignorant of (e.g., in Shakespeare's Romeo and Juliet, the audience knows Juliet is under a sleeping potion, but Romeo believes she is dead).",
        hints = listOf("The audience is 'in on the secret' while the character is in the dark", "Commonly used to build intense dramatic tension"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_eng_4",
        subjectId = "english",
        topic = "Rhetorical Devices: Oxymoron & Paradox",
        type = QuestionType.MCQ,
        questionText = "Which rhetorical figure of speech pairs two contradictory, opposing words side-by-side to reveal a striking nuance (e.g., 'deafening silence', 'cruel kindness')?",
        options = listOf("Oxymoron", "Synecdoche", "Metonymy", "Euphemism"),
        correctOptionIndex = 0, // A
        explanation = "An oxymoron juxtaposes two mutually contradictory terms directly side-by-side (e.g., 'bittersweet', 'living dead'). A paradox is a broader contradictory statement or proposition that reveals a deeper truth.",
        hints = listOf("Two opposite words placed side-by-side", "Examples: 'deafening silence', 'jumbo shrimp'"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_eng_5",
        subjectId = "english",
        topic = "Poetic Devices: Sound and Rhythm",
        type = QuestionType.MCQ,
        questionText = "What poetic device is defined by the repetition of the same initial consonant sound in closely connected words (e.g., 'Peter Piper picked a peck of pickled peppers')?",
        options = listOf("Assonance", "Alliteration", "Consonance", "Onomatopoeia"),
        correctOptionIndex = 1, // B
        explanation = "Alliteration is the repetition of the same initial consonant sounds in a sequence of neighboring words. Assonance repeats vowel sounds, while consonance repeats internal or ending consonant sounds.",
        hints = listOf("Focuses on the beginning consonant letters of neighboring words", "Creates acoustic rhythm and memorable phrasing"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_eng_6",
        subjectId = "english",
        topic = "Narrative Perspective: Point of View",
        type = QuestionType.MCQ,
        questionText = "A narrator who stands outside the story, knows the private thoughts and motivations of all characters, and can witness events in multiple locations operates in which point of view?",
        options = listOf("First-person subjective", "Third-person limited", "Third-person omniscient", "Second-person imperative"),
        correctOptionIndex = 2, // C
        explanation = "Third-person omniscient narration features an 'all-knowing' external narrator with access to the internal thoughts, feelings, past histories, and futures of any character in the narrative.",
        hints = listOf("'Omniscient' comes from Latin roots meaning 'all-knowing'", "Can delve into the minds of multiple characters"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_eng_7",
        subjectId = "english",
        topic = "Dramatic Conventions: Soliloquy vs Monologue",
        type = QuestionType.MCQ,
        questionText = "In dramatic literature, what is the term for a speech delivered by an actor alone on stage, revealing their innermost personal thoughts directly to the audience?",
        options = listOf("Aside", "Dialogue", "Prologue", "Soliloquy"),
        correctOptionIndex = 3, // D
        explanation = "A soliloquy is an extended theatrical convention where a character speaks aloud to themselves while alone on stage, revealing inner conflicts and thoughts (e.g., Hamlet's 'To be or not to be'). A monologue is delivered to other characters.",
        hints = listOf("Derived from Latin 'solus' (alone) and 'loqui' (to speak)", "Character is alone on stage expressing internal truth"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_eng_8",
        subjectId = "english",
        topic = "Classical Tragedy: Aristotle's Poetics",
        type = QuestionType.MCQ,
        questionText = "In classical Aristotelian tragedy, what Greek term denotes the fatal error in judgment or character flaw that leads to the downfall of a tragic hero?",
        options = listOf("Hamartia", "Catharsis", "Hubris", "Peripeteia"),
        correctOptionIndex = 0, // A
        explanation = "Hamartia (often translated as tragic flaw or error of judgment, originally an archery term for 'missing the mark') is the central flaw that precipitates the tragic protagonist's ruin.",
        hints = listOf("Greek term for missing the mark or tragic flaw", "Different from Hubris, which specifically means excessive pride"),
        difficulty = "Hard"
    ),
    QuizQuestion(
        id = "q_eng_9",
        subjectId = "english",
        topic = "Classical Tragedy: Catharsis",
        type = QuestionType.MCQ,
        questionText = "According to Aristotle, what is the emotional purging or purification of pity and fear experienced by the audience at the conclusion of a tragedy?",
        options = listOf("Anagnorisis", "Catharsis", "Nemesism", "Deus ex machina"),
        correctOptionIndex = 1, // B
        explanation = "Catharsis refers to the emotional release and moral purification that spectators experience when watching the tragic resolution, purging their feelings of pity and terror.",
        hints = listOf("Emotional cleansing and release felt by the audience", "Pity and fear are purged through the tragic spectacle"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_eng_10",
        subjectId = "english",
        topic = "Rhetorical Appeals: Aristotelian Rhetoric",
        type = QuestionType.MCQ,
        questionText = "Which rhetorical appeal persuades the audience by establishing the speaker's credibility, character, and moral authority?",
        options = listOf("Pathos", "Logos", "Ethos", "Kairos"),
        correctOptionIndex = 2, // C
        explanation = "Ethos appeals to credibility, qualifications, and moral trustworthiness. Pathos appeals to emotion, while Logos appeals to logic, data, and reasoned argument.",
        hints = listOf("Root word of 'ethics' and 'ethical'", "Demonstrates integrity, authority, and trustworthiness"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_eng_11",
        subjectId = "english",
        topic = "Satire & Allegory: George Orwell",
        type = QuestionType.MCQ,
        questionText = "In George Orwell's novella 'Animal Farm', the farm animals overthrow their human farmer to establish an egalitarian society. What type of extended literary work represents real historical events and political systems through symbolic characters?",
        options = listOf("Parody", "Fable only", "Picaresque novel", "Political Allegory"),
        correctOptionIndex = 3, // D
        explanation = "A political allegory is a narrative that can be interpreted to reveal a hidden political meaning or historical parallel (e.g., Animal Farm symbolizes the 1917 Russian Revolution and rise of Stalinism).",
        hints = listOf("Characters and plot have two levels of meaning: literal and symbolic", "Represents real political revolutions through animal symbols"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_eng_12",
        subjectId = "english",
        topic = "Romantic Era Poetry: Romanticism",
        type = QuestionType.MCQ,
        questionText = "Which movement in English literature (spanning late 18th to mid-19th century) emphasized intense emotion, the sublime beauty of nature, individualism, and a reaction against rationalist industrialization?",
        options = listOf("Romanticism", "The Enlightenment", "Neoclassicism", "Realism"),
        correctOptionIndex = 0, // A
        explanation = "Romanticism, championed by poets like William Wordsworth, Samuel Taylor Coleridge, John Keats, and Lord Byron, prioritized emotional depth, communion with nature, and human imagination over mechanistic industrial logic.",
        hints = listOf("Associated with Wordsworth, Keats, Shelley, and Blake", "Championed nature, spontaneous emotion, and individualism"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_eng_13",
        subjectId = "english",
        topic = "Victorian Literature: Charles Dickens",
        type = QuestionType.MCQ,
        questionText = "Charles Dickens's novels (such as Oliver Twist, Hard Times, and Bleak House) are celebrated for using social realism to critique which historical phenomenon?",
        options = listOf("The Elizabethan Golden Age", "The harsh social inequalities and child labor of Industrial Britain", "The American Civil War", "Ancient Roman imperial expansion"),
        correctOptionIndex = 1, // B
        explanation = "Dickens was a relentless social critic who highlighted the plight of the urban poor, workhouse conditions, child exploitation, and bureaucratic corruption in Victorian Industrial Britain.",
        hints = listOf("Victorian era workhouses and urban poverty", "Critique of industrial capitalism's toll on children and workers"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_eng_14",
        subjectId = "english",
        topic = "Modernist Literature: Narrative Innovation",
        type = QuestionType.MCQ,
        questionText = "What literary technique attempts to render the continuous, unedited flow of conscious thoughts, memories, and sensory impressions of a character directly onto the page?",
        options = listOf("Epistolary narrative", "Framed narrative", "Stream of Consciousness", "Allegorical exposition"),
        correctOptionIndex = 2, // C
        explanation = "Stream of consciousness (mastered by Virginia Woolf, James Joyce, and William Faulkner) mimics the non-linear, associative flow of the human mind without conventional grammatical transitions.",
        hints = listOf("Associated with Virginia Woolf and James Joyce's Ulysses", "Flow of thoughts directly depicted without formal narrator filtering"),
        difficulty = "Hard"
    ),
    QuizQuestion(
        id = "q_eng_15",
        subjectId = "english",
        topic = "Grammar & Syntax: Voice",
        type = QuestionType.MCQ,
        questionText = "Which of the following sentences is written in the active voice?",
        options = listOf("The prize was won by the debate team.", "The essay had been submitted by the student before midnight.", "A splendid meal was prepared by the chef.", "The dedicated researcher published the groundbreaking findings."),
        correctOptionIndex = 3, // D
        explanation = "In active voice, the subject performs the action of the verb: 'The dedicated researcher (subject) published (verb) the groundbreaking findings (object)'. In passive voice, the subject receives the action.",
        hints = listOf("Look for the sentence where the subject directly performs the action", "Avoid sentences featuring 'was [verb]ed by' constructions"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_eng_16",
        subjectId = "english",
        topic = "Grammar & Mechanics: Punctuation",
        type = QuestionType.MCQ,
        questionText = "When is it grammatically appropriate to use a semicolon (;) between two clauses without a coordinating conjunction?",
        options = listOf("To connect two closely related independent clauses", "To separate a dependent clause from an independent clause", "To introduce a formal quotation or bulleted list", "To conclude an exclamatory sentence"),
        correctOptionIndex = 0, // A
        explanation = "A semicolon connects two independent clauses that are closely linked in thought when no coordinating conjunction (and, but, for, or, so) is used, avoiding a comma splice.",
        hints = listOf("Both sides of the semicolon must be complete sentences (independent clauses)", "Replaces a period when two thoughts are closely linked"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_eng_17",
        subjectId = "english",
        topic = "Literary Analysis: Tone vs Mood",
        type = QuestionType.MCQ,
        questionText = "In literary analysis, what is the precise distinction between 'tone' and 'mood'?",
        options = listOf("Tone is the character's dialect; mood is the setting's climate.", "Tone is the author's attitude toward the subject; mood is the emotional atmosphere evoked in the reader.", "Tone relates only to poetry; mood relates only to prose.", "There is no distinction; both words are exact synonyms."),
        correctOptionIndex = 1, // B
        explanation = "Tone is the author's personal stance or attitude toward their subject matter (e.g., sarcastic, reverent, solemn), whereas Mood is the overall feeling or emotional atmosphere that the text creates for the reader.",
        hints = listOf("Tone comes from the author's attitude", "Mood is what the reader feels"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_eng_18",
        subjectId = "english",
        topic = "Literary Devices: Synecdoche & Metonymy",
        type = QuestionType.MCQ,
        questionText = "What figure of speech uses a part of something to represent the whole (for instance, referring to a fleet of ships as 'forty sails' or a car as 'new wheels')?",
        options = listOf("Metaphor", "Allusion", "Synecdoche", "Hyperbole"),
        correctOptionIndex = 2, // C
        explanation = "Synecdoche is a specific figure of speech in which a part is made to represent the whole (e.g., 'all hands on deck', 'boots on the ground') or vice versa.",
        hints = listOf("A part stands in for the whole", "Examples: 'wheels' for car, 'sails' for ships"),
        difficulty = "Medium"
    ),

    // =========================================================================
    // ----------------- HISTORY & SOCIAL STUDIES (15 Questions) ---------------
    // =========================================================================
    QuizQuestion(
        id = "q_hist_1",
        subjectId = "history",
        topic = "World History: Industrial Revolution",
        type = QuestionType.MCQ,
        questionText = "In which country did the First Industrial Revolution primarily originate during the mid-18th century?",
        options = listOf("France", "Germany", "United States", "Great Britain"),
        correctOptionIndex = 3, // D
        explanation = "The Industrial Revolution began in Great Britain around 1760 due to abundant coal, iron, textile innovations (spinning jenny), and colonial trade networks.",
        hints = listOf("Island nation with abundant coal and textile mills", "Origin of James Watt's steam engine innovations"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_hist_2",
        subjectId = "history",
        topic = "Civics: Separation of Powers",
        type = QuestionType.MCQ,
        questionText = "Which Enlightenment philosopher articulated the principle of dividing government into Legislative, Executive, and Judicial branches to prevent tyranny?",
        options = listOf("Baron de Montesquieu", "Thomas Hobbes", "Jean-Jacques Rousseau", "Voltaire"),
        correctOptionIndex = 0, // A
        explanation = "Montesquieu proposed the tripartite separation of powers in 'The Spirit of the Laws' (1748), heavily inspiring the United States Constitution.",
        hints = listOf("Wrote 'The Spirit of the Laws' (1748)", "French political philosopher"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_hist_3",
        subjectId = "history",
        topic = "Economics: Market Equilibrium",
        type = QuestionType.MCQ,
        questionText = "In microeconomics, at what point does market equilibrium price occur?",
        options = listOf("Where government imposes an artificial price floor", "Where quantity demanded equals quantity supplied", "Where marginal cost equals zero", "Where supply strictly exceeds demand"),
        correctOptionIndex = 1, // B
        explanation = "Market equilibrium is the intersection point of demand and supply curves where quantity demanded exactly equals quantity supplied, clearing the market without surplus or shortage.",
        hints = listOf("Intersection of supply and demand curves", "No excess shortage or surplus"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_hist_4",
        subjectId = "history",
        topic = "Ancient History: Roman Republic",
        type = QuestionType.MCQ,
        questionText = "In the Roman Republic, which two chief magistrates were elected annually to serve as heads of government and supreme military commanders?",
        options = listOf("Tribunes of the Plebs", "Praetors", "Consuls", "Dictators"),
        correctOptionIndex = 2, // C
        explanation = "Two Consuls were elected each year by the Centuriate Assembly, sharing power and possessing mutual veto power over one another's decisions.",
        hints = listOf("Two leaders elected every year with mutual veto power", "Held supreme military and civil imperium"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_hist_5",
        subjectId = "history",
        topic = "Medieval History: Magna Carta",
        type = QuestionType.MCQ,
        questionText = "In 1215, English barons forced King John to seal the Magna Carta at Runnymede. What fundamental constitutional principle did this establish?",
        options = listOf("Absolute monarchical divine right", "Establishment of universal suffrage", "Total abolition of the feudal aristocracy", "The monarch is subject to the rule of law and cannot govern arbitrarily"),
        correctOptionIndex = 3, // D
        explanation = "The Magna Carta (Great Charter) established for the first time that everyone, even the king, is subject to the law, laying the groundwork for constitutional governance and habeas corpus.",
        hints = listOf("Established the Rule of Law over royal whim", "No free man can be imprisoned without lawful judgment"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_hist_6",
        subjectId = "history",
        topic = "Modern History: World War I & Treaty of Versailles",
        type = QuestionType.MCQ,
        questionText = "Which punitive clause of the 1919 Treaty of Versailles forced Germany to accept sole moral and financial blame for initiating World War I?",
        options = listOf("The War Guilt Clause (Article 231)", "The Fourteen Points Clause", "The Dawes Act", "The Locarno Treaties"),
        correctOptionIndex = 0, // A
        explanation = "Article 231 (the War Guilt Clause) required Germany to accept full responsibility for causing all loss and damage of WWI, providing the legal justification for massive financial reparations.",
        hints = listOf("Known as the War Guilt Clause", "Article 231 of the Treaty of Versailles"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_hist_7",
        subjectId = "history",
        topic = "20th Century: The Cold War",
        type = QuestionType.MCQ,
        questionText = "What 1947 American foreign policy doctrine pledged financial and military assistance to free nations resisting communist subjugation?",
        options = listOf("The Monroe Doctrine", "The Truman Doctrine", "The Marshall Plan", "The Roosevelt Corollary"),
        correctOptionIndex = 1, // B
        explanation = "President Harry S. Truman announced the Truman Doctrine in 1947 to counter Soviet geopolitical expansion, initially aiding Greece and Turkey.",
        hints = listOf("Named after President Harry Truman", "Direct policy of containment against Soviet expansion"),
        difficulty = "Medium"
    ),
    QuizQuestion(
        id = "q_hist_8",
        subjectId = "history",
        topic = "Early Modern History: The Renaissance",
        type = QuestionType.MCQ,
        questionText = "In which Italian city-state did the cultural and intellectual movement of the European Renaissance first blossom during the 14th century?",
        options = listOf("Venice", "Rome", "Florence", "Milan"),
        correctOptionIndex = 2, // C
        explanation = "Florence, enriched by merchant banking (such as the Medici family) and civic humanism, became the cultural crucible of the Early Renaissance.",
        hints = listOf("Tuscan city associated with the Medici family and Giotto", "Home of Brunelleschi's magnificent cathedral dome"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_hist_9",
        subjectId = "history",
        topic = "Ancient History: Athenian Democracy",
        type = QuestionType.MCQ,
        questionText = "What form of government did the ancient Greek city-state of Athens practice in the 5th century BCE under Pericles?",
        options = listOf("Representative parliamentary republic", "Constitutional monarchy", "Oligarchic council of elders", "Direct democracy where male citizens voted directly on legislation"),
        correctOptionIndex = 3, // D
        explanation = "Athenian democracy was a direct democracy: eligible citizens gathered in the Ekklesia (popular assembly) to vote directly on laws and foreign policy rather than electing representatives.",
        hints = listOf("Citizens voted directly in the Assembly rather than choosing representatives", "Direct participation of the demos"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_hist_10",
        subjectId = "history",
        topic = "Global Trade: The Silk Road",
        type = QuestionType.MCQ,
        questionText = "The ancient Silk Road was an overland network of trade routes connecting Han Dynasty China to which western region?",
        options = listOf("The Mediterranean Basin and Europe", "Sub-Saharan Africa", "Mesoamerica", "Polynesian Islands"),
        correctOptionIndex = 0, // A
        explanation = "The Silk Road stretched from Chang'an (Xi'an) across Central Asia and Persia to Antioch, Constantinople, and Rome around the Mediterranean.",
        hints = listOf("Connected East Asia with the Roman and Mediterranean worlds", "Spanned across Central Asia to Rome and Constantinople"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_hist_11",
        subjectId = "history",
        topic = "Modern History: The French Revolution",
        type = QuestionType.MCQ,
        questionText = "What historic event on July 14, 1789, marked the dramatic flashpoint of the French Revolution as citizens stormed a royal fortress and armory?",
        options = listOf("The Reign of Terror", "The Storming of the Bastille", "The Women's March on Versailles", "The Execution of Louis XVI"),
        correctOptionIndex = 1, // B
        explanation = "The storming of the Bastille prison in Paris symbolized the collapse of the Ancien Régime's absolute authority and is celebrated as French National Day.",
        hints = listOf("Parisian prison and royal fortress stormed on July 14", "Symbolized the fall of royal tyranny"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_hist_12",
        subjectId = "history",
        topic = "International Governance: United Nations",
        type = QuestionType.MCQ,
        questionText = "In what year was the United Nations officially founded in San Francisco following the conclusion of World War II?",
        options = listOf("1919", "1939", "1945", "1953"),
        correctOptionIndex = 2, // C
        explanation = "The UN Charter was signed on June 26, 1945, and came into force on October 24, 1945, replacing the ineffective League of Nations to prevent global conflict.",
        hints = listOf("Same year World War II ended", "Charter signed in 1945"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_hist_13",
        subjectId = "history",
        topic = "Economics: Opportunity Cost",
        type = QuestionType.MCQ,
        questionText = "In fundamental economic theory, what does 'opportunity cost' represent?",
        options = listOf("The total cash paid for an asset", "The inflation adjustment of currency", "The value of taxes paid on earnings", "The value of the next best alternative foregone when a choice is made"),
        correctOptionIndex = 3, // D
        explanation = "Opportunity cost is the loss of potential gain from other alternatives when one alternative is chosen over another (e.g., studying vs working).",
        hints = listOf("What you sacrifice when you make a specific choice", "The next best foregone alternative"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_hist_14",
        subjectId = "history",
        topic = "American History: Declaration of Independence",
        type = QuestionType.MCQ,
        questionText = "Who was the principal author of the 1776 United States Declaration of Independence?",
        options = listOf("Thomas Jefferson", "George Washington", "Benjamin Franklin", "Alexander Hamilton"),
        correctOptionIndex = 0, // A
        explanation = "Thomas Jefferson drafted the Declaration of Independence in June 1776, heavily incorporating John Locke's ideas of natural rights ('Life, Liberty, and the pursuit of Happiness').",
        hints = listOf("Virginian statesman who later became the 3rd US President", "Drafted the document affirming unalienable rights"),
        difficulty = "Easy"
    ),
    QuizQuestion(
        id = "q_hist_15",
        subjectId = "history",
        topic = "Civics: The Bill of Rights",
        type = QuestionType.MCQ,
        questionText = "Which amendment in the United States Constitution protects freedom of speech, religion, the press, assembly, and petition?",
        options = listOf("Second Amendment", "First Amendment", "Fourth Amendment", "Fifth Amendment"),
        correctOptionIndex = 1, // B
        explanation = "The First Amendment guarantees fundamental civil liberties: freedom of religion, speech, the press, peaceful assembly, and petitioning the government.",
        hints = listOf("The very first amendment ratified in 1791", "Guarantees free speech and religious freedom"),
        difficulty = "Easy"
    )
)
