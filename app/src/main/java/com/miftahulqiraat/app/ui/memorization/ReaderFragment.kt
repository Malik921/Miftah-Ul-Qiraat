package com.miftahulqiraat.app.ui.memorization

import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.addCallback
import androidx.core.os.bundleOf
import androidx.core.view.GravityCompat
import androidx.core.view.isVisible
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.FragmentReaderBinding
import com.miftahulqiraat.app.models.MemAyah
import com.miftahulqiraat.app.models.MemSurah
import com.miftahulqiraat.app.models.QuranScript
import com.miftahulqiraat.app.repository.AssetMemorizationRepository
import com.miftahulqiraat.app.repository.MemorizationProgressStore
import com.miftahulqiraat.app.repository.ReaderPrefs
import com.miftahulqiraat.app.utils.LanguageManager
import kotlinx.coroutines.launch

class ReaderFragment : Fragment() {

    private var _binding: FragmentReaderBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefs: ReaderPrefs
    private val meaningAdapter = AyahMeaningAdapter()

    private var surah: MemSurah? = null
    private var showMeaning = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReaderBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        prefs = ReaderPrefs.get(requireContext())
        showMeaning = savedInstanceState?.getBoolean(KEY_SHOW_MEANING) ?: false

        binding.backButton.setOnClickListener { findNavController().popBackStack() }
        binding.infoButton.setOnClickListener { showSources() }
        binding.meaningList.adapter = meaningAdapter
        setUpMenu()
        setUpControls()

