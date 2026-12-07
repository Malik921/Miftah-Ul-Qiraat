package com.miftahulqiraat.app.ui.makharij

import android.content.res.ColorStateList
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.addCallback
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.FragmentQuizBinding
import com.miftahulqiraat.app.models.QuizQuestion
import com.miftahulqiraat.app.utils.LanguageManager
import kotlinx.coroutines.launch

class QuizFragment : Fragment() {

    private var _binding: FragmentQuizBinding? = null
    private val binding get() = _binding!!

    private val viewModel: QuizViewModel by viewModels()
    private lateinit var optionButtons: List<MaterialButton>

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentQuizBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        optionButtons = listOf(
            binding.option0, binding.option1, binding.option2, binding.option3
        )
        optionButtons.forEachIndexed { index, button ->
            button.setOnClickListener { viewModel.select(index) }
        }
        binding.nextButton.setOnClickListener { viewModel.next() }

        binding.backButton.setOnClickListener { confirmLeave() }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) {
            confirmLeave()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.result.collect { result ->
                        if (result != null) {
                            viewModel.resultHandled()
                            findNavController().navigate(
                                R.id.action_quizFragment_to_quizResultFragment,
                                bundleOf(
                                    "unitId" to result.unitId,
                                    "correct" to result.correct,
                                    "total" to result.total,
                                    "missedIds" to result.missedIds.joinToString(",")
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun render(state: QuizUiState) {
        val question = state.current ?: return
        val total = state.questions.size
        val language = LanguageManager.current()

        binding.counterText.text = getString(R.string.lesson_counter, state.currentIndex + 1, total)
        binding.quizProgress.setProgressCompat((state.currentIndex * 100) / total, true)
        binding.questionText.text = question.question.forLanguage(language)

        optionButtons.forEachIndexed { index, button ->
            val option = question.options.getOrNull(index)
            if (option == null) {
                button.isVisible = false
                return@forEachIndexed
            }
            button.isVisible = true
            button.text = option.text.forLanguage(language)
            styleOptionText(button, option.isArabic)
            applyOptionColors(button, index, question, state.selectedIndex)
        }

        val answered = state.selectedIndex != null
        binding.feedbackCard.isVisible = answered
        binding.nextButton.isVisible = answered
        if (answered) {
            val isCorrect = state.selectedIndex == question.correctIndex
            binding.feedbackTitle.setText(if (isCorrect) R.string.quiz_correct else R.string.quiz_wrong)
            binding.feedbackTitle.setTextColor(
                ContextCompat.getColor(requireContext(), if (isCorrect) R.color.emerald else R.color.wrong)
            )
            binding.feedbackText.text = question.explanation.forLanguage(language)
            binding.nextButton.setText(if (state.isLast) R.string.quiz_see_results else R.string.lesson_next)
        }
    }

    /** Arabic letters and words use the Quran font; other answers use the normal text font. */
    private fun styleOptionText(button: MaterialButton, isArabic: Boolean) {
        val context = requireContext()
        if (isArabic) {
            button.typeface = ResourcesCompat.getFont(context, R.font.amiri_bold)
            button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
        } else {
            button.typeface = ResourcesCompat.getFont(context, R.font.inter_semibold)
            button.setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                resources.getDimension(R.dimen.body_text_size)
            )
        }
    }

    private fun applyOptionColors(
        button: MaterialButton,
        index: Int,
        question: QuizQuestion,
        selected: Int?
    ) {
        val context = requireContext()
        fun color(res: Int) = ContextCompat.getColor(context, res)

        val background: Int
        val stroke: Int
        val text: Int
        when {
            selected == null -> {
                background = color(R.color.white); stroke = color(R.color.sage); text = color(R.color.charcoal)
            }
            index == question.correctIndex -> {
                background = color(R.color.emerald_light); stroke = color(R.color.emerald); text = color(R.color.emerald)
            }
            index == selected -> {
                background = color(R.color.wrong_light); stroke = color(R.color.wrong); text = color(R.color.wrong)
            }
            else -> {
                background = color(R.color.white); stroke = color(R.color.card_stroke); text = color(R.color.charcoal)
            }
        }
        button.backgroundTintList = ColorStateList.valueOf(background)
        button.strokeColor = ColorStateList.valueOf(stroke)
        button.setTextColor(text)
    }

    private fun confirmLeave() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.quiz_leave_title)
            .setMessage(R.string.quiz_leave_message)
            .setNegativeButton(R.string.quiz_leave_stay, null)
            .setPositiveButton(R.string.quiz_leave_confirm) { _, _ ->
                findNavController().popBackStack()
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}