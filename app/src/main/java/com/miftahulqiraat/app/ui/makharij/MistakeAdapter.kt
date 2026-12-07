package com.miftahulqiraat.app.ui.makharij

import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.res.ResourcesCompat
import androidx.recyclerview.widget.RecyclerView
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.ItemMistakeBinding

/** One wrong answer, shown on the results screen. */
data class MistakeItem(
    val question: String,
    val answer: String,
    val answerIsArabic: Boolean,
    val explanation: String
)

class MistakeAdapter(
    private val items: List<MistakeItem>
) : RecyclerView.Adapter<MistakeAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemMistakeBinding) : RecyclerView.ViewHolder(binding.root)

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemMistakeBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val b = holder.binding
        val context = b.root.context

        b.questionText.text = item.question
        b.answerText.text = item.answer
        b.explanationText.text = item.explanation

        if (item.answerIsArabic) {
            b.answerText.typeface = ResourcesCompat.getFont(context, R.font.amiri_bold)
            b.answerText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
        } else {
            b.answerText.typeface = ResourcesCompat.getFont(context, R.font.inter_semibold)
            b.answerText.setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                context.resources.getDimension(R.dimen.body_text_size)
            )
        }
    }
}