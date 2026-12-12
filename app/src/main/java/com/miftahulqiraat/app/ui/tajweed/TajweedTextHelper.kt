package com.miftahulqiraat.app.ui.tajweed

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.MetricAffectingSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.View
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.os.ConfigurationCompat
import com.miftahulqiraat.app.R

/**
 * Shared language, font and highlighting logic for the Tajweed module.
 */
object TajweedTextHelper {

    /** Colour for the letters where the rule applies. */
    val RULE_HIGHLIGHT_COLOR: Int = Color.parseColor("#C62828")

    // Common names for the Noto Nastaliq Urdu font in res/font.
    // The first one found in the project is used.
    private val URDU_FONT_NAMES = listOf(
        "noto_nastaliq_urdu",
        "noto_nastaliq_urdu_regular",
        "notonastaliqurdu_regular",
        "notonastaliqurdu",
        "noto_nastaliq_urdu_medium",
        "noto_nastaliq_urdu_bold"
    )

    private var urduTypeface: Typeface? = null
    private var urduFontSearched = false

    private var arabicTypeface: Typeface? = null

    /**
     * A single Arabic letter written on its own, e.g. "ت" in
     * "ت ث ج". Used to put commas between letters in a list.
     * The JSON file is not changed; commas are added only on screen.
     */
    private val LETTER_LIST_GAP = Regex(
        """(?<=^|\s)([\u0621-\u064A\u0671-\u06D3])\s+(?=[\u0621-\u064A\u0671-\u06D3](?:\s|$|[،,.۔:;؛)(]))"""
    )

    // ------------------------------------------------------------
    // Fonts
    // ------------------------------------------------------------

    /** Same check Android uses to choose values-ur/strings.xml. */
    fun isUrdu(context: Context): Boolean {
        val locale = ConfigurationCompat
            .getLocales(context.resources.configuration)
            .get(0)
        return locale?.language == "ur"
    }

    private fun findUrduTypeface(context: Context): Typeface? {

        if (urduFontSearched) return urduTypeface
        urduFontSearched = true

        for (name in URDU_FONT_NAMES) {

            val fontId = context.resources.getIdentifier(
                name,
                "font",
                context.packageName
            )

            if (fontId != 0) {
                urduTypeface = try {
                    ResourcesCompat.getFont(context, fontId)
                } catch (exception: Exception) {
                    null
                }
                if (urduTypeface != null) break
            }
        }

        return urduTypeface
    }

    /** Amiri Bold, the same Quranic font used for the Arabic examples. */
    fun arabicTypeface(context: Context): Typeface? {

        if (arabicTypeface == null) {
            arabicTypeface = try {
                ResourcesCompat.getFont(context, R.font.amiri_bold)
            } catch (exception: Exception) {
                null
            }
        }

        return arabicTypeface
    }

    /**
     * Right-to-left, Nastaliq font for Urdu.
     * lineSpacing: 1.6 for long paragraphs, 1.0 for short headings.
     */
    fun applyUrduStyle(view: TextView, lineSpacing: Float = 1.6f) {

        findUrduTypeface(view.context)?.let { view.typeface = it }

        view.textDirection = View.TEXT_DIRECTION_RTL
        view.textAlignment = View.TEXT_ALIGNMENT_TEXT_START
        view.setLineSpacing(0f, lineSpacing)
    }

    /**
     * Puts a different font on part of a TextView. Used so Arabic
     * letters inside English or Urdu sentences use the Amiri font.
     */
    private class FontSpan(private val font: Typeface) : MetricAffectingSpan() {

        override fun updateDrawState(paint: TextPaint) {
            paint.typeface = font
        }

        override fun updateMeasureState(paint: TextPaint) {
            paint.typeface = font
        }
    }

    // ------------------------------------------------------------
    // Character helpers
    // ------------------------------------------------------------

    /** Harakat such as fatha, sukun and shadda. */
    private fun isMark(ch: Char): Boolean =
        Character.getType(ch) == Character.NON_SPACING_MARK.toInt()

    private fun isArabicLetter(ch: Char): Boolean {
        val inArabicBlock =
            ch in '\u0600'..'\u06FF' ||
                    ch in '\u0750'..'\u077F' ||
                    ch in '\u08A0'..'\u08FF' ||
                    ch in '\uFB50'..'\uFDFF' ||
                    ch in '\uFE70'..'\uFEFF'
        return inArabicBlock && Character.isLetter(ch)
    }

