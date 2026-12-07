package com.miftahulqiraat.app.ui.dashboard

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.databinding.ItemModuleBinding
import com.miftahulqiraat.app.models.ModuleId

private object ModuleDiff : DiffUtil.ItemCallback<ModuleCardUi>() {
    override fun areItemsTheSame(old: ModuleCardUi, new: ModuleCardUi) = old.id == new.id
    override fun areContentsTheSame(old: ModuleCardUi, new: ModuleCardUi) = old == new
}

class ModuleAdapter(
    private val onModuleClick: (ModuleId) -> Unit
) : ListAdapter<ModuleCardUi, ModuleAdapter.ViewHolder>(ModuleDiff) {

    class ViewHolder(val binding: ItemModuleBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemModuleBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        val b = holder.binding
        val context = b.root.context
        val accent = ContextCompat.getColor(context, item.accent)
        val soft = ContextCompat.getColor(context, item.badgeBackground)

        b.badgeContainer.backgroundTintList = ColorStateList.valueOf(soft)
        b.badgeText.setText(item.badgeRes)
        b.badgeText.setTextColor(accent)
        b.titleText.setText(item.titleRes)
        b.descText.setText(item.descRes)

        val percent = item.percent
        b.progressGroup.isVisible = percent != null
        if (percent != null) {
            b.progressBar.setIndicatorColor(accent)
            b.progressBar.trackColor = soft
            b.progressBar.setProgressCompat(percent, false)
            b.percentText.text = context.getString(R.string.module_progress_percent, percent)
            b.percentText.setTextColor(accent)
        }

        b.root.setOnClickListener { onModuleClick(item.id) }
    }
}