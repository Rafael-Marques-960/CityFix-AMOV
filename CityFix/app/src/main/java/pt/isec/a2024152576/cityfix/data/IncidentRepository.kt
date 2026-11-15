package pt.isec.a2024152576.cityfix.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pt.isec.a2024152576.cityfix.model.Incident
import pt.isec.a2024152576.cityfix.model.SubmitIncidentParams

class IncidentRepository(private val supabase: SupabaseClient) {

    suspend fun submit(params: SubmitIncidentParams): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.rpc("submit_incident", params).decodeAs<Long>()
        }
    }

    suspend fun myIncidents(): Result<List<Incident>> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
            supabase.postgrest.from("incidents")
                .select(Columns.raw("$INCIDENT_COLUMNS, incident_reports!inner(profile_id)")) {
                    filter { eq("incident_reports.profile_id", uid) }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<Incident>()
        }
    }

    companion object {
        private const val INCIDENT_COLUMNS =
            "id, situation, description, visibility, latitude, longitude, status, created_at, resolved_at, " +
                "categories(name), incident_media(id, media_type, url, thumb_url, proof)"
    }
}
