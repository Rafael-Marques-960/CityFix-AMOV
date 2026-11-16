package pt.isec.a2024152576.cityfix.ui

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.IncidentFilter
import pt.isec.a2024152576.cityfix.model.IncidentStatus
import pt.isec.a2024152576.cityfix.model.Situation
import pt.isec.a2024152576.cityfix.ui.theme.StatusClosed
import pt.isec.a2024152576.cityfix.ui.theme.StatusInResolution
import pt.isec.a2024152576.cityfix.ui.theme.StatusInfoRequest
import pt.isec.a2024152576.cityfix.ui.theme.StatusOpen
import pt.isec.a2024152576.cityfix.ui.theme.StatusResolved

@get:StringRes
val Situation.label: Int
    get() = when (this) {
        Situation.DAMAGE -> R.string.situation_damage
        Situation.FAILURE -> R.string.situation_failure
        Situation.DESTRUCTION -> R.string.situation_destruction
        Situation.THEFT -> R.string.situation_theft
    }

@get:StringRes
val IncidentStatus.label: Int
    get() = when (this) {
        IncidentStatus.OPEN -> R.string.status_open
        IncidentStatus.INFO_REQUEST -> R.string.status_info_request
        IncidentStatus.IN_RESOLUTION -> R.string.status_in_resolution
        IncidentStatus.RESOLVED -> R.string.status_resolved
        IncidentStatus.CLOSED -> R.string.status_closed
    }

val IncidentStatus.color: Color
    get() = when (this) {
        IncidentStatus.OPEN -> StatusOpen
        IncidentStatus.INFO_REQUEST -> StatusInfoRequest
        IncidentStatus.IN_RESOLUTION -> StatusInResolution
        IncidentStatus.RESOLVED -> StatusResolved
        IncidentStatus.CLOSED -> StatusClosed
    }

@get:StringRes
val IncidentFilter.label: Int
    get() = when (this) {
        IncidentFilter.ALL -> R.string.filter_all
        IncidentFilter.OPEN -> R.string.filter_open
        IncidentFilter.INFO_REQUEST -> R.string.filter_info
        IncidentFilter.IN_PROGRESS -> R.string.filter_in_progress
        IncidentFilter.RESOLVED -> R.string.filter_resolved
    }
