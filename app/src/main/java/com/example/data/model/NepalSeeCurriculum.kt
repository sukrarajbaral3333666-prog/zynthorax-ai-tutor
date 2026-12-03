package com.example.data.model

data class SeeWorkedExample(
    val title: String,
    val problemStatement: String,
    val solutionSteps: List<String>,
    val finalAnswer: String,
    val examTip: String = ""
)

data class SeePracticeExercise(
    val id: String,
    val questionType: String, // MCQ, Very Short Answer (VSA), Short Answer (SA), Long Answer (LA), Numerical
    val marks: Int,
    val question: String,
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = -1,
    val answerExplanation: String,
    val isVerifiedOfficialCdc: Boolean = true, // Official CDC Model Question vs AI Practice
    val examGroup: String = "Group A", // "Group A" (1m), "Group B" (2m), "Group C" (4m), "Group D" (5m)
    val isTextbookExercise: Boolean = true,
    val stepRubric: List<String> = emptyList()
)

data class SeeChapter(
    val id: String,
    val chapterNumber: Int,
    val title: String,
    val nepaliTitle: String,
    val learningObjectives: List<String>,
    val keyConcepts: List<String>,
    val conciseNotes: String,
    val workedExamples: List<SeeWorkedExample>,
    val importantDefinitionsAndFormulas: List<String>,
    val revisionSummary: String,
    val specificationGridMarks: String,
    val practiceExercises: List<SeePracticeExercise>,
    val isVerifiedCdc: Boolean = true
)

data class SeeUnit(
    val id: String,
    val unitNumber: Int,
    val title: String,
    val nepaliTitle: String,
    val weightageMarks: Int,
    val chapters: List<SeeChapter>
)

data class SeeCourse(
    val id: String,
    val name: String,
    val nepaliName: String,
    val subjectCode: String,
    val grade: Int, // 10 or 9
    val isCompulsory: Boolean, // True for 5 compulsory subjects, false for optionals
    val category: String, // "Compulsory (अनिवार्य)", "Optional I (ऐच्छिक प्रथम)", "Optional II (ऐच्छिक द्वितीय)"
    val creditHours: Int = 5,
    val workingHours: Int = 160,
    val theoryMarks: Int = 75,
    val practicalInternalMarks: Int = 25,
    val iconEmoji: String,
    val colorHex: Long,
    val officialSource: String = "Government of Nepal, Ministry of Education, Science and Technology, Curriculum Development Centre (CDC), Sanothimi, Bhaktapur (2078 Curriculum Framework / SEE Specification Grid)",
    val sourceUrl: String,
    val description: String,
    val units: List<SeeUnit>
)

