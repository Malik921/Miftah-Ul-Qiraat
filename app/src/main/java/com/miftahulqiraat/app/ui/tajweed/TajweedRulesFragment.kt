
package com.miftahulqiraat.app.ui.tajweed

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.FragmentTajweedRulesBinding
import com.miftahulqiraat.app.repository.TajweedRepository
import kotlinx.coroutines.launch

class TajweedRulesFragment : Fragment() {

    private var _binding: FragmentTajweedRulesBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: TajweedRepository

    private val adapter = TajweedRuleAdapter { rule ->

        val bundle = Bundle().apply {
            putString("ruleId", rule.id)
        }

        findNavController().navigate(
            R.id.action_tajweedRulesFragment_to_tajweedLessonFragment,
            bundle
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentTajweedRulesBinding.inflate(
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

        setupRecyclerView()
        loadRules()

        binding.backButton.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.practiceButton.setOnClickListener {
            findNavController().navigate(
                R.id.action_tajweedRulesFragment_to_tajweedPracticeFragment
            )
        }
    }

    override fun onResume() {
        super.onResume()

        // Refresh saved completion scores whenever this screen becomes visible.
        if (_binding != null && ::repository.isInitialized) {
            adapter.notifyDataSetChanged()
        }
    }

    private fun setupRecyclerView() {

        binding.rulesRecyclerView.layoutManager =
            LinearLayoutManager(requireContext())

        binding.rulesRecyclerView.adapter = adapter

        binding.rulesRecyclerView.setHasFixedSize(true)
    }

    private fun loadRules() {

        binding.progressBar.visibility = View.VISIBLE
        binding.emptyText.visibility = View.GONE

        viewLifecycleOwner.lifecycleScope.launch {

            try {

                val rules = repository.getRules()

                if (!isAdded) return@launch

                adapter.submitList(rules)

                binding.progressBar.visibility = View.GONE

                binding.rulesCount.text =
                    getString(
                        R.string.tajweed_rules_count,
                        rules.size
                    )

                binding.emptyText.visibility =
                    if (rules.isEmpty()) View.VISIBLE else View.GONE

            } catch (exception: Exception) {

                if (!isAdded) return@launch

                binding.progressBar.visibility = View.GONE

                Toast.makeText(
                    requireContext(),
                    R.string.tajweed_load_error,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
