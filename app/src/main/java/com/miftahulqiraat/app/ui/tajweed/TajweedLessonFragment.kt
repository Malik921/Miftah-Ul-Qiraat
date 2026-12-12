
package com.miftahulqiraat.app.ui.tajweed

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.FragmentTajweedLessonBinding
import com.miftahulqiraat.app.models.TajweedRule
import com.miftahulqiraat.app.repository.TajweedProgressStore
import com.miftahulqiraat.app.repository.TajweedRepository
import kotlinx.coroutines.launch

class TajweedLessonFragment : Fragment() {

    private var _binding: FragmentTajweedLessonBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: TajweedRepository

    private var currentRule: TajweedRule? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTajweedLessonBinding.inflate(
            inflater,
            container,
            false
        )

        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        repository = TajweedRepository(requireContext())

        binding.backButton.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.startChapterQuizButton.setOnClickListener {
            openChapterQuiz()
        }

        loadSelectedRule()
    }

    override fun onResume() {
        super.onResume()

        currentRule?.let { rule ->
            if (_binding != null) {
                displayRule(rule)
            }
        }
    }

    private fun openChapterQuiz() {
        val rule = currentRule

        if (rule == null) {
            Toast.makeText(
                requireContext(),
                "Please wait for the lesson to load.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val startQuiz = {
            val args = Bundle().apply {
                putString("ruleId", rule.id)
            }

            findNavController().navigate(
                R.id.tajweedChapterQuizFragment,
                args
            )
        }

        if (
            TajweedProgressStore.isCompleted(
                requireContext(),
                rule.id
            )
        ) {
            val isUrdu = TajweedTextHelper.isUrdu(requireContext())

            val dialog = AlertDialog.Builder(requireContext())
                .setTitle(
                    if (isUrdu) {
                        "باب مکمل ہو چکا ہے"
                    } else {
                        "Chapter Already Completed"
                    }
                )
                .setMessage(
                    if (isUrdu) {
                        "آپ یہ باب پہلے ہی کامیابی سے مکمل کر چکے ہیں۔ کیا آپ دوبارہ کوئز دینا چاہتے ہیں؟"
                    } else {
                        "You have already passed this chapter. Would you like to take the quiz again?"
                    }
                )
                .setPositiveButton(
                    if (isUrdu) {
                        "دوبارہ کوئز دیں"
                    } else {
                        "Retake Quiz"
                    }
                ) { _, _ ->
                    startQuiz()
                }
                .setNegativeButton(
                    if (isUrdu) {
                        "منسوخ کریں"
                    } else {
                        "Cancel"
                    },
                    null
                )
                .create()

            dialog.setOnShowListener {
                if (isUrdu) {
                    dialog.findViewById<TextView>(
                        android.R.id.message
                    )?.apply {
                        textDirection = View.TEXT_DIRECTION_RTL
                        textAlignment = View.TEXT_ALIGNMENT_VIEW_START
                    }
                }
            }

            dialog.show()

        } else {
            startQuiz()
        }
    }

    private fun loadSelectedRule() {

        val ruleId = arguments?.getString("ruleId")

        if (ruleId.isNullOrBlank()) {
            showError()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {

            try {

                val rules = repository.getRules()

                if (!isAdded || _binding == null) return@launch

                val rule = rules.find { it.id == ruleId }

                if (rule == null) {
                    showError()
                    return@launch
                }

                currentRule = rule

                displayRule(rule)

            } catch (exception: Exception) {

                if (!isAdded) return@launch

                showError()
            }
        }
    }

    private fun displayRule(rule: TajweedRule) {

        val isUrdu = TajweedTextHelper.isUrdu(requireContext())

        // ---------- Chapter Quiz Button ----------

        binding.startChapterQuizButton.text =
            if (isUrdu) {
                "باب کا کوئز شروع کریں"
            } else {
                "Take Chapter Quiz"
            }

        // ---------- Header ----------

        binding.ruleArabicName.text = rule.arabicName

        if (isUrdu) {
            binding.ruleName.text = rule.name.urdu
            TajweedTextHelper.applyUrduStyle(binding.ruleName)
            binding.ruleName.textAlignment =
                View.TEXT_ALIGNMENT_CENTER

            binding.ruleTransliteration.visibility = View.GONE

        } else {
            binding.ruleName.text = rule.name.english
            binding.ruleTransliteration.text = rule.transliteration
            binding.ruleTransliteration.visibility = View.VISIBLE
        }

        // ---------- Definition ----------

        showOneLanguage(
            englishView = binding.definitionText,
            urduView = binding.urduDefinitionText,
            englishText = rule.definition.english,
            urduText = rule.definition.urdu,
            isUrdu = isUrdu,
            boldFirstSentence = true
        )

        // ---------- When to apply ----------

        showOneLanguage(
            englishView = binding.whenToApplyText,
            urduView = binding.urduWhenToApplyText,
            englishText = rule.whenToApply.english,
            urduText = rule.whenToApply.urdu,
            isUrdu = isUrdu,
            boldFirstSentence = false
        )

        // ---------- Reading tip ----------

        showOneLanguage(
            englishView = binding.readingTipText,
            urduView = binding.urduReadingTipText,
            englishText = rule.readingTip.english,
            urduText = rule.readingTip.urdu,
            isUrdu = isUrdu,
            boldFirstSentence = false
        )

        // ---------- Letters ----------

        binding.lettersText.text =
            if (rule.letters.isEmpty()) {
                getString(R.string.tajweed_no_letters)
            } else {
                rule.letters.joinToString("،  ")
            }

        // ---------- Examples ----------

        binding.examplesContainer.removeAllViews()

        for (example in rule.examples) {

            val exampleView = layoutInflater.inflate(
                R.layout.item_tajweed_example,
                binding.examplesContainer,
                false
            )

            val arabicView =
                exampleView.findViewById<TextView>(R.id.example_arabic)

            val focusView =
                exampleView.findViewById<TextView>(R.id.example_focus)

            arabicView.text =
                TajweedTextHelper.highlightFocus(
                    example.arabic,
                    example.focus
                )

            focusView.text = example.focus

            TajweedTextHelper.arabicTypeface(requireContext())?.let {
                focusView.typeface = it
            }

            focusView.textSize = 34f
            focusView.setTextColor(
                TajweedTextHelper.RULE_HIGHLIGHT_COLOR
            )

            showOneLanguage(
                englishView = exampleView.findViewById(R.id.example_english),
                urduView = exampleView.findViewById(R.id.example_urdu),
                englishText = example.english,
                urduText = example.urdu,
                isUrdu = isUrdu,
                boldFirstSentence = false
            )

            binding.examplesContainer.addView(exampleView)
        }

        binding.lessonScrollView.visibility = View.VISIBLE
    }

    /**
     * Shows only the TextView for the selected language,
     * with Arabic letters highlighted.
     */
    private fun showOneLanguage(
        englishView: TextView,
        urduView: TextView,
        englishText: String,
        urduText: String,
        isUrdu: Boolean,
        boldFirstSentence: Boolean
    ) {

        if (isUrdu) {

            urduView.text = TajweedTextHelper.styleExplanation(
                requireContext(),
                urduText,
                isUrdu = true,
                boldFirstSentence = boldFirstSentence
            )

            urduView.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    R.color.charcoal
                )
            )

            TajweedTextHelper.applyUrduStyle(urduView)
            urduView.visibility = View.VISIBLE

            englishView.text = ""
            englishView.visibility = View.GONE

        } else {

            englishView.text = TajweedTextHelper.styleExplanation(
                requireContext(),
                englishText,
                isUrdu = false,
                boldFirstSentence = boldFirstSentence
            )

            englishView.visibility = View.VISIBLE

            urduView.text = ""
            urduView.visibility = View.GONE
        }
    }

    private fun showError() {

        Toast.makeText(
            requireContext(),
            R.string.tajweed_rule_not_found,
            Toast.LENGTH_LONG
        ).show()

        findNavController().navigateUp()
    }

    override fun onDestroyView() {
        super.onDestroyView()

        currentRule = null
        _binding = null
    }
}
