package com.miftahulqiraat.app.ui.makharij

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.miftahulqiraat.app.databinding.ItemExampleBinding
import com.miftahulqiraat.app.databinding.ItemLessonCardBinding
import com.miftahulqiraat.app.models.LessonCard
import com.miftahulqiraat.app.utils.LanguageManager

class LessonCardAdapter(
    private val cards: List<LessonCard>
) : RecyclerView.Adapter<LessonCardAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemLessonCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun getItemCount(): Int = cards.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemLessonCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val card = cards[position]
        val b = holder.binding
        val language = LanguageManager.current()

        b.titleText.text = card.title.forLanguage(language)
        b.lettersText.text = card.letters
        b.bodyText.text = card.body.forLanguage(language)
        b.tipText.text = card.tip.forLanguage(language)

        b.examplesGroup.isVisible = card.examples.isNotEmpty()
        b.examplesContainer.removeAllViews()
        val inflater = LayoutInflater.from(b.root.context)
        card.examples.forEach { example ->
            val row = ItemExampleBinding.inflate(inflater, b.examplesContainer, false)
            row.arabicText.text = example.arabic
            row.translitText.text = example.transliteration
            b.examplesContainer.addView(row.root)
        }
    }
}