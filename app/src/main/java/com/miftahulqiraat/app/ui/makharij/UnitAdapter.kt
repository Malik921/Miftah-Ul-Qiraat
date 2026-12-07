package com.miftahulqiraat.app.ui.makharij

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.ItemUnitBinding
import com.miftahulqiraat.app.models.UnitState
import com.miftahulqiraat.app.utils.LanguageManager

private object UnitDiff : DiffUtil.ItemCallback<UnitState>() {
    override fun areItemsTheSame(old: UnitState, new: UnitState) = old.unit.id == new.unit.id
    override fun areContentsTheSame(old: UnitState, new: UnitState) = old == new
}

class UnitAdapter(
    private val onUnitClick: (UnitState) -> Unit
) : ListAdapter<UnitState, UnitAdapter.ViewHolder>(UnitDiff) {

    class ViewHolder(val binding: ItemUnitBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemUnitBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val state = getItem(position)
        val unit = state.unit
        val b = holder.binding
        val context = b.root.context
        val language = LanguageManager.current()

        b.numberText.text = unit.id.toString()
        b.arabicText.text = unit.arabicName
        b.titleText.text = unit.title.forLanguage(language)
        b.subtitleText.text = unit.subtitle.forLanguage(language)
        b.lessonsText.text = context.getString(R.string.unit_lessons_count, unit.lessons.size)

        val status = when {
            !state.isUnlocked -> context.getString(R.string.unit_status_locked)
            state.isPassed -> context.getString(R.string.unit_status_passed, state.bestScore ?: 0)
            state.lessonsDone -> context.getString(R.string.unit_status_lessons_done)
            else -> context.getString(R.string.unit_status_ready)
        }
        b.statusText.text = status
        b.statusText.setTextColor(
            ContextCompat.getColor(context, if (state.isPassed) R.color.emerald else R.color.charcoal)
        )

        b.stateIcon.setImageResource(
            when {
                !state.isUnlocked -> R.drawable.ic_lock
                state.isPassed -> R.drawable.ic_check
                else -> R.drawable.ic_chevron
            }
        )

        b.root.alpha = if (state.isUnlocked) 1f else 0.6f
        b.root.setOnClickListener { onUnitClick(state) }
    }
}