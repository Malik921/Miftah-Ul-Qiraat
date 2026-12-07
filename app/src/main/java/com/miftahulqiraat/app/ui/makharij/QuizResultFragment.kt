package com.miftahulqiraat.app.ui.makharij

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.FragmentQuizResultBinding
import com.miftahulqiraat.app.models.MakharijRules
import com.miftahulqiraat.app.repository.AssetMakharijRepository
import com.miftahulqiraat.app.repository.AssetQuizRepository
import com.miftahulqiraat.app.utils.LanguageManager
import kotlinx.coroutines.launch

class QuizResultFragment : Fragment() {

    private var _binding: FragmentQuizResultBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentQuizResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val args = requireArguments()
        val unitId = args.getInt("unitId")
        val correct = args.getInt("correct")
        val total = args.getInt("total")
        val missedIds = args.getString("missedIds").orEmpty()
            .split(",").filter { it.isNotBlank() }.toSet()

        val percent = if (total == 0) 0 else correct * 100 / total
        val passed = percent >= MakharijRules.PASS_PERCENT

        binding.scoreText.text = getString(R.string.lesson_counter, correct, total)
        showButtons(passed, unitId)

        viewLifecycleOwner.lifecycleScope.launch {
            val context = requireContext()
            val units = AssetMakharijRepository.get(context).getUnits()
            val isLastUnit = units.lastOrNull()?.id == unitId

            showSummary(passed, percent, isLastUnit)

            val bank = AssetQuizRepository.get(context).getBank(unitId)
            val language = LanguageManager.current()
            val mistakes = bank?.questions.orEmpty()
                .filter { it.id in missedIds }
                .map { q ->
                    val answer = q.options[q.correctIndex]
                    MistakeItem(
                        question = q.question.forLanguage(language),
                        answer = answer.text.forLanguage(language),
                        answerIsArabic = answer.isArabic,
                        explanation = q.explanation.forLanguage(language)
                    )
                }

            binding.mistakesTitle.isVisible = mistakes.isNotEmpty()
            binding.mistakesList.isVisible = mistakes.isNotEmpty()
            binding.mistakesList.adapter = MistakeAdapter(mistakes)
        }
    }

    private fun showSummary(passed: Boolean, percent: Int, isLastUnit: Boolean) {
        val context = requireContext()
        binding.resultCard.setCardBackgroundColor(
            ContextCompat.getColor(context, if (passed) R.color.emerald else R.color.gold_dark)
        )
        binding.titleText.setText(if (passed) R.string.result_pass_title else R.string.result_fail_title)
        binding.messageText.text = when {
            passed && isLastUnit -> getString(R.string.result_pass_last_message, percent)
            passed -> getString(R.string.result_pass_message, percent)
            else -> getString(R.string.result_fail_message, percent, MakharijRules.PASS_PERCENT)
        }
    }

    private fun showButtons(passed: Boolean, unitId: Int) {
        val args = bundleOf("unitId" to unitId)
        val navController = findNavController()

        val backToUnits = { navController.popBackStack(R.id.makharijUnitsFragment, false); Unit }
        val tryAgain = {
            navController.navigate(R.id.action_quizResultFragment_to_quizFragment, args)
        }
        val reviewLessons = {
            navController.navigate(R.id.action_quizResultFragment_to_lessonsFragment, args)
        }

        if (passed) {
            binding.primaryButton.setText(R.string.result_back_to_units)
            binding.primaryButton.setOnClickListener { backToUnits() }
            binding.secondaryButton.setText(R.string.result_try_again)
            binding.secondaryButton.setOnClickListener { tryAgain() }
        } else {
            binding.primaryButton.setText(R.string.result_try_again)
            binding.primaryButton.setOnClickListener { tryAgain() }
            binding.secondaryButton.setText(R.string.result_review_lessons)
            binding.secondaryButton.setOnClickListener { reviewLessons() }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.mistakesList.adapter = null
        _binding = null
    }
}