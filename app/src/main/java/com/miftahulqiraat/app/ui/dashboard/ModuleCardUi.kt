package com.miftahulqiraat.app.ui.dashboard

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import com.miftahulqiraat.app.R
import com.miftahulqiraat.app.models.ModuleId
import com.miftahulqiraat.app.models.ModuleProgress

/** Everything one dashboard card needs to draw itself. */
data class ModuleCardUi(
    val id: ModuleId,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    @StringRes val badgeRes: Int,
    val percent: Int?,
    @ColorRes val badgeBackground: Int,
    @ColorRes val accent: Int
)

fun ModuleProgress.toCardUi(): ModuleCardUi = when (module) {
    ModuleId.MAKHARIJ -> ModuleCardUi(
        module, R.string.module_makharij_title, R.string.module_makharij_desc,
        R.string.badge_makharij, percent, R.color.emerald_light, R.color.emerald
    )
    ModuleId.TAJWEED -> ModuleCardUi(
        module, R.string.module_tajweed_title, R.string.module_tajweed_desc,
        R.string.badge_tajweed, percent, R.color.gold_light, R.color.gold_dark
    )
    ModuleId.SURAH_MEMORIZATION -> ModuleCardUi(
        module, R.string.module_surah_memorization_title, R.string.module_surah_memorization_desc,
        R.string.badge_surah_memorization, percent, R.color.emerald_light, R.color.emerald
    )
    ModuleId.SURAH_INFO -> ModuleCardUi(
        module, R.string.module_surah_info_title, R.string.module_surah_info_desc,
        R.string.badge_surah_info, percent, R.color.gold_light, R.color.gold_dark
    )
}