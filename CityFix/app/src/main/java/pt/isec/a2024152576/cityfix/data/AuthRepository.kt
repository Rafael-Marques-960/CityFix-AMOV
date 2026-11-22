package pt.isec.a2024152576.cityfix.data

import android.content.Context
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.mfa.AuthenticatorAssuranceLevel
import io.github.jan.supabase.auth.mfa.FactorType
import io.github.jan.supabase.auth.mfa.MfaFactor
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import pt.isec.a2024152576.cityfix.model.NifAvailableParams
import pt.isec.a2024152576.cityfix.model.Profile
import pt.isec.a2024152576.cityfix.model.ProfileStatus
import pt.isec.a2024152576.cityfix.model.ProfileType
import io.github.jan.supabase.storage.storage
import java.io.File
import pt.isec.a2024152576.cityfix.utils.ClosureScheduler


class AuthRepository(
    private val supabase: SupabaseClient,
    private val jsonCache: JsonCache? = null,
    private val context: Context? = null
) {

    private val prefs = context?.getSharedPreferences("cityfix_auth", Context.MODE_PRIVATE)

    @Volatile
    private var memoryEmail2faVerified: Boolean = false

    var email2faVerifiedInSession: Boolean
        get() {
            val uid = currentUserId()
            if (uid != null && prefs != null) {
                return prefs.getBoolean("email_2fa_verified_$uid", memoryEmail2faVerified)
            }
            return memoryEmail2faVerified
        }
        private set(value) {
            memoryEmail2faVerified = value
            val uid = currentUserId()
            if (prefs != null) {
                val editor = prefs.edit()
                if (!value) {
                    prefs.all.keys
                        .filter { it.startsWith("email_2fa_verified_") }
                        .forEach { editor.remove(it) }
                }
                if (uid != null) {
                    editor.putBoolean("email_2fa_verified_$uid", value)
                }
                editor.apply()
            }
        }

    @Volatile
    var activeOtpEmail: String = prefs?.getString("active_otp_email", "") ?: ""
        private set(value) {
            field = value
            prefs?.edit()?.putString("active_otp_email", value)?.apply()
        }

    @Volatile
    var otpExpiresAtMs: Long = prefs?.getLong("otp_expires_at_ms", 0L) ?: 0L
        private set(value) {
            field = value
            prefs?.edit()?.putLong("otp_expires_at_ms", value)?.apply()
        }

    fun remainingOtpSeconds(email: String): Int {
        val target = email.trim()
        if (target.isBlank() || !activeOtpEmail.equals(target, ignoreCase = true)) return 0
        val diffMs = otpExpiresAtMs - System.currentTimeMillis()
        return if (diffMs > 0L) ((diffMs + 999L) / 1000L).toInt().coerceAtMost(60) else 0
    }

    fun markOtpActive(email: String, durationSeconds: Int = 60) {
        activeOtpEmail = email.trim()
        otpExpiresAtMs = System.currentTimeMillis() + durationSeconds * 1000L
    }

    fun clearActiveOtp() {
        activeOtpEmail = ""
        otpExpiresAtMs = 0L
    }

    val sessionStatus: StateFlow<io.github.jan.supabase.auth.status.SessionStatus>
        get() = supabase.auth.sessionStatus

    fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id
    fun currentUserEmail(): String? = supabase.auth.currentUserOrNull()?.email

    suspend fun isNifAvailable(profileType: ProfileType, nif: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                supabase.postgrest.rpc(
                    "nif_available",
                    NifAvailableParams(profileType, nif.trim())
                ).decodeAs<Boolean>()
            } catch (e: Exception) {
                true
            }
        }

    suspend fun signUpCitizen(
        name: String,
        email: String,
        phone: String,
        nif: String,
        password: String,
        latitude: Double,
        longitude: Double,
        impactDetection: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val userData = buildJsonObject {
                put("profile_type", ProfileType.CITIZEN.name)
                put("name", name.trim())
                put("phone", phone.trim())
                put("nif", nif.trim())
                put("latitude", latitude)
                put("longitude", longitude)
                put("impact_detection", impactDetection)
            }

            supabase.auth.signUpWith(Email) {
                this.email = email.trim()
                this.password = password
                this.data = userData
            }
            Unit
        }
    }

    suspend fun signUpOperator(
        name: String,
        email: String,
        phone: String,
        nif: String,
        password: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val userData = buildJsonObject {
                put("profile_type", ProfileType.OPERATOR.name)
                put("name", name.trim())
                put("phone", phone.trim())
                put("nif", nif.trim())
            }

            supabase.auth.signUpWith(Email) {
                this.email = email.trim()
                this.password = password
                this.data = userData
            }
            Unit
        }
    }

    suspend fun updateProfile(
        phone: String,
        photoUrl: String?,
        impactDetection: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = currentUserId() ?: return@withContext Result.failure(IllegalStateException("No active session"))
        runCatching {
            supabase.postgrest.from("profiles").update(
                pt.isec.a2024152576.cityfix.model.ProfileUpdate(
                    phone = phone.trim(),
                    photoUrl = photoUrl,
                    impactDetection = impactDetection
                )
            ) {
                filter { eq("id", uid) }
            }
            Unit
        }
    }

    suspend fun getPendingCitizens(): List<Profile> = withContext(Dispatchers.IO) {
        try {
            supabase.postgrest.from("profiles")
                .select {
                    filter {
                        eq("profile_type", ProfileType.CITIZEN.name)
                        eq("status", pt.isec.a2024152576.cityfix.model.ProfileStatus.PENDING.name)
                    }
                }
                .decodeList<Profile>()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun setCitizenStatus(citizenId: String, status: ProfileStatus): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                supabase.postgrest.rpc(
                    "set_citizen_status",
                    buildJsonObject {
                        put("p_profile", citizenId)
                        put("p_status", status.name)
                    }
                )
                Unit
            }
        }

    suspend fun uploadAvatar(bytes: ByteArray): Result<String> = withContext(Dispatchers.IO) {
        val uid = currentUserId() ?: return@withContext Result.failure(IllegalStateException("No active session"))
        runCatching {
            val bucket = supabase.storage.from("incidents")
            val path = "$uid/avatar_${System.currentTimeMillis()}.jpg"
            bucket.upload(path, bytes) { upsert = false }
            bucket.publicUrl(path)
        }
    }

    suspend fun signIn(email: String, password: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                email2faVerifiedInSession = false
                supabase.auth.signInWith(Email) {
                    this.email = email.trim()
                    this.password = password
                }
                email2faVerifiedInSession = false
                Unit
            }
        }

    suspend fun signOut(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            email2faVerifiedInSession = false
            clearCachedProfile()
            supabase.auth.signOut()
            Unit
        }
    }

    private fun clearCachedProfile() {
        runCatching {
            context?.filesDir?.let { filesDir ->
                File(filesDir, "cache").listFiles()?.forEach { it.delete() }
            }
            context?.let { ClosureScheduler.cancelAll(it) }
        }
    }

    suspend fun getCurrentProfile(): Profile? = withContext(Dispatchers.IO) {
        val uid = currentUserId() ?: return@withContext null
        try {
            val profile = supabase.postgrest.from("profiles")
                .select {
                    filter {
                        eq("id", uid)
                    }
                }
                .decodeSingleOrNull<Profile>()
            if (profile != null) {
                jsonCache?.write("current_profile", Profile.serializer(), profile)
            }
            profile
        } catch (e: Exception) {
            val cached = jsonCache?.read("current_profile", Profile.serializer())
            if (cached?.id == uid) cached else null
        }
    }

    suspend fun resetPasswordForEmail(email: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                supabase.auth.resetPasswordForEmail(email.trim())
                Unit
            }
        }

    suspend fun completePasswordReset(email: String, token: String, newPassword: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                supabase.auth.verifyEmailOtp(
                    type = OtpType.Email.RECOVERY,
                    email = email.trim(),
                    token = token.trim()
                )
                supabase.auth.updateUser { password = newPassword }
                Unit
            }
        }

    fun isEmail2faEnabled(): Boolean =
        supabase.auth.currentUserOrNull()?.userMetadata?.get("email_2fa_enabled")?.jsonPrimitive?.booleanOrNull == true

    suspend fun setEmail2faEnabled(enabled: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.auth.updateUser {
                data = buildJsonObject {
                    put("email_2fa_enabled", enabled)
                }
            }
            Unit
        }
    }

    suspend fun getVerifiedTotpFactorId(): String? = withContext(Dispatchers.IO) {
        runCatching {
            supabase.auth.mfa.verifiedFactors.firstOrNull()?.id
        }.getOrNull()
    }

    suspend fun needsMfaChallenge(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val (current, next) = supabase.auth.mfa.getAuthenticatorAssuranceLevel()
            current != AuthenticatorAssuranceLevel.AAL2 && next == AuthenticatorAssuranceLevel.AAL2
        }.getOrDefault(false)
    }

    suspend fun unenrollMfa(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val factors = supabase.auth.mfa.verifiedFactors
            for (factor in factors) {
                supabase.auth.mfa.unenroll(factor.id)
            }
            Unit
        }
    }

    suspend fun enrollTotp(friendlyName: String = "CityFix"): Result<MfaFactor<FactorType.TOTP.Response>> =
        withContext(Dispatchers.IO) {
            runCatching {
                supabase.auth.mfa.enroll(FactorType.TOTP, friendlyName)
            }
        }

    suspend fun verifyMfaCode(factorId: String, code: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                supabase.auth.mfa.createChallengeAndVerify(factorId, code.trim())
                Unit
            }
        }

    suspend fun sendEmailOtp(email: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val target = email.trim()
            if (remainingOtpSeconds(target) > 0) {
                return@withContext Result.success(Unit)
            }
            runCatching {
                supabase.auth.signInWith(OTP) {
                    this.email = target
                    this.createUser = false
                }
                markOtpActive(target, 60)
                Unit
            }.recoverCatching { err ->
                val msg = err.message.orEmpty()
                val rateLimitMatch = Regex("""after\s+(\d+)\s+seconds""", RegexOption.IGNORE_CASE).find(msg)
                if (rateLimitMatch != null || msg.contains("over_email_send_rate_limit", ignoreCase = true) || msg.contains("429")) {
                    val waitSec = rateLimitMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 60) ?: 60
                    markOtpActive(target, waitSec)
                    Unit
                } else {
                    throw err
                }
            }
        }

    suspend fun verifyEmailOtp(email: String, token: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                supabase.auth.verifyEmailOtp(
                    type = OtpType.Email.EMAIL,
                    email = email.trim(),
                    token = token.trim()
                )
                email2faVerifiedInSession = true
                clearActiveOtp()
                Unit
            }
        }
}