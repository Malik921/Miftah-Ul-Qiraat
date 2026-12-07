package com.miftahulqiraat.app.ui.makharij

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.FragmentMakharijUnitsBinding
import com.miftahulqiraat.app.models.UnitState
import com.miftahulqiraat.app.utils.LanguageManager
import kotlinx.coroutines.launch

class MakharijUnitsFragment : Fragment() {

    private var _binding: FragmentMakharijUnitsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MakharijUnitsViewModel by viewModels()

    private val adapter = UnitAdapter { state -> onUnitClicked(state) }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMakharijUnitsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.backButton.setOnClickListener { findNavController().popBackStack() }
        binding.unitsList.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.units.collect { adapter.submitList(it) }
            }
        }
    }

    private fun onUnitClicked(state: UnitState) {
        val unitId = state.unit.id
        val args = bundleOf("unitId" to unitId)

        when {
            !state.isUnlocked ->
                Toast.makeText(requireContext(), R.string.unit_locked_message, Toast.LENGTH_SHORT).show()

            // Learner already finished the lessons: let them pick lessons or quiz
            state.lessonsDone -> {
                val choices = arrayOf(
                    getString(R.string.unit_choice_review),
                    getString(R.string.unit_choice_quiz)
                )
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(state.unit.title.forLanguage(LanguageManager.current()))
                    .setItems(choices) { _, which ->
                        if (which == 0) {
                            findNavController().navigate(
                                R.id.action_makharijUnitsFragment_to_lessonsFragment, args
                            )
                        } else {
                            findNavController().navigate(
                                R.id.action_makharijUnitsFragment_to_quizFragment, args
                            )
                        }
                    }
                    .show()
            }

            else ->
                findNavController().navigate(
                    R.id.action_makharijUnitsFragment_to_lessonsFragment, args
                )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh() // picks up progress made in lessons and quizzes
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.unitsList.adapter = null
        _binding = null
    }
}