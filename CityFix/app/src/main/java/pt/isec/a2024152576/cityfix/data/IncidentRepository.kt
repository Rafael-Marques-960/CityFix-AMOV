package pt.isec.a2024152576.cityfix.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import pt.isec.a2024152576.cityfix.model.IncidentDetail
import pt.isec.a2024152576.cityfix.model.IncidentMedia
import pt.isec.a2024152576.cityfix.model.IncidentStatus
import pt.isec.a2024152576.cityfix.model.IncidentSummary
import pt.isec.a2024152576.cityfix.model.IncidentView
import pt.isec.a2024152576.cityfix.model.Incident
import pt.isec.a2024152576.cityfix.model.Message
import pt.isec.a2024152576.cityfix.model.MessageInsert
import pt.isec.a2024152576.cityfix.model.StatusUpdate
import pt.isec.a2024152576.cityfix.model.PublicIncident
import pt.isec.a2024152576.cityfix.model.SubmitIncidentParams
import pt.isec.a2024152576.cityfix.model.toDetail
import pt.isec.a2024152576.cityfix.model.toSummary

class IncidentRepository(private val supabase: SupabaseClient) {

    suspend fun submit(params: SubmitIncidentParams): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.rpc("submit_incident", params).decodeAs<Long>()
        }
    }

    suspend fun myIncidents(): Result<List<IncidentSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
            supabase.postgrest.from("incidents")
                .select(Columns.raw("$INCIDENT_COLUMNS, mine:incident_reports!inner(profile_id)")) {
                    filter { eq("mine.profile_id", uid) }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<Incident>()
                .map { it.toSummary() }
        }
    }

    suspend fun allIncidents(): Result<List<IncidentSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.from("incidents")
                .select(Columns.raw("$INCIDENT_COLUMNS, $AUTHOR_COLUMNS")) {
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<Incident>()
                .map { it.toSummary() }
        }
    }

    suspend fun incident(id: Long, view: IncidentView): Result<IncidentDetail> = withContext(Dispatchers.IO) {
        runCatching {
            val contacts = if (view == IncidentView.OPERATOR) ", $CONTACT_COLUMNS" else ""
            supabase.postgrest.from("incidents")
                .select(Columns.raw("$INCIDENT_COLUMNS, $HISTORY_COLUMNS$contacts")) {
                    filter { eq("id", id) }
                }
                .decodeSingle<Incident>()
                .toDetail(view)
        }
    }

    suspend fun publicIncidents(): Result<List<IncidentSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.from("public_incidents")
                .select {
                    filter { isIn("status", IncidentStatus.entries.filter { it.active }.map { it.name }) }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<PublicIncident>()
                .map { it.toSummary() }
        }
    }

    suspend fun publicIncident(id: Long): Result<IncidentDetail> = withContext(Dispatchers.IO) {
        runCatching {
            val incident = supabase.postgrest.from("public_incidents")
                .select { filter { eq("id", id) } }
                .decodeSingle<PublicIncident>()
            val media = supabase.postgrest.from("incident_media")
                .select(Columns.raw(MEDIA_COLUMNS)) {
                    filter { eq("incident_id", id) }
                    order("id", Order.ASCENDING)
                }
                .decodeList<IncidentMedia>()
            incident.toDetail(media)
        }
    }

    fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    suspend fun messages(incidentId: Long): Result<List<Message>> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.from("incident_messages")
                .select(Columns.raw("id, sender_id, body, created_at")) {
                    filter { eq("incident_id", incidentId) }
                    order("created_at", Order.ASCENDING)
                }
                .decodeList<Message>()
        }
    }

    suspend fun sendMessage(incidentId: Long, body: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = currentUserId() ?: error("Not signed in")
            supabase.postgrest.from("incident_messages").insert(MessageInsert(incidentId, uid, body.trim()))
            Unit
        }
    }

    suspend fun changeStatus(incidentId: Long, status: IncidentStatus, note: String? = null): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                supabase.postgrest.from("incidents").update(StatusUpdate(status, note?.trim())) {
                    filter { eq("id", incidentId) }
                }
                Unit
            }
        }

    fun newMessages(incidentId: Long): Flow<Message> =
        changes<PostgresAction.Insert>("incident_messages", "incident_id", incidentId).map { it.decodeRecord<Message>() }

    fun incidentUpdates(incidentId: Long): Flow<Unit> =
        changes<PostgresAction.Update>("incidents", "id", incidentId).map { }

    fun incidentChanges(): Flow<Unit> =
        changes<PostgresAction>("incidents").map { }

    private inline fun <reified T : PostgresAction> changes(table: String, column: String? = null, id: Long? = null): Flow<T> = flow {
        val channel = supabase.channel("$table-$id-${System.nanoTime()}")
        val updates = channel.postgresChangeFlow<T>("public") {
            this.table = table
            if (column != null && id != null) filter(column, FilterOperator.EQ, id)
        }
        channel.subscribe()
        try {
            emitAll(updates)
        } finally {
            withContext(NonCancellable) { supabase.realtime.removeChannel(channel) }
        }
    }

    suspend fun allIncidentsEntities(): Result<List<Incident>> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.from("incidents")
                .select(Columns.raw(INCIDENT_COLUMNS)) {
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<Incident>()
        }
    }

    @Serializable
    data class DashboardStatsDto(
        val total: Int = 0,
        @SerialName("active_pct") val activePct: Double = 0.0,
        @SerialName("avg_resolution_hours") val avgResolutionHours: Double? = null
    )

    suspend fun dashboardStats(): Result<DashboardStatsDto> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.rpc("dashboard_stats")
                .decodeList<DashboardStatsDto>()
                .firstOrNull() ?: DashboardStatsDto()
        }
    }

    suspend fun updateStatus(id: Long, status: pt.isec.a2024152576.cityfix.model.IncidentStatus): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.from("incidents").update(
                mapOf("status" to status.name)
            ) {
                filter { eq("id", id) }
            }
            Unit
        }
    }

    companion object {
        private const val MEDIA_COLUMNS = "id, media_type, url, thumb_url, proof"
        private const val INCIDENT_COLUMNS =
            "id, situation, description, visibility, latitude, longitude, status, previous_status, created_at, resolved_at, " +
                "author_count, categories(name), incident_media($MEDIA_COLUMNS)"
        private const val HISTORY_COLUMNS = "status_history(to_status, note, created_at, changed_by)"
        private const val AUTHOR_COLUMNS = "author:profiles!author_id(name, phone, email)"
        private const val CONTACT_COLUMNS = "incident_reports(profiles(name, phone, email))"
    }
}
