package com.miftahulqiraat.app.repository

import android.content.Context
import com.miftahulqiraat.app.models.TajweedQuestion
import com.miftahulqiraat.app.models.TajweedMcqQuestion
import org.json.JSONObject

class TajweedQuestionRepository(private val context: Context) {

    private var cachedQuestions: List<TajweedQuestion>? = null
    private var cachedMcqQuestions: List<TajweedMcqQuestion>? = null

    fun loadQuestions(): List<TajweedQuestion> {
        cachedQuestions?.let { return it }

        val json = context.assets.open("question_bank.json")
            .bufferedReader(Charsets.UTF_8).use { it.readText() }
        val array = JSONObject(json).getJSONArray("questions")

        val result = buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                add(
                    TajweedQuestion(
                        questionId = item.optString("Question_ID"),
                        sourceExampleId = item.optString("Source_Example_ID"),
                        surah = item.optInt("Surah"),
                        ayah = item.optInt("Ayah"),
                        arabicText = item.optString("Arabic_Text"),
                        targetStart = item.optInt("Target_Start"),
                        targetEnd = item.optInt("Target_End"),
                        correctRule = item.optString("Correct_Rule"),
                        correctAnswer = item.optString("Correct_Answer"),
                        questionType = item.optString("Question_Type"),
                        question = item.optString("Question"),
                        optionA = item.optNullableString("Option_A"),
                        optionB = item.optNullableString("Option_B"),
                        optionC = item.optNullableString("Option_C"),
                        optionD = item.optNullableString("Option_D"),
                        answerKey = item.optString("Answer_Key"),
                        questionUr = item.optNullableString("Question_UR"),
                        correctAnswerUr = item.optNullableString("Correct_Answer_UR"),
                        optionAUr = item.optNullableString("Option_A_UR"),
                        optionBUr = item.optNullableString("Option_B_UR"),
                        optionCUr = item.optNullableString("Option_C_UR"),
                        optionDUr = item.optNullableString("Option_D_UR")
                    )
                )
            }
        }
        cachedQuestions = result
        return result
    }

    fun loadMcqQuestions(): List<TajweedMcqQuestion> {
        cachedMcqQuestions?.let { return it }

        val json = context.assets.open("tajweed_mcq_bank.json")
            .bufferedReader(Charsets.UTF_8).use { it.readText() }
        val array = JSONObject(json).getJSONArray("questions")

        val result = buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                add(
                    TajweedMcqQuestion(
                        questionId = item.optString("questionId"),
                        ruleId = item.optString("ruleId"),
                        ruleName = item.optString("ruleName"),
                        questionType = item.optString("questionType"),
                        question = item.optString("question"),
                        optionA = item.optString("optionA"),
                        optionB = item.optString("optionB"),
                        optionC = item.optString("optionC"),
                        optionD = item.optString("optionD"),
                        correctAnswer = item.optString("correctAnswer"),
                        answerKey = item.optString("answerKey"),
                        questionUr = item.optNullableString("questionUr"),
                        optionAUr = item.optNullableString("optionA_ur"),
                        optionBUr = item.optNullableString("optionB_ur"),
                        optionCUr = item.optNullableString("optionC_ur"),
                        optionDUr = item.optNullableString("optionD_ur"),
                        correctAnswerUr = item.optNullableString("correctAnswerUr"),
                        ruleNameUr = item.optNullableString("ruleNameUr")
                    )
                )
            }
        }
        cachedMcqQuestions = result
        return result
    }

    fun getIdentificationQuestions(): List<TajweedQuestion> =
        loadQuestions().filter {
            it.questionType == QUESTION_TYPE_IDENTIFICATION
        }

    fun getConceptualMcqQuestions(): List<TajweedMcqQuestion> =
        loadMcqQuestions()

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).takeIf { it.isNotBlank() }
    }

    companion object {
        const val QUESTION_TYPE_IDENTIFICATION = "Rule Identification"
        const val QUESTION_TYPE_MCQ = "MCQ"
    }
}
