
package com.miftahulqiraat.app.ui.tajweed

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.models.TajweedMcqQuestion
import com.miftahulqiraat.app.repository.TajweedQuestionRepository
import org.json.JSONArray

class TajweedChapterQuizFragment : Fragment() {

    private lateinit var repository: TajweedQuestionRepository

    private lateinit var questionCounter: TextView
    private lateinit var quizProgress: LinearProgressIndicator
    private lateinit var questionText: TextView
    private lateinit var feedbackCard: MaterialCardView
    private lateinit var feedbackTitle: TextView
    private lateinit var feedbackText: TextView
    private lateinit var nextButton: MaterialButton
    private lateinit var optionButtons: List<MaterialButton>

    private var ruleId = ""
    private var questions = listOf<ChapterQuizItem>()
    private var currentIndex = 0
    private var score = 0
    private var answered = false

    private var displayedUrdu: Boolean? = null
    private var lastAnswerCorrect: Boolean? = null

    private val mistakes = mutableListOf<String>()

    private data class QuizOption(
        val english: String,
        val urdu: String,
        val key: String
    ) {
        fun display(isUrdu: Boolean): String {
            return if (isUrdu) urdu.ifBlank { english } else english
        }
    }

    private data class ChapterQuizItem(
        val questionEnglish: String,
        val questionUrdu: String?,
        val arabicText: String?,
        val options: List<QuizOption>,
        val correctOptionIndex: Int,
        val correctAnswerEnglish: String,
        val correctAnswerUrdu: String?,
        val answerKey: String,
        val explanation: String
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_tajweed_chapter_quiz,
            container,
            false
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        questionCounter = view.findViewById(R.id.question_counter)
        quizProgress = view.findViewById(R.id.quiz_progress)
        questionText = view.findViewById(R.id.question_text)
        feedbackCard = view.findViewById(R.id.feedback_card)
        feedbackTitle = view.findViewById(R.id.feedback_title)
        feedbackText = view.findViewById(R.id.feedback_text)
        nextButton = view.findViewById(R.id.next_button)

        optionButtons = listOf(
            view.findViewById(R.id.option_0),
            view.findViewById(R.id.option_1),
            view.findViewById(R.id.option_2),
            view.findViewById(R.id.option_3)
        )

        view.findViewById<View>(R.id.back_button).setOnClickListener {
            findNavController().navigateUp()
        }

        nextButton.setOnClickListener {
            moveToNextQuestion()
        }

        repository = TajweedQuestionRepository(requireContext())

        ruleId = requireArguments()
            .getString("ruleId")
            .orEmpty()

        loadChapterQuestions()
    }

    override fun onResume() {
        super.onResume()

        if (questions.isNotEmpty() && currentIndex in questions.indices) {
            val currentLanguage = isUrduSelected()

            if (displayedUrdu != currentLanguage) {
                renderQuestion()
            }
        }
    }

    private fun isUrduSelected(): Boolean {
        return TajweedTextHelper.isUrdu(requireContext())
    }

    private fun loadChapterQuestions() {
        try {
            // Each chapter now contains only 5 conceptual MCQs.
            val mcqQuestions = repository
                .getConceptualMcqQuestions()
                .filter {
                    it.ruleId.equals(ruleId, ignoreCase = true)
                }
                .shuffled()
                .take(5)

            if (mcqQuestions.size < 5) {
                Toast.makeText(
                    requireContext(),
                    if (isUrduSelected()) {
                        "اس باب کے لیے کافی سوالات دستیاب نہیں ہیں۔"
                    } else {
                        "Not enough questions available for this chapter."
                    },
                    Toast.LENGTH_LONG
                ).show()

                findNavController().navigateUp()
                return
            }

            questions = mcqQuestions.map { mcqToItem(it) }

            currentIndex = 0
            score = 0
            mistakes.clear()
            answered = false

            quizProgress.max = questions.size
            quizProgress.setProgressCompat(0, false)

            feedbackCard.visibility = View.GONE
            nextButton.visibility = View.GONE

            showQuestion()

        } catch (e: Exception) {
            Toast.makeText(
                requireContext(),
                if (isUrduSelected()) {
                    "سوالات لوڈ نہیں ہو سکے: ${e.message}"
                } else {
                    "Unable to load chapter questions: ${e.message}"
                },
                Toast.LENGTH_LONG
            ).show()

            findNavController().navigateUp()
        }
    }

