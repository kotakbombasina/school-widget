package ru.schoolvidget.data

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import ru.schoolvidget.R

enum class Subject(@StringRes val titleRes: Int, @DrawableRes val icon: Int) {
    RUSSIAN(R.string.subject_russian, R.drawable.ic_subject_russian),
    LITERATURE(R.string.subject_literature, R.drawable.ic_subject_literature),
    ENGLISH(R.string.subject_english, R.drawable.ic_subject_english),
    ALGEBRA(R.string.subject_algebra, R.drawable.ic_subject_algebra),
    GEOMETRY(R.string.subject_geometry, R.drawable.ic_subject_geometry),
    PROBABILITY(R.string.subject_probability, R.drawable.ic_subject_probability),
    INFORMATICS(R.string.subject_informatics, R.drawable.ic_subject_informatics),
    HISTORY(R.string.subject_history, R.drawable.ic_subject_history),
    GEOGRAPHY(R.string.subject_geography, R.drawable.ic_subject_geography),
    PHYSICS(R.string.subject_physics, R.drawable.ic_subject_physics),
    CHEMISTRY(R.string.subject_chemistry, R.drawable.ic_subject_chemistry),
    BIOLOGY(R.string.subject_biology, R.drawable.ic_subject_biology),
    OBZR(R.string.subject_obzr, R.drawable.ic_subject_obzr),
    LABOR(R.string.subject_labor, R.drawable.ic_subject_labor),
    PE(R.string.subject_pe, R.drawable.ic_subject_pe),
    MUSIC(R.string.subject_music, R.drawable.ic_subject_music),
    IMPORTANT_TALK(R.string.subject_important_talk, R.drawable.ic_subject_important_conversation),
    CLASS_HOUR(R.string.subject_class_hour, R.drawable.ic_subject_class_hour),
    RUSSIA_HORIZONS(R.string.subject_russia_horizons, R.drawable.ic_subject_russia_horizons),
}
