package com.example.data.model

val NEPAL_SEE_SEED_QUESTIONS = listOf(
    // =========================================================================
    // 1. COMPULSORY MATHEMATICS (SEE GRADE 10)
    // =========================================================================
    // Group A (1 Mark - Knowledge / Objective)
    QuizQuestion(
        id = "see_q_math_gA_1",
        subjectId = "see_g10_comp_math",
        topic = "Sets: Cardinality Notation",
        type = QuestionType.MCQ,
        questionText = "For two non-empty intersecting sets A and B, which formula correctly represents the number of elements in only A, denoted by n_o(A)?",
        options = listOf("n(A) + n(B) - n(A ∩ B)", "n(A) - n(A ∩ B)", "n(U) - n(A)", "n(A ∪ B) - n(B)"),
        correctOptionIndex = 1,
        explanation = "According to the Nepal CDC Specification Grid, n_o(A) represents elements belonging exclusively to set A without intersection with B. Formula: n_o(A) = n(A) - n(A ∩ B).",
        hints = listOf("Remove the overlapping intersection part from set A", "Formula has minus n(A ∩ B)"),
        difficulty = "Easy",
        marks = 1,
        examGroup = "Group A",
        scoringRubric = listOf("1 Mark: Correct formula n(A) - n(A ∩ B) identification."),
        modelSolution = "n_o(A) = n(A) - n(A ∩ B)",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 1,
        questionFormat = QuestionFormat.MCQ
    ),
    QuizQuestion(
        id = "see_q_math_gA_2",
        subjectId = "see_g10_comp_math",
        topic = "Mensuration: Cone Slant Height",
        type = QuestionType.MCQ,
        questionText = "In a right circular cone of base radius 'r' and vertical height 'h', what is the relation for slant height 'l'?",
        options = listOf("l = √(h² - r²)", "l = √(h² + r²)", "l = h + r", "l = √(2hr)"),
        correctOptionIndex = 1,
        explanation = "The radius (r), vertical height (h), and slant height (l) form a right-angled triangle. By Pythagoras theorem, l² = r² + h², so l = √(r² + h²).",
        hints = listOf("Apply Pythagoras theorem where slant height is the hypotenuse", "l² = r² + h²"),
        difficulty = "Easy",
        marks = 1,
        examGroup = "Group A",
        scoringRubric = listOf("1 Mark: Correct Pythagoras relation stated."),
        modelSolution = "l = √(h² + r²)",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 1,
        questionFormat = QuestionFormat.MCQ
    ),

    // Group B (2 Marks - Understanding / Short Answer)
    QuizQuestion(
        id = "see_q_math_gB_1",
        subjectId = "see_g10_comp_math",
        topic = "Compound Depreciation",
        type = QuestionType.MCQ,
        questionText = "A smartphone was purchased for Rs. 40,000. If its price depreciates at 10% compound rate per annum, what is its value after 2 years?",
        options = listOf("Rs. 36,000", "Rs. 32,400", "Rs. 32,000", "Rs. 30,000"),
        correctOptionIndex = 1,
        explanation = "Using Compound Depreciation formula: V_T = V_0(1 - R/100)^T = 40,000 * (1 - 10/100)² = 40,000 * (0.9)² = 40,000 * 0.81 = Rs. 32,400.",
        hints = listOf("Depreciation uses minus: (1 - R/100)^T", "40000 * 0.9 * 0.9"),
        difficulty = "Medium",
        marks = 2,
        examGroup = "Group B",
        scoringRubric = listOf(
            "1 Mark: Correct formula V_T = V_0(1 - R/100)^T with substitutions.",
            "1 Mark: Accurate calculation yielding Rs. 32,400."
        ),
        modelSolution = "V₂ = 40000(1 - 10/100)² = 40000(0.81) = Rs. 32,400.",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 2,
        questionFormat = QuestionFormat.NUMERICAL
    ),
    QuizQuestion(
        id = "see_q_math_gB_2",
        subjectId = "see_g10_comp_math",
        topic = "Pyramid: Surface Area",
        type = QuestionType.MCQ,
        questionText = "The length of the base of a square-based pyramid is 10 cm and its slant height is 12 cm. What is its lateral surface area (LSA)?",
        options = listOf("120 cm²", "240 cm²", "340 cm²", "480 cm²"),
        correctOptionIndex = 1,
        explanation = "In a square-based pyramid, Lateral Surface Area (area of 4 triangular faces) = 2 · a · l = 2 · 10 · 12 = 240 cm².",
        hints = listOf("Formula for LSA of square-based pyramid is 2al", "2 * 10 * 12"),
        difficulty = "Medium",
        marks = 2,
        examGroup = "Group B",
        scoringRubric = listOf(
            "1 Mark: Identification of formula LSA = 2al.",
            "1 Mark: Correct substitution 2 * 10 * 12 = 240 cm²."
        ),
        modelSolution = "LSA = 2 · a · l = 2 · 10 · 12 = 240 cm².",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 3,
        questionFormat = QuestionFormat.NUMERICAL
    ),

    // Group C (4 Marks - Application / Long Answer)
    QuizQuestion(
        id = "see_q_math_gC_1",
        subjectId = "see_g10_comp_math",
        topic = "Sets: Venn Diagram Survey Problem",
        type = QuestionType.MCQ,
        questionText = "In a survey of 120 SEE students, 70 like Mathematics, 55 like Science, and 15 like neither subject. How many students like both Mathematics and Science?",
        options = listOf("15", "20", "25", "30"),
        correctOptionIndex = 1,
        explanation = "Given: n(U) = 120, n(M) = 70, n(S) = 55, n(M ∪ S)' = 15.\n1. n(M ∪ S) = n(U) - n(M ∪ S)' = 120 - 15 = 105.\n2. n(M ∪ S) = n(M) + n(S) - n(M ∩ S)\n3. 105 = 70 + 55 - n(M ∩ S) => 105 = 125 - n(M ∩ S)\n4. n(M ∩ S) = 125 - 105 = 20 students.",
        hints = listOf("First find n(M ∪ S) = 120 - 15 = 105", "Then 70 + 55 - 105 = 20"),
        difficulty = "Hard",
        marks = 4,
        examGroup = "Group C",
        scoringRubric = listOf(
            "1 Mark: Correct representation of given cardinalities.",
            "1 Mark: Computation of union n(M ∪ S) = 105.",
            "1 Mark: Use of cardinality formula with substitution.",
            "1 Mark: Final correct answer of 20 with Venn diagram representation."
        ),
        modelSolution = "n(M ∪ S) = 120 - 15 = 105. 105 = 70 + 55 - n(M ∩ S) => n(M ∩ S) = 20 students.",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 4,
        questionFormat = QuestionFormat.APPLICATION
    ),

    // Group D (5 Marks - Higher Ability / Creative Problem Solving)
    QuizQuestion(
        id = "see_q_math_gD_1",
        subjectId = "see_g10_comp_math",
        topic = "Compound Interest: Semi-Annual vs Annual Comparison",
        type = QuestionType.MCQ,
        questionText = "The difference between the semi-annual compound interest and the annual compound interest on a sum of money for 1 year at 12% per annum is Rs. 180. What is the principal sum?",
        options = listOf("Rs. 40,000", "Rs. 50,000", "Rs. 60,000", "Rs. 80,000"),
        correctOptionIndex = 1,
        explanation = "Let principal be P. Rate R = 12%, T = 1 year.\nAnnual CI = P(12/100) = 0.12 P.\nSemi-annual CI = P[(1 + 12/200)² - 1] = P[(1.06)² - 1] = P[1.1236 - 1] = 0.1236 P.\nDifference = 0.1236 P - 0.12 P = 0.0036 P.\nGiven difference = Rs. 180 => 0.0036 P = 180 => P = 180 / 0.0036 = Rs. 50,000.",
        hints = listOf("Semi-annual rate is 6% compounded twice: (1.06)² = 1.1236", "Difference is 0.0036 * P = 180"),
        difficulty = "Hard",
        marks = 5,
        examGroup = "Group D",
        scoringRubric = listOf(
            "1 Mark: Expression for Annual CI = 0.12 P.",
            "2 Marks: Derivation of Semi-annual CI = 0.1236 P.",
            "1 Mark: Setting up difference equation 0.0036 P = 180.",
            "1 Mark: Accurate evaluation P = Rs. 50,000."
        ),
        modelSolution = "Semi-annual CI - Annual CI = P[(1.06)² - 1] - 0.12P = 0.0036P = 180 => P = Rs. 50,000.",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 5,
        questionFormat = QuestionFormat.LONG_ANSWER
    ),

    // =========================================================================
    // 2. SCIENCE AND TECHNOLOGY (SEE GRADE 10)
    // =========================================================================
    QuizQuestion(
        id = "see_q_sci_gA_1",
        subjectId = "see_g10_science_tech",
        topic = "Physics: Universal Gravitational Constant",
        type = QuestionType.MCQ,
        questionText = "What is the standard SI numerical value and unit of Newton's Universal Gravitational Constant (G)?",
        options = listOf("9.8 m/s²", "6.67 × 10⁻¹¹ N·m²/kg²", "6.67 × 10¹¹ N/kg", "9.83 N·m/kg²"),
        correctOptionIndex = 1,
        explanation = "Henry Cavendish experimentally determined the Universal Gravitational Constant G to be 6.67 × 10⁻¹¹ N·m²/kg², which remains constant everywhere in the universe.",
        hints = listOf("Unit derived from G = F·d²/(m1·m2)", "Exponent is negative 11"),
        difficulty = "Easy",
        marks = 1,
        examGroup = "Group A",
        scoringRubric = listOf("1 Mark: Correct value and SI unit stated."),
        modelSolution = "G = 6.67 × 10⁻¹¹ N·m²/kg².",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 1,
        questionFormat = QuestionFormat.MCQ
    ),
    QuizQuestion(
        id = "see_q_sci_gB_1",
        subjectId = "see_g10_science_tech",
        topic = "Physics: Acceleration due to gravity variation",
        type = QuestionType.MCQ,
        questionText = "Why is the acceleration due to gravity (g) greater at the Earth's poles (9.83 m/s²) than at the equator (9.78 m/s²)?",
        options = listOf(
            "Because temperature is lower at the poles",
            "Because the polar radius (R_p) is smaller than equatorial radius (R_e), and g ∝ 1/R²",
            "Because atmospheric pressure is higher at the poles",
            "Because the Earth rotates faster at the poles"
        ),
        correctOptionIndex = 1,
        explanation = "The Earth is an oblate spheroid with flattened poles and an equatorial bulge. Since g = GM/R², acceleration due to gravity is inversely proportional to the square of radius. As R_p < R_e, g_pole > g_equator.",
        hints = listOf("Consider the shape of Earth and the formula g = GM/R²", "Radius is smaller at poles"),
        difficulty = "Medium",
        marks = 2,
        examGroup = "Group B",
        scoringRubric = listOf(
            "1 Mark: Statement of formula g = GM/R² showing inverse relationship.",
            "1 Mark: Explanation that Earth's polar radius is less than equatorial radius."
        ),
        modelSolution = "Earth is flattened at poles so R_pole < R_equator. Since g = GM/R², g_pole > g_equator.",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 2,
        questionFormat = QuestionFormat.SHORT_ANSWER
    ),
    QuizQuestion(
        id = "see_q_sci_gC_1",
        subjectId = "see_g10_science_tech",
        topic = "Chemistry: Ammonia Gas Preparation",
        type = QuestionType.MCQ,
        questionText = "Which chemicals and drying agent are used in the official laboratory preparation of Ammonia gas (NH₃)?",
        options = listOf(
            "CaCO₃ + HCl dried by concentrated H₂SO₄",
            "NH₄Cl + Ca(OH)₂ (2:1 ratio) dried by Calcium Oxide (CaO / quicklime)",
            "Zn + H₂SO₄ dried by CaCl₂",
            "NaCl + H₂SO₄ dried by Phosphorus pentoxide"
        ),
        correctOptionIndex = 1,
        explanation = "In the laboratory, Ammonia gas is prepared by heating Ammonium Chloride (NH₄Cl) and Slaked Lime [Ca(OH)₂] in a 2:1 ratio. Because ammonia is basic, it cannot be dried with acidic agents (H₂SO₄); it must be passed through a Quicklime (CaO) drying tower.",
        hints = listOf("Ammonia is basic, so it reacts with acidic drying agents", "Drying agent is CaO quicklime"),
        difficulty = "Hard",
        marks = 4,
        examGroup = "Group C",
        scoringRubric = listOf(
            "1 Mark: Correct reactants NH₄Cl + Ca(OH)₂ in 2:1 ratio.",
            "1 Mark: Balanced equation 2NH₄Cl + Ca(OH)₂ → CaCl₂ + 2H₂O + 2NH₃ ↑.",
            "1 Mark: Identification of drying agent CaO (Quicklime).",
            "1 Mark: Collection method by downward displacement of air."
        ),
        modelSolution = "Reactants: NH₄Cl + Ca(OH)₂ (2:1). Equation: 2NH₄Cl + Ca(OH)₂ → CaCl₂ + 2H₂O + 2NH₃. Drying: CaO tower.",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 4,
        questionFormat = QuestionFormat.APPLICATION
    ),
    QuizQuestion(
        id = "see_q_sci_gD_1",
        subjectId = "see_g10_science_tech",
        topic = "Physics: Free Fall & Weightlessness",
        type = QuestionType.MCQ,
        questionText = "An astronaut drops a 2 kg iron sphere and a 50 g feather inside an evacuated glass cylinder on Earth. What will be observed?",
        options = listOf(
            "The iron sphere hits the bottom first because of its greater inertia",
            "Both reach the bottom at the exact same instant because acceleration g is independent of falling mass in vacuum",
            "The feather floats indefinitely because it has no gravity",
            "The sphere accelerates at 9.8 m/s² while the feather accelerates at 4.9 m/s²"
        ),
        correctOptionIndex = 1,
        explanation = "In a vacuum (air resistance = 0), free fall acceleration g = GM/R² depends only on the Earth's mass and radius, completely independent of the mass of the falling body. Therefore, both hit the ground simultaneously.",
        hints = listOf("In a vacuum with no air resistance, both experience identical acceleration g", "g does not depend on object mass"),
        difficulty = "Hard",
        marks = 5,
        examGroup = "Group D",
        scoringRubric = listOf(
            "1 Mark: Both hit simultaneously.",
            "2 Marks: Formula g = GM/R² proving acceleration is independent of falling mass.",
            "2 Marks: Contrast with air resistance scenario where buoyancy/drag slows the feather."
        ),
        modelSolution = "In vacuum, a = g = GM/R² regardless of mass. Both land at the exact same instant.",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 5,
        questionFormat = QuestionFormat.LONG_ANSWER
    ),

    // =========================================================================
    // 3. COMPULSORY ENGLISH (SEE GRADE 10)
    // =========================================================================
    QuizQuestion(
        id = "see_q_eng_gA_1",
        subjectId = "see_g10_english",
        topic = "Grammar: Question Tags",
        type = QuestionType.MCQ,
        questionText = "Select the correct question tag for the sentence: 'She seldom arrives late for morning assembly, ______?'",
        options = listOf("doesn't she?", "does she?", "is she?", "isn't she?"),
        correctOptionIndex = 1,
        explanation = "'Seldom' is an inherently negative adverb. A sentence containing a negative word takes a positive tag. 'She arrives' is simple present, requiring auxiliary 'does'. Tag: 'does she?'.",
        hints = listOf("'Seldom' has a negative meaning", "Negative statement takes a positive tag"),
        difficulty = "Easy",
        marks = 1,
        examGroup = "Group A",
        scoringRubric = listOf("1 Mark: Correct selection of positive tag 'does she?'."),
        modelSolution = "She seldom arrives late, does she?",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 1,
        questionFormat = QuestionFormat.MCQ
    ),
    QuizQuestion(
        id = "see_q_eng_gB_1",
        subjectId = "see_g10_english",
        topic = "Grammar: Passive Voice Transformation",
        type = QuestionType.MCQ,
        questionText = "Change into passive voice: 'The earthquake destroyed several historic monuments.'",
        options = listOf(
            "Several historic monuments have been destroyed by the earthquake.",
            "Several historic monuments were destroyed by the earthquake.",
            "Several historic monuments are destroyed by the earthquake.",
            "The earthquake was destroyed by several historic monuments."
        ),
        correctOptionIndex = 1,
        explanation = "The active sentence is in Simple Past ('destroyed'). Passive rule: Object + was/were + V3 + by + Subject. 'Several historic monuments' is plural, requiring 'were destroyed'.",
        hints = listOf("Simple past passive uses was/were + past participle (V3)", "Monuments is plural"),
        difficulty = "Medium",
        marks = 2,
        examGroup = "Group B",
        scoringRubric = listOf(
            "1 Mark: Identification of plural past auxiliary 'were'.",
            "1 Mark: Accurate passive syntax with 'by the earthquake'."
        ),
        modelSolution = "Several historic monuments were destroyed by the earthquake.",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 2,
        questionFormat = QuestionFormat.SHORT_ANSWER
    ),

    // =========================================================================
    // 4. COMPULSORY NEPALI (SEE GRADE 10)
    // =========================================================================
    QuizQuestion(
        id = "see_q_nep_gA_1",
        subjectId = "see_g10_nepali",
        topic = "व्याकरण: पदवर्ग पहिचान",
        type = QuestionType.MCQ,
        questionText = "'परिश्रमी विद्यार्थीहरू सधैँ सफल हुन्छन्।' यस वाक्यमा रेखाङ्कित शब्द 'परिश्रमी' कुन पदवर्ग हो?",
        options = listOf("नाम", "विशेषण", "क्रियायोगी", "सर्वनाम"),
        correctOptionIndex = 1,
        explanation = "'परिश्रमी' शब्दले 'विद्यार्थीहरू' नाम पदको गुण र विशेषता बुझाएकाले यो गुणबोधक विशेषण पद हो।",
        hints = listOf("नाम पदको विशेषता बुझाउने शब्द के हो?", "विद्यार्थी कस्ता? -> परिश्रमी"),
        difficulty = "Easy",
        marks = 1,
        examGroup = "Group A",
        scoringRubric = listOf("१ अङ्क: सही पदवर्ग 'विशेषण' पहिचान गरेकोमा।"),
        modelSolution = "'परिश्रमी' विशेषण पद हो किनकि यसले नामको विशेषता जनाउँछ।",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 1,
        questionFormat = QuestionFormat.MCQ
    ),
    QuizQuestion(
        id = "see_q_nep_gB_1",
        subjectId = "see_g10_nepali",
        topic = "व्याकरण: वाच्य परिवर्तन",
        type = QuestionType.MCQ,
        questionText = "'दिदीले मिठो गीत गाउनुभयो।' यस वाक्यलाई कर्मवाच्यमा परिवर्तन गर्दा कुन वाक्य सही हुन्छ?",
        options = listOf(
            "दिदीद्वारा मिठो गीत गाइयो।",
            "दिदीले मिठो गीत गाउनुहुन्छ।",
            "दिदी मिठो गीत गाउनुहुनेछ।",
            "दिदीद्वारा मिठो गीत गाइनेछ।"
        ),
        correctOptionIndex = 0,
        explanation = "कर्तृवाच्यको कर्तामा 'द्वारा/बाट' जोड्ने, कर्मलाई मुख्य बनाउने र धातुमा 'इ' प्रत्यय जोडेर काल समान राख्ने नियमअनुसार 'दिदीद्वारा मिठो गीत गाइयो' शुद्ध कर्मवाच्य रूप हो।",
        hints = listOf("कर्तामा 'द्वारा' वा 'बाट' थपिन्छ र क्रियामा 'इ' प्रत्यय लाग्छ", "काल परिवर्तन गर्नु हुँदैन"),
        difficulty = "Medium",
        marks = 2,
        examGroup = "Group B",
        scoringRubric = listOf(
            "१ अङ्क: कर्तामा 'द्वारा' को सही प्रयोग।",
            "१ अङ्क: क्रियापद 'गाइयो' को शुद्ध कर्मवाच्य रूप।"
        ),
        modelSolution = "कर्मवाच्य: दिदीद्वारा मिठो गीत गाइयो।",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 2,
        questionFormat = QuestionFormat.SHORT_ANSWER
    ),

    // =========================================================================
    // 5. SOCIAL STUDIES (SEE GRADE 10)
    // =========================================================================
    QuizQuestion(
        id = "see_q_soc_gA_1",
        subjectId = "see_g10_social",
        topic = "Constitution of Nepal (२०७२)",
        type = QuestionType.MCQ,
        questionText = "When was the present Constitution of Nepal officially promulgated by the Constituent Assembly?",
        options = listOf("2063 B.S. Mangsir 5", "2072 B.S. Ashoj 3 (September 20, 2015)", "2070 B.S. Chaitra 25", "2074 B.S. Falgun 3"),
        correctOptionIndex = 1,
        explanation = "The Constitution of Nepal was formally promulgated on 2072 B.S. Ashoj 3 (20 September 2015) by the historic Constituent Assembly, establishing Nepal as a federal democratic republic.",
        hints = listOf("Celebrated as National Constitution Day in Nepal", "Ashoj 3, 2072 B.S."),
        difficulty = "Easy",
        marks = 1,
        examGroup = "Group A",
        scoringRubric = listOf("1 Mark: Correct historic promulgation date stated."),
        modelSolution = "2072 B.S. Ashoj 3 (20 September 2015).",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 1,
        questionFormat = QuestionFormat.MCQ
    ),
    QuizQuestion(
        id = "see_q_soc_gB_1",
        subjectId = "see_g10_social",
        topic = "International Relations: UN Peacekeeping",
        type = QuestionType.MCQ,
        questionText = "Which fundamental principles guide Nepal's non-aligned foreign policy as enshrined in the Constitution?",
        options = listOf(
            "Monroe Doctrine and military pacts",
            "Panchasheel (Five Principles of Peaceful Coexistence) and UN Charter",
            "Unilateral economic sanctions and trade blocs",
            "Nuclear deterrence and territorial expansion"
        ),
        correctOptionIndex = 1,
        explanation = "Article 51 of Nepal's Constitution directs state policy based on the UN Charter, Non-Aligned Movement (NAM), and the Five Principles of Peaceful Coexistence (Panchasheel).",
        hints = listOf("Five Principles of Peaceful Coexistence", "Panchasheel and UN Charter"),
        difficulty = "Medium",
        marks = 2,
        examGroup = "Group B",
        scoringRubric = listOf(
            "1 Mark: Mention of Panchasheel principles.",
            "1 Mark: Reference to UN Charter and Non-Aligned Movement."
        ),
        modelSolution = "Panchasheel (Five Principles of Peaceful Coexistence) and the UN Charter.",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 2,
        questionFormat = QuestionFormat.SHORT_ANSWER
    ),

    // =========================================================================
    // 6. OPTIONAL I: ADDITIONAL MATHEMATICS (SEE GRADE 10)
    // =========================================================================
    QuizQuestion(
        id = "see_q_opt_gA_1",
        subjectId = "see_g10_opt_math",
        topic = "Functions: Composite Function",
        type = QuestionType.MCQ,
        questionText = "If f(x) = 2x + 3 and g(x) = x², what is the composite function (f ∘ g)(x)?",
        options = listOf("(2x + 3)²", "2x² + 3", "2x² + 6x", "4x² + 12x + 9"),
        correctOptionIndex = 1,
        explanation = "By definition of composite functions, (f ∘ g)(x) = f(g(x)). Here g(x) = x², so f(x²) = 2(x²) + 3 = 2x² + 3.",
        hints = listOf("Substitute g(x) into the variable x of f(x)", "f(x²) = 2x² + 3"),
        difficulty = "Easy",
        marks = 1,
        examGroup = "Group A",
        scoringRubric = listOf("1 Mark: Correct composite substitution and expression."),
        modelSolution = "(f ∘ g)(x) = f(x²) = 2x² + 3.",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 1,
        questionFormat = QuestionFormat.MCQ
    ),
    QuizQuestion(
        id = "see_q_opt_gC_1",
        subjectId = "see_g10_opt_math",
        topic = "Trigonometry: Multiple Angles",
        type = QuestionType.MCQ,
        questionText = "Which formula accurately expresses cos(2A) in terms of sin(A)?",
        options = listOf("2 sin²(A) - 1", "1 - 2 sin²(A)", "2 cos²(A) - 1", "cos²(A) + sin²(A)"),
        correctOptionIndex = 1,
        explanation = "cos(2A) = cos²(A) - sin²(A). Substituting cos²(A) = 1 - sin²(A) gives cos(2A) = 1 - sin²(A) - sin²(A) = 1 - 2 sin²(A).",
        hints = listOf("cos²A - sin²A substituted with (1 - sin²A)", "1 minus 2 sin squared A"),
        difficulty = "Hard",
        marks = 4,
        examGroup = "Group C",
        scoringRubric = listOf(
            "1 Mark: Statement of fundamental identity cos 2A = cos²A - sin²A.",
            "2 Marks: Derivation substituting cos²A = 1 - sin²A.",
            "1 Mark: Final identity cos 2A = 1 - 2 sin²A."
        ),
        modelSolution = "cos(2A) = cos²(A) - sin²(A) = (1 - sin²A) - sin²A = 1 - 2 sin²(A).",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 4,
        questionFormat = QuestionFormat.APPLICATION
    ),

    // =========================================================================
    // 7. OPTIONAL II: COMPUTER SCIENCE (SEE GRADE 10)
    // =========================================================================
    QuizQuestion(
        id = "see_q_cs_gA_1",
        subjectId = "see_g10_comp_sci",
        topic = "Networking: Topologies",
        type = QuestionType.MCQ,
        questionText = "Which network topology connects every computer to a central device such as a hub or switch?",
        options = listOf("Bus Topology", "Star Topology", "Ring Topology", "Mesh Topology"),
        correctOptionIndex = 1,
        explanation = "In a Star Topology, all nodes are connected via point-to-point cables to a central central device (Hub or Switch). If a single peripheral cable fails, other stations remain unaffected.",
        hints = listOf("Looks like a star with a central hub or switch", "Centralized connectivity"),
        difficulty = "Easy",
        marks = 1,
        examGroup = "Group A",
        scoringRubric = listOf("1 Mark: Correct identification of Star Topology."),
        modelSolution = "Star Topology connects all computers to a central hub/switch.",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 1,
        questionFormat = QuestionFormat.MCQ
    ),
    QuizQuestion(
        id = "see_q_cs_gC_1",
        subjectId = "see_g10_comp_sci",
        topic = "QBASIC: Modular Programming",
        type = QuestionType.MCQ,
        questionText = "In QBASIC modular programming, what is the key distinction between a SUB procedure and a FUNCTION procedure?",
        options = listOf(
            "SUB returns a value to the calling module; FUNCTION does not",
            "FUNCTION returns a single value under its name to the calling expression; SUB does not return a value under its name",
            "SUB can only be called once; FUNCTION can loop infinitely",
            "FUNCTION cannot accept arguments; SUB can"
        ),
        correctOptionIndex = 1,
        explanation = "A FUNCTION procedure returns a single calculated value through its function name and is invoked within an expression. A SUB procedure performs a block of tasks and is called with the CALL statement without returning a value under its name.",
        hints = listOf("FUNCTION returns a value, SUB performs tasks without returning a value under its name", "Think about how they are called: CALL SubName vs Var = FuncName()"),
        difficulty = "Hard",
        marks = 4,
        examGroup = "Group C",
        scoringRubric = listOf(
            "2 Marks: Statement that FUNCTION returns a value to its caller.",
            "2 Marks: Statement that SUB performs operations without returning a value under its name."
        ),
        modelSolution = "FUNCTION returns a value via its name; SUB performs actions without returning a value under its name.",
        curriculumCode = "NEPAL_SEE",
        difficultyLevel = 4,
        questionFormat = QuestionFormat.APPLICATION
    )
)
