
package com.miftahulqiraat.app.ui.tajweed

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.content.Context
import androidx.fragment.app.Fragment
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.miftahulqiraat.app.R
import org.json.JSONArray

class TajweedChapterResultFragment : Fragment() {

    private var ruleId = ""
    private var score = 0
    private var total = 5

    companion object {
        private const val TOTAL_CHAPTERS = 8
        private const val PASS_PERCENT = 70
        private const val PREFS_NAME = "progress_store"
        private const val COMPLETED_RULES_KEY = "tajweed_completed_rules"
        private const val PROGRESS_KEY = "module_TAJWEED"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_tajweed_chapter_result,
            container,
            false
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ruleId = requireArguments().getString("ruleId").orEmpty()
        score = requireArguments().getInt("score")
        total = requireArguments().getInt("total", 5)

        val isUrdu = TajweedTextHelper.isUrdu(requireContext())

        val backButton = view.findViewById<View>(R.id.back_button)
        val titleText = view.findViewById<TextView>(R.id.title_text)
        val scoreText = view.findViewById<TextView>(R.id.score_text)
        val messageText = view.findViewById<TextView>(R.id.message_text)
        val mistakesTitle = view.findViewById<TextView>(R.id.mistakes_title)
        val mistakesList = view.findViewById<TextView>(R.id.mistakes_list)

        val primaryButton =
            view.findViewById<Button>(R.id.primary_button)

        val secondaryButton =
            view.findViewById<Button>(R.id.secondary_button)

        val percentage = if (total > 0) {
            (score * 100) / total
        } else {
            0
        }

        val passed = percentage >= PASS_PERCENT

        displayResults(
            titleText = titleText,
            scoreText = scoreText,
            messageText = messageText,
            mistakesTitle = mistakesTitle,
            mistakesList = mistakesList,
            percentage = percentage,
            passed = passed,
            isUrdu = isUrdu
        )

        if (isUrdu) {
            primaryButton.text = if (passed) {
                "تجوید کے قواعد پر واپس جائیں"
            } else {
                "واپس جائیں"
            }

            secondaryButton.text = "دوبارہ کوشش کریں"
        } else {
            primaryButton.text = if (passed) {
                "Back to Tajweed Rules"
            } else {
                "Back"
            }

            secondaryButton.text = "Try Again"
        }

        applyLanguageDirection(
            isUrdu,
            titleText,
            scoreText,
            messageText,
            mistakesTitle,
            mistakesList,
            primaryButton,
            secondaryButton
        )

        // The result screen remains visible until the learner chooses an action.
        backButton.setOnClickListener {
            if (passed) {
                returnToRules()
            } else {
                findNavController().navigateUp()
            }
        }

        primaryButton.setOnClickListener {
            if (passed) {
                returnToRules()
            } else {
                findNavController().navigateUp()
            }
        }

        secondaryButton.setOnClickListener {
            val args = Bundle().apply {
                putString("ruleId", ruleId)
            }

            findNavController().navigate(
                R.id.tajweedChapterQuizFragment,
                args
            )
        }
    }

    private fun applyLanguageDirection(
        isUrdu: Boolean,
        vararg textViews: TextView
    ) {
        textViews.forEach { textView ->

            if (isUrdu) {
                textView.textDirection = View.TEXT_DIRECTION_RTL
                textView.textAlignment = View.TEXT_ALIGNMENT_VIEW_START

                TajweedTextHelper.applyUrduStyle(
                    textView,
                    lineSpacing = 1.0f
                )
            } else {
                textView.textDirection = View.TEXT_DIRECTION_FIRST_STRONG_LTR
                textView.textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            }
        }
    }

    private fun returnToRules() {
        val navController = findNavController()

        // First try returning to the existing rules-list destination.
        val returnedToExistingRules = navController.popBackStack(
            R.id.tajweedRulesFragment,
            false
        )

        if (!returnedToExistingRules) {
            // If the rules screen is not in the back stack,
            // remove this result screen and open the rules screen directly.
            val navOptions = NavOptions.Builder()
                .setPopUpTo(
                    R.id.tajweedChapterResultFragment,
                    true
                )
                .setLaunchSingleTop(true)
                .build()

            navController.navigate(
                R.id.tajweedRulesFragment,
                null,
                navOptions
            )
        }
    }

    private fun saveChapterProgress(percentage: Int) {
        if (percentage < PASS_PERCENT || ruleId.isBlank()) {
            return
        }

        val prefs = requireContext().getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        val completedRules = prefs
            .getStringSet(COMPLETED_RULES_KEY, emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()

        completedRules.add(ruleId)

        val completedCount = completedRules
            .size
            .coerceAtMost(TOTAL_CHAPTERS)

        val progress = (
                completedCount * 100f / TOTAL_CHAPTERS
                ).toInt().coerceIn(0, 100)

        prefs.edit()
            .putStringSet(COMPLETED_RULES_KEY, completedRules)
            .putInt("tajweed_score_$ruleId", percentage)
            .putInt(PROGRESS_KEY, progress)
            .apply()
    }

    private fun displayResults(
        titleText: TextView,
        scoreText: TextView,
        messageText: TextView,
        mistakesTitle: TextView,
        mistakesList: TextView,
        percentage: Int,
        passed: Boolean,
        isUrdu: Boolean
    ) {

        // Save progress and the latest score only when this chapter is passed.
        if (passed) {
            saveChapterProgress(percentage)
        }

        if (isUrdu) {

            titleText.text = if (passed) {
                "باب مکمل ہوگیا!"
            } else {
                "مشق جاری رکھیں!"
            }

            scoreText.text = "$score / $total"

            messageText.text = if (passed) {
                "بہت خوب! آپ نے یہ باب $percentage٪ نمبروں کے ساتھ کامیابی سے مکمل کر لیا ہے۔"
            } else {
                "آپ کے نمبر $percentage٪ ہیں۔ کامیابی کے لیے کم از کم 70٪ حاصل کرنا ضروری ہے۔ دوبارہ کوشش کریں!"
            }

        } else {

            titleText.text = if (passed) {
                "Chapter Completed!"
            } else {
                "Keep Practicing!"
            }

            scoreText.text = "$score / $total"

            messageText.text = if (passed) {
                "Excellent work! You passed this chapter with $percentage%."
            } else {
                "You scored $percentage%. You need at least 70% to pass. Try again!"
            }
        }

        val mistakesString = requireArguments()
            .getString("mistakes")
            .orEmpty()

        val mistakesArray = try {
            JSONArray(mistakesString)
        } catch (e: Exception) {
            JSONArray()
        }

        if (mistakesArray.length() == 0) {

            mistakesTitle.text = if (isUrdu) {
                "مکمل نمبر!"
            } else {
                "Perfect Score!"
            }

            mistakesList.text = if (isUrdu) {
                "آپ نے تمام سوالات کے درست جواب دیے۔"
            } else {
                "You answered every question correctly."
            }

        } else {

            mistakesTitle.text = if (isUrdu) {
                "اپنی غلطیوں کا جائزہ لیں"
            } else {
                "Review Your Mistakes"
            }

            val result = StringBuilder()

            for (i in 0 until mistakesArray.length()) {
                result.append("• ")
                    .append(mistakesArray.getString(i))
                    .append("\n\n")
            }

            mistakesList.text = result.toString()
        }
    }
}
