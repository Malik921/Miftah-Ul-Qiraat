
package com.miftahulqiraat.app.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.FragmentDashboardBinding
import com.miftahulqiraat.app.models.ModuleId
import com.miftahulqiraat.app.utils.LanguageManager
import kotlinx.coroutines.launch

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DashboardViewModel by viewModels()

    private val adapter = ModuleAdapter { moduleId ->
        when (moduleId) {

            ModuleId.MAKHARIJ ->
                findNavController().navigate(
                    R.id.action_dashboardFragment_to_makharijUnitsFragment
                )

            ModuleId.TAJWEED ->
                findNavController().navigate(
                    R.id.action_dashboardFragment_to_tajweedRulesFragment
                )

            ModuleId.SURAH_MEMORIZATION ->
                findNavController().navigate(
                    R.id.action_dashboardFragment_to_memorizationListFragment
                )

            ModuleId.SURAH_INFO ->
                findNavController().navigate(
                    R.id.action_dashboardFragment_to_surahListFragment
                )

            else ->
                Toast.makeText(
                    requireContext(),
                    R.string.coming_soon,
                    Toast.LENGTH_SHORT
                ).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(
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

        binding.modulesList.adapter = adapter

        binding.aiTajweedLabCard.setOnClickListener {
            findNavController().navigate(
                R.id.action_dashboardFragment_to_aiTajweedLabFragment
            )
        }

        setUpLanguageToggle()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect {
                    render(it)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun setUpLanguageToggle() {

        val isUrdu = LanguageManager.current() == LanguageManager.URDU

        binding.languageToggle.check(
            if (isUrdu) R.id.lang_ur else R.id.lang_en
        )

        binding.languageToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->

            if (!isChecked) return@addOnButtonCheckedListener

            val tag = if (checkedId == R.id.lang_ur) {
                LanguageManager.URDU
            } else {
                LanguageManager.ENGLISH
            }

            if (tag != LanguageManager.current()) {
                LanguageManager.apply(tag)
            }
        }
    }

    private fun render(state: DashboardUiState) {

        binding.greetingText.text =
            getString(R.string.dashboard_greeting, state.learnerName)

        binding.overallPercent.text =
            getString(R.string.dashboard_progress_percent, state.overallPercent)

        binding.overallBar.setProgressCompat(state.overallPercent, true)

        adapter.submitList(
            state.modules.map { it.toCardUi() }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()

        binding.modulesList.adapter = null
        _binding = null
    }
}
