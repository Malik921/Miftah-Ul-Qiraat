
package com.miftahulqiraat.app.ui.tajweed

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.miftahulqiraat.app.databinding.ItemTajweedRuleBinding
import com.miftahulqiraat.app.models.TajweedRule

class TajweedRuleAdapter(
    private val onRuleClick: (TajweedRule) -> Unit
) : RecyclerView.Adapter<TajweedRuleAdapter.RuleViewHolder>() {

    private val rules = mutableListOf<TajweedRule>()

    companion object {
        private const val PREFS_NAME = "progress_store"
        private const val COMPLETED_RULES_KEY = "tajweed_completed_rules"
    }

    fun submitList(newRules: List<TajweedRule>) {
        rules.clear()

        // Always show the rules in the order set in the JSON
        // (Ghunnah first).
        rules.addAll(newRules.sortedBy { it.order })

        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RuleViewHolder {

        val binding = ItemTajweedRuleBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return RuleViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: RuleViewHolder,
        position: Int
    ) {
        holder.bind(rules[position])
    }

    override fun getItemCount(): Int = rules.size

    inner class RuleViewHolder(
        private val binding: ItemTajweedRuleBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(rule: TajweedRule) {

            val context = binding.root.context
            val isUrdu = TajweedTextHelper.isUrdu(context)

            binding.ruleNumber.text =
                rule.order.toString().padStart(2, '0')

            // The full explanation remains on the lesson screen.
            binding.ruleArabic.visibility = View.GONE

            if (isUrdu) {

                binding.ruleName.text = rule.name.urdu

                TajweedTextHelper.applyUrduStyle(
                    binding.ruleName,
                    lineSpacing = 1.0f
                )

                binding.ruleTransliteration.visibility = View.GONE

            } else {

                binding.ruleName.text = rule.name.english

                binding.ruleTransliteration.text = rule.transliteration
                binding.ruleTransliteration.visibility = View.VISIBLE
            }

            // Check whether this particular rule has been passed.
            val prefs = context.getSharedPreferences(
                PREFS_NAME,
                android.content.Context.MODE_PRIVATE
            )

            val completedRules = prefs.getStringSet(
                COMPLETED_RULES_KEY,
                emptySet()
            )

            val isCompleted = completedRules?.contains(rule.id) == true

            if (isCompleted) {

                val percentage = prefs.getInt(
                    "tajweed_score_${rule.id}",
                    0
                )

                binding.ruleDescription.text =
                    if (isUrdu) {
                        "کوئز پاس · $percentage٪"
                    } else {
                        "Quiz Passed · $percentage%"
                    }

                binding.ruleDescription.visibility = View.VISIBLE

                if (isUrdu) {
                    TajweedTextHelper.applyUrduStyle(
                        binding.ruleDescription,
                        lineSpacing = 1.0f
                    )
                }

            } else {

                binding.ruleDescription.text = ""
                binding.ruleDescription.visibility = View.GONE
            }

            binding.root.setOnClickListener {
                onRuleClick(rule)
            }
        }
    }
}
