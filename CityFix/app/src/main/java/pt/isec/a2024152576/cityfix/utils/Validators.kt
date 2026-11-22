package pt.isec.a2024152576.cityfix.utils

import androidx.annotation.StringRes
import pt.isec.a2024152576.cityfix.R

object Validators {
    private val PT_PHONE_REGEX = Regex("^(?:(?:\\+|00)351)?[29]\\d{8}$")
    private val INTERNATIONAL_PHONE_REGEX = Regex("^\\+[1-9]\\d{7,14}$")
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    @StringRes
    fun required(value: String): Int? =
        if (value.trim().isEmpty()) R.string.error_field_required else null

    @StringRes
    fun email(value: String): Int? {
        val trimmed = value.trim()
        return when {
            trimmed.isEmpty() -> R.string.error_field_required
            !EMAIL_REGEX.matches(trimmed) -> R.string.error_invalid_email
            else -> null
        }
    }

    @StringRes
    fun operatorEmail(value: String): Int? {
        val baseError = email(value)
        if (baseError != null) return baseError
        val domain = value.trim().substringAfter("@").lowercase()
        return if (domain == "cm-coimbra.pt") null else R.string.error_email_domain
    }

    @StringRes
    fun phone(value: String): Int? {
        val sanitized = value.replace(Regex("[\\s\\-\\(\\)]"), "")
        return when {
            sanitized.isEmpty() -> R.string.error_field_required
            !PT_PHONE_REGEX.matches(sanitized) && !INTERNATIONAL_PHONE_REGEX.matches(sanitized) -> R.string.error_invalid_phone
            else -> null
        }
    }

    @StringRes
    fun password(value: String): Int? =
        when {
            value.isEmpty() -> R.string.error_field_required
            value.length < 8 -> R.string.error_password_too_short
            else -> null
        }

    @StringRes
    fun nif(value: String): Int? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return R.string.error_field_required
        if (trimmed.length != 9 || !trimmed.all { it.isDigit() }) return R.string.error_invalid_nif
        val sum = (0 until 8).sumOf { (trimmed[it] - '0') * (9 - it) }
        val check = 11 - sum % 11
        val expected = if (check >= 10) 0 else check
        return if (trimmed[8] - '0' == expected) null else R.string.error_invalid_nif
    }
}