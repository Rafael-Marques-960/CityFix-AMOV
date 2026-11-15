package pt.isec.a2024152576.cityfix.model

enum class ProfileType {
    CITIZEN,
    OPERATOR
}

enum class ProfileStatus {
    PENDING,
    ACTIVE,
    REJECTED
}

enum class Situation {
    DAMAGE,
    FAILURE,
    DESTRUCTION,
    THEFT
}

enum class Visibility {
    PUBLIC,
    PRIVATE
}

enum class MediaType {
    IMAGE,
    VIDEO
}

enum class IncidentStatus {
    OPEN,
    INFO_REQUEST,
    IN_RESOLUTION,
    RESOLVED,
    CLOSED;

    val active: Boolean
        get() = this == OPEN || this == INFO_REQUEST || this == IN_RESOLUTION
}
