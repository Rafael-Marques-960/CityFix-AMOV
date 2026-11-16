package pt.isec.a2024152576.cityfix.ui.navigation

import kotlinx.serialization.Serializable
import pt.isec.a2024152576.cityfix.model.ProfileType

@Serializable data object LoginRoute
@Serializable data class RegisterRoute(val profileType: ProfileType)
@Serializable data class ResetPasswordRoute(val email: String)
@Serializable data object MfaEnrollRoute
@Serializable data class MfaChallengeRoute(val email: String = "")

@Serializable data object DashboardRoute
@Serializable data class AnonymousOutside10kmRoute(val distanceKm: Float)
@Serializable data object PublicIncidentsRoute
@Serializable data class PublicIncidentDetailRoute(val incidentId: Long)

@Serializable data object MyIncidentsRoute
@Serializable data class IncidentFormRoute(val prefillPavement: Boolean = false)
@Serializable data class IncidentDetailRoute(val incidentId: Long)
@Serializable data class ChatRoute(val incidentId: Long)
@Serializable data object ProfileRoute

@Serializable data object OperatorIncidentsRoute
@Serializable data object CitizensRoute
@Serializable data object CategoriesRoute