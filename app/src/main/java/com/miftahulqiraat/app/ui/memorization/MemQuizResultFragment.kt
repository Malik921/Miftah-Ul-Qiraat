package com.miftahulqiraat.app.ui.memorization

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.FragmentMemQuizResultBinding
import com.miftahulqiraat.app.models.MemorizationRules
import com.miftahulqiraat.app.repository.AssetMemorizationRepository
import com.miftahulqiraat.app.utils.LanguageManager
import kotlinx.coroutines.launch

class MemQuizResultFragment : Fragment() {

    private var _binding: FragmentMemQuizResultBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMemQuizResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val args = requireArguments()
        val surahNumber = args.getInt("surahNumber")
        val correct = args.getInt("correct")
        val total = args.getInt("total")

        val percent = if (total == 0) 0 else correct * 100 / total
        val passed = percent >= MemorizationRules.PASS_PERCENT
        val stars = when {
            !passed -> 0
            percent >= 100 -> 3
            percent >= 80 -> 2
            else -> 1
        }

        binding.scoreText.text = getString(R.string.lesson_counter, correct, total)
        showButtons(passed, surahNumber)

        if (passed) showCelebration(stars, surahNumber, correct) else showEncouragement(surahNumber, correct)

        viewLifecycleOwner.lifecycleScope.launch {
            showNextSurah(surahNumber, passed)
        }
    }

    private fun showCelebration(stars: Int, surahNumber: Int, correct: Int) {
        val lines = resources.getStringArray(R.array.mem_pass_lines)

        binding.titleText.setText(R.string.mem_result_pass_title)
        binding.lineText.text = lines[(surahNumber + correct) % lines.size]
        binding.lineCard.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.gold_light))

        binding.starsRow.isVisible = true
        binding.starsRow.contentDescription = getString(R.string.mem_stars_description, stars)
        val starViews = listOf(binding.star1, binding.star2, binding.star3)
        starViews.forEachIndexed { index, star -> popIn(star, index < stars, 250L + index * 250L) }

        binding.duaGroup.isVisible = true
        binding.duaGroup.alpha = 0f
        binding.duaGroup.scaleX = 0.8f
        binding.duaGroup.scaleY = 0.8f
        binding.duaGroup.animate()
            .alpha(1f).scaleX(1f).scaleY(1f)
            .setStartDelay(700L).setDuration(600L)
            .start()

        binding.confetti.start()
    }

    private fun showEncouragement(surahNumber: Int, correct: Int) {
        val lines = resources.getStringArray(R.array.mem_fail_lines)

        binding.titleText.setText(R.string.mem_result_fail_title)
        binding.lineText.text = lines[(surahNumber + correct) % lines.size]
        binding.lineCard.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.emerald_light))
        binding.starsRow.isVisible = false
        binding.duaGroup.isVisible = false

        binding.extraText.text = getString(R.string.mem_need_line, MemorizationRules.PASS_PERCENT)
        binding.extraText.isVisible = true
    }

    /** Tells the child which surah just opened, or that the whole map is finished. */
    private suspend fun showNextSurah(surahNumber: Int, passed: Boolean) {
        if (!passed) return
        val surahs = AssetMemorizationRepository.get(requireContext()).getSurahs()
        val current = surahs.firstOrNull { it.number == surahNumber } ?: return
        val next = surahs.firstOrNull { it.order == current.order + 1 }
        val isUrdu = LanguageManager.current() == LanguageManager.URDU
        val binding = _binding ?: return

        binding.extraText.text = if (next != null) {
            getString(R.string.mem_unlocked_next, if (isUrdu) next.urduName else next.englishName)
        } else {
            getString(R.string.mem_all_done)
        }
        binding.extraText.isVisible = true
    }

    private fun popIn(star: ImageView, earned: Boolean, delay: Long) {
        star.setColorFilter(
            ContextCompat.getColor(requireContext(), if (earned) R.color.gold else R.color.card_stroke)
        )
        star.scaleX = 0f
        star.scaleY = 0f
        star.animate()
            .scaleX(1f).scaleY(1f)
            .setStartDelay(delay).setDuration(450L)
            .setInterpolator(android.view.animation.OvershootInterpolator(3f))
            .start()
    }

    private fun showButtons(passed: Boolean, surahNumber: Int) {
        val args = bundleOf("surahNumber" to surahNumber)
        val navController = findNavController()

        val backToMap = { navController.popBackStack(R.id.memorizationListFragment, false); Unit }
        val tryAgain = {
            navController.navigate(R.id.action_memQuizResultFragment_to_memQuizFragment, args)
        }
        val readAgain = {
            navController.navigate(R.id.action_memQuizResultFragment_to_readerFragment, args)
        }

        if (passed) {
            binding.primaryButton.setText(R.string.mem_result_continue)
            binding.primaryButton.setOnClickListener { backToMap() }
            binding.secondaryButton.setText(R.string.result_try_again)
            binding.secondaryButton.setOnClickListener { tryAgain() }
        } else {
            binding.primaryButton.setText(R.string.result_try_again)
            binding.primaryButton.setOnClickListener { tryAgain() }
            binding.secondaryButton.setText(R.string.mem_result_read_again)
            binding.secondaryButton.setOnClickListener { readAgain() }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.confetti.stop()
        _binding = null
    }
}