    private fun highlight(
        context: Context,
        builder: SpannableStringBuilder,
        start: Int,
        end: Int,
        sizeMultiplier: Float
    ) {
        val flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE

        builder.setSpan(ForegroundColorSpan(RULE_HIGHLIGHT_COLOR), start, end, flags)
        builder.setSpan(RelativeSizeSpan(sizeMultiplier), start, end, flags)

        val font = arabicTypeface(context)
        if (font != null) {
            builder.setSpan(FontSpan(font), start, end, flags)
        } else {
            builder.setSpan(StyleSpan(Typeface.BOLD), start, end, flags)
        }
    }

    // ------------------------------------------------------------
    // Explanation text
    // ------------------------------------------------------------

    /**
     * 1. Adds commas between letters in a list:
     *    "ت ث ج" becomes "ت، ث، ج" (Urdu) or "ت, ث, ج" (English).
     * 2. Makes the first sentence (main point) bold, if asked.
     * 3. Shows Arabic letters and words big, red, in the Amiri font.
     */
    fun styleExplanation(
        context: Context,
        text: String,
        isUrdu: Boolean,
        boldFirstSentence: Boolean
    ): CharSequence {

        val separator = if (isUrdu) "$1، " else "$1, "
        val withCommas = text.replace(LETTER_LIST_GAP, separator)

        val builder = SpannableStringBuilder(withCommas)

        if (boldFirstSentence) {
            val end = withCommas.indexOfFirst { it == '.' || it == '۔' }
            if (end > 0) {
                builder.setSpan(
                    StyleSpan(Typeface.BOLD),
                    0,
                    end + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }

        if (isUrdu) {
            highlightArabicInUrdu(context, withCommas, builder)
        } else {
            highlightArabicRuns(context, withCommas, builder)
        }

        return builder
    }

    /** English text: every Arabic letter or word is highlighted. */
    private fun highlightArabicRuns(
        context: Context,
        text: String,
        builder: SpannableStringBuilder
    ) {
        var i = 0
        while (i < text.length) {
            if (isArabicLetter(text[i])) {
                val start = i
                i++
                while (i < text.length &&
                    (isArabicLetter(text[i]) || isMark(text[i]))
                ) {
                    i++
                }
                highlight(context, builder, start, i, 1.45f)
            } else {
                i++
            }
        }
    }

    /**
     * Urdu text uses the same script as Arabic, so we highlight:
     *  - single letters on their own, e.g. (نْ), ق
     *  - words with harakat, e.g. يَنْمُو, قُطْبُ جَدّ
     *    (Urdu words don't carry harakat, except tanween in
     *    words like تقریباً, which is ignored).
     */
    private fun highlightArabicInUrdu(
        context: Context,
        text: String,
        builder: SpannableStringBuilder
    ) {
        var i = 0
        while (i < text.length) {

            if (text[i].isWhitespace()) {
                i++
                continue
            }

            val tokenStart = i
            while (i < text.length && !text[i].isWhitespace()) i++
            val tokenEnd = i

            // Ignore brackets and punctuation around the word.
            var start = tokenStart
            var end = tokenEnd
            while (start < end && !Character.isLetter(text[start])) start++
            while (end > start &&
                !(Character.isLetter(text[end - 1]) || isMark(text[end - 1]))
            ) {
                end--
            }

            if (start >= end) continue

            val letterCount =
                (start until end).count { Character.isLetter(text[it]) }

            val hasArabicHarakat = (start until end).any {
                isMark(text[it]) && text[it] != '\u064B'
            }

            if (letterCount == 1 || hasArabicHarakat) {
                highlight(context, builder, start, end, 1.25f)
            }
        }
    }

    // ------------------------------------------------------------
    // Quranic example: colour the letters where the rule applies
    // ------------------------------------------------------------

    /**
     * Finds the focus letters (e.g. "نْ ق") inside the Arabic
     * example (e.g. "مِنْ قَبْلُ") and colours them. The Arabic
     * text itself is not changed.
     */
    fun highlightFocus(arabic: String, focus: String): CharSequence {

        val builder = SpannableStringBuilder(arabic)

        val focusLetters = focus.filter { Character.isLetter(it) }
        if (focusLetters.isEmpty()) return builder

        val positions = arabic.indices.filter { Character.isLetter(arabic[it]) }

        for (startIndex in 0..(positions.size - focusLetters.length)) {

            val matches = focusLetters.indices.all { offset ->
                arabic[positions[startIndex + offset]] == focusLetters[offset]
            }

            if (matches) {

                val start = positions[startIndex]
                var end = positions[startIndex + focusLetters.length - 1] + 1

                // Include the harakat on the last letter.
                while (end < arabic.length && isMark(arabic[end])) end++

                builder.setSpan(
                    ForegroundColorSpan(RULE_HIGHLIGHT_COLOR),
                    start,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                break
            }
        }

        return builder
    }
}