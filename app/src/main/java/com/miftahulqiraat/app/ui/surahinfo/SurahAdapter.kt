package com.miftahulqiraat.app.ui.surahinfo

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.ItemSurahBinding
import com.miftahulqiraat.app.models.RevelationType
import com.miftahulqiraat.app.models.Surah
import com.miftahulqiraat.app.utils.LanguageManager

private object SurahDiff : DiffUtil.ItemCallback<Surah>() {
    override fun areItemsTheSame(old: Surah, new: Surah) = old.number == new.number
    override fun areContentsTheSame(old: Surah, new: Surah) = old == new
}

class SurahAdapter(
    private val onSurahClick: (Surah) -> Unit
) : ListAdapter<Surah, SurahAdapter.ViewHolder>(SurahDiff) {

    class ViewHolder(val binding: ItemSurahBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemSurahBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val surah = getItem(position)
        val b = holder.binding
        val context = b.root.context
        val language = LanguageManager.current()

        val placeLabel = context.getString(
            when (surah.revelationType) {
                RevelationType.MAKKI -> R.string.filter_makki
                RevelationType.MADANI -> R.string.filter_madani
                RevelationType.DISPUTED -> R.string.filter_disputed
            }
        )

        b.numberText.text = surah.number.toString()
        b.nameText.text =
            if (language == LanguageManager.URDU) surah.urduName else surah.englishName
        b.subtitleText.text = context.getString(
            R.string.surah_subtitle, surah.nameMeaning.forLanguage(language), placeLabel
        )
        b.arabicText.text = surah.arabicName

        b.root.setOnClickListener { onSurahClick(surah) }
    }
}