    private fun mcqToItem(
        item: TajweedMcqQuestion
    ): ChapterQuizItem {

        val options = listOf(
            QuizOption(
                english = item.optionA,
                urdu = item.optionAUr.orEmpty(),
                key = "A"
            ),
            QuizOption(
                english = item.optionB,
                urdu = item.optionBUr.orEmpty(),
                key = "B"
            ),
            QuizOption(
                english = item.optionC,
                urdu = item.optionCUr.orEmpty(),
                key = "C"
            ),
            QuizOption(
                english = item.optionD,
                urdu = item.optionDUr.orEmpty(),
                key = "D"
            )
        )

        val correctIndex = findMcqCorrectIndex(
            options = options,
            correctAnswer = item.correctAnswer,
            correctAnswerUr = item.correctAnswerUr,
            answerKey = item.answerKey
        )

        return ChapterQuizItem(
            questionEnglish = item.question,
            questionUrdu = item.questionUr,
            arabicText = null,
            options = options,
            correctOptionIndex = correctIndex,
            correctAnswerEnglish = item.correctAnswer,
            correctAnswerUrdu = item.correctAnswerUr,
            answerKey = item.answerKey,
            explanation = item.correctAnswer
        )
    }

    private fun findMcqCorrectIndex(
        options: List<QuizOption>,
        correctAnswer: String,
        correctAnswerUr: String?,
        answerKey: String
    ): Int {

        val normalizedKey = answerKey.trim().uppercase()

        val keyIndex = when (normalizedKey) {
            "A" -> 0
            "B" -> 1
            "C" -> 2
            "D" -> 3
            else -> -1
        }

        if (keyIndex >= 0) return keyIndex

        val englishIndex = options.indexOfFirst {
            it.english.trim().equals(
                correctAnswer.trim(),
                ignoreCase = true
            )
        }

        if (englishIndex >= 0) return englishIndex

        return options.indexOfFirst {
            it.urdu.isNotBlank() &&
                    it.urdu.trim() == correctAnswerUr?.trim()
        }
    }

    private fun showQuestion() {
        if (currentIndex >= questions.size) {
            finishQuiz()
            return
        }

        answered = false
        lastAnswerCorrect = null

        renderQuestion()
    }

    private fun renderQuestion() {
        if (currentIndex !in questions.indices) return

        val isUrdu = isUrduSelected()
        displayedUrdu = isUrdu

        val item = questions[currentIndex]

        questionCounter.text = if (isUrdu) {
            "سوال ${currentIndex + 1} از ${questions.size}"
        } else {
            "Question ${currentIndex + 1} of ${questions.size}"
        }

        quizProgress.setProgressCompat(currentIndex + 1, true)

        val displayedQuestion = if (isUrdu) {
            item.questionUrdu
                ?.takeIf { it.isNotBlank() }
                ?: item.questionEnglish
        } else {
            item.questionEnglish
        }

        questionText.text = if (!item.arabicText.isNullOrBlank()) {
            "$displayedQuestion\n\n${item.arabicText}"
        } else {
            displayedQuestion
        }

        questionText.textDirection = if (isUrdu) {
            View.TEXT_DIRECTION_RTL
        } else {
            View.TEXT_DIRECTION_LTR
        }

        optionButtons.forEachIndexed { index, button ->

            if (index < item.options.size) {
                button.visibility = View.VISIBLE
                button.text = item.options[index].display(isUrdu)

                button.textDirection = if (isUrdu) {
                    View.TEXT_DIRECTION_RTL
                } else {
                    View.TEXT_DIRECTION_LTR
                }

                button.isEnabled = !answered

                button.setOnClickListener {
                    checkAnswer(index)
                }

            } else {
                button.visibility = View.GONE
            }
        }

        if (item.options.size < 4) {
            Toast.makeText(
                requireContext(),
                if (isUrdu) {
                    "اس سوال میں چار جوابات دستیاب نہیں ہیں۔"
                } else {
                    "This question has fewer than four options. Please check the question bank."
                },
                Toast.LENGTH_LONG
            ).show()
        }

        if (answered) {
            showFeedback(item, isUrdu)
        } else {
            feedbackCard.visibility = View.GONE
            nextButton.visibility = View.GONE
        }
    }

