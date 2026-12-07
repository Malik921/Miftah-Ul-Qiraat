package com.miftahulqiraat.app.ui.makharij

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.FragmentLessonsBinding
import com.miftahulqiraat.app.models.MakharijUnit
import com.miftahulqiraat.app.repository.AssetMakharijRepository
import com.miftahulqiraat.app.repository.MakharijProgressStore
import com.miftahulqiraat.app.utils.LanguageManager
import kotlinx.coroutines.launch

class LessonsFragment : Fragment() {

    private var _binding: FragmentLessonsBinding? = null
    private val binding get() = _binding!!

    private var pageCallback: ViewPager2.OnPageChangeCallback? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLessonsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.backButton.setOnClickListener { findNavController().popBackStack() }

        val unitId = requireArguments().getInt("unitId")
        viewLifecycleOwner.lifecycleScope.launch {
            val loaded = AssetMakharijRepository.get(requireContext()).getUnit(unitId)
            if (loaded != null) setUp(loaded)
        }
    }

    private fun setUp(unit: MakharijUnit) {
        val total = unit.lessons.size

        binding.unitTitle.text = unit.title.forLanguage(LanguageManager.current())
        binding.lessonPager.adapter = LessonCardAdapter(unit.lessons)

        val callback = object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = updatePage(position, total)
        }
        pageCallback = callback
        binding.lessonPager.registerOnPageChangeCallback(callback)
        updatePage(binding.lessonPager.currentItem, total)

        binding.previousButton.setOnClickListener {
            val current = binding.lessonPager.currentItem
            if (current > 0) binding.lessonPager.currentItem = current - 1
        }
        binding.nextButton.setOnClickListener {
            val current = binding.lessonPager.currentItem
            if (current < total - 1) {
                binding.lessonPager.currentItem = current + 1
            } else {
                finishLessons(unit)
            }
        }
    }

    private fun updatePage(position: Int, total: Int) {
        binding.counterText.text = getString(R.string.lesson_counter, position + 1, total)
        binding.pageProgress.setProgressCompat(((position + 1) * 100) / total, true)

        binding.previousButton.isEnabled = position > 0
        binding.previousButton.alpha = if (position > 0) 1f else 0.4f
        binding.nextButton.setText(
            if (position == total - 1) R.string.lesson_finish else R.string.lesson_next
        )
    }

    private fun finishLessons(unit: MakharijUnit) {
        MakharijProgressStore.get(requireContext()).markLessonsDone(unit.id)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.lesson_done_title)
            .setMessage(R.string.lesson_done_message)
            .setCancelable(false)
            .setPositiveButton(R.string.lesson_done_start) { _, _ ->
                findNavController().navigate(
                    R.id.action_lessonsFragment_to_quizFragment,
                    bundleOf("unitId" to unit.id)
                )
            }
            .setNegativeButton(R.string.lesson_done_later) { _, _ ->
                findNavController().popBackStack()
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        pageCallback?.let { binding.lessonPager.unregisterOnPageChangeCallback(it) }
        pageCallback = null
        binding.lessonPager.adapter = null
        _binding = null
    }
}