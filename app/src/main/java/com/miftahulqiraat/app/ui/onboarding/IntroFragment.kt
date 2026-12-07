package com.miftahulqiraat.app.ui.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.FragmentIntroBinding
import com.miftahulqiraat.app.repository.LearnerStore
import com.miftahulqiraat.app.utils.NameValidator

class IntroFragment : Fragment() {

    private var _binding: FragmentIntroBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentIntroBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.nameInput.doOnTextChanged { _, _, _, _ ->
            binding.nameLayout.error = null
        }

        binding.nameInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submitName()
                true
            } else {
                false
            }
        }

        binding.continueButton.setOnClickListener { submitName() }
    }

    private fun submitName() {
        val raw = binding.nameInput.text?.toString().orEmpty()

        when (NameValidator.validate(raw)) {
            NameValidator.Result.VALID -> {
                hideKeyboard()
                LearnerStore.get(requireContext()).saveName(NameValidator.clean(raw))
                findNavController().navigate(R.id.action_introFragment_to_dashboardFragment)
            }
            NameValidator.Result.EMPTY ->
                binding.nameLayout.error = getString(R.string.error_name_empty)
            NameValidator.Result.TOO_SHORT ->
                binding.nameLayout.error = getString(R.string.error_name_short)
            NameValidator.Result.INVALID_CHARACTERS ->
                binding.nameLayout.error = getString(R.string.error_name_invalid)
        }
    }

    private fun hideKeyboard() {
        WindowCompat.getInsetsController(requireActivity().window, binding.nameInput)
            .hide(WindowInsetsCompat.Type.ime())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}