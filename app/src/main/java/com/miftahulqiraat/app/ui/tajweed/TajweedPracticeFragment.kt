package com.miftahulqiraat.app.ui.tajweed

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import android.util.Log
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.models.TajweedQuestion
import com.miftahulqiraat.app.models.TajweedMcqQuestion
import com.miftahulqiraat.app.repository.TajweedQuestionRepository
import com.miftahulqiraat.app.utils.LanguageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class TajweedPracticeFragment : Fragment() {

    private lateinit var repository: TajweedQuestionRepository

    private lateinit var modeSelectionLayout: View
    private lateinit var questionLayout: View
    private lateinit var resultLayout: View

    private lateinit var questionProgress: TextView
    private lateinit var questionText: TextView
    private lateinit var arabicExample: TextView
    private lateinit var answerOptions: RadioGroup
    private lateinit var answerFeedback: TextView
    private lateinit var finalScore: TextView
    private lateinit var checkAnswerButton: Button
    private lateinit var nextQuestionButton: Button
    private lateinit var aiAnalysisResult: TextView

    // Overall eight-rule progress views
    private lateinit var ruleProgressText: TextView
    private lateinit var ruleProgressBar: ProgressBar
    private lateinit var resultRuleProgressText: TextView
    private lateinit var resultRuleProgressBar: ProgressBar

    // Permanent learner progress card
    private lateinit var learnerLevelText: TextView
    private lateinit var learnerRulesText: TextView
    private lateinit var learnerAccuracyText: TextView
    private lateinit var learnerProgressMessage: TextView

    private val performancePreferences by lazy {
        requireContext().getSharedPreferences(
            PERFORMANCE_PREFS,
            Context.MODE_PRIVATE
        )
    }

    private data class PracticeQuestion(
        val id: String,
        val question: String,
        val questionUr: String?,
        val arabicText: String?,
        val targetStart: Int,
        val targetEnd: Int,
        val correctRule: String,
        val correctAnswer: String,
        val correctAnswerUr: String?,
        val optionA: String?,
        val optionB: String?,
        val optionC: String?,
        val optionD: String?,
        val optionAUr: String?,
        val optionBUr: String?,
        val optionCUr: String?,
        val optionDUr: String?,
        val answerKey: String
    )

    private var sessionQuestions = listOf<PracticeQuestion>()
    private var currentQuestionIndex = 0
    private var score = 0
    private var selectedMode = ""

    private fun isUrdu(): Boolean =
        LanguageManager.current() == LanguageManager.URDU

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(
        R.layout.fragment_tajweed_practice,
        container,
        false
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repository = TajweedQuestionRepository(requireContext())

        initializeViews(view)
        setupListeners(view)

        showModeSelection()
    }

    private fun initializeViews(view: View) {

        modeSelectionLayout =
            view.findViewById(R.id.mode_selection_layout)

        questionLayout =
            view.findViewById(R.id.question_layout)

        resultLayout =
            view.findViewById(R.id.result_layout)

        questionProgress =
            view.findViewById(R.id.question_progress)

        questionText =
            view.findViewById(R.id.question_text)

        arabicExample =
            view.findViewById(R.id.arabic_example)

        answerOptions =
            view.findViewById(R.id.answer_options)

        answerFeedback =
            view.findViewById(R.id.answer_feedback)

        finalScore =
            view.findViewById(R.id.final_score)

        checkAnswerButton =
            view.findViewById(R.id.check_answer_button)

        nextQuestionButton =
            view.findViewById(R.id.next_question_button)

        aiAnalysisResult =
            view.findViewById(R.id.ai_analysis_result)

        ruleProgressText =
            view.findViewById(R.id.rule_progress_text)

        ruleProgressBar =
            view.findViewById(R.id.rule_progress_bar)

        resultRuleProgressText =
            view.findViewById(R.id.result_rule_progress_text)

        resultRuleProgressBar =
            view.findViewById(R.id.result_rule_progress_bar)

        // Permanent learner progress card
        learnerLevelText =
            view.findViewById(R.id.learner_level_text)

        learnerRulesText =
            view.findViewById(R.id.learner_rules_text)

        learnerAccuracyText =
            view.findViewById(R.id.learner_accuracy_text)

        learnerProgressMessage =
            view.findViewById(R.id.learner_progress_message)
    }

    private fun setupListeners(view: View) {

        view.findViewById<View>(R.id.back_button)
            .setOnClickListener {
                findNavController().navigateUp()
            }

        view.findViewById<Button>(R.id.identification_button)
            .setOnClickListener {
                startPractice(
                    TajweedQuestionRepository.QUESTION_TYPE_IDENTIFICATION
                )
            }

        view.findViewById<Button>(R.id.mcq_button)
            .setOnClickListener {
                startPractice(
                    TajweedQuestionRepository.QUESTION_TYPE_MCQ
                )
            }

        checkAnswerButton.setOnClickListener {
            checkAnswer()
        }

        nextQuestionButton.setOnClickListener {
            moveToNextQuestion()
        }

        view.findViewById<Button>(R.id.return_to_modes_button)
            .setOnClickListener {
                showModeSelection()
            }
    }

    // ============================================================
    // PERMANENT LEARNER PROGRESS CARD
    // ============================================================

    private fun updateLearnerProgressCard() {

        val attempted = getAttemptedRuleCount()
        val averageAccuracy = calculateAverageAccuracy()

        val savedLevel = performancePreferences.getString(
            SAVED_LEARNER_LEVEL,
            null
        )

        val savedAverage = performancePreferences.getFloat(
            SAVED_LEARNER_AVERAGE,
            -1f
        )

        learnerRulesText.text = if (isUrdu()) {
            "مشق کیے گئے قواعد: $attempted / 8"
        } else {
            "Rules Practiced: $attempted / 8"
        }

        if (savedLevel != null) {

            val displayLevel = getLocalizedLevel(savedLevel)

            learnerLevelText.text = if (isUrdu()) {
                "آپ کی تجوید کی سطح: $displayLevel"
            } else {
                "Your Tajweed Level: $displayLevel"
            }

        } else {

            learnerLevelText.text = if (isUrdu()) {
                "آپ کی تجوید کی سطح: ابھی جانچی نہیں گئی"
            } else {
                "Your Tajweed Level: Not assessed yet"
            }
        }

        val accuracyToDisplay = if (savedAverage >= 0f) {
            savedAverage
        } else {
            averageAccuracy
        }

        learnerAccuracyText.text = if (accuracyToDisplay >= 0f) {

            val formatted = String.format(
                Locale.US,
                "%.2f",
                accuracyToDisplay
            )

            if (isUrdu()) {
                "اوسط درستگی: $formatted%"
            } else {
                "Average Accuracy: $formatted%"
            }

        } else {

            if (isUrdu()) {
                "اوسط درستگی: ابھی دستیاب نہیں"
            } else {
                "Average Accuracy: Not available yet"
            }
        }

        learnerProgressMessage.text = when {
            savedLevel != null -> {
                if (isUrdu()) {
                    "آپ کی AI جانچ مکمل ہو چکی ہے۔ مشق جاری رکھیں تاکہ اپنی کارکردگی بہتر بنا سکیں۔"
                } else {
                    "Your AI assessment is complete. Keep practicing to improve your performance."
                }
            }

            attempted == 0 -> {
                if (isUrdu()) {
                    "اپنی تجوید کی مشق شروع کریں اور آٹھوں قواعد کا احاطہ کریں۔"
                } else {
                    "Start practicing and cover all eight Tajweed rules to receive your AI-assessed level."
                }
            }

            attempted < TAJWEED_RULE_IDS.size -> {
                val remaining = TAJWEED_RULE_IDS.size - attempted

                if (isUrdu()) {
                    "AI جانچ کے لیے مزید $remaining قواعد کی مشق کریں۔"
                } else {
                    "Practice the remaining $remaining rules to receive your AI-assessed level."
                }
            }

            else -> {
                if (isUrdu()) {
                    "آپ کے AI تجزیے کی تیاری جاری ہے۔"
                } else {
                    "Your AI assessment is being prepared."
                }
            }
        }
    }

    private fun getLocalizedLevel(level: String): String {
        return if (isUrdu()) {
            when (level.lowercase()) {
                "beginner" -> "ابتدائی"
                "intermediate" -> "درمیانی"
                "advanced" -> "ماہر"
                else -> level
            }
        } else {
            level.replaceFirstChar {
                it.uppercase()
            }
        }
    }

    private fun calculateAverageAccuracy(): Float {

        val attemptedRules = TAJWEED_RULE_IDS.filter { ruleId ->
            performancePreferences.getInt(
                "${ruleId}_attempts",
                0
            ) > 0
        }

        if (attemptedRules.isEmpty()) {
            return -1f
        }

        val totalAccuracy = attemptedRules.sumOf { ruleId ->

            val attempts = performancePreferences.getInt(
                "${ruleId}_attempts",
                0
            )

            val correct = performancePreferences.getInt(
                "${ruleId}_correct",
                0
            )

            (correct.toDouble() / attempts.toDouble()) * 100.0
        }

        return (totalAccuracy / attemptedRules.size).toFloat()
    }

    // ============================================================
    // PRACTICE MODE SELECTION
    // ============================================================

    private fun showModeSelection() {

        modeSelectionLayout.visibility = View.VISIBLE
        questionLayout.visibility = View.GONE
        resultLayout.visibility = View.GONE

        // Refresh the permanent progress card whenever
        // the learner returns to the practice selection screen.
        updateLearnerProgressCard()
    }

    private fun startPractice(mode: String) {

        try {

            selectedMode = mode

            sessionQuestions = if (
                mode == TajweedQuestionRepository.QUESTION_TYPE_IDENTIFICATION
            ) {

                repository.getIdentificationQuestions().map {
                    it.toPracticeQuestion()
                }

            } else {

                repository.getConceptualMcqQuestions().map {
                    it.toPracticeQuestion()
                }

            }.shuffled().take(SESSION_SIZE)

            if (sessionQuestions.isEmpty()) {

                Toast.makeText(
                    requireContext(),
                    R.string.no_practice_questions,
                    Toast.LENGTH_LONG
                ).show()

                return
            }

            currentQuestionIndex = 0
            score = 0

            modeSelectionLayout.visibility = View.GONE
            resultLayout.visibility = View.GONE
            questionLayout.visibility = View.VISIBLE

            displayQuestion()

        } catch (exception: Exception) {

            Toast.makeText(
                requireContext(),
                getString(
                    R.string.question_bank_error,
                    exception.localizedMessage ?: "Unknown error"
                ),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun TajweedQuestion.toPracticeQuestion() = PracticeQuestion(
        id = questionId,
        question = question,
        questionUr = questionUr,
        arabicText = arabicText,
        targetStart = targetStart,
        targetEnd = targetEnd,
        correctRule = correctRule,
        correctAnswer = correctAnswer,
        correctAnswerUr = correctAnswerUr,
        optionA = optionA,
        optionB = optionB,
        optionC = optionC,
        optionD = optionD,
        optionAUr = optionAUr,
        optionBUr = optionBUr,
        optionCUr = optionCUr,
        optionDUr = optionDUr,
        answerKey = answerKey
    )

    private fun TajweedMcqQuestion.toPracticeQuestion() = PracticeQuestion(
        id = questionId,
        question = question,
        questionUr = questionUr,
        arabicText = null,
        targetStart = 0,
        targetEnd = 0,
        correctRule = ruleId,
        correctAnswer = correctAnswer,
        correctAnswerUr = correctAnswerUr,
        optionA = optionA,
        optionB = optionB,
        optionC = optionC,
        optionD = optionD,
        optionAUr = optionAUr,
        optionBUr = optionBUr,
        optionCUr = optionCUr,
        optionDUr = optionDUr,
        answerKey = answerKey
    )

    // ============================================================
    // DISPLAY QUESTIONS
    // ============================================================

    private fun displayQuestion() {

        if (currentQuestionIndex >= sessionQuestions.size) {
            showResults()
            return
        }

        val q = sessionQuestions[currentQuestionIndex]

        updateQuestionRuleProgress()

        questionProgress.text = getString(
            R.string.question_progress,
            currentQuestionIndex + 1,
            sessionQuestions.size
        )

        questionText.text =
            if (isUrdu()) q.questionUr ?: q.question else q.question

        if (
            selectedMode ==
            TajweedQuestionRepository.QUESTION_TYPE_IDENTIFICATION
        ) {

            arabicExample.visibility = View.VISIBLE
            displayHighlightedArabic(q)

        } else {

            arabicExample.text = ""
            arabicExample.visibility = View.GONE
        }

        answerOptions.removeAllViews()
        answerOptions.clearCheck()

        answerFeedback.visibility = View.GONE
        checkAnswerButton.visibility = View.VISIBLE
        nextQuestionButton.visibility = View.GONE

        addAnswerOptions(q)
        setAnswerOptionsEnabled(true)
    }

    // Displays Arabic text while highlighting the complete target word.
    private fun displayHighlightedArabic(q: PracticeQuestion) {

        val arabic = q.arabicText.orEmpty()

        if (arabic.isEmpty()) {
            arabicExample.text = ""
            return
        }

        val spannable = SpannableString(arabic)

        val codePointCount =
            arabic.codePointCount(0, arabic.length)

        if (
            q.targetStart >= 0 &&
            q.targetEnd > q.targetStart &&
            q.targetEnd <= codePointCount
        ) {

            var start = arabic.offsetByCodePoints(
                0,
                q.targetStart
            )

            var end = arabic.offsetByCodePoints(
                0,
                q.targetEnd
            )

            while (
                start > 0 &&
                !arabic[start - 1].isWhitespace()
            ) {
                start--
            }

            while (
                end < arabic.length &&
                !arabic[end].isWhitespace()
            ) {
                end++
            }

            spannable.setSpan(
                BackgroundColorSpan(
                    Color.parseColor("#FFE49A")
                ),
                start,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )

            spannable.setSpan(
                ForegroundColorSpan(
                    Color.parseColor("#8A4B08")
                ),
                start,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        arabicExample.text = spannable
    }

    // ============================================================
    // ANSWER OPTIONS
    // ============================================================

    private fun addAnswerOptions(q: PracticeQuestion) {

        if (
            selectedMode ==
            TajweedQuestionRepository.QUESTION_TYPE_IDENTIFICATION
        ) {

            val rules = listOf(
                "ikhfa" to "اخفاء",
                "iqlab" to "اقلاب",
                "idghaam_no_ghunnah" to "ادغام بغیر غنہ",
                "idghaam_ghunnah" to "ادغام مع الغنہ",
                "ikhfa_shafawi" to "اخفاء شفوی",
                "idghaam_shafawi" to "ادغام شفوی",
                "ghunnah" to "غنہ",
                "qalqalah" to "قلقلہ"
            )

            rules.forEach { (id, urdu) ->

                val english = ruleDisplayName(id)

                addRadioOption(
                    if (isUrdu()) urdu else english,
                    id
                )
            }

        } else {

            val options = listOf(
                Triple("A", q.optionA, q.optionAUr),
                Triple("B", q.optionB, q.optionBUr),
                Triple("C", q.optionC, q.optionCUr),
                Triple("D", q.optionD, q.optionDUr)
            )

            options.forEach { (key, english, urdu) ->

                if (!english.isNullOrBlank()) {

                    addRadioOption(
                        if (isUrdu()) urdu ?: english else english,
                        key
                    )
                }
            }
        }
    }

    private fun addRadioOption(label: String, value: String) {

        val radio = RadioButton(requireContext()).apply {

            id = View.generateViewId()
            text = label
            tag = value
            textSize = 16f

            setTextColor(
                Color.parseColor("#263B35")
            )

            setPadding(8, 12, 8, 12)
        }

        answerOptions.addView(radio)
    }

    // Retrieves the correct option using the answer key.
    private fun getCorrectMcqAnswer(q: PracticeQuestion): String {

        return if (isUrdu()) {

            when (q.answerKey.trim().uppercase()) {

                "A" -> q.optionAUr ?: q.optionA.orEmpty()
                "B" -> q.optionBUr ?: q.optionB.orEmpty()
                "C" -> q.optionCUr ?: q.optionC.orEmpty()
                "D" -> q.optionDUr ?: q.optionD.orEmpty()

                else -> q.correctAnswerUr ?: q.correctAnswer
            }

        } else {

            when (q.answerKey.trim().uppercase()) {

                "A" -> q.optionA.orEmpty()
                "B" -> q.optionB.orEmpty()
                "C" -> q.optionC.orEmpty()
                "D" -> q.optionD.orEmpty()

                else -> q.correctAnswer
            }
        }
    }

    // ============================================================
    // CHECK ANSWERS
    // ============================================================

    private fun checkAnswer() {

        val selectedId = answerOptions.checkedRadioButtonId

        if (selectedId == -1) {

            Toast.makeText(
                requireContext(),
                R.string.select_answer_first,
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val selected = answerOptions
            .findViewById<RadioButton>(selectedId)
            .tag.toString()

        val q = sessionQuestions[currentQuestionIndex]

        val correct = if (
            selectedMode ==
            TajweedQuestionRepository.QUESTION_TYPE_IDENTIFICATION
        ) {

            selected.equals(
                q.correctRule,
                ignoreCase = true
            )

        } else {

            selected.equals(
                q.answerKey.trim(),
                ignoreCase = true
            )
        }

        // Save the answer against its corresponding Tajweed rule.
        recordRuleAnswer(q.correctRule, correct)

        // Update progress immediately after answering.
        updateQuestionRuleProgress()

        if (correct) {

            score++

            answerFeedback.text =
                getString(R.string.correct_answer_message)

            answerFeedback.setTextColor(
                Color.parseColor("#237A45")
            )

        } else {

            val answer = if (
                selectedMode ==
                TajweedQuestionRepository.QUESTION_TYPE_IDENTIFICATION
            ) {

                ruleDisplayName(
                    q.correctRule,
                    isUrdu()
                )

            } else {

                getCorrectMcqAnswer(q)
            }

            answerFeedback.text = getString(
                R.string.incorrect_answer_message,
                answer
            )

            answerFeedback.setTextColor(
                Color.parseColor("#B3261E")
            )
        }

        answerFeedback.visibility = View.VISIBLE

        setAnswerOptionsEnabled(false)

        checkAnswerButton.visibility = View.GONE
        nextQuestionButton.visibility = View.VISIBLE
    }

    // ============================================================
    // K-MEANS: CUMULATIVE RULE PERFORMANCE TRACKING
    // ============================================================

    private fun recordRuleAnswer(
        ruleId: String,
        correct: Boolean
    ) {

        val normalizedRule = ruleId.trim().lowercase()

        if (normalizedRule !in TAJWEED_RULE_IDS) {
            return
        }

        val attemptsKey = "${normalizedRule}_attempts"
        val correctKey = "${normalizedRule}_correct"

        val previousAttempts = performancePreferences.getInt(
            attemptsKey,
            0
        )

        val previousCorrect = performancePreferences.getInt(
            correctKey,
            0
        )

        performancePreferences.edit()
            .putInt(
                attemptsKey,
                previousAttempts + 1
            )
            .putInt(
                correctKey,
                previousCorrect + if (correct) 1 else 0
            )
            .apply()
    }

    private fun hasAttemptedAllRules(): Boolean {

        return TAJWEED_RULE_IDS.all { ruleId ->

            performancePreferences.getInt(
                "${ruleId}_attempts",
                0
            ) > 0
        }
    }

    private fun getAttemptedRuleCount(): Int {

        return TAJWEED_RULE_IDS.count { ruleId ->

            performancePreferences.getInt(
                "${ruleId}_attempts",
                0
            ) > 0
        }
    }

    // Updates progress during practice.
    private fun updateQuestionRuleProgress() {

        val attempted = getAttemptedRuleCount()
        val remaining = TAJWEED_RULE_IDS.size - attempted

        ruleProgressText.text = if (isUrdu()) {

            "قواعد کی مشق: $attempted/8  |  باقی: $remaining"

        } else {

            "Tajweed Rules Covered: $attempted/8  |  Remaining: $remaining"
        }

        ruleProgressBar.progress = attempted
    }

    // Updates progress on the results screen.
    private fun updateResultRuleProgress() {

        val attempted = getAttemptedRuleCount()
        val remaining = TAJWEED_RULE_IDS.size - attempted

        resultRuleProgressText.text = if (isUrdu()) {

            "مشق کیے گئے قواعد: $attempted/8  |  باقی: $remaining"

        } else {

            "Rules Covered: $attempted/8  |  Remaining: $remaining"
        }

        resultRuleProgressBar.progress = attempted
    }

    // Creates the eight accuracy values required by KMeans.
    private fun getKMeansAccuracyInput(): Map<String, Float>? {

        if (!hasAttemptedAllRules()) {
            return null
        }

        val accuracyInput = linkedMapOf<String, Float>()

        KMEANS_FEATURE_MAPPING.forEach { (ruleId, apiFeature) ->

            val attempts = performancePreferences.getInt(
                "${ruleId}_attempts",
                0
            )

            val correct = performancePreferences.getInt(
                "${ruleId}_correct",
                0
            )

            if (attempts == 0) {
                return null
            }

            val accuracy =
                (correct.toFloat() / attempts.toFloat()) * 100f

            accuracyInput[apiFeature] = String.format(
                Locale.US,
                "%.2f",
                accuracy
            ).toFloat()
        }

        return accuracyInput
    }

    // ============================================================
    // TAJWEED RULE DISPLAY NAMES
    // ============================================================

    private fun ruleDisplayName(
        ruleId: String,
        urdu: Boolean = false
    ): String {

        return if (urdu) {

            when (ruleId.lowercase()) {

                "ikhfa" -> "اخفاء"
                "iqlab" -> "اقلاب"
                "idghaam_no_ghunnah" -> "ادغام بغیر غنہ"
                "idghaam_ghunnah" -> "ادغام مع الغنہ"
                "ikhfa_shafawi" -> "اخفاء شفوی"
                "idghaam_shafawi" -> "ادغام شفوی"
                "ghunnah" -> "غنہ"
                "qalqalah" -> "قلقلہ"

                else -> ruleId
            }

        } else {

            when (ruleId.lowercase()) {

                "ikhfa" -> "Ikhfa"
                "iqlab" -> "Iqlab"
                "idghaam_no_ghunnah" -> "Idghaam without Ghunnah"
                "idghaam_ghunnah" -> "Idghaam with Ghunnah"
                "ikhfa_shafawi" -> "Ikhfa Shafawi"
                "idghaam_shafawi" -> "Idghaam Shafawi"
                "ghunnah" -> "Ghunnah"
                "qalqalah" -> "Qalqalah"

                else -> ruleId
            }
        }
    }

    private fun setAnswerOptionsEnabled(enabled: Boolean) {

        for (i in 0 until answerOptions.childCount) {
            answerOptions.getChildAt(i).isEnabled = enabled
        }
    }

    private fun moveToNextQuestion() {

        currentQuestionIndex++
        displayQuestion()
    }

    // ============================================================
    // SESSION RESULTS
    // ============================================================

    private fun showResults() {

        questionLayout.visibility = View.GONE
        modeSelectionLayout.visibility = View.GONE
        resultLayout.visibility = View.VISIBLE

        finalScore.text = getString(
            R.string.final_practice_score,
            score,
            sessionQuestions.size
        )

        updateResultRuleProgress()

        aiAnalysisResult.visibility = View.VISIBLE

        val accuracyInput = getKMeansAccuracyInput()

        if (accuracyInput != null) {

            sendLearnerPerformanceToApi(accuracyInput)

        } else {

            val remaining =
                TAJWEED_RULE_IDS.size - getAttemptedRuleCount()

            aiAnalysisResult.text = if (isUrdu()) {

                "KMeans تجزیے کے لیے باقی $remaining قواعد کی مشق مکمل کریں۔"

            } else {

                "Practice questions covering the remaining $remaining rules to receive your AI learner-level assessment."
            }
        }
    }

    // ============================================================
    // K-MEANS: SEND PERFORMANCE TO FASTAPI
    // ============================================================

    private fun sendLearnerPerformanceToApi(
        accuracyInput: Map<String, Float>
    ) {

        aiAnalysisResult.visibility = View.VISIBLE

        aiAnalysisResult.text = if (isUrdu()) {

            "آپ کی کارکردگی کا AI تجزیہ کیا جا رہا ہے..."

        } else {

            "Analyzing your learning performance..."
        }

        viewLifecycleOwner.lifecycleScope.launch {

            try {

                val result = withContext(Dispatchers.IO) {

                    val jsonBody = JSONObject()

                    accuracyInput.forEach { (key, value) ->
                        jsonBody.put(key, value.toDouble())
                    }

                    val connection = URL(KMEANS_API_URL)
                        .openConnection() as HttpURLConnection

                    try {

                        connection.requestMethod = "POST"
                        connection.connectTimeout = 15000
                        connection.readTimeout = 15000
                        connection.doOutput = true

                        connection.setRequestProperty(
                            "Content-Type",
                            "application/json"
                        )

                        connection.setRequestProperty(
                            "Accept",
                            "application/json"
                        )

                        connection.outputStream.use { output ->

                            output.write(
                                jsonBody.toString()
                                    .toByteArray(Charsets.UTF_8)
                            )
                        }

                        val responseCode = connection.responseCode

                        val responseText =
                            if (responseCode in 200..299) {

                                connection.inputStream
                                    .bufferedReader()
                                    .use { it.readText() }

                            } else {

                                connection.errorStream
                                    ?.bufferedReader()
                                    ?.use { it.readText() }
                                    ?: "HTTP error $responseCode"
                            }

                        if (responseCode !in 200..299) {
                            throw Exception(responseText)
                        }

                        val response = JSONObject(responseText)

                        if (!response.optBoolean("success", false)) {

                            throw Exception(
                                response.optString(
                                    "message",
                                    "AI analysis failed"
                                )
                            )
                        }

                        val level =
                            response.getString("learner_level")

                        val averageAccuracy =
                            response.getDouble("average_accuracy")

                        val cluster =
                            response.getInt("cluster")

                        Triple(
                            level,
                            averageAccuracy,
                            cluster
                        )

                    } finally {

                        connection.disconnect()
                    }
                }

                val level = result.first
                val averageAccuracy = result.second
                val cluster = result.third

                // Save the successful KMeans assessment locally.
                performancePreferences.edit()
                    .putString(
                        SAVED_LEARNER_LEVEL,
                        level
                    )
                    .putFloat(
                        SAVED_LEARNER_AVERAGE,
                        averageAccuracy.toFloat()
                    )
                    .apply()

                val displayLevel = getLocalizedLevel(level)

                val formattedAccuracy = String.format(
                    Locale.US,
                    "%.2f",
                    averageAccuracy
                )

                aiAnalysisResult.text = if (isUrdu()) {

                    "آپ کی تجوید کی سطح: $displayLevel\n" +
                            "اوسط درستگی: $formattedAccuracy%"

                } else {

                    "Your Tajweed Level: $displayLevel\n" +
                            "Average Accuracy: $formattedAccuracy%"
                }

                // Refresh the permanent card with the new prediction.
                updateLearnerProgressCard()

                Log.d(
                    "KMeansAPI",
                    "Prediction successful: $level, cluster: $cluster, accuracy: $averageAccuracy"
                )

            } catch (exception: Exception) {

                Log.e(
                    "KMeansAPI",
                    "Learner analysis failed",
                    exception
                )

                if (isAdded) {

                    aiAnalysisResult.text = if (isUrdu()) {

                        "AI تجزیہ دستیاب نہیں۔ براہ کرم سرور کا کنکشن چیک کریں۔"

                    } else {

                        "AI analysis unavailable. Please check the server connection."
                    }

                    // Keep any previous successful assessment on the card.
                    updateLearnerProgressCard()
                }
            }
        }
    }

    // ============================================================
    // COMPANION OBJECT
    // ============================================================

    companion object {

        private const val SESSION_SIZE = 10

        private const val PERFORMANCE_PREFS =
            "tajweed_rule_performance"

        private const val SAVED_LEARNER_LEVEL =
            "saved_learner_level"

        private const val SAVED_LEARNER_AVERAGE =
            "saved_learner_average"

        private const val KMEANS_API_URL =
            "https://miftah-ul-qiraat.vercel.app/predict/learner-level"

        private val TAJWEED_RULE_IDS = listOf(
            "ikhfa",
            "iqlab",
            "idghaam_no_ghunnah",
            "idghaam_ghunnah",
            "ikhfa_shafawi",
            "idghaam_shafawi",
            "ghunnah",
            "qalqalah"
        )

        // Names and order match the FastAPI LearnerInput model.
        private val KMEANS_FEATURE_MAPPING = linkedMapOf(
            "ikhfa" to "Ikhfa_Accuracy",
            "iqlab" to "Iqlab_Accuracy",
            "idghaam_no_ghunnah" to "Idghaam_No_Ghunnah_Accuracy",
            "idghaam_ghunnah" to "Idghaam_Ghunnah_Accuracy",
            "ikhfa_shafawi" to "Ikhfa_Shafawi_Accuracy",
            "idghaam_shafawi" to "Idghaam_Shafawi_Accuracy",
            "ghunnah" to "Ghunnah_Accuracy",
            "qalqalah" to "Qalqalah_Accuracy"
        )
    }
}