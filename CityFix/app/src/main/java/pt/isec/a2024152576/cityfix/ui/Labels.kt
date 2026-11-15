package pt.isec.a2024152576.cityfix.ui

import androidx.annotation.StringRes
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.Situation

@get:StringRes
val Situation.label: Int
    get() = when (this) {
        Situation.DAMAGE -> R.string.situation_damage
        Situation.FAILURE -> R.string.situation_failure
        Situation.DESTRUCTION -> R.string.situation_destruction
        Situation.THEFT -> R.string.situation_theft
    }
