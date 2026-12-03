package com.example

import com.example.data.model.COMPREHENSIVE_SEED_QUESTIONS
import com.example.data.model.NEPAL_SEE_SEED_QUESTIONS
import com.example.data.model.isNearDuplicatePrompt
import com.example.data.model.normalizedPromptHash
import com.example.data.model.selectQuestionsWithDifferentTopics
import com.example.data.model.selectStrictlyUnseenQuestions
import com.example.data.model.withZigzaggedOptions
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testQuizOptionsAreZigzaggedAndNotStuckAtFirstOption() {
    val sampleQuestions = COMPREHENSIVE_SEED_QUESTIONS.take(6)
    val zigzagged = sampleQuestions.withZigzaggedOptions()

    assertEquals(sampleQuestions.size, zigzagged.size)

    val correctIndices = mutableListOf<Int>()
    for (i in sampleQuestions.indices) {
      val original = sampleQuestions[i]
      val modified = zigzagged[i]

      val originalCorrectAnswerText = original.options[original.correctOptionIndex]
      assertEquals(originalCorrectAnswerText, modified.options[modified.correctOptionIndex])

      correctIndices.add(modified.correctOptionIndex)
    }

    assertTrue("Indices should be varied and zigzagged across options", correctIndices.distinct().size > 1)
    assertTrue("At least some questions should have correct answers at indices other than 0", correctIndices.any { it != 0 })
  }

  @Test
  fun testSelectQuestionsWithDifferentTopics() {
    val pool = COMPREHENSIVE_SEED_QUESTIONS
    val selected = selectQuestionsWithDifferentTopics(pool, count = 5)

    assertEquals(5, selected.size)
    val topics = selected.map { it.topic }
    assertEquals("All selected questions should have distinct topics", 5, topics.distinct().size)

    val round1Ids = selected.map { it.id }.toSet()
    val round1Topics = topics.toSet()

    val round2 = selectQuestionsWithDifferentTopics(
      pool = pool,
      count = 5,
      excludeIds = round1Ids,
      excludeTopics = round1Topics
    )

    assertEquals(5, round2.size)
    val round2Topics = round2.map { it.topic }
    assertEquals("Round 2 should also select distinct topics", 5, round2Topics.distinct().size)
    assertTrue("Round 2 questions should not overlap with Round 1", round2.none { it.id in round1Ids })
  }

  @Test
  fun testSelectStrictlyUnseenQuestionsNeverRecyclesSeenQuestions() {
    val nepaliPool = NEPAL_SEE_SEED_QUESTIONS.filter { it.subjectId == "see_g10_nepali" }
    val seenHashes = nepaliPool.map { it.normalizedPromptHash() }.toSet()

    val next = selectStrictlyUnseenQuestions(
      pool = nepaliPool,
      count = 5,
      excludeIds = emptySet(),
      excludeHashes = seenHashes
    )

    assertTrue("Strictly unseen selector must return empty rather than recycling seen questions", next.isEmpty())
  }

  @Test
  fun testNearDuplicatePromptDetectionAndDevanagariSupport() {
    val recent = listOf(
      "In a survey of 120 SEE students, 70 like Mathematics, 55 like Science, and 15 like neither subject. How many students like both?",
      "'परिश्रमी विद्यार्थीहरू सधैँ सफल हुन्छन्।' यस वाक्यमा 'परिश्रमी' कुन पदवर्ग हो?"
    )

    val numberSwapped = "In a survey of 200 SEE students, 110 like Mathematics, 95 like Science, and 25 like neither subject. How many students like both?"
    assertTrue("Number-swapped survey duplicate should be detected", isNearDuplicatePrompt(numberSwapped, recent))

    val distinctMath = "Find the curved surface area and total surface area of a right circular cone of radius 7 cm and height 24 cm."
    assertFalse("Distinct mensuration prompt should not be flagged as duplicate", isNearDuplicatePrompt(distinctMath, recent))

    val distinctNepali = "'दिदीले मिठो गीत गाउनुभयो।' यस वाक्यलाई कर्मवाच्यमा परिवर्तन गर्दा कुन वाक्य सही हुन्छ?"
    assertFalse("Distinct Nepali grammar prompt should not be flagged as duplicate", isNearDuplicatePrompt(distinctNepali, recent))
  }
}