    private fun checkAnswer(selectedIndex: Int) {
        if (answered) return

        val item = questions[currentIndex]

        if (selectedIndex !in item.options.indices) return

        answered = true

        val selectedOption = item.options[selectedIndex]
        val selectedAnswer = selectedOption.display(isUrduSelected())

        val correct = if (item.correctOptionIndex >= 0) {
            selectedIndex == item.correctOptionIndex
        } else {
            isCorrectAnswer(
                selectedAnswer = selectedAnswer,
                selectedLetter = ('A' + selectedIndex).toString(),
                correctAnswer = item.correctAnswerEnglish,
                correctAnswerUr = item.correctAnswerUrdu,
                answerKey = item.answerKey
            )
        }

        lastAnswerCorrect = correct

        if (correct) {
            score++
        } else {
            val isUrdu = isUrduSelected()
            val correctAnswer = getCorrectAnswerDisplay(item, isUrdu)

            mistakes.add(
                if (isUrdu) {
                    "سوال ${currentIndex + 1}: ${item.questionUrdu?.takeIf { it.isNotBlank() } ?: item.questionEnglish}\n" +
                            "آپ کا جواب: $selectedAnswer\n" +
                            "درست جواب: $correctAnswer"
                } else {
                    "Question ${currentIndex + 1}: ${item.questionEnglish}\n" +
                            "Your answer: $selectedAnswer\n" +
                            "Correct answer: $correctAnswer"
                }
            )
        }

        showFeedback(item, isUrduSelected())

        optionButtons.forEach {
            it.isEnabled = false
        }

        nextButton.visibility = View.VISIBLE

        nextButton.text = if (currentIndex == questions.lastIndex) {
            if (isUrduSelected()) "نتائج دیکھیں" else "View Results"
        } else {
            if (isUrduSelected()) "اگلا سوال" else "Next Question"
        }
    }

    private fun showFeedback(
        item: ChapterQuizItem,
        isUrdu: Boolean
    ) {
        val correct = lastAnswerCorrect ?: return

        feedbackCard.visibility = View.VISIBLE

        if (correct) {
            feedbackTitle.text = if (isUrdu) {
                "درست جواب!"
            } else {
                "Correct!"
            }

            feedbackText.text = if (isUrdu) {
                "شاباش! آپ کا جواب درست ہے۔"
            } else {
                "Well done. Your answer is correct."
            }

        } else {
            feedbackTitle.text = if (isUrdu) {
                "غلط جواب"
            } else {
                "Incorrect"
            }

            val correctAnswer = getCorrectAnswerDisplay(item, isUrdu)

            feedbackText.text = if (isUrdu) {
                "درست جواب: $correctAnswer"
            } else {
                "Correct answer: $correctAnswer"
            }
        }

        nextButton.visibility = View.VISIBLE

        nextButton.text = if (currentIndex == questions.lastIndex) {
            if (isUrdu) "نتائج دیکھیں" else "View Results"
        } else {
            if (isUrdu) "اگلا سوال" else "Next Question"
        }
    }

    private fun getCorrectAnswerDisplay(
        item: ChapterQuizItem,
        isUrdu: Boolean
    ): String {

        if (item.correctOptionIndex in item.options.indices) {
            return item.options[item.correctOptionIndex].display(isUrdu)
        }

        return if (isUrdu) {
            item.correctAnswerUrdu
                ?.takeIf { it.isNotBlank() }
                ?: item.correctAnswerEnglish
        } else {
            item.correctAnswerEnglish
        }
    }

    private fun isCorrectAnswer(
        selectedAnswer: String,
        selectedLetter: String,
        correctAnswer: String,
        correctAnswerUr: String?,
        answerKey: String
    ): Boolean {

        val selected = selectedAnswer.trim()
        val answer = correctAnswer.trim()
        val answerUr = correctAnswerUr?.trim().orEmpty()
        val key = answerKey.trim()

        return selected.equals(answer, ignoreCase = true) ||
                selected == answerUr ||
                selectedLetter.equals(answer, ignoreCase = true) ||
                selectedLetter.equals(key, ignoreCase = true) ||
                selected.equals(key, ignoreCase = true)
    }

    private fun moveToNextQuestion() {
        if (!answered) return

        currentIndex++

        if (currentIndex < questions.size) {
            showQuestion()
        } else {
            finishQuiz()
        }
    }

    private fun finishQuiz() {
        val mistakesJson = JSONArray()

        mistakes.forEach {
            mistakesJson.put(it)
        }

        val args = Bundle().apply {
            putString("ruleId", ruleId)
            putInt("score", score)
            putInt("total", questions.size)
            putString("mistakes", mistakesJson.toString())
        }

        findNavController().navigate(
            R.id.action_tajweedChapterQuizFragment_to_tajweedChapterResultFragment,
            args
        )
    }
}
