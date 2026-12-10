package ru.schoolvidget.data

import androidx.annotation.DrawableRes
import ru.schoolvidget.R

enum class Subject(val title: String, @DrawableRes val icon: Int) {
    RUSSIAN("Русский язык", R.drawable.ic_subject_russian),
    LITERATURE("Литература", R.drawable.ic_subject_literature),
    ENGLISH("Английский язык", R.drawable.ic_subject_english),
    ALGEBRA("Алгебра", R.drawable.ic_subject_algebra),
    GEOMETRY("Геометрия", R.drawable.ic_subject_geometry),
    PROBABILITY("Вероятность", R.drawable.ic_subject_probability),
    INFORMATICS("Информатика", R.drawable.ic_subject_informatics),
    HISTORY("История", R.drawable.ic_subject_history),
    GEOGRAPHY("География", R.drawable.ic_subject_geography),
    PHYSICS("Физика", R.drawable.ic_subject_physics),
    CHEMISTRY("Химия", R.drawable.ic_subject_chemistry),
    BIOLOGY("Биология", R.drawable.ic_subject_biology),
    OBZR("ОБЗР", R.drawable.ic_subject_obzr),
    LABOR("Труд", R.drawable.ic_subject_labor),
    PE("Физическая культура", R.drawable.ic_subject_pe),
    MUSIC("Музыка", R.drawable.ic_subject_music),
    IMPORTANT_TALK("Разговор о важном", R.drawable.ic_subject_important_conversation),
    CLASS_HOUR("Классный час", R.drawable.ic_subject_class_hour),
    RUSSIA_HORIZONS("Россия — мои горизонты", R.drawable.ic_subject_russia_horizons),
}
