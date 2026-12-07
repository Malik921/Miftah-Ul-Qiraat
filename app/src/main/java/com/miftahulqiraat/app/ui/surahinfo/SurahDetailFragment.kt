package com.miftahulqiraat.app.ui.surahinfo

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.FragmentSurahDetailBinding
import com.miftahulqiraat.app.models.Surah
import com.miftahulqiraat.app.repository.AssetSurahRepository
import com.miftahulqiraat.app.utils.LanguageManager
import kotlinx.coroutines.launch

class SurahDetailFragment : Fragment() {

    private var _binding: FragmentSurahDetailBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSurahDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.backButton.setOnClickListener { findNavController().popBackStack() }

        val number = requireArguments().getInt("surahNumber")
        viewLifecycleOwner.lifecycleScope.launch {
            val surah = AssetSurahRepository.get(requireContext()).getSurah(number)
            if (surah != null) bind(surah)
        }
    }

    private fun bind(surah: Surah) {
        val language = LanguageManager.current()
        val isUrdu = language == LanguageManager.URDU

        binding.numberLabel.text = getString(R.string.surah_number_label, surah.number)
        binding.arabicName.text = surah.arabicName
        binding.displayName.text = if (isUrdu) surah.urduName else surah.englishName
        binding.revelationPill.text = surah.revelationPlace.forLanguage(language)
        binding.meaningBody.text = surah.nameMeaning.forLanguage(language)
        binding.themeBody.text = surah.theme.forLanguage(language)

        val significance = surah.significance
        binding.significanceCard.isVisible = significance != null
        if (significance != null) {
            binding.significanceBody.text = significance.forLanguage(language)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}