package com.miftahulqiraat.app.utils

import com.miftahulqiraat.app.models.MemAyah
import com.miftahulqiraat.app.models.MemQuizOption
import com.miftahulqiraat.app.models.MemQuizQuestion
import com.miftahulqiraat.app.models.MemSurah
import kotlin.math.abs
import kotlin.random.Random

/** Builds one memorization quiz: ayahs with one missing word, straight from the verified Quran text. */
object MemQuizBuilder {

    const val QUIZ_SIZE = 5
    private const val MIN_LETTERS = 2
    private const val OPTION_COUNT = 4

    private data class Candidate(val ayah: MemAyah, val wordIndex: Int) {
        val key: String get() = "${ayah.number}:$wordIndex"
    }

    fun uthmaniWords(ayah: MemAyah): List<String> =
        ayah.uthmani.split(' ').filter { it.isNotBlank() }

    /** Indo-Pak words, without the ayah marker. Both scripts have the same words in the same order. */
    fun indopakWords(ayah: MemAyah): List<String> =
        ayah.indopak.split(' ')
            .filter { it.isNotBlank() && !it.contains('\u06DD') }
            .map { it.substringBefore('\u202E') }

    fun indopakMarker(ayah: MemAyah): String =
        ayah.indopak.split(' ').lastOrNull { it.contains('\u06DD') } ?: "\u06DD"

    /**
     * Picks [QUIZ_SIZE] words to blank out. Up to half come from [priorityKeys]
     * (words the learner missed last time). Each question uses a different ayah when possible.
     */
    fun build(
        surah: MemSurah,
        allSurahs: List<MemSurah>,
        priorityKeys: Set<String>,
        random: Random = Random.Default
    ): List<MemQuizQuestion> {
        val candidates = surah.ayahs.flatMap { ayah ->
            val uthmani = uthmaniWords(ayah)
            val indopak = indopakWords(ayah)
            // Never mix up the two scripts: skip an ayah whose word lists do not line up
            if (uthmani.size != indopak.size) {
                emptyList()
            } else {
                uthmani.indices
                    .filter { letterCount(uthmani[it]) >= MIN_LETTERS }
                    .map { Candidate(ayah, it) }
            }
        }
        val count = minOf(QUIZ_SIZE, candidates.size)

        val missed = candidates.filter { it.key in priorityKeys }.shuffled(random)
        val chosen = ArrayList<Candidate>(count)
        chosen += missed.take((count + 1) / 2)

        val usedAyahs = chosen.map { it.ayah.number }.toMutableSet()
        val fresh = candidates.filter { it !in chosen }.shuffled(random)
        for (candidate in fresh) {
            if (chosen.size >= count) break
            if (usedAyahs.add(candidate.ayah.number)) chosen += candidate
        }
        // Short surahs have fewer ayahs than questions: use another word from the same ayah
        for (candidate in fresh) {
            if (chosen.size >= count) break
            if (candidate !in chosen) chosen += candidate
        }

        val localPool = surah.ayahs.flatMap { poolOf(it) }
        val otherPool = allSurahs.filter { it.number != surah.number }
            .flatMap { s -> s.ayahs.flatMap { poolOf(it) } }

        return chosen.shuffled(random).map { toQuestion(it, localPool, otherPool, random) }
    }

    private fun poolOf(ayah: MemAyah): List<MemQuizOption> {
        val uthmani = uthmaniWords(ayah)
        val indopak = indopakWords(ayah)
        if (uthmani.size != indopak.size) return emptyList()
        return uthmani.indices
            .filter { letterCount(uthmani[it]) >= MIN_LETTERS }
            .map { MemQuizOption(uthmani[it], indopak[it]) }
    }

    private fun toQuestion(
        candidate: Candidate,
        localPool: List<MemQuizOption>,
        otherPool: List<MemQuizOption>,
        random: Random
    ): MemQuizQuestion {
        val uthmani = uthmaniWords(candidate.ayah)
        val indopak = indopakWords(candidate.ayah)
        val correct = MemQuizOption(uthmani[candidate.wordIndex], indopak[candidate.wordIndex])

        val options = (listOf(correct) + pickDistractors(correct, localPool, otherPool, random))
            .shuffled(random)

        return MemQuizQuestion(
            key = candidate.key,
            ayahNumber = candidate.ayah.number,
            uthmaniWords = uthmani,
            indopakWords = indopak,
            indopakMarker = indopakMarker(candidate.ayah),
            blankIndex = candidate.wordIndex,
            options = options,
            correctIndex = options.indexOf(correct),
            meaning = candidate.ayah.meaning
        )
    }

    /** Wrong answers come from the same surah first, and look like the right answer (similar length). */
    private fun pickDistractors(
        correct: MemQuizOption,
        localPool: List<MemQuizOption>,
        otherPool: List<MemQuizOption>,
        random: Random
    ): List<MemQuizOption> {
        val correctCore = skeleton(correct.uthmani)
        val chosen = mutableListOf<MemQuizOption>()

        fun fill(pool: List<MemQuizOption>) {
            val ordered = pool.distinctBy { it.uthmani }
                .shuffled(random)
                .sortedBy { abs(skeleton(it.uthmani).length - correctCore.length) }
            for (option in ordered) {
                if (chosen.size >= OPTION_COUNT - 1) return
                val core = skeleton(option.uthmani)
                if (core == correctCore || chosen.any { skeleton(it.uthmani) == core }) continue
                chosen += option
            }
        }

        fill(localPool)
        if (chosen.size < OPTION_COUNT - 1) fill(otherPool)
        return chosen
    }

    private fun letterCount(word: String): Int = word.count { it.isLetter() }

    /** Letters only, so two spellings that differ just in vowel marks count as the same word. */
    private fun skeleton(word: String): String =
        word.filter { it.isLetter() }.replace('ٱ', 'ا')
}