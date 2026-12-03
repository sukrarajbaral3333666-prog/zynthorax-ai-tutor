package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Assignment
import com.example.data.model.COMPREHENSIVE_SEED_QUESTIONS
import com.example.data.model.CompletedChapterEntity
import com.example.data.model.Flashcard
import com.example.data.model.NEPAL_SEE_SEED_QUESTIONS
import com.example.data.model.PomodoroSession
import com.example.data.model.Priority
import com.example.data.model.QuizQuestion
import com.example.data.model.QuizResult
import com.example.data.model.SeenQuestionEntity
import com.example.data.model.StudyMaterial
import com.example.data.model.Subject
import com.example.data.model.SubjectProgressEntity
import com.example.data.model.TutorChatMessageEntity
import com.example.data.model.UserAccount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserAccount::class,
        Subject::class,
        StudyMaterial::class,
        Flashcard::class,
        QuizQuestion::class,
        QuizResult::class,
        SubjectProgressEntity::class,
        SeenQuestionEntity::class,
        CompletedChapterEntity::class,
        TutorChatMessageEntity::class,
        Assignment::class,
        PomodoroSession::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class StudyNovaDatabase : RoomDatabase() {

    abstract fun studyNovaDao(): StudyNovaDao

    companion object {
        @Volatile
        private var INSTANCE: StudyNovaDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): StudyNovaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    StudyNovaDatabase::class.java,
                    "studynova_database"
                )
                    .fallbackToDestructiveMigration(true)
                    .addCallback(StudyNovaDatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class StudyNovaDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateInitialData(database.studyNovaDao())
                }
            }
        }

        private suspend fun populateInitialData(dao: StudyNovaDao) {
            // Seed Subjects for Nepal SEE (Grade 10) and CBSE (Grade 11-12)
            val initialSubjects = listOf(
                // Nepal SEE Official Subjects (Grade 10)
                Subject(
                    id = "see_g10_comp_math",
                    name = "Compulsory Mathematics",
                    code = "Mat. 101",
                    iconName = "Calculate",
                    colorHex = 0xFF4F46E5,
                    totalChapters = 16,
                    masteredChapters = 0,
                    description = "Sets, Arithmetic (CI & Depreciation), Mensuration, Algebra, Geometry, Trigonometry, Statistics & Probability",
                    curriculumCode = "NEPAL_SEE",
                    gradeLevel = "Grade 10 (SEE)"
                ),
                Subject(
                    id = "see_g10_science_tech",
                    name = "Science and Technology",
                    code = "Sci. 102",
                    iconName = "Science",
                    colorHex = 0xFF0284C7,
                    totalChapters = 18,
                    masteredChapters = 0,
                    description = "Force & Gravity, Pressure, Energy, Heat, Light, Electricity, Gases, Metals, Nervous System, Heredity",
                    curriculumCode = "NEPAL_SEE",
                    gradeLevel = "Grade 10 (SEE)"
                ),
                Subject(
                    id = "see_g10_english",
                    name = "Compulsory English",
                    code = "Eng. 103",
                    iconName = "MenuBook",
                    colorHex = 0xFFD97706,
                    totalChapters = 18,
                    masteredChapters = 0,
                    description = "Reading Comprehension, Grammar (Voice, Reported Speech, Tags, Conditionals), Guided & Free Writing",
                    curriculumCode = "NEPAL_SEE",
                    gradeLevel = "Grade 10 (SEE)"
                ),
                Subject(
                    id = "see_g10_nepali",
                    name = "Compulsory Nepali",
                    code = "Nep. 104",
                    iconName = "AutoStories",
                    colorHex = 0xFFDC2626,
                    totalChapters = 16,
                    masteredChapters = 0,
                    description = "व्याकरण (पदवर्ग, वाच्य, समास, काल र भाव), पाठ्यपुस्तक प्रश्नोत्तर, निबन्ध, चिठी र साहित्य",
                    curriculumCode = "NEPAL_SEE",
                    gradeLevel = "Grade 10 (SEE)"
                ),
                Subject(
                    id = "see_g10_social",
                    name = "Social Studies & Values",
                    code = "Soc. 105",
                    iconName = "Public",
                    colorHex = 0xFF0D9488,
                    totalChapters = 21,
                    masteredChapters = 0,
                    description = "हाम्रो समाज, नेपालको संविधान २०७२, मौलिक हक, अन्तर्राष्ट्रिय सम्बन्ध, शान्ति र अर्थतन्त्र",
                    curriculumCode = "NEPAL_SEE",
                    gradeLevel = "Grade 10 (SEE)"
                ),
                Subject(
                    id = "see_g10_opt_math",
                    name = "Optional I: Additional Math",
                    code = "Opt.Mat. 106",
                    iconName = "Functions",
                    colorHex = 0xFF7C3AED,
                    totalChapters = 14,
                    masteredChapters = 0,
                    description = "Functions, Polynomials, Matrix, Trigonometry (Multiple/Compound), Coordinate Geometry, Vectors",
                    curriculumCode = "NEPAL_SEE",
                    gradeLevel = "Grade 10 (SEE)"
                ),
                Subject(
                    id = "see_g10_comp_sci",
                    name = "Optional II: Computer Science",
                    code = "Com. 107",
                    iconName = "Terminal",
                    colorHex = 0xFF2563EB,
                    totalChapters = 10,
                    masteredChapters = 0,
                    description = "Computer Networks, Cyber Law, MS Access Database, QBASIC Modular Programming, C Programming",
                    curriculumCode = "NEPAL_SEE",
                    gradeLevel = "Grade 10 (SEE)"
                ),

                // CBSE Senior Secondary Subjects (Class 11-12)
                Subject(
                    id = "math",
                    name = "Mathematics",
                    code = "MATH-041",
                    iconName = "Calculate",
                    colorHex = 0xFF4F46E5,
                    totalChapters = 14,
                    masteredChapters = 0,
                    description = "Calculus, Linear Algebra, Trigonometry & Coordinate Geometry",
                    curriculumCode = "CBSE",
                    gradeLevel = "Grade 11-12"
                ),
                Subject(
                    id = "physics",
                    name = "Physics",
                    code = "PHYS-042",
                    iconName = "Bolt",
                    colorHex = 0xFF0284C7,
                    totalChapters = 12,
                    masteredChapters = 0,
                    description = "Mechanics, Thermodynamics, Electromagnetism & Optics",
                    curriculumCode = "CBSE",
                    gradeLevel = "Grade 11-12"
                ),
                Subject(
                    id = "chemistry",
                    name = "Chemistry",
                    code = "CHEM-043",
                    iconName = "Science",
                    colorHex = 0xFF0D9488,
                    totalChapters = 11,
                    masteredChapters = 0,
                    description = "Organic Reactions, Bonding, Stoichiometry & Kinetics",
                    curriculumCode = "CBSE",
                    gradeLevel = "Grade 11-12"
                ),
                Subject(
                    id = "biology",
                    name = "Biology",
                    code = "BIO-044",
                    iconName = "Eco",
                    colorHex = 0xFF16A34A,
                    totalChapters = 13,
                    masteredChapters = 0,
                    description = "Cellular Biology, Genetics, Physiology & Ecology",
                    curriculumCode = "CBSE",
                    gradeLevel = "Grade 11-12"
                ),
                Subject(
                    id = "cs",
                    name = "Computer Science",
                    code = "CS-083",
                    iconName = "Terminal",
                    colorHex = 0xFF7C3AED,
                    totalChapters = 10,
                    masteredChapters = 0,
                    description = "Data Structures, Algorithms, Python/Java & Web Tech",
                    curriculumCode = "CBSE",
                    gradeLevel = "Grade 11-12"
                ),
                Subject(
                    id = "english",
                    name = "English Literature",
                    code = "ENG-301",
                    iconName = "MenuBook",
                    colorHex = 0xFFD97706,
                    totalChapters = 8,
                    masteredChapters = 0,
                    description = "Critical Analysis, Rhetoric, Prose & Essay Writing",
                    curriculumCode = "CBSE",
                    gradeLevel = "Grade 11-12"
                ),
                Subject(
                    id = "history",
                    name = "Social Studies / History",
                    code = "HIST-101",
                    iconName = "Public",
                    colorHex = 0xFFDC2626,
                    totalChapters = 9,
                    masteredChapters = 0,
                    description = "World History, Civics, Economic Systems & Geography",
                    curriculumCode = "CBSE",
                    gradeLevel = "Grade 11-12"
                )
            )
            dao.insertSubjects(initialSubjects)

            // CBSE Senior Secondary Study Materials (Strictly curriculumCode = "CBSE" so Grade 11-12 topics never leak into Nepal SEE)
            val mathMaterial = StudyMaterial(
                id = "mat_diff_calc",
                subjectId = "math",
                title = "Differential Calculus & Derivatives",
                originalText = "The derivative of a function measures the sensitivity to change of the function value with respect to a change in its argument. Fundamental rules include the Power Rule d/dx[x^n] = n*x^(n-1), Product Rule d/dx[u*v] = u'*v + u*v', Quotient Rule d/dx[u/v] = (u'*v - u*v') / v^2, and Chain Rule d/dx[f(g(x))] = f'(g(x)) * g'(x). Derivatives find critical points where f'(x) = 0, determining local maxima and minima using the second derivative test.",
                summary = "Differential calculus quantifies rates of change. Master the Power, Product, Quotient, and Chain rules to compute instantaneous slope and optimize functions.",
                keyPoints = listOf(
                    "Definition of derivative via difference quotient limit: f'(x) = lim (h->0) [f(x+h) - f(x)] / h",
                    "Power Rule: d/dx(x^n) = n*x^(n-1)",
                    "Chain Rule allows differentiation of nested functions: (f ∘ g)'(x) = f'(g(x)) * g'(x)",
                    "Critical points occur when f'(x) = 0 or f'(x) is undefined",
                    "Second derivative test: f''(c) > 0 implies local minimum (concave up); f''(c) < 0 implies local maximum"
                ),
                formulas = listOf(
                    "d/dx[x^n] = n x^(n-1)",
                    "d/dx[u · v] = u'v + uv'",
                    "d/dx[u / v] = (u'v - uv') / v²",
                    "d/dx[f(g(x))] = f'(g(x)) · g'(x)",
                    "d/dx[e^x] = e^x,  d/dx[ln(x)] = 1/x"
                ),
                mindMapNodesJson = """[{"id":"1","label":"Calculus: Derivatives","parentId":null,"depth":0},{"id":"2","label":"Core Rules","parentId":"1","depth":1},{"id":"3","label":"Power & Chain Rule","parentId":"2","depth":2},{"id":"4","label":"Product & Quotient","parentId":"2","depth":2},{"id":"5","label":"Applications","parentId":"1","depth":1},{"id":"6","label":"Optimization (Max/Min)","parentId":"5","depth":2},{"id":"7","label":"Related Rates","parentId":"5","depth":2}]""",
                tags = listOf("Calculus", "CBSE", "Exams", "Core"),
                sourceName = "NCERT Class 12 Mathematics",
                curriculumCode = "CBSE"
            )

            val physicsMaterial = StudyMaterial(
                id = "mat_newton_mech",
                subjectId = "physics",
                title = "Newton's Laws of Motion & Momentum",
                originalText = "Newton's First Law (Law of Inertia) states an object remains at rest or in uniform motion unless acted upon by a net external force. The Second Law defines force as F = dp/dt = m*a. The Third Law states that every action has an equal and opposite reaction. Momentum is p = m*v, and in an isolated system, total momentum is conserved before and after collisions.",
                summary = "Classical mechanics foundation: F = ma links net force and acceleration. Momentum conservation is key to solving elastic and inelastic collision problems.",
                keyPoints = listOf(
                    "First Law: Inertia resists change in motion",
                    "Second Law: F_net = m · a (Force is rate of change of linear momentum)",
                    "Third Law: Action-reaction force pairs act on two DIFFERENT interacting bodies",
                    "Linear Momentum: p = m · v (conserved in closed systems)",
                    "Impulse J = F · Δt = Δp (area under Force-time graph)"
                ),
                formulas = listOf(
                    "F_net = m · a",
                    "p = m · v",
                    "J = F · Δt = Δp",
                    "p_initial = p_final (Isolated Systems)",
                    "E_k = 1/2 m v²"
                ),
                mindMapNodesJson = """[{"id":"1","label":"Newtonian Mechanics","parentId":null,"depth":0},{"id":"2","label":"3 Laws of Motion","parentId":"1","depth":1},{"id":"3","label":"Law 1: Inertia","parentId":"2","depth":2},{"id":"4","label":"Law 2: F = ma","parentId":"2","depth":2},{"id":"5","label":"Law 3: Action-Reaction","parentId":"2","depth":2},{"id":"6","label":"Momentum & Impulse","parentId":"1","depth":1},{"id":"7","label":"Collisions (Elastic vs Inelastic)","parentId":"6","depth":2}]""",
                tags = listOf("Physics", "Mechanics", "CBSE", "Formulas"),
                sourceName = "NCERT Class 11 Physics",
                curriculumCode = "CBSE"
            )

            val englishMaterial = StudyMaterial(
                id = "mat_english_lit",
                subjectId = "english",
                title = "Shakespearean Tragedy & Poetic Forms",
                originalText = "In English literature, classical Shakespearean tragedy centers on a noble protagonist afflicted with hamartia (a fatal tragic flaw) that leads to their downfall. Plays such as Macbeth, Hamlet, and King Lear explore hubris, dramatic irony, soliloquies, and moral catharsis. Concurrently, the English sonnet form pioneered by Shakespeare comprises 14 lines in iambic pentameter with an ABAB CDCD EFEF GG rhyme scheme, presenting a premise in three quatrains and resolving with a volta in the final rhyming couplet.",
                summary = "Mastery of Elizabethan drama conventions and poetic forms. Explore hamartia, catharsis, dramatic irony, and the 14-line Shakespearean sonnet structure.",
                keyPoints = listOf(
                    "Shakespearean sonnet: 14 lines in iambic pentameter with ABAB CDCD EFEF GG rhyme scheme",
                    "Hamartia: The tragic error in judgment or character flaw leading to the hero's catastrophe",
                    "Dramatic irony: Audience knows crucial truths that characters remain unaware of",
                    "Soliloquy: Actor speaks innermost thoughts while alone on stage to build dramatic intimacy",
                    "Catharsis: Emotional release of pity and terror experienced by the audience"
                ),
                formulas = listOf(
                    "Sonnet Structure: 3 Quatrains (12 lines) + 1 Rhyming Couplet (2 lines) = 14 Lines",
                    "Meter: Iambic Pentameter (5 metrical feet = 10 syllables: da-DUM x 5)",
                    "Rhetorical Appeals: Ethos (Credibility) + Pathos (Emotion) + Logos (Logic)",
                    "Figurative Language: Simile ('like/as') vs Metaphor (direct identity assertion)"
                ),
                mindMapNodesJson = """[{"id":"1","label":"English Literature","parentId":null,"depth":0},{"id":"2","label":"Tragic Conventions","parentId":"1","depth":1},{"id":"3","label":"Hamartia & Hubris","parentId":"2","depth":2},{"id":"4","label":"Dramatic Irony","parentId":"2","depth":2},{"id":"5","label":"Poetic Architecture","parentId":"1","depth":1},{"id":"6","label":"Shakespearean Sonnets","parentId":"5","depth":2},{"id":"7","label":"Iambic Pentameter","parentId":"5","depth":2}]""",
                tags = listOf("English", "Literature", "CBSE", "Poetry"),
                sourceName = "CBSE Senior English Core",
                curriculumCode = "CBSE"
            )

            val biologyMaterial = StudyMaterial(
                id = "mat_cell_bio",
                subjectId = "biology",
                title = "Cellular Biology & Molecular Genetics",
                originalText = "Eukaryotic cells are defined by membrane-bound organelles that partition biochemical pathways. The mitochondria generate ATP through cellular respiration, coupling the Krebs cycle with oxidative phosphorylation across inner cristae. Molecular genetics operates on the Central Dogma: DNA is transcribed into messenger RNA by RNA polymerase, which is subsequently translated into proteins by ribosomes in the cytoplasm.",
                summary = "Exploration of cellular organelles, mitochondrial bioenergetics, and the genetic Central Dogma (Replication -> Transcription -> Translation).",
                keyPoints = listOf(
                    "Mitochondria: Double-membraned organelle synthesizing ATP via electron transport chain",
                    "Transcription: Synthesis of complementary mRNA from DNA template by RNA Polymerase",
                    "Translation: Ribosomes read mRNA codons to assemble polypeptide chains",
                    "Sodium-Potassium pump: Actively exports 3 Na⁺ and imports 2 K⁺ using ATP",
                    "Mitosis produces 2 identical diploid cells; Meiosis produces 4 unique haploid gametes"
                ),
                formulas = listOf(
                    "Cellular Respiration: C6H12O6 + 6 O2 -> 6 CO2 + 6 H2O + ~36 ATP",
                    "Photosynthesis: 6 CO2 + 6 H2O + Light -> C6H12O6 + 6 O2",
                    "Lindeman's Efficiency: E_(n+1) ≈ 10% of E_n",
                    "Base Pairing: Guanine ≡ Cytosine (3 H-bonds), Adenine = Thymine (2 H-bonds)"
                ),
                mindMapNodesJson = """[{"id":"1","label":"Cellular Biology","parentId":null,"depth":0},{"id":"2","label":"Organelles","parentId":"1","depth":1},{"id":"3","label":"Mitochondria & ATP","parentId":"2","depth":2},{"id":"4","label":"Molecular Genetics","parentId":"1","depth":1},{"id":"5","label":"Central Dogma","parentId":"4","depth":2},{"id":"6","label":"Transcription & Translation","parentId":"5","depth":3}]""",
                tags = listOf("Biology", "Genetics", "CBSE", "High Yield"),
                sourceName = "NCERT Class 12 Biology",
                curriculumCode = "CBSE"
            )

            dao.insertMaterial(mathMaterial)
            dao.insertMaterial(physicsMaterial)
            dao.insertMaterial(englishMaterial)
            dao.insertMaterial(biologyMaterial)

            // Nepal SEE Study Materials (Covering ALL 7 CDC Grade 10 Subjects)
            val seeMaterials = listOf(
                StudyMaterial(
                    id = "mat_see_sets",
                    subjectId = "see_g10_comp_math",
                    title = "Sets & Venn Diagram Cardinality (समूह र भेनचित्र)",
                    originalText = "In the Nepal SEE Examination, Set theory questions carry 6-7 marks in Group B and Group D. Essential relationships: n(U) = n(A ∪ B) + n(A ∪ B)', n(A ∪ B) = n(A) + n(B) - n(A ∩ B), n_o(A) = n(A) - n(A ∩ B). For three intersecting sets: n(A ∪ B ∪ C) = n(A) + n(B) + n(C) - n(A ∩ B) - n(B ∩ C) - n(C ∩ A) + n(A ∩ B ∩ C). Always draw Venn diagrams with clear labels and insert the central intersection first.",
                    summary = "CDC Grade 10 Compulsory Math Unit 1. Covers two and three intersecting set cardinalities, only-regions, complements, and Venn diagram problem solving.",
                    keyPoints = listOf(
                        "n_o(A) = n(A) - n(A ∩ B) represents elements belonging exclusively to set A",
                        "n(A ∪ B)' = n(U) - n(A ∪ B) represents elements outside union within universal set",
                        "Three-set expansion formula: n(A ∪ B ∪ C) = ∑n(A) - ∑n(A ∩ B) + n(A ∩ B ∩ C)",
                        "Venn diagram labeling is mandatory for full marks in SEE Group D (5 marks)"
                    ),
                    formulas = listOf(
                        "n(A ∪ B) = n(A) + n(B) - n(A ∩ B)",
                        "n(U) = n(A ∪ B) + n(A ∪ B)'",
                        "n_o(A) = n(A) - n(A ∩ B)",
                        "n(A ∪ B ∪ C) = n(A) + n(B) + n(C) - n(A ∩ B) - n(B ∩ C) - n(C ∩ A) + n(A ∩ B ∩ C)"
                    ),
                    tags = listOf("SEE Math", "Sets", "CDC 2078", "Venn Diagram"),
                    sourceName = "CDC Nepal Grade 10 Math Textbook",
                    curriculumCode = "NEPAL_SEE"
                ),
                StudyMaterial(
                    id = "mat_see_gravity",
                    subjectId = "see_g10_science_tech",
                    title = "Force, Gravity & Gravitational Acceleration (बल र गुरुत्वाकर्षण)",
                    originalText = "Newton's Law of Universal Gravitation states every mass attracts every other mass with force F = G(m1·m2)/d², where G = 6.67 × 10⁻¹¹ N m²/kg². Acceleration due to gravity on any planetary surface is g = GM/R². Because the Earth is an oblate spheroid, polar radius is less than equatorial radius, making g at poles (9.83 m/s²) higher than g at equator (9.78 m/s²). Free fall occurs when acceleration equals g with zero external drag.",
                    summary = "CDC Grade 10 Science & Technology Unit 1. Derivation of F = G(m1·m2)/d², variation of g across poles and altitude, weightlessness and free fall.",
                    keyPoints = listOf(
                        "G is a scalar constant independent of medium: 6.67 × 10⁻¹¹ N m²/kg²",
                        "g varies inversely with square of radius: g = GM/R²",
                        "g_pole (9.83 m/s²) > g_equator (9.78 m/s²)",
                        "Weight W = m·g varies with location, whereas mass m remains invariant",
                        "Weightlessness occurs during free fall when reaction force R = 0"
                    ),
                    formulas = listOf(
                        "F = G (m₁ · m₂) / d²",
                        "g = GM / R²",
                        "W = m · g",
                        "g' = GM / (R + h)² (at altitude h)"
                    ),
                    tags = listOf("SEE Science", "Physics", "CDC 2078", "Gravity"),
                    sourceName = "CDC Nepal Grade 10 Science Textbook",
                    curriculumCode = "NEPAL_SEE"
                ),
                StudyMaterial(
                    id = "mat_see_english",
                    subjectId = "see_g10_english",
                    title = "SEE English Grammar & Sentence Transformation",
                    originalText = "In the Nepal SEE Grade 10 English paper, grammar contributes 11 marks testing Voice, Reported Speech, Question Tags, Conditionals, Causative Verbs, Subject-Verb Agreement, and Prepositions. Key rules: Question tags take opposite polarity (negative statements take positive tags); Conditionals have three types (Type 1: If + present, will + V1; Type 2: If + past, would + V1; Type 3: If + had + V3, would have + V3). Causative verbs: have + agent + V1, get + agent + to + V1, make + agent + V1.",
                    summary = "Official SEE English grammar specification. Comprehensive transformation patterns for high-yield examination scoring.",
                    keyPoints = listOf(
                        "Seldom, rarely, barely, neither, hardly are negative and take positive tags",
                        "Type 1 Conditional: If you study hard, you will pass",
                        "Type 2 Conditional: If I knew her number, I would call her",
                        "Type 3 Conditional: If they had arrived earlier, they would have caught the flight",
                        "Causative: Subject + have/has/had + person + V1 (base form)"
                    ),
                    formulas = listOf(
                        "Active to Passive: Object + be-verb + V3 + by + Subject",
                        "Causative: get + someone + to + V1 vs have + someone + V1",
                        "Conditionals: If + Past Perfect, Subject + would have + V3"
                    ),
                    tags = listOf("SEE English", "Grammar", "CDC 2078", "Transformation"),
                    sourceName = "CDC Nepal Grade 10 English Specification Grid",
                    curriculumCode = "NEPAL_SEE"
                ),
                StudyMaterial(
                    id = "mat_see_nepali",
                    subjectId = "see_g10_nepali",
                    title = "अनिवार्य नेपाली: पदवर्ग, वाच्य र शब्दनिर्माण (CDC कक्षा १०)",
                    originalText = "SEE अनिवार्य नेपाली परीक्षामा व्याकरण खण्ड १८ अङ्कको हुन्छ। वाक्यमा प्रयोग भएका शब्दहरूलाई नाम, सर्वनाम, विशेषण, क्रियापद र अव्यय (नामयोगी, क्रियायोगी, संयोजक, विस्मयादिबोधक, निपात) मा वर्गीकरण गरिन्छ। कर्तृवाच्यबाट कर्मवाच्यमा बदल्दा कर्तामा 'द्वारा' वा 'बाट' थपिन्छ र धातुमा 'इ' प्रत्यय जोडिन्छ।",
                    summary = "CDC कक्षा १० अनिवार्य नेपाली व्याकरण सारसङ्ग्रह: पदवर्ग पहिचान, उपसर्ग/प्रत्यय, समास र वाच्य परिवर्तनका नियमहरू।",
                    keyPoints = listOf(
                        "नाम र सर्वनामको विशेषता बुझाउने शब्द विशेषण हो",
                        "अव्यय शब्दहरूको रूप लिङ्ग, वचन वा पुरुषअनुसार परिवर्तन हुँदैन",
                        "कर्मवाच्य बनाउँदा कर्तामा 'द्वारा/बाट' जोडी क्रियाको काल यथावत् राखिन्छ",
                        "उपसर्ग मूल शब्दको अगाडि र प्रत्यय पछाडि जोडिन्छ"
                    ),
                    formulas = listOf(
                        "उपसर्ग + मूल शब्द = व्युत्पन्न शब्द (प्र + हार = प्रहार)",
                        "मूल शब्द + प्रत्यय = व्युत्पन्न शब्द (समाज + इक = सामाजिक)",
                        "कर्मवाच्य संरचना = कर्ता + द्वारा/बाट + कर्म + धातु + इ + काल सूचक"
                    ),
                    tags = listOf("SEE Nepali", "व्याकरण", "CDC 2078", "पदवर्ग"),
                    sourceName = "CDC Nepal Grade 10 Nepali Textbook",
                    curriculumCode = "NEPAL_SEE"
                ),
                StudyMaterial(
                    id = "mat_see_social",
                    subjectId = "see_g10_social",
                    title = "Constitution of Nepal 2072 & Fundamental Rights (नेपालको संविधान)",
                    originalText = "The Constitution of Nepal was promulgated on 2072 B.S. Ashoj 3 (20 September 2015). It contains 35 Parts, 308 Articles, and 9 Schedules, establishing Nepal as a federal democratic republic with three tiers of government (Federal, 7 Provinces, 753 Local Levels). Part 3 (Articles 16–46) guarantees 31 Fundamental Rights, while Article 48 defines four Duties of Citizens.",
                    summary = "CDC Grade 10 Social Studies core unit on the Constitution of Nepal 2072, federal structure, 31 fundamental rights, and citizen duties.",
                    keyPoints = listOf(
                        "Promulgated on 2072 B.S. Ashoj 3 by the Constituent Assembly",
                        "Structure: 35 Parts, 308 Articles, 9 Schedules",
                        "Part 3 (Articles 16–46) establishes 31 Fundamental Rights",
                        "Article 48 specifies national loyalty, constitutional compliance, and protection of public property"
                    ),
                    formulas = listOf(
                        "Federal Structure: 1 Federal + 7 Provinces + 753 Local Levels",
                        "Foreign Policy Pillar: Panchasheel (5 Principles of Peaceful Coexistence) & UN Charter"
                    ),
                    tags = listOf("SEE Social", "Constitution 2072", "CDC 2078", "Civics"),
                    sourceName = "CDC Nepal Grade 10 Social Studies Textbook",
                    curriculumCode = "NEPAL_SEE"
                ),
                StudyMaterial(
                    id = "mat_see_opt_math",
                    subjectId = "see_g10_opt_math",
                    title = "Optional Math: Composite Functions & Multiple Angle Trigonometry",
                    originalText = "In CDC Grade 10 Optional Mathematics, composite functions combine two mappings via (f ∘ g)(x) = f(g(x)), while inverse functions f⁻¹(x) reverse domain and codomain so f(f⁻¹(x)) = x. In Trigonometry, multiple angle identities convert double and triple angles: sin(2A) = 2sin(A)cos(A), cos(2A) = cos²(A) - sin²(A) = 2cos²(A) - 1 = 1 - 2sin²(A).",
                    summary = "CDC Grade 10 Optional I Mathematics essentials covering composite & inverse functions and trigonometric multiple-angle transformations.",
                    keyPoints = listOf(
                        "Composite mapping: (f ∘ g)(x) = f(g(x)) is generally not commutative",
                        "Inverse function exists when f is one-to-one and onto (bijective)",
                        "cos(2A) has three equivalent algebraic forms useful for SEE proofs",
                        "tan(2A) = 2tan(A) / (1 - tan²(A))"
                    ),
                    formulas = listOf(
                        "(f ∘ g)(x) = f(g(x))",
                        "sin(2A) = 2 sin(A) cos(A)",
                        "cos(2A) = 1 - 2 sin²(A) = 2 cos²(A) - 1",
                        "tan(2A) = 2 tan(A) / (1 - tan²(A))"
                    ),
                    tags = listOf("SEE Opt Math", "Functions", "Trigonometry", "CDC 2078"),
                    sourceName = "CDC Nepal Grade 10 Optional Mathematics Textbook",
                    curriculumCode = "NEPAL_SEE"
                ),
                StudyMaterial(
                    id = "mat_see_comp_sci",
                    subjectId = "see_g10_comp_sci",
                    title = "Computer Science: DBMS, Networking & QBASIC Modular Programming",
                    originalText = "CDC Grade 10 Optional II Computer Science covers Computer Networks (Star, Bus, Ring topologies, protocols), Cyber Law & Ethics (Electronic Transactions Act 2063 B.S.), MS Access DBMS (Primary Key, Foreign Key, Data Types like AutoNumber), QBASIC modular programming (SUB...END SUB vs FUNCTION...END FUNCTION), and C language fundamentals.",
                    summary = "CDC Grade 10 Computer Science guide covering MS Access DBMS keys, Star/Bus topologies, and QBASIC SUB vs FUNCTION procedures.",
                    keyPoints = listOf(
                        "Primary Key uniquely identifies every record and disallows NULL or duplicate values",
                        "Star topology connects all nodes to a central switch/hub",
                        "FUNCTION procedure returns a single value through its name; SUB performs tasks via CALL",
                        "Electronic Transactions Act 2063 governs cyber law in Nepal"
                    ),
                    formulas = listOf(
                        "SUB Syntax: DECLARE SUB Name(params) ... CALL Name(args)",
                        "FUNCTION Syntax: DECLARE FUNCTION Name(params) ... Name = result",
                        "DBMS Hierarchy: Field -> Record -> Table -> Database"
                    ),
                    tags = listOf("SEE Computer", "QBASIC", "DBMS", "CDC 2078"),
                    sourceName = "CDC Nepal Grade 10 Computer Science Textbook",
                    curriculumCode = "NEPAL_SEE"
                )
            )
            seeMaterials.forEach { dao.insertMaterial(it) }

            // Seed Flashcards (strictly scoped by curriculumCode)
            val seedFlashcards = listOf(
                Flashcard(
                    id = "fc_1",
                    materialId = "mat_diff_calc",
                    subjectId = "math",
                    front = "What is the Chain Rule for differentiation?",
                    back = "d/dx [f(g(x))] = f'(g(x)) · g'(x)\nDifferentiate the outer function evaluated at inner function, multiplied by derivative of inner function.",
                    hint = "Think outer function derivative times inner derivative",
                    curriculumCode = "CBSE"
                ),
                Flashcard(
                    id = "fc_2",
                    materialId = "mat_diff_calc",
                    subjectId = "math",
                    front = "What does a critical point signify, and how do you find it?",
                    back = "Points where f'(x) = 0 or f'(x) does not exist. They represent candidate points for local extrema (maxima or minima).",
                    hint = "Set the first derivative to zero",
                    curriculumCode = "CBSE"
                ),
                Flashcard(
                    id = "fc_3",
                    materialId = "mat_newton_mech",
                    subjectId = "physics",
                    front = "State Newton's Third Law and name a common misconception.",
                    back = "For every action, there is an equal and opposite reaction.\nMisconception: That they cancel each other out! In reality, action and reaction forces act on TWO DIFFERENT bodies.",
                    hint = "Forces act on two different bodies",
                    curriculumCode = "CBSE"
                ),
                Flashcard(
                    id = "fc_4",
                    materialId = "mat_newton_mech",
                    subjectId = "physics",
                    front = "What is Impulse and how relates to momentum?",
                    back = "Impulse J = F · Δt = Δp (change in linear momentum). It is represented by the area under a force-time graph.",
                    hint = "Force multiplied by time interval",
                    curriculumCode = "CBSE"
                ),
                Flashcard(
                    id = "fc_5",
                    materialId = "mat_english_lit",
                    subjectId = "english",
                    front = "What is Dramatic Irony and how does it function in drama?",
                    back = "A theatrical device where the audience knows vital facts that characters do not know, creating dramatic tension, suspense, and poignant tragedy.",
                    hint = "Audience is in on the secret while characters are unaware",
                    curriculumCode = "CBSE"
                ),
                Flashcard(
                    id = "fc_6",
                    materialId = "mat_english_lit",
                    subjectId = "english",
                    front = "Describe the structure and rhyme scheme of a Shakespearean sonnet.",
                    back = "14 lines written in iambic pentameter with rhyme scheme ABAB CDCD EFEF GG, ending with a climactic rhyming couplet.",
                    hint = "14 lines, three quatrains and a rhyming couplet",
                    curriculumCode = "CBSE"
                ),
                // Nepal SEE Flashcards across all 7 subjects
                Flashcard(
                    id = "see_fc_1",
                    materialId = "mat_see_sets",
                    subjectId = "see_g10_comp_math",
                    front = "What is the formula for the cardinality of only set A [n_o(A)] in SEE Math?",
                    back = "n_o(A) = n(A) - n(A ∩ B)\nSubtract the intersection from total cardinality of A.",
                    hint = "Remove the elements shared with set B",
                    curriculumCode = "NEPAL_SEE"
                ),
                Flashcard(
                    id = "see_fc_2",
                    materialId = "mat_see_gravity",
                    subjectId = "see_g10_science_tech",
                    front = "State the difference between gravity and gravitation with formulas.",
                    back = "Gravitation: Mutual attraction force between any two masses (F = Gm1m2/d²).\nGravity: Attraction force exerted by a heavenly body (Earth) on objects on/near its surface (F = GMm/R² = mg).",
                    hint = "Gravitation is universal between any two masses; Gravity involves a planet",
                    curriculumCode = "NEPAL_SEE"
                ),
                Flashcard(
                    id = "see_fc_3",
                    materialId = "mat_see_english",
                    subjectId = "see_g10_english",
                    front = "What is the rule for question tags when sentences contain 'seldom', 'hardly', or 'rarely'?",
                    back = "Since words like 'seldom', 'hardly', 'rarely', and 'barely' carry a negative meaning, the sentence is treated as negative and takes a POSITIVE question tag (e.g. 'She seldom cries, does she?').",
                    hint = "Negative words require positive tags",
                    curriculumCode = "NEPAL_SEE"
                ),
                Flashcard(
                    id = "see_fc_4",
                    materialId = "mat_see_nepali",
                    subjectId = "see_g10_nepali",
                    front = "कर्तृवाच्यबाट कर्मवाच्यमा वाक्य परिवर्तन गर्ने मुख्य नियम के हो?",
                    back = "कर्तामा 'द्वारा' वा 'बाट' जोड्ने, कर्मलाई मुख्य बनाउने, धातुमा 'इ' प्रत्यय जोड्ने र वाक्यको काल समान राख्ने।",
                    hint = "'द्वारा' र 'इ' प्रत्ययको प्रयोग सम्झनुहोस्",
                    curriculumCode = "NEPAL_SEE"
                ),
                Flashcard(
                    id = "see_fc_5",
                    materialId = "mat_see_social",
                    subjectId = "see_g10_social",
                    front = "नेपालको वर्तमान संविधान २०७२ कहिले जारी भयो र यसमा कति मौलिक हक छन्?",
                    back = "२०७२ साल असोज ३ गते संविधान सभाबाट जारी भयो। भाग ३ (धारा १६–४६) मा कुल ३१ वटा मौलिक हकहरू सुनिश्चित गरिएका छन्।",
                    hint = "असोज ३ र धारा १६ देखि ४६ सम्झनुहोस्",
                    curriculumCode = "NEPAL_SEE"
                ),
                Flashcard(
                    id = "see_fc_6",
                    materialId = "mat_see_opt_math",
                    subjectId = "see_g10_opt_math",
                    front = "Express cos(2A) in all three standard multiple-angle identities.",
                    back = "1) cos²(A) - sin²(A)\n2) 2cos²(A) - 1\n3) 1 - 2sin²(A)",
                    hint = "Start from cos²A - sin²A and apply cos²A + sin²A = 1",
                    curriculumCode = "NEPAL_SEE"
                ),
                Flashcard(
                    id = "see_fc_7",
                    materialId = "mat_see_comp_sci",
                    subjectId = "see_g10_comp_sci",
                    front = "What is the difference between SUB and FUNCTION procedures in QBASIC?",
                    back = "A FUNCTION procedure returns a single value through its function name to the caller. A SUB procedure executes statements via CALL and does not return a value under its name.",
                    hint = "FUNCTION returns a value; SUB uses CALL",
                    curriculumCode = "NEPAL_SEE"
                )
            )
            dao.insertFlashcards(seedFlashcards)

            // Seed Quiz Questions spanning both CBSE and Nepal SEE question banks
            dao.insertQuestions(COMPREHENSIVE_SEED_QUESTIONS)
            dao.insertQuestions(NEPAL_SEE_SEED_QUESTIONS)

            // Seed SEE & General Assignments
            val seedAssignments = listOf(
                Assignment(
                    id = "asgn_see_1",
                    title = "SEE Sets & Venn Diagrams Practice (Group C & D)",
                    subjectId = "see_g10_comp_math",
                    dueTimestamp = System.currentTimeMillis() + (2L * 24 * 60 * 60 * 1000),
                    priority = Priority.URGENT,
                    isCompleted = false,
                    notes = "Complete 3-set survey problems and verify cardinality steps."
                ),
                Assignment(
                    id = "asgn_see_2",
                    title = "Science Unit 1 Numericals: Gravitation & Free Fall",
                    subjectId = "see_g10_science_tech",
                    dueTimestamp = System.currentTimeMillis() + (4L * 24 * 60 * 60 * 1000),
                    priority = Priority.MEDIUM,
                    isCompleted = false,
                    notes = "Convert distances to meters before computing F = G*m1*m2/d^2."
                ),
                Assignment(
                    id = "asgn_see_3",
                    title = "QBASIC Modular Programming (SUB vs FUNCTION)",
                    subjectId = "see_g10_comp_sci",
                    dueTimestamp = System.currentTimeMillis() + (5L * 24 * 60 * 60 * 1000),
                    priority = Priority.LOW,
                    isCompleted = false,
                    notes = "Practice writing area and palindrome checks using FUNCTION."
                )
            )
            for (a in seedAssignments) {
                dao.insertAssignment(a)
            }
        }
    }
}
