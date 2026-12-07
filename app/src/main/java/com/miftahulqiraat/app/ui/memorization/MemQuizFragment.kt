package com.miftahulqiraat.app.ui.memorization

import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.addCallback
import androidx.core.content.ContextCompat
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
import com.miftahulqiraat.app.databinding.FragmentMemQuizBinding
import com.miftahulqiraat.app.models.MemQuizQuestion
import com.miftahulqiraat.app.models.QuranScript
import com.miftahulqiraat.app.repository.ReaderPrefs
import com.miftahulqiraat.app.utils.LanguageManager
import kotlin.math.abs
import kotlinx.coroutines.launch

class MemQuizFragment : Fragment() {

    private var _binding: FragmentMemQuizBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MemQuizViewModel by viewModels()
    private lateinit var prefs: ReaderPrefs
    private lateinit var optionButtons: List<MaterialButton>

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMemQuizBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        prefs = ReaderPrefs.get(requireContext())
        optionButtons = listOf(binding.option0, binding.option1, binding.option2, binding.option3)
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
                                R.id.action_memQuizFragment_to_memQuizResultFragment,
                                bundleOf(
                                    "surahNumber" to result.surahNumber,
                                    "correct" to result.correct,
                                    "total" to result.total
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun render(state: MemQuizUiState) {
        val question = state.current ?: return
        val total = state.questions.size
        val script = prefs.script
        val language = LanguageManager.current()
        val typeface = ReaderStyle.typeface(requireContext(), script)
        val answered = state.selectedIndex != null

        binding.counterText.text = getString(R.string.lesson_counter, state.currentIndex + 1, total)
        binding.quizProgress.setProgressCompat((state.currentIndex * 100) / total, true)

        // The ayah, with the missing word blank until the child answers
        binding.ayahText.typeface = typeface
        binding.ayahText.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            ReaderStyle.BASE_SIZE_SP * ReaderStyle.SIZE_SCALES[prefs.sizeStep]
        )
        binding.ayahText.setLineSpacing(0f, if (script == QuranScript.INDOPAK) 1.75f else 1.6f)
        binding.ayahText.text = buildAyahText(question, script, answered)
        binding.meaningText.text = question.meaning.forLanguage(language)

        optionButtons.forEachIndexed { index, button ->
            val option = question.options.getOrNull(index)
            if (option == null) {
                button.isVisible = false
                return@forEachIndexed
            }
            button.isVisible = true
            button.text = if (script == QuranScript.INDOPAK) option.indopak else option.uthmani
            button.typeface = typeface
            button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
            applyOptionColors(button, index, question, state.selectedIndex)
        }

        binding.feedbackCard.isVisible = answered
        binding.nextButton.isVisible = answered
        if (answered) {
            val isCorrect = state.selectedIndex == question.correctIndex
            binding.feedbackTitle.setText(if (isCorrect) R.string.quiz_correct else R.string.quiz_wrong)
            binding.feedbackTitle.setTextColor(
                ContextCompat.getColor(requireContext(), if (isCorrect) R.color.emerald else R.color.wrong)
            )
            binding.feedbackText.text = if (isCorrect) {
                val lines = resources.getStringArray(R.array.mem_correct_lines)
                lines[abs(question.key.hashCode()) % lines.size]
            } else {
                getString(R.string.mem_quiz_wrong_line)
            }
            binding.nextButton.setText(if (state.isLast) R.string.quiz_see_results else R.string.lesson_next)
        }
    }

    /** Builds the ayah with a blank. After answering, the missing word appears in green. */
    private fun buildAyahText(
        question: MemQuizQuestion,
        script: QuranScript,
        answered: Boolean
    ): CharSequence {
        val words = if (script == QuranScript.INDOPAK) question.indopakWords else question.uthmaniWords
        val builder = SpannableStringBuilder()

        words.forEachIndexed { index, word ->
            if (index > 0) builder.append(' ')
            if (index == question.blankIndex) {
                if (answered) {
                    val start = builder.length
                    builder.append(word)
                    builder.setSpan(
                        ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.emerald)),
                        start,
                        builder.length,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                } else {
                    builder.append(BLANK)
                }
            } else {
                builder.append(word)
            }
        }

        builder.append(' ')
        builder.append(
            if (script == QuranScript.INDOPAK) {
                question.indopakMarker
            } else {
                "\u06DD${ReaderStyle.arabicIndic(question.ayahNumber)}"
            }
        )
        return builder
    }

    private fun applyOptionColors(
        button: MaterialButton,
        index: Int,
        question: MemQuizQuestion,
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

    companion object {
        private const val BLANK = "_____"
    }
}