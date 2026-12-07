package com.miftahulqiraat.app.ui.surahinfo

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.FragmentSurahListBinding
import com.miftahulqiraat.app.models.RevelationFilter
import kotlinx.coroutines.launch

class SurahListFragment : Fragment() {

    private var _binding: FragmentSurahListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SurahListViewModel by viewModels()

    private val adapter = SurahAdapter { surah ->
        findNavController().navigate(
            R.id.action_surahListFragment_to_surahDetailFragment,
            bundleOf("surahNumber" to surah.number)
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSurahListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.backButton.setOnClickListener { findNavController().popBackStack() }
        binding.surahList.adapter = adapter

        binding.searchInput.doOnTextChanged { text, _, _, _ ->
            viewModel.setQuery(text?.toString().orEmpty())
        }

        binding.filterGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            val filter = when (checkedIds.firstOrNull()) {
                R.id.chip_makki -> RevelationFilter.MAKKI
                R.id.chip_madani -> RevelationFilter.MADANI
                R.id.chip_disputed -> RevelationFilter.DISPUTED
                else -> RevelationFilter.ALL
            }
            viewModel.setFilter(filter)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    adapter.submitList(state.items)
                    binding.emptyText.isVisible = !state.isLoading && state.items.isEmpty()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.surahList.adapter = null
        _binding = null
    }
}