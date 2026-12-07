package com.miftahulqiraat.app.ui.memorization

import android.graphics.Typeface
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.res.ResourcesCompat
import androidx.recyclerview.widget.RecyclerView
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.ItemAyahMeaningBinding

/** One row of the Meaning view: a label, the Arabic text, and its translation. */
data class MeaningRow(val label: String, val arabic: String, val translation: String)

class AyahMeaningAdapter : RecyclerView.Adapter<AyahMeaningAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemAyahMeaningBinding) : RecyclerView.ViewHolder(binding.root)

    private var rows: List<MeaningRow> = emptyList()
    private var arabicTypeface: Typeface? = null
    private var arabicSizeSp = 30f
    private var urduMeaning = false

    fun submit(rows: List<MeaningRow>, typeface: Typeface?, sizeSp: Float, urdu: Boolean) {
        this.rows = rows
        this.arabicTypeface = typeface
        this.arabicSizeSp = sizeSp
        this.urduMeaning = urdu
        notifyDataSetChanged() // at most 12 rows, so a full refresh is fine
    }

    override fun getItemCount(): Int = rows.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemAyahMeaningBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val row = rows[position]
        val b = holder.binding
        val context = b.root.context

        b.labelText.text = row.label

        b.arabicText.text = row.arabic
        b.arabicText.typeface = arabicTypeface
        b.arabicText.setTextSize(TypedValue.COMPLEX_UNIT_SP, arabicSizeSp)
        b.arabicText.setLineSpacing(0f, 1.6f)

        b.translationText.text = row.translation
        if (urduMeaning) {
            // Urdu translation always uses the Nastaliq font, whatever the app language is
            b.translationText.typeface =
                ResourcesCompat.getFont(context, R.font.noto_nastaliq_urdu_regular)
            b.translationText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            b.translationText.setLineSpacing(0f, 1.8f)
            b.translationText.layoutDirection = View.LAYOUT_DIRECTION_RTL
        } else {
            b.translationText.typeface = ResourcesCompat.getFont(context, R.font.inter_regular)
            b.translationText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            b.translationText.setLineSpacing(0f, 1.3f)
            b.translationText.layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
    }
}


