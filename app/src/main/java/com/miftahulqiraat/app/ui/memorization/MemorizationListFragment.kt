package com.miftahulqiraat.app.ui.memorization

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.doOnLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.FragmentMemorizationListBinding
import com.miftahulqiraat.app.models.MemSurahState
import com.miftahulqiraat.app.utils.LanguageManager
import kotlinx.coroutines.launch

class MemorizationListFragment : Fragment() {

    private var _binding: FragmentMemorizationListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MemorizationListViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMemorizationListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.backButton.setOnClickListener { findNavController().popBackStack() }

        binding.roadmap.onNodeClick = { node ->
            if (node.status == NodeStatus.LOCKED) {
                Toast.makeText(requireContext(), R.string.mem_locked_message, Toast.LENGTH_SHORT).show()
            } else {
                findNavController().navigate(
                    R.id.action_memorizationListFragment_to_readerFragment,
                    bundleOf("surahNumber" to node.surahNumber)
                )
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.surahs.collect { render(it) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh() // picks up progress made in the reader and the quiz
    }

    private fun render(states: List<MemSurahState>) {
        if (states.isEmpty()) return
        val isUrdu = LanguageManager.current() == LanguageManager.URDU

        val nodes = states.map { state ->
            val surah = state.surah
            val score = state.bestScore ?: 0
            RoadmapNode(
                surahNumber = surah.number,
                order = surah.order,
                arabicName = surah.arabicName,
                subtitle = if (isUrdu) {
                    getString(R.string.surah_number_label, surah.number)
                } else {
                    surah.englishName
                },
                status = when {
                    !state.isUnlocked -> NodeStatus.LOCKED
                    state.isPassed -> NodeStatus.PASSED
                    else -> NodeStatus.AVAILABLE
                },
                stars = when {
                    !state.isPassed -> 0
                    score >= 100 -> 3
                    score >= 80 -> 2
                    else -> 1
                }
            )
        }

        binding.progressText.text = getString(
            R.string.roadmap_progress,
            states.count { it.isPassed },
            states.size
        )

        binding.roadmap.submit(nodes)

        // Scroll the map so the learner's current stop is in the middle of the screen
        binding.roadmap.doOnLayout {
            val target = binding.roadmap.focusY() - binding.roadmapScroll.height / 2
            binding.roadmapScroll.smoothScrollTo(0, target.coerceAtLeast(0))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.roadmap.onNodeClick = null
        _binding = null
    }
}