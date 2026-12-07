package com.miftahulqiraat.app.utils

import com.miftahulqiraat.app.models.QuizQuestion
import kotlin.random.Random

/** Builds one quiz attempt from a unit's question bank. */
object QuizBuilder {

    /**
     * Picks [size] random questions. Up to half come from [priorityIds] (questions the
     * learner got wrong last time). Then the question order and every question's
     * option order are shuffled.
     */
    fun build(
        bank: List<QuizQuestion>,
        size: Int,
        priorityIds: Set<String>,
        random: Random = Random.Default
    ): List<QuizQuestion> {
        val count = minOf(size, bank.size)
        val priority = bank.filter { it.id in priorityIds }.shuffled(random)
        val others = bank.filter { it.id !in priorityIds }.shuffled(random)

        val priorityCount = minOf(priority.size, (count + 1) / 2)
        val chosen = ArrayList<QuizQuestion>(count)
        chosen += priority.take(priorityCount)
        chosen += others.take(count - chosen.size)
        // If there were too few other questions, fill the rest with remaining missed ones
        if (chosen.size < count) {
            chosen += priority.drop(priorityCount).take(count - chosen.size)
        }

        return chosen.shuffled(random).map { shuffleOptions(it, random) }
    }

    private fun shuffleOptions(question: QuizQuestion, random: Random): QuizQuestion {
        val order = question.options.indices.shuffled(random)
        return question.copy(
            options = order.map { question.options[it] },
            correctIndex = order.indexOf(question.correctIndex)
        )
    }
}