        val number = requireArguments().getInt("surahNumber")
        viewLifecycleOwner.lifecycleScope.launch {
            val loaded = AssetMemorizationRepository.get(requireContext()).getSurah(number)
            if (loaded != null) {
                surah = loaded
                val isUrdu = LanguageManager.current() == LanguageManager.URDU
                binding.titleText.text = if (isUrdu) loaded.urduName else loaded.englishName
                setUpReadyButton(loaded)
                render()
            }
        }
    }

    /** The three-line button opens the side panel. Back closes the panel before leaving the screen. */
    private fun setUpMenu() {
        binding.menuButton.setOnClickListener { openMenu() }

        val closeMenuOnBack = requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            enabled = false
        ) {
            closeMenu()
        }
        binding.drawerLayout.addDrawerListener(object : DrawerLayout.SimpleDrawerListener() {
            override fun onDrawerOpened(drawerView: View) {
                closeMenuOnBack.isEnabled = true
            }

            override fun onDrawerClosed(drawerView: View) {
                closeMenuOnBack.isEnabled = false
            }
        })
    }

    private fun openMenu() = binding.drawerLayout.openDrawer(GravityCompat.END)

    private fun closeMenu() = binding.drawerLayout.closeDrawer(GravityCompat.END)

    private fun setUpControls() {
        // Select the saved choices first, then listen for taps
        binding.scriptToggle.check(
            if (prefs.script == QuranScript.INDOPAK) R.id.btn_script_indopak else R.id.btn_script_uthmani
        )
        binding.modeToggle.check(if (showMeaning) R.id.btn_mode_meaning else R.id.btn_mode_page)
        binding.meaningLangToggle.check(
            if (meaningLanguage() == "ur") R.id.btn_meaning_ur else R.id.btn_meaning_en
        )

        // After a change the panel closes, so the learner sees the result straight away
        binding.scriptToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            prefs.script =
                if (checkedId == R.id.btn_script_indopak) QuranScript.INDOPAK else QuranScript.UTHMANI
            render()
            closeMenu()
        }
        binding.modeToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            showMeaning = checkedId == R.id.btn_mode_meaning
            render()
            closeMenu()
        }
        binding.meaningLangToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            prefs.meaningLanguage = if (checkedId == R.id.btn_meaning_ur) "ur" else "en"
            render()
            closeMenu()
        }

        // The size buttons keep the panel open, so the size can be changed more than once
        binding.btnSizeSmaller.setOnClickListener {
            prefs.sizeStep = prefs.sizeStep - 1
            render()
        }
        binding.btnSizeLarger.setOnClickListener {
            prefs.sizeStep = prefs.sizeStep + 1
            render()
        }
    }

    private fun setUpReadyButton(surah: MemSurah) {
        binding.readyButton.setOnClickListener {
            MemorizationProgressStore.get(requireContext()).markReadDone(surah.number)
            findNavController().navigate(
                R.id.action_readerFragment_to_memQuizFragment,
                bundleOf("surahNumber" to surah.number)
            )
        }
    }

    private fun render() {
        val surah = surah ?: return
        val script = prefs.script
        val typeface = ReaderStyle.typeface(requireContext(), script)
        val sizeSp = ReaderStyle.BASE_SIZE_SP * ReaderStyle.SIZE_SCALES[prefs.sizeStep]

        binding.fontNameText.setText(
            if (script == QuranScript.INDOPAK) R.string.reader_font_indopak else R.string.reader_font_uthmani
        )
        binding.btnSizeSmaller.alpha = if (prefs.sizeStep > 0) 1f else 0.4f
        binding.btnSizeLarger.alpha =
            if (prefs.sizeStep < ReaderStyle.SIZE_SCALES.lastIndex) 1f else 0.4f

        binding.pageGroup.isVisible = !showMeaning
        binding.meaningGroup.isVisible = showMeaning
        binding.meaningLangToggle.isVisible = showMeaning

        if (!showMeaning) {
            // Quran page: the whole surah as continuous text
            val basmala = surah.basmala
            binding.basmalaText.isVisible = basmala != null
            if (basmala != null) {
                binding.basmalaText.text =
                    if (script == QuranScript.INDOPAK) basmala.indopak else basmala.uthmani
                binding.basmalaText.typeface = typeface
                binding.basmalaText.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
                binding.basmalaText.setLineSpacing(0f, 1.6f)
            }

            binding.pageText.text = surah.ayahs.joinToString(" ") { ayahText(it, script) }
            binding.pageText.typeface = typeface
            binding.pageText.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
            binding.pageText.setLineSpacing(0f, if (script == QuranScript.INDOPAK) 1.75f else 1.6f)
        } else {
            // Meaning: each ayah with its translation
            val language = meaningLanguage()
            val rows = mutableListOf<MeaningRow>()
            surah.basmala?.let {
                rows += MeaningRow(
                    label = getString(R.string.reader_bismillah_label),
                    arabic = if (script == QuranScript.INDOPAK) it.indopak else it.uthmani,
                    translation = it.meaning.forLanguage(language)
                )
            }
            surah.ayahs.forEach {
                rows += MeaningRow(
                    label = getString(R.string.reader_ayah_label, it.number),
                    arabic = ayahText(it, script),
                    translation = it.meaning.forLanguage(language)
                )
            }
            meaningAdapter.submit(rows, typeface, sizeSp, language == "ur")
            binding.creditText.setText(
                if (language == "ur") R.string.reader_credit_urdu else R.string.reader_credit_english
            )
        }
    }

    /** The Indo-Pak text already includes its own ayah marker. The Uthmani text gets one added. */
    private fun ayahText(ayah: MemAyah, script: QuranScript): String =
        if (script == QuranScript.INDOPAK) {
            ayah.indopak
        } else {
            "${ayah.uthmani} \u06DD${ReaderStyle.arabicIndic(ayah.number)}"
        }

    private fun meaningLanguage(): String =
        prefs.meaningLanguage
            ?: if (LanguageManager.current() == LanguageManager.URDU) "ur" else "en"

    private fun showSources() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.reader_sources_title)
            .setMessage(R.string.reader_sources_text)
            .setPositiveButton(R.string.reader_sources_close, null)
            .show()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_SHOW_MEANING, showMeaning)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.meaningList.adapter = null
        _binding = null
    }

    companion object {
        private const val KEY_SHOW_MEANING = "show_meaning"
    }
}