val OFFICIAL_NEPAL_SEE_COURSES: List<SeeCourse> = listOf(
    // ==========================================
    // 1. COMPULSORY MATHEMATICS (GRADE 10)
    // ==========================================
    SeeCourse(
        id = "see_g10_comp_math",
        name = "Compulsory Mathematics",
        nepaliName = "अनिवार्य गणित",
        subjectCode = "Mat. 101",
        grade = 10,
        isCompulsory = true,
        category = "Compulsory (अनिवार्य)",
        creditHours = 5,
        workingHours = 160,
        theoryMarks = 75,
        practicalInternalMarks = 25,
        iconEmoji = "📐",
        colorHex = 0xFF4F46E5,
        sourceUrl = "https://moecdc.gov.np/content/201/secondary-education-curssions--2078--class-9-10--mandatory/",
        description = "Nepal CDC Grade 10 Compulsory Mathematics syllabus (2078). Covering Sets, Arithmetic, Mensuration, Algebra, Geometry, Trigonometry, Statistics & Probability.",
        units = listOf(
            SeeUnit(
                id = "math_unit_1",
                unitNumber = 1,
                title = "Sets (समूह)",
                nepaliTitle = "एकाइ १: समूह",
                weightageMarks = 6,
                chapters = listOf(
                    SeeChapter(
                        id = "math_ch_1",
                        chapterNumber = 1,
                        title = "Cardinality of Sets & Venn Diagrams",
                        nepaliTitle = "समूहको गणनात्मकता र भेनचित्र",
                        learningObjectives = listOf(
                            "Solve word problems involving two and three intersecting sets using Venn diagrams.",
                            "Apply set cardinality formulas: n(A ∪ B) = n(A) + n(B) - n(A ∩ B).",
                            "Express subsets and complement regions in mathematical notation."
                        ),
                        keyConcepts = listOf(
                            "Universal set (U), Subsets (A ⊂ U), Intersection (A ∩ B), Union (A ∪ B), and Difference (A - B).",
                            "Complement of union: n(A ∪ B)' = n(U) - n(A ∪ B).",
                            "Cardinality for 3 sets: n(A ∪ B ∪ C) = n(A) + n(B) + n(C) - n(A ∩ B) - n(B ∩ C) - n(C ∩ A) + n(A ∩ B ∩ C)."
                        ),
                        conciseNotes = """
                            ### 1. Fundamental Set Cardinality
                            In the SEE Examination, Set questions are typically tested in Group B (2 marks) and Group D (5 marks).
                            
                            **Key Relationships:**
                            - n(U) = n(A ∪ B) + n(A ∪ B)'
                            - n(A ∪ B) = n(A) + n(B) - n(A ∩ B)
                            - n_o(A) = n(A) - n(A ∩ B) (Only A)
                            - n_o(B) = n(B) - n(A ∩ B) (Only B)
                            - n(A ∪ B) = n_o(A) + n_o(B) + n(A ∩ B)
                            
                            **Three Intersecting Sets Formula:**
                            n(A ∪ B ∪ C) = n(A) + n(B) + n(C) - n(A ∩ B) - n(B ∩ C) - n(C ∩ A) + n(A ∩ B ∩ C)
                        """.trimIndent(),
                        workedExamples = listOf(
                            SeeWorkedExample(
                                title = "SEE Model Question: Survey of 100 students",
                                problemStatement = "In a survey of 100 students of Grade 10, 65 like tea, 45 like coffee, and 15 like neither. Find: (i) How many like both tea and coffee? (ii) Represent the information in a Venn diagram.",
                                solutionSteps = listOf(
                                    "Step 1: Identify given cardinalities: n(U) = 100, n(T) = 65, n(C) = 45, n(T ∪ C)' = 15.",
                                    "Step 2: Find n(T ∪ C) = n(U) - n(T ∪ C)' = 100 - 15 = 85.",
                                    "Step 3: Use the union formula: n(T ∪ C) = n(T) + n(C) - n(T ∩ C).",
                                    "Step 4: Substitute values: 85 = 65 + 45 - n(T ∩ C) => 85 = 110 - n(T ∩ C).",
                                    "Step 5: Solve for intersection: n(T ∩ C) = 110 - 85 = 25."
                                ),
                                finalAnswer = "25 students like both tea and coffee.",
                                examTip = "Always draw the Venn diagram with clear labels (T, C, U) and fill the intersection region first!"
                            )
                        ),
                        importantDefinitionsAndFormulas = listOf(
                            "n(A ∪ B) = n(A) + n(B) - n(A ∩ B)",
                            "n(U) = n(A ∪ B) + n(A ∪ B)'",
                            "n_o(A) = n(A) - n(A ∩ B)"
                        ),
                        revisionSummary = "Start by filling the intersection region n(A ∩ B) in the Venn diagram. Work outward to find only A, only B, and the complement.",
                        specificationGridMarks = "CDC Grid: 1 SA (2 marks) + 1 LA (4/5 marks) = 6-7 marks in SEE",
                        practiceExercises = listOf(
                            SeePracticeExercise(
                                id = "q_math_set_1",
                                questionType = "MCQ",
                                marks = 1,
                                question = "If n(A) = 30, n(B) = 25, and n(A ∩ B) = 10, what is the cardinality of only A [n_o(A)]?",
                                options = listOf("15", "20", "25", "30"),
                                correctOptionIndex = 1,
                                answerExplanation = "n_o(A) = n(A) - n(A ∩ B) = 30 - 10 = 20.",
                                isVerifiedOfficialCdc = true
                            ),
                            SeePracticeExercise(
                                id = "q_math_set_2",
                                questionType = "Short Answer (SA)",
                                marks = 2,
                                question = "If n(U) = 80, n(A ∪ B) = 65, find the value of n(A ∪ B)'.",
                                answerExplanation = "n(A ∪ B)' = n(U) - n(A ∪ B) = 80 - 65 = 15.",
                                isVerifiedOfficialCdc = true
                            )
                        )
                    )
                )
            ),
            SeeUnit(
                id = "math_unit_2",
                unitNumber = 2,
                title = "Arithmetic (व्यावसायिक गणित)",
                nepaliTitle = "एकाइ २: व्यावसायिक गणित",
                weightageMarks = 10,
                chapters = listOf(
                    SeeChapter(
                        id = "math_ch_2",
                        chapterNumber = 2,
                        title = "Compound Interest & Depreciation (चक्रीय ब्याज र ह्रास)",
                        nepaliTitle = "चक्रीय ब्याज र मूल्य ह्रास",
                        learningObjectives = listOf(
                            "Calculate Compound Amount (CA) and Compound Interest (CI) annually and semi-annually.",
                            "Determine population growth and compound depreciation of assets over time."
                        ),
                        keyConcepts = listOf(
                            "Annual Compound Amount: CA = P(1 + R/100)^T",
                            "Semi-Annual Compound Amount: CA = P(1 + R/200)^(2T)",
                            "Compound Interest: CI = CA - P = P[(1 + R/100)^T - 1]",
                            "Compound Depreciation: V_T = V_0(1 - R/100)^T",
                            "Population Growth: P_T = P_0(1 + R/100)^T"
                        ),
                        conciseNotes = """
                            ### Compound Interest Formulas (वार्षिक तथा अर्धवार्षिक चक्रीय ब्याज)
                            - **Annual CI:** CI = P[(1 + R/100)^T - 1]
                            - **Semi-Annual CI:** CI = P[(1 + R/200)^(2T) - 1]
                            - **Depreciation:** When a machine or vehicle loses value at rate R% p.a., value after T years is V_T = V_o(1 - R/100)^T.
                        """.trimIndent(),
                        workedExamples = listOf(
                            SeeWorkedExample(
                                title = "Annual vs Semi-annual Interest Difference",
                                problemStatement = "The difference between semi-annual compound interest and annual compound interest on Rs. 20,000 for 1 year at 10% per annum is found. Calculate the difference.",
                                solutionSteps = listOf(
                                    "Step 1: P = Rs. 20,000, T = 1 year, R = 10%.",
                                    "Step 2: Annual CI = P * R * T / 100 = 20000 * 10 * 1 / 100 = Rs. 2,000.",
                                    "Step 3: Semi-annual CI = P[(1 + R/200)^2 - 1] = 20000[(1 + 10/200)^2 - 1] = 20000[(1.05)^2 - 1] = 20000[1.1025 - 1] = Rs. 2,050.",
                                    "Step 4: Difference = 2,050 - 2,000 = Rs. 50."
                                ),
                                finalAnswer = "Difference is Rs. 50.",
                                examTip = "For 1 year, Semi-annual CI always exceeds Annual CI because interest compounds twice."
                            )
                        ),
                        importantDefinitionsAndFormulas = listOf(
                            "CA = P(1 + R/100)^T",
                            "CI = CA - P",
                            "V_T = V_0(1 - R/100)^T"
                        ),
                        revisionSummary = "In depreciation, use minus sign (1 - R/100). In population growth and compound amount, use plus sign (1 + R/100).",
                        specificationGridMarks = "CDC Grid: 1 LA (4 marks) + 1 SA (2 marks) = 6 marks",
                        practiceExercises = listOf(
                            SeePracticeExercise(
                                id = "q_math_ci_1",
                                questionType = "Numerical (4 marks)",
                                marks = 4,
                                question = "A motorcycle was purchased for Rs. 2,50,000. If its value depreciates at the rate of 10% per annum, find its value after 2 years.",
                                answerExplanation = "V_2 = 250000 * (1 - 10/100)^2 = 250000 * (0.9)^2 = 250000 * 0.81 = Rs. 2,02,500.",
                                isVerifiedOfficialCdc = true
                            )
                        )
                    )
                )
            ),
            SeeUnit(
                id = "math_unit_3",
                unitNumber = 3,
                title = "Mensuration (क्षेत्रमिति)",
                nepaliTitle = "एकाइ ३: क्षेत्रमिति",
                weightageMarks = 13,
                chapters = listOf(
                    SeeChapter(
                        id = "math_ch_3",
                        chapterNumber = 3,
                        title = "Pyramid, Cone, Cylinder & Sphere",
                        nepaliTitle = "पिरामिड, सोली, बेलना र गोला",
                        learningObjectives = listOf(
                            "Calculate TSA, CSA, and Volume of prisms, square-based pyramids, cones, cylinders, and spheres.",
                            "Solve combined solids problems (e.g. cone surmounted on cylinder or hemisphere)."
                        ),
                        keyConcepts = listOf(
                            "Square-based pyramid: Lateral Surface Area = 2al, Total Surface Area = a² + 2al, Volume = (1/3)a²h, where l² = h² + (a/2)².",
                            "Cone: Curved Surface Area = πrl, Total Surface Area = πr(l + r), Volume = (1/3)πr²h, where l² = r² + h².",
                            "Cylinder: CSA = 2πrh, TSA = 2πr(r + h), Volume = πr²h.",
                            "Sphere: Surface Area = 4πr², Volume = (4/3)πr³; Hemisphere: CSA = 2πr², TSA = 3πr², Volume = (2/3)πr³."
                        ),
                        conciseNotes = """
                            ### Surface Area and Volume Formulas
                            - **Square-based Pyramid:**
                              - Base Area = a²
                              - Slant height: l = √(h² + (a/2)²)
                              - Lateral Area (4 triangular faces) = 2al
                              - TSA = a² + 2al
                              - Volume = (1/3) a² h
                            - **Cone:**
                              - Slant height: l = √(r² + h²)
                              - CSA = π r l
                              - TSA = π r (r + l)
                              - Volume = (1/3) π r² h
                        """.trimIndent(),
                        workedExamples = listOf(
                            SeeWorkedExample(
                                title = "Volume of Square-based Pyramid",
                                problemStatement = "The side of the base of a square-based pyramid is 12 cm and its vertical height is 8 cm. Find its slant height and volume.",
                                solutionSteps = listOf(
                                    "Step 1: Base side a = 12 cm, so half side a/2 = 6 cm. Height h = 8 cm.",
                                    "Step 2: Slant height l = √(h² + (a/2)²) = √(8² + 6²) = √(64 + 36) = √100 = 10 cm.",
                                    "Step 3: Volume = (1/3) * a² * h = (1/3) * (12)² * 8 = (1/3) * 144 * 8 = 48 * 8 = 384 cm³."
                                ),
                                finalAnswer = "Slant height = 10 cm, Volume = 384 cm³.",
                                examTip = "Do not confuse vertical height (h) with slant height (l) when finding the volume!"
                            )
                        ),
                        importantDefinitionsAndFormulas = listOf(
                            "l = √(h² + (a/2)²)",
                            "Volume_pyramid = (1/3)a²h",
                            "TSA_pyramid = a² + 2al"
                        ),
                        revisionSummary = "In combined solid objects (e.g. tent = cylinder + cone), the base of the cone and top of the cylinder are joined, so their areas are excluded from total outer surface area.",
                        specificationGridMarks = "CDC Grid: 1 LA (4 marks) + 1 SA (2 marks) + 1 VSA (1 mark) = 7 marks",
                        practiceExercises = listOf(
                            SeePracticeExercise(
                                id = "q_math_men_1",
                                questionType = "Short Answer (SA)",
                                marks = 2,
                                question = "Find the total surface area of a hemisphere of radius 7 cm (take π = 22/7).",
                                answerExplanation = "TSA of hemisphere = 3πr² = 3 * (22/7) * (7)² = 3 * 22 * 7 = 462 cm².",
                                isVerifiedOfficialCdc = true
                            )
                        )
                    )
                )
            )
        )
    ),

    // ==========================================
    // 2. SCIENCE AND TECHNOLOGY (GRADE 10)
    // ==========================================
    SeeCourse(
        id = "see_g10_science_tech",
        name = "Science and Technology",
        nepaliName = "विज्ञान तथा प्रविधि",
        subjectCode = "Sci. 101",
        grade = 10,
        isCompulsory = true,
        category = "Compulsory (अनिवार्य)",
        creditHours = 5,
        workingHours = 160,
        theoryMarks = 75,
        practicalInternalMarks = 25,
        iconEmoji = "🔬",
        colorHex = 0xFF0284C7,
        sourceUrl = "https://moecdc.gov.np/content/592/science-and-technology-class---x/",
        description = "Official Nepal CDC Science and Technology Grade 10 curriculum. Covering Physics, Chemistry, Biology, Earth & Space Science, and ICT.",
        units = listOf(
            SeeUnit(
                id = "sci_unit_1",
                unitNumber = 1,
                title = "Force and Gravity (बल र गुरुत्वाकर्षण)",
                nepaliTitle = "एकाइ १: बल र गुरुत्वाकर्षण",
                weightageMarks = 6,
                chapters = listOf(
                    SeeChapter(
                        id = "sci_ch_1",
                        chapterNumber = 1,
                        title = "Newton's Gravitation & Free Fall",
                        nepaliTitle = "न्युटनको गुरुत्वाकर्षण नियम र स्वतन्त्र खसाइ",
                        learningObjectives = listOf(
                            "State Newton's Universal Law of Gravitation and derive F = G(m1·m2)/d².",
                            "Distinguish between gravity and gravitation, mass and weight, g and G.",
                            "Explain the conditions for free fall and weightlessness."
                        ),
                        keyConcepts = listOf(
                            "Universal Gravitational Constant: G = 6.67 × 10⁻¹¹ N m²/kg².",
                            "Acceleration due to gravity on planet surface: g = GM/R².",
                            "Weight: W = mg (measured in Newtons with spring balance).",
                            "Free fall occurs when an object falls solely under the action of gravity without external resistance."
                        ),
                        conciseNotes = """
                            ### 1. Newton's Universal Law of Gravitation
                            Every object in the universe attracts every other object with a force that is:
                            1. Directly proportional to the product of their masses (F ∝ m₁ · m₂)
                            2. Inversely proportional to the square of the distance between their centres (F ∝ 1/d²)
                            
                            **Combined Formula:**
                            F = G (m₁ · m₂) / d²
                            where G = 6.67 × 10⁻¹¹ N m²/kg².
                            
                            ### 2. Variation of Acceleration Due to Gravity (g)
                            g = GM / R²
                            Since the Earth is flattened at the poles and bulged at the equator:
                            - Radius at poles (R_p) < Radius at equator (R_e).
                            - Therefore, g_pole ≈ 9.83 m/s² is greater than g_equator ≈ 9.78 m/s².
                        """.trimIndent(),
                        workedExamples = listOf(
                            SeeWorkedExample(
                                title = "Calculation of Gravitational Force",
                                problemStatement = "The mass of the Earth is 6 × 10²⁴ kg and mass of the Moon is 7.2 × 10²² kg. The distance between their centres is 3.84 × 10⁵ km. Find the gravitational force between them.",
                                solutionSteps = listOf(
                                    "Step 1: Convert distance to metres: d = 3.84 × 10⁵ km = 3.84 × 10⁸ m.",
                                    "Step 2: Use formula F = G * (m1 * m2) / d².",
                                    "Step 3: F = (6.67 × 10⁻¹¹ * 6 × 10²⁴ * 7.2 × 10²²) / (3.84 × 10⁸)².",
                                    "Step 4: F = (288.14 × 10³⁵) / (1.474 × 10¹⁷) ≈ 1.95 × 10²⁰ N."
                                ),
                                finalAnswer = "Gravitational force is 1.95 × 10²⁰ N.",
                                examTip = "Always convert distance from kilometres to metres before squaring in the denominator!"
                            )
                        ),
                        importantDefinitionsAndFormulas = listOf(
                            "F = G(m1·m2)/d²",
                            "g = GM/R²",
                            "G = 6.67 × 10⁻¹¹ N m²/kg²"
                        ),
                        revisionSummary = "Gravity is the attractive force exerted by a heavenly body on objects near its surface. Gravitation is the general attractive force between any two masses.",
                        specificationGridMarks = "CDC Grid: 1 Numerical (3 marks) + 1 SA (2 marks) + 1 VSA (1 mark) = 6 marks",
                        practiceExercises = listOf(
                            SeePracticeExercise(
                                id = "q_sci_1",
                                questionType = "MCQ",
                                marks = 1,
                                question = "What happens to the gravitational force between two bodies if the distance between them is doubled?",
                                options = listOf("Doubled", "Halved", "Becomes one-fourth", "Becomes four times"),
                                correctOptionIndex = 2,
                                answerExplanation = "Because force is inversely proportional to distance squared (F ∝ 1/d²), doubling distance decreases force to (1/2)² = 1/4th.",
                                isVerifiedOfficialCdc = true
                            ),
                            SeePracticeExercise(
                                id = "q_sci_2",
                                questionType = "Short Answer (SA)",
                                marks = 2,
                                question = "Why does an object weigh more at the poles of the Earth than at the equator?",
                                answerExplanation = "Because g = GM/R² and the Earth's radius at the poles (R_p) is smaller than at the equator (R_e). Since g is inversely proportional to R², g is greater at the poles, making weight (W = mg) higher.",
                                isVerifiedOfficialCdc = true
                            )
                        )
                    )
                )
            ),
            SeeUnit(
                id = "sci_unit_2",
                unitNumber = 2,
                title = "Chemical Reactions & Gases (रासायनिक प्रतिक्रिया र ग्यासहरू)",
                nepaliTitle = "एकाइ २: रासायनिक प्रतिक्रिया र ग्यासहरू",
                weightageMarks = 8,
                chapters = listOf(
                    SeeChapter(
                        id = "sci_ch_2",
                        chapterNumber = 2,
                        title = "Laboratory Preparation of Carbon Dioxide & Ammonia",
                        nepaliTitle = "कार्बन डाइअक्साइड र एमोनिया ग्यासको प्रयोगशाला विधि",
                        learningObjectives = listOf(
                            "Explain the apparatus setup and chemical reactions for preparing CO₂ and NH₃ in the laboratory.",
                            "Identify tests, collection methods, and precautions for both gases."
                        ),
                        keyConcepts = listOf(
                            "CO₂ preparation: Limestone (CaCO₃) + dilute HCl → CaCl₂ + H₂O + CO₂↑.",
                            "CO₂ is collected by upward displacement of air because it is heavier than air.",
                            "NH₃ preparation: Ammonium chloride (NH₄Cl) + Slaked lime [Ca(OH)₂] → CaCl₂ + 2H₂O + 2NH₃↑.",
                            "NH₃ is collected by downward displacement of air in an inverted gas jar passed through a lime tower (CaO) for drying."
                        ),
                        conciseNotes = """
                            ### 1. Carbon Dioxide (CO₂) Gas
                            - **Chemical Equation:** CaCO₃ + 2HCl → CaCl₂ + H₂O + CO₂ ↑
                            - **Collection:** Upward displacement of air (since density of CO₂ > density of air).
                            - **Test:** Turns moist blue litmus red; turns clear lime water milky due to insoluble CaCO₃.
                            
                            ### 2. Ammonia (NH₃) Gas
                            - **Chemical Equation:** 2NH₄Cl + Ca(OH)₂ —(Δ)→ CaCl₂ + 2H₂O + 2NH₃ ↑
                            - **Drying Agent:** Calcium Oxide (CaO / Quicklime). Note: Concentrated H₂SO₄ cannot be used because it reacts with basic ammonia!
                            - **Collection:** Downward displacement of air (lighter than air).
                        """.trimIndent(),
                        workedExamples = listOf(
                            SeeWorkedExample(
                                title = "Reasoning Question: Why is H₂SO₄ not used to dry NH₃?",
                                problemStatement = "Why cannot concentrated sulphuric acid or phosphorus pentoxide be used as a drying agent for ammonia gas?",
                                solutionSteps = listOf(
                                    "Step 1: Ammonia is a basic (alkaline) gas.",
                                    "Step 2: Concentrated H₂SO₄ is a strong acid.",
                                    "Step 3: They react chemically to form ammonium sulphate: 2NH₃ + H₂SO₄ → (NH₄)₂SO₄ instead of drying the gas.",
                                    "Step 4: Therefore, basic quicklime (CaO) is used as the appropriate drying agent."
                                ),
                                finalAnswer = "Because ammonia reacts chemically with sulphuric acid to form salt.",
                                examTip = "This is a frequently asked 2-mark reasoning question in the SEE examination."
                            )
                        ),
                        importantDefinitionsAndFormulas = listOf(
                            "CaCO₃ + 2HCl → CaCl₂ + H₂O + CO₂↑",
                            "2NH₄Cl + Ca(OH)₂ → CaCl₂ + 2H₂O + 2NH₃↑",
                            "Drying agent for NH₃ = CaO (Quicklime)"
                        ),
                        revisionSummary = "CO₂ is acidic and heavier than air; NH₃ is basic and lighter than air. Remember their opposite collection methods in lab diagrams.",
                        specificationGridMarks = "CDC Grid: 1 Diagram/Theory question (3/4 marks) + 1 SA (2 marks) = 5-6 marks",
                        practiceExercises = listOf(
                            SeePracticeExercise(
                                id = "q_sci_gas_1",
                                questionType = "Short Answer (SA)",
                                marks = 2,
                                question = "What happens when CO₂ gas is passed through lime water for a short time and then for an excess time?",
                                answerExplanation = "For short time: lime water turns milky due to insoluble calcium carbonate (CaCO₃). For excess time: milkiness disappears because soluble calcium bicarbonate [Ca(HCO₃)₂] is formed.",
                                isVerifiedOfficialCdc = true
                            )
                        )
                    )
                )
            )
        )
    ),

    // ==========================================
    // 3. COMPULSORY NEPALI (GRADE 10)
    // ==========================================
    SeeCourse(
        id = "see_g10_nepali",
        name = "Compulsory Nepali",
        nepaliName = "अनिवार्य नेपाली",
        subjectCode = "Nep. 101",
        grade = 10,
        isCompulsory = true,
        category = "Compulsory (अनिवार्य)",
        creditHours = 5,
        workingHours = 160,
        theoryMarks = 75,
        practicalInternalMarks = 25,
        iconEmoji = "🇳🇵",
        colorHex = 0xFFDC2626,
        sourceUrl = "https://moecdc.gov.np/content/282/specification-grid--9---10--compulsory-nepali/",
        description = "Nepal CDC Grade 10 Compulsory Nepali curriculum & Specification Grid (विशिष्टीकरण तालिका २०७८). Covering Byakaran, Bodh, Sahitya, and Rachana.",
        units = listOf(
            SeeUnit(
                id = "nep_unit_1",
                unitNumber = 1,
                title = "Nepali Grammar (व्याकरण तथा वर्णविन्यास)",
                nepaliTitle = "एकाइ १: नेपाली व्याकरण तथा वर्णविन्यास",
                weightageMarks = 18,
                chapters = listOf(
                    SeeChapter(
                        id = "nep_ch_1",
                        chapterNumber = 1,
                        title = "Parts of Speech & Word Formation (पदवर्ग र शब्दनिर्माण)",
                        nepaliTitle = "पदवर्ग (नाम, सर्वनाम, विशेषण, क्रियापद, अव्यय)",
                        learningObjectives = listOf(
                            "Identify the nine parts of speech (नाम, सर्वनाम, विशेषण, क्रियापद, नामयोगी, क्रियायोगी, संयोजक, विस्मयादिबोधक, निपात) in context.",
                            "Form words using prefixes (उपसर्ग), suffixes (प्रत्यय), and compounding (समास र विग्रह)."
                        ),
                        keyConcepts = listOf(
                            "पदवर्ग: वाक्यमा प्रयोग भएका शब्दहरूको कार्यका आधारमा गरिने वर्गीकरण।",
                            "उपसर्ग: मूल शब्दको अगाडि जोडिने रूपिम (उदा: प्र + हार = प्रहार, अनु + रूप = अनुरूप)।",
                            "प्रत्यय: मूल शब्दको पछाडि जोडिने रूपिम (उदा: पढ् + आइ = पढाइ, समाज + इक = सामाजिक)।",
                            "समास: दुई वा दुईभन्दा बढी शब्द मिलेर नयाँ शब्द बन्ने प्रक्रिया (उदा: हात र खुट्टा = हातखुट्टा)।"
                        ),
                        conciseNotes = """
                            ### १. पदवर्ग पहिचान (SEE प्रश्न नं. १ - ३ अङ्क)
                            - **नाम (Noun):** कुनै व्यक्ति, वस्तु, स्थान, भाव बुझाउने शब्द (उदा: हिमाल, ज्ञान, माया)।
                            - **सर्वनाम (Pronoun):** नामको सट्टामा प्रयोग हुने शब्द (उदा: उनी, तिमी, हामी, जो)।
                            - **विशेषण (Adjective):** नाम वा सर्वनामको गुण, सङ्ख्या वा विशेषता बुझाउने शब्द (उदा: परिश्रमी, असल, पाँचौँ)।
                            - **क्रियापद (Verb):** कार्य वा अवस्था बुझाउने पूर्ण रूप (उदा: पढ्छ, गयो, बन्नेछन्)।
                            - **अव्यय (Indeclinable):** लिङ्ग, वचन, पुरुष अनुसार रूप नफेरिने (नामयोगी: मुनि, माथि; संयोजक: र, तर, किनभने; निपात: त, पो, नि, खै)।
                        """.trimIndent(),
                        workedExamples = listOf(
                            SeeWorkedExample(
                                title = "SEE Model Question: पदवर्ग पहिचान",
                                problemStatement = "तलको वाक्यबाट रेखाङ्कित शब्दहरूको पदवर्ग पहिचान गर्नुहोस्: 'हाम्रो (१) देशमा परिश्रमी (२) किसानहरूले खेतमा काम गर्छन् (३) र (४) अन्न उब्जाउँछन्।' ",
                                solutionSteps = listOf(
                                    "१. हाम्रो: सर्वनाम (वा सम्बन्धबोधक सर्वनाम)",
                                    "२. परिश्रमी: विशेषण (किसानको गुण बुझाएको)",
                                    "३. गर्छन्: क्रियापद (वाक्य टुङ्ग्याएको)",
                                    "४. र: संयोजक (दुई उपवाक्यलाई जोडेको)"
                                ),
                                finalAnswer = "हाम्रो = सर्वनाम, परिश्रमी = विशेषण, गर्छन् = क्रियापद, र = संयोजक।",
                                examTip = "वाक्यको सन्दर्भ हेरेर मात्र पदवर्ग पहिचान गर्नुहोस्।"
                            )
                        ),
                        importantDefinitionsAndFormulas = listOf(
                            "नाम, सर्वनाम, विशेषण, क्रियापद",
                            "अव्यय: क्रियायोगी, नामयोगी, संयोजक, विस्मयादिबोधक, निपात",
                            "उपसर्ग + मूल शब्द, मूल शब्द + प्रत्यय"
                        ),
                        revisionSummary = "SEE परीक्षामा व्याकरण खण्ड १८ अङ्कको हुन्छ। पदवर्ग, शब्दनिर्माण, कारक र विभक्ति, काल र पक्ष, र वाच्यलाई नियमित अभ्यास गर्नुहोस्।",
                        specificationGridMarks = "CDC Grid: व्याकरण खण्ड = १८ अङ्क (वर्णविन्यास, पदवर्ग, शब्दनिर्माण, कारक, काल/पक्ष, वाच्य)",
                        practiceExercises = listOf(
                            SeePracticeExercise(
                                id = "q_nep_1",
                                questionType = "Short Answer (SA)",
                                marks = 2,
                                question = "'सद्भाव' र 'सामाजिक' शब्दमा प्रयोग भएका क्रमशः उपसर्ग र प्रत्यय छुट्याउनुहोस्।",
                                answerExplanation = "सद्भाव = सत् (उपसर्ग) + भाव; सामाजिक = समाज + इक (प्रत्यय)।",
                                isVerifiedOfficialCdc = true
                            )
                        )
                    )
                )
            ),
            SeeUnit(
                id = "nep_unit_2",
                unitNumber = 2,
                title = "Literature & Reading (साहित्य तथा पाठ्यसामग्री)",
                nepaliTitle = "एकाइ २: साहित्य तथा पाठ्यसामग्री",
                weightageMarks = 32,
                chapters = listOf(
                    SeeChapter(
                        id = "nep_ch_2",
                        chapterNumber = 2,
                        title = "Ujyalo Yatra & Gharjhagada (उज्यालो यात्रा र घरझगडा)",
                        nepaliTitle = "पाठ १: उज्यालो यात्रा (कविता) र पाठ २: घरझगडा (कथा)",
                        learningObjectives = listOf(
                            "Understand the moral and philosophical message of 'Ujyalo Yatra' poem by Ramprasad Gyawali.",
                            "Analyze the historical context of internal conflicts in 'Gharjhagada' story by Rupnarayan Singh."
                        ),
                        keyConcepts = listOf(
                            "उज्यालो यात्रा: आशावादी सोच, सत्कर्म, राष्ट्रप्रेम र मानवीय कर्तव्यको सन्देश।",
                            "घरझगडा: पारिवारिक कलहले कसरी राष्ट्रिय विखण्डन र पराधीनता निम्त्याउँछ भन्ने ऐतिहासिक यथार्थ।"
                        ),
                        conciseNotes = """
                            ### १. उज्यालो यात्रा (कविता - रामप्रसाद ज्ञवाली)
                            - **मूल भाव:** मानिसले जीवनमा अज्ञानता र निराशा त्यागेर ज्ञान, सत्कर्म र सकारात्मक विचारको उज्यालो यात्रा तय गर्नुपर्छ। अरूलाई दोष दिएर बस्नुभन्दा आफैँ दीप बनेर समाजलाई आलोकित पार्नु मानव धर्म हो।
                            ### २. घरझगडा (कथा - रूपनारायण सिंह)
                            - **मूल भाव:** इतिहासमा भाइभाइको झगडाले गर्दा विदेशी शक्तिलाई खेल्ने मौका मिल्यो। आन्तरिक एकता नै राष्ट्रिय स्वाभिमानको आधार हो।
                        """.trimIndent(),
                        workedExamples = listOf(
                            SeeWorkedExample(
                                title = "व्याख्या गर्नुहोस् (SEE ४ अङ्क)",
                                problemStatement = "'उज्यालो यात्रामा निस्कन अरूको मुख ताक्नु पर्दैन, आफैँभित्रको ज्ञानको दियो बाल्नुपर्छ।' व्याख्या गर्नुहोस्।",
                                solutionSteps = listOf(
                                    "१. प्रकृत प्रसंग: यो अंश कवि रामप्रसाद ज्ञवालीद्वारा रचित 'उज्यालो यात्रा' कविताबाट साभार गरिएको हो।",
                                    "२. भाव विश्लेषण: कविले आत्मनिर्भरता र आत्मज्ञानको महत्त्व दर्शाएका छन्।",
                                    "३. निष्कर्ष: सकारात्मक सोच र सिर्जनशील कर्मबाट मात्र समाज रूपान्तरण सम्भव छ।"
                                ),
                                finalAnswer = "सन्दर्भसहित व्याख्या प्रस्तुत गरियो।",
                                examTip = "उत्तर लेख्दा सर्जकको नाम, सन्दर्भ, व्याख्या र निष्कर्षको संरचना मिलाउनुहोस्।"
                            )
                        ),
                        importantDefinitionsAndFormulas = listOf(
                            "भावार्थ लेखन (४ अङ्क)",
                            "समीक्षात्मक उत्तर (८ अङ्क)"
                        ),
                        revisionSummary = "साहित्यिक पाठहरूको मुख्य सन्देश र चरित्र चित्रणलाई स्पष्ट बुझेर आफ्नो शब्दमा अभिव्यक्त गर्नुहोस्।",
                        specificationGridMarks = "CDC Grid: साहित्य बोध = ३२ अङ्क",
                        practiceExercises = listOf(
                            SeePracticeExercise(
                                id = "q_nep_lit_1",
                                questionType = "Short Answer (SA)",
                                marks = 4,
                                question = "'उज्यालो यात्रा' कविताले मानिसलाई के कस्तो सन्देश दिएको छ? संक्षेपमा लेख्नुहोस्।",
                                answerExplanation = "कविताले निराशा र अकर्मण्यतालाई त्यागी सत्य, निष्ठा र कर्मठ भएर समाजको कल्याणमा लाग्न उत्प्रेरित गरेको छ।",
                                isVerifiedOfficialCdc = true
                            )
                        )
                    )
                )
            )
        )
    ),

    // ==========================================
    // 4. COMPULSORY ENGLISH (GRADE 10)
    // ==========================================
    SeeCourse(
        id = "see_g10_english",
        name = "Compulsory English",
        nepaliName = "अनिवार्य अंग्रेजी",
        subjectCode = "Eng. 101",
        grade = 10,
        isCompulsory = true,
        category = "Compulsory (अनिवार्य)",
        creditHours = 5,
        workingHours = 160,
        theoryMarks = 75,
        practicalInternalMarks = 25,
        iconEmoji = "📖",
        colorHex = 0xFFD97706,
        sourceUrl = "https://lib.moecdc.gov.np/catalog/opac_css/index.php?id=20&lvl=etagere_see",
        description = "Nepal CDC Grade 10 Compulsory English syllabus. Covering Reading Comprehension (Seen & Unseen), Grammar Transformations, and Creative Writing.",
        units = listOf(
            SeeUnit(
                id = "eng_unit_1",
                unitNumber = 1,
                title = "English Grammar Mastery (SEE Structure)",
                nepaliTitle = "एकाइ १: अंग्रेजी व्याकरण (SEE ढाँचा)",
                weightageMarks = 16,
                chapters = listOf(
                    SeeChapter(
                        id = "eng_ch_1",
                        chapterNumber = 1,
                        title = "Reported Speech, Passive Voice & Conditionals",
                        nepaliTitle = "प्रत्यक्ष/अप्रत्यक्ष कथन, कर्मवाच्य र शर्तवाक्य",
                        learningObjectives = listOf(
                            "Change direct statements and questions into reported speech with accurate tense and pronoun shifts.",
                            "Convert active sentences into passive voice correctly.",
                            "Construct conditional sentences (Type 1, Type 2, and Type 3)."
                        ),
                        keyConcepts = listOf(
                            "Reported Speech rules: Said to -> told; Yes/No question -> if/whether; WH question -> wh-word.",
                            "Tense backshift in reported speech (Present Simple -> Past Simple; Present Perfect -> Past Perfect).",
                            "Passive Voice: Object + appropriate 'be' verb + V3 + by + Subject.",
                            "Conditionals: Type 1: If + V1/V5, will + V1; Type 2: If + V2, would + V1; Type 3: If + had + V3, would have + V3."
                        ),
                        conciseNotes = """
                            ### 1. Conditional Sentences (High-Yield SEE Topic)
                            - **Type 1 (Probable):** If it **rains** (V1), we **will cancel** the match.
                            - **Type 2 (Improbable):** If I **had** a million dollars (V2), I **would travel** the world.
                            - **Type 3 (Impossible Past):** If she **had studied** (had + V3), she **would have passed** (would have + V3).
                            
                            ### 2. Reported Speech Quick Rules
                            - Direct: He said, "I am studying now."
                            - Indirect: He said that he was studying then.
                            - Questions: She asked, "Are you ready?" -> She asked if I was ready.
                        """.trimIndent(),
                        workedExamples = listOf(
                            SeeWorkedExample(
                                title = "SEE Grammar Transformation",
                                problemStatement = "Transform the sentences as instructed in brackets:\n(a) Someone stole my bicycle yesterday. (Into passive voice)\n(b) 'Where do you live?' the stranger said to me. (Into indirect speech)",
                                solutionSteps = listOf(
                                    "(a) My bicycle was stolen yesterday. (The agent 'by someone' is omitted because it is vague).",
                                    "(b) The stranger asked me where I lived. (WH question uses the same wh-word and statement word order: Subject + Verb)."
                                ),
                                finalAnswer = "(a) My bicycle was stolen yesterday.\n(b) The stranger asked me where I lived.",
                                examTip = "In WH indirect questions, do not invert subject and auxiliary verb: say 'where I lived', NOT 'where did I live'!"
                            )
                        ),
                        importantDefinitionsAndFormulas = listOf(
                            "Type 1: If + V1/s/es -> will + V1",
                            "Type 2: If + V2 -> would + V1",
                            "Type 3: If + had + V3 -> would have + V3"
                        ),
                        revisionSummary = "Pay close attention to pronoun changes and adverb of time changes (now -> then, today -> that day, tomorrow -> the next day).",
                        specificationGridMarks = "CDC Grid: Grammar Section = 11 Marks (6 Marks Type 1 Multiple Choice + 5 Marks Type 2 Contextual)",
                        practiceExercises = listOf(
                            SeePracticeExercise(
                                id = "q_eng_1",
                                questionType = "MCQ",
                                marks = 1,
                                question = "If you had informed me earlier, I ________ you at the station.",
                                options = listOf("will meet", "would meet", "would have met", "had met"),
                                correctOptionIndex = 2,
                                answerExplanation = "This is a Type 3 conditional ('had informed' requires 'would have met').",
                                isVerifiedOfficialCdc = true
                            )
                        )
                    )
                )
            )
        )
    ),

    // ==========================================
    // 5. SOCIAL STUDIES (GRADE 10)
    // ==========================================
    SeeCourse(
        id = "see_g10_social",
        name = "Social Studies & Values",
        nepaliName = "सामाजिक अध्ययन",
        subjectCode = "Soc. 101",
        grade = 10,
        isCompulsory = true,
        category = "Compulsory (अनिवार्य)",
        creditHours = 5,
        workingHours = 160,
        theoryMarks = 75,
        practicalInternalMarks = 25,
        iconEmoji = "🏛️",
        colorHex = 0xFF059669,
        sourceUrl = "https://moecdc.gov.np/content/201/secondary-education-curssions--2078--class-9-10--mandatory/",
        description = "Nepal CDC Grade 10 Social Studies curriculum. Covering Society, Constitution of Nepal (2072), Democracy, Geography of Nepal & World, and Contemporary Global Issues.",
        units = listOf(
            SeeUnit(
                id = "soc_unit_1",
                unitNumber = 1,
                title = "Constitution and Civic Awareness (नागरिक चेतना र लोकतन्त्र)",
                nepaliTitle = "एकाइ १: नागरिक चेतना र लोकतन्त्र",
                weightageMarks = 14,
                chapters = listOf(
                    SeeChapter(
                        id = "soc_ch_1",
                        chapterNumber = 1,
                        title = "Constitution of Nepal (2072) & Fundamental Rights",
                        nepaliTitle = "नेपालको संविधान (२०७२) र मौलिक हकहरू",
                        learningObjectives = listOf(
                            "Explain the salient features of the Constitution of Nepal (promulgated on 3rd Ashwin 2072).",
                            "Identify the 31 Fundamental Rights guaranteed under Part 3 of the Constitution.",
                            "Understand the federal governance system (Federal, Provincial, and Local levels)."
                        ),
                        keyConcepts = listOf(
                            "Federal Democratic Republic of Nepal (संघीय लोकतान्त्रिक गणतन्त्र नेपाल).",
                            "35 Parts, 308 Articles, 9 Schedules in Constitution of Nepal.",
                            "31 Fundamental Rights (Articles 16 to 46).",
                            "Duties of Citizens (Article 48): Loyalty to nation, protection of sovereignty and public property."
                        ),
                        conciseNotes = """
                            ### १. नेपालको संविधान (२०७२) का मुख्य विशेषताहरू
                            - **जारी मिति:** २०७२ असोज ३ गते (संविधान सभाबाट पारित)।
                            - **संरचना:** ३५ भाग, ३०८ धारा र ९ अनुसूचीहरू।
                            - **शासन प्रणाली:** तीन तहको संघीय संरचना — संघ (Federal), ७ प्रदेश (Provincial) र ७५३ स्थानीय तह (Local Level)।
                            - **धर्मनिरपेक्षता:** प्राचीनकालदेखि चलिआएको धर्म, संस्कृतिको संरक्षणसहित धार्मिक स्वतन्त्रता।
                            - **मौलिक हकहरू:** धारा १६ (सम्मानपूर्वक बाँच्न पाउने हक) देखि धारा ४६ (संवैधानिक उपचारको हक) सम्म कुल ३१ वटा मौलिक हकको व्यवस्था।
                        """.trimIndent(),
                        workedExamples = listOf(
                            SeeWorkedExample(
                                title = "SEE Model Question: संविधानका विशेषताहरू (४ अङ्क)",
                                problemStatement = "नेपालको वर्तमान संविधानका कुनै चारवटा मुख्य विशेषताहरू बुँदागत रूपमा उल्लेख गर्नुहोस्।",
                                solutionSteps = listOf(
                                    "१. सार्वभौमसत्ता र राजकीयसत्ता नेपाली जनतामा निहित रहेको संघीय लोकतान्त्रिक गणतन्त्र।",
                                    "२. तीन तहको संघीय संरचना (संघ, ७ प्रदेश र ७५३ स्थानीय तह) को व्यवस्था।",
                                    "३. धारा १६ देखि ४६ सम्म नागरिकका ३१ वटा मौलिक हकको ग्यारेन्टी।",
                                    "४. स्वतन्त्र, निष्पक्ष र सक्षम न्यायपालिकाको व्यवस्था।"
                                ),
                                finalAnswer = "चारवटा प्रमुख विशेषताहरू बुँदागत रूपमा प्रस्तुत गरियो।",
                                examTip = "प्रत्येक बुँदालाई स्पष्ट र तथ्यपरक भाषामा लेख्नुहोस्।"
                            )
                        ),
                        importantDefinitionsAndFormulas = listOf(
                            "संविधान जारी: २०७२ असोज ३",
                            "संरचना: ३५ भाग, ३०८ धारा, ९ अनुसूची",
                            "मौलिक हक: धारा १६ देखि ४६ (३१ वटा)"
                        ),
                        revisionSummary = "नागरिकका अधिकारसँगै धारा ४८ ले तोकेका कर्तव्यहरू (राष्ट्रप्रति निष्ठावान् हुनु, राष्ट्रिय सम्पत्तिको रक्षा गर्नु) पनि उत्तिकै महत्त्वपूर्ण छन्।",
                        specificationGridMarks = "CDC Grid: १ लामो उत्तर (७ अङ्क) वा १ छोटो उत्तर (४ अङ्क) = ७-११ अङ्क",
                        practiceExercises = listOf(
                            SeePracticeExercise(
                                id = "q_soc_1",
                                questionType = "Short Answer (SA)",
                                marks = 4,
                                question = "नेपालको संविधानको धारा ४८ मा व्यवस्था गरिएका नागरिकका कुनै चारवटा कर्तव्यहरू लेख्नुहोस्।",
                                answerExplanation = "१. राष्ट्रप्रति निष्ठावान् हुँदै नेपालको राष्ट्रियता, सार्वभौमसत्ता र अखण्डताको रक्षा गर्नु, २. संविधान र कानुनको पालना गर्नु, ३. राज्यले चाहेका बखत अनिवार्य सेवा गर्नु, ४. सार्वजनिक सम्पत्तिको संरक्षण गर्नु।",
                                isVerifiedOfficialCdc = true
                            )
                        )
                    )
                )
            )
        )
    ),

    // ==========================================
    // 6. OPTIONAL I: OPTIONAL MATHEMATICS
    // ==========================================
    SeeCourse(
        id = "see_g10_opt_math",
        name = "Optional I: Additional Math",
        nepaliName = "ऐच्छिक गणित (प्रथम)",
        subjectCode = "Opt.Mat 101",
        grade = 10,
        isCompulsory = false,
        category = "Optional I (ऐच्छिक प्रथम)",
        creditHours = 4,
        workingHours = 128,
        theoryMarks = 75,
        practicalInternalMarks = 25,
        iconEmoji = "📈",
        colorHex = 0xFF7C3AED,
        sourceUrl = "https://lib.moecdc.gov.np/catalog/opac_css/index.php?id=20&lvl=etagere_see",
        description = "Nepal CDC Grade 10 Optional I Mathematics syllabus. Covering Functions, Polynomials, Matrices, Coordinate Geometry, Trigonometry, Vectors & Transformation.",
        units = listOf(
            SeeUnit(
                id = "opt_math_unit_1",
                unitNumber = 1,
                title = "Functions and Polynomials (फलन र बहुपद)",
                nepaliTitle = "एकाइ १: फलन र बहुपद",
                weightageMarks = 8,
                chapters = listOf(
                    SeeChapter(
                        id = "opt_math_ch_1",
                        chapterNumber = 1,
                        title = "Composite & Inverse Functions",
                        nepaliTitle = "संयुक्त फलन र विपरीत फलन",
                        learningObjectives = listOf(
                            "Find composite functions (f ∘ g)(x) and (g ∘ f)(x).",
                            "Find the inverse function f⁻¹(x) and verify f(f⁻¹(x)) = x."
                        ),
                        keyConcepts = listOf(
                            "Composite Function: (f ∘ g)(x) = f(g(x)).",
                            "Inverse Function: If f(x) = y, then x = f⁻¹(y). Swap x and y and solve for y."
                        ),
                        conciseNotes = """
                            ### Composite & Inverse Functions
                            - **Composite Function:** (f ∘ g)(x) = f(g(x)). Note that in general, f ∘ g ≠ g ∘ f.
                            - **Inverse Function:**
                              1. Let y = f(x)
                              2. Interchange roles of x and y: x = f(y)
                              3. Solve for y in terms of x: y = f⁻¹(x).
                        """.trimIndent(),
                        workedExamples = listOf(
                            SeeWorkedExample(
                                title = "Finding Inverse Function",
                                problemStatement = "If f(x) = (2x + 5) / 3, find f⁻¹(x) and evaluate f⁻¹(7).",
                                solutionSteps = listOf(
                                    "Step 1: Let y = (2x + 5) / 3.",
                                    "Step 2: Interchanging x and y: x = (2y + 5) / 3.",
                                    "Step 3: Solve for y: 3x = 2y + 5 => 2y = 3x - 5 => y = (3x - 5) / 2.",
                                    "Step 4: Therefore, f⁻¹(x) = (3x - 5) / 2.",
                                    "Step 5: f⁻¹(7) = (3*7 - 5) / 2 = (21 - 5) / 2 = 16 / 2 = 8."
                                ),
                                finalAnswer = "f⁻¹(x) = (3x - 5) / 2; f⁻¹(7) = 8.",
                                examTip = "Always write the step 'Interchanging the roles of x and y' clearly for step marking."
                            )
                        ),
                        importantDefinitionsAndFormulas = listOf(
                            "(f ∘ g)(x) = f(g(x))",
                            "f(f⁻¹(x)) = x"
                        ),
                        revisionSummary = "Optional Mathematics questions require strict algebraic rigor and step-by-step clarity.",
                        specificationGridMarks = "CDC Grid: 1 SA (2 marks) + 1 LA (4 marks) = 6 marks",
                        practiceExercises = listOf(
                            SeePracticeExercise(
                                id = "q_opt_math_1",
                                questionType = "Short Answer (SA)",
                                marks = 2,
                                question = "If f(x) = 3x - 2 and g(x) = x + 4, find (f ∘ g)(2).",
                                answerExplanation = "g(2) = 2 + 4 = 6. Then f(g(2)) = f(6) = 3(6) - 2 = 18 - 2 = 16.",
                                isVerifiedOfficialCdc = true
                            )
                        )
                    )
                )
            )
        )
    ),

    // ==========================================
    // 7. OPTIONAL II: COMPUTER SCIENCE
    // ==========================================
    SeeCourse(
        id = "see_g10_comp_sci",
        name = "Optional II: Computer Science",
        nepaliName = "कम्प्युटर विज्ञान (द्वितीय)",
        subjectCode = "Comp. 101",
        grade = 10,
        isCompulsory = false,
        category = "Optional II (ऐच्छिक द्वितीय)",
        creditHours = 4,
        workingHours = 128,
        theoryMarks = 50,
        practicalInternalMarks = 50,
        iconEmoji = "💻",
        colorHex = 0xFF0D9488,
        sourceUrl = "https://lib.moecdc.gov.np/catalog/opac_css/index.php?id=20&lvl=etagere_see",
        description = "Nepal CDC Grade 10 Optional II Computer Science syllabus. Covering Computer Networking, Cyber Law, Database Management System (DBMS), QBASIC Modular Programming & C Language.",
        units = listOf(
            SeeUnit(
                id = "cs_unit_1",
                unitNumber = 1,
                title = "Database Management System (DBMS)",
                nepaliTitle = "एकाइ १: डाटाबेस म्यानेजमेन्ट सिस्टम",
                weightageMarks = 10,
                chapters = listOf(
                    SeeChapter(
                        id = "cs_ch_1",
                        chapterNumber = 1,
                        title = "Database Fundamentals & Primary Keys",
                        nepaliTitle = "डाटाबेसका आधारभूत सिद्धान्त र प्राइमरी की",
                        learningObjectives = listOf(
                            "Define Database and DBMS with examples (MS-Access, MySQL, Oracle).",
                            "Explain Field, Record, Table, Primary Key, and Foreign Key.",
                            "Understand data types in MS-Access (Text, Number, Date/Time, Currency, AutoNumber)."
                        ),
                        keyConcepts = listOf(
                            "Database: An organized collection of related data.",
                            "DBMS: Software used to create, organize, and manage databases.",
                            "Primary Key: A field that uniquely identifies each record in a table (e.g. Roll_No, Student_ID)."
                        ),
                        conciseNotes = """
                            ### 1. Database & DBMS Essentials
                            - **Field:** A single column storing a specific attribute (e.g. StudentName).
                            - **Record / Tuple:** A single row of complete information about an entity.
                            - **Primary Key:** A unique field with no null and no duplicate values.
                            - **Advantages of DBMS:** Reduces data redundancy, improves data consistency, sharing, and data security.
                        """.trimIndent(),
                        workedExamples = listOf(
                            SeeWorkedExample(
                                title = "SEE Question: What is Primary Key?",
                                problemStatement = "Define Primary Key. Write any two advantages of using a Primary Key in a database table.",
                                solutionSteps = listOf(
                                    "1. Definition: A Primary Key is a field or combination of fields that uniquely identifies each record in a database table.",
                                    "2. Advantage 1: It prevents duplicate records (avoids redundancy).",
                                    "3. Advantage 2: It establishes relationships with other tables as a foreign key."
                                ),
                                finalAnswer = "Primary Key uniquely identifies each record and avoids duplicate data.",
                                examTip = "Mention that Primary Key fields cannot contain NULL values."
                            )
                        ),
                        importantDefinitionsAndFormulas = listOf(
                            "DBMS = Database Management System",
                            "Primary Key uniquely identifies records",
                            "Data Redundancy = Unnecessary duplication of data"
                        ),
                        revisionSummary = "In Grade 10 Computer Science, DBMS and QBASIC programming carry the highest mark weightage.",
                        specificationGridMarks = "CDC Grid: Theory = 8 Marks (VSA & SA)",
                        practiceExercises = listOf(
                            SeePracticeExercise(
                                id = "q_cs_1",
                                questionType = "Very Short Answer (VSA)",
                                marks = 1,
                                question = "Which data type in MS Access generates sequential numbers automatically?",
                                options = listOf("Number", "AutoNumber", "Text", "Memo"),
                                correctOptionIndex = 1,
                                answerExplanation = "AutoNumber data type automatically generates sequential numbers for each new record.",
                                isVerifiedOfficialCdc = true
                            )
                        )
                    )
                )
            )
        )
    )
)
