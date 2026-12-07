package com.miftahulqiraat.app.ui.memorization

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.models.QuranScript

/** Quran text styling shared by the reader and the quiz. */
object ReaderStyle {

    const val BASE_SIZE_SP = 30f
    val SIZE_SCALES = listOf(0.8f, 1f, 1.25f, 1.5f)

    fun typeface(context: Context, script: QuranScript): Typeface? =
        ResourcesCompat.getFont(
            context,
            if (script == QuranScript.INDOPAK) R.font.digitalkhatt_indopak else R.font.amiri_quran_regular
        )

    fun arabicIndic(number: Int): String =
        number.toString().map { '\u0660' + (it - '0') }.joinToString("")
}