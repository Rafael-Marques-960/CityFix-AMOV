package pt.isec.a2024152576.cityfix.data

import android.content.Context
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import pt.isec.a2024152576.cityfix.model.Category
import pt.isec.a2024152576.cityfix.model.FindDuplicateParams
import pt.isec.a2024152576.cityfix.model.IncidentDetail
import pt.isec.a2024152576.cityfix.model.IncidentMedia
import pt.isec.a2024152576.cityfix.model.IncidentStatus
import pt.isec.a2024152576.cityfix.model.IncidentSummary
import pt.isec.a2024152576.cityfix.model.IncidentView
import pt.isec.a2024152576.cityfix.model.Incident
import pt.isec.a2024152576.cityfix.model.IncidentRow
import pt.isec.a2024152576.cityfix.model.MessageRecord
import pt.isec.a2024152576.cityfix.model.Message
import pt.isec.a2024152576.cityfix.model.MessageInsert
import pt.isec.a2024152576.cityfix.model.PendingIncident
import pt.isec.a2024152576.cityfix.model.StatusUpdate
import pt.isec.a2024152576.cityfix.model.PublicIncident
import pt.isec.a2024152576.cityfix.model.Situation
import pt.isec.a2024152576.cityfix.model.SubmitIncidentParams
import pt.isec.a2024152576.cityfix.model.Visibility
import pt.isec.a2024152576.cityfix.model.toDetail
import pt.isec.a2024152576.cityfix.model.toSummary
import pt.isec.a2024152576.cityfix.utils.ClosureScheduler
import pt.isec.a2024152576.cityfix.utils.NotificationHelper
import java.io.File
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class IncidentRepository(
    private val supabase: SupabaseClient,
    private val cache: JsonCache? = null,
    private val pendingFolder: File? = null,
    private val context: Context? = null
) {
    private val appContext: Context?
        get() = context ?: NotificationHelper.appContext

    suspend fun submit(params: SubmitIncidentParams): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.rpc("submit_incident", params).decodeAs<Long>()
        }
    }

    suspend fun findDuplicate(categoryId: Long, situation: Situation, latitude: Double, longitude: Double): Result<Long?> =
        withContext(Dispatchers.IO) {
            runCatching {
                supabase.postgrest.rpc("find_duplicate", FindDuplicateParams(categoryId, situation, latitude, longitude))
                    .data.trim().toLongOrNull()
            }
        }

    private suspend fun pendingSummaries(): List<IncidentSummary> = withContext(Dispatchers.IO) {
        val files = pendingFolder?.listFiles()?.filter { it.extension == "json" }
            ?.sortedByDescending { it.lastModified() }
            ?: return@withContext emptyList()
        val categories = cache?.read("categories_active", ListSerializer(Category.serializer()))
            ?.associateBy { it.id }
            ?: emptyMap()
        files.mapIndexedNotNull { index, file ->
            runCatching {
                val pending = Json.decodeFromString<PendingIncident>(file.readText())
                IncidentSummary(
                    id = -(index + 1L),
                    categoryName = categories[pending.params.categoryId]?.name ?: "",
                    situation = pending.params.situation,
                    status = IncidentStatus.OPEN,
                    createdAt = "",
                    thumbUrl = pending.media.firstOrNull()?.thumbPath,
                    isPrivate = pending.params.visibility == Visibility.PRIVATE,
                    latitude = pending.params.latitude,
                    longitude = pending.params.longitude,
                    isPending = true
                )
            }.getOrNull()
        }
    }

    suspend fun myIncidents(): Result<List<IncidentSummary>> = withContext(Dispatchers.IO) {
        val pending = pendingSummaries()
        val result = runCatching {
            val uid = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
            supabase.postgrest.from("incidents")
                .select(Columns.raw("$INCIDENT_COLUMNS, mine:incident_reports!inner(profile_id)")) {
                    filter { eq("mine.profile_id", uid) }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<Incident>()
                .also { incidents ->
                    appContext?.let { ctx ->
                        for (incident in incidents) {
                            if (incident.status == IncidentStatus.RESOLVED && incident.resolvedAt != null) {
                                ClosureScheduler.schedule(ctx, incident.id, incident.resolvedAt)
                            } else {
                                ClosureScheduler.cancel(ctx, incident.id)
                            }
                        }
                    }
                }
                .map { it.toSummary() }
        }
        result.fold(
            onSuccess = { remote ->
                cache?.write("my_incidents", ListSerializer(IncidentSummary.serializer()), remote)
                Result.success(pending + remote)
            },
            onFailure = { error ->
                val cached = cache?.read("my_incidents", ListSerializer(IncidentSummary.serializer()))
                if (cached != null || pending.isNotEmpty()) {
                    Result.success(pending + cached.orEmpty())
                } else {
                    Result.failure(error)
                }
            }
        )
    }

    suspend fun allIncidents(): Result<List<IncidentSummary>> = withContext(Dispatchers.IO) {
        val result = runCatching {
            supabase.postgrest.from("incidents")
                .select(Columns.raw("$INCIDENT_COLUMNS, $AUTHOR_COLUMNS")) {
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<Incident>()
                .map { it.toSummary() }
        }
        result.onSuccess { cache?.write("all_incidents", ListSerializer(IncidentSummary.serializer()), it) }
        if (result.isFailure) {
            cache?.read("all_incidents", ListSerializer(IncidentSummary.serializer()))?.let {
                return@withContext Result.success(it)
            }
        }
        result
    }

    suspend fun incident(id: Long, view: IncidentView): Result<IncidentDetail> = withContext(Dispatchers.IO) {
        val key = "incident_${view.name}_$id"
        val result = runCatching {
            val contacts = if (view == IncidentView.OPERATOR) ", $CONTACT_COLUMNS" else ""
            supabase.postgrest.from("incidents")
                .select(Columns.raw("$INCIDENT_COLUMNS, $HISTORY_COLUMNS$contacts")) {
                    filter { eq("id", id) }
                }
                .decodeSingle<Incident>()
                .toDetail(view)
        }
        result.onSuccess { cache?.write(key, IncidentDetail.serializer(), it) }
        if (result.isFailure) {
            cache?.read(key, IncidentDetail.serializer())?.let {
                return@withContext Result.success(it)
            }
        }
        result
    }

    suspend fun publicIncidents(): Result<List<IncidentSummary>> = withContext(Dispatchers.IO) {
        val result = runCatching {
            supabase.postgrest.from("public_incidents")
                .select {
                    filter { isIn("status", IncidentStatus.entries.filter { it.active }.map { it.name }) }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<PublicIncident>()
                .map { it.toSummary() }
        }
        result.onSuccess { cache?.write("public_incidents", ListSerializer(IncidentSummary.serializer()), it) }
        if (result.isFailure) {
            cache?.read("public_incidents", ListSerializer(IncidentSummary.serializer()))?.let {
                return@withContext Result.success(it)
            }
        }
        result
    }

    suspend fun publicIncident(id: Long): Result<IncidentDetail> = withContext(Dispatchers.IO) {
        val key = "public_incident_$id"
        val result = runCatching {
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
        result.onSuccess { cache?.write(key, IncidentDetail.serializer(), it) }
        if (result.isFailure) {
            cache?.read(key, IncidentDetail.serializer())?.let {
                return@withContext Result.success(it)
            }
        }
        result
    }

    fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    suspend fun isAuthor(incidentId: Long): Boolean = withContext(Dispatchers.IO) {
        val uid = currentUserId() ?: return@withContext false
        runCatching {
            supabase.postgrest.from("incident_reports")
                .select(Columns.raw("incident_id")) {
                    filter {
                        eq("incident_id", incidentId)
                        eq("profile_id", uid)
                    }
                    limit(1)
                }
                .decodeList<kotlinx.serialization.json.JsonObject>()
                .isNotEmpty()
        }.getOrDefault(false)
    }

    suspend fun messages(incidentId: Long): Result<List<Message>> = withContext(Dispatchers.IO) {
        val key = "messages_$incidentId"
        val result = runCatching {
            supabase.postgrest.from("incident_messages")
                .select(Columns.raw("id, sender_id, body, created_at")) {
                    filter { eq("incident_id", incidentId) }
                    order("created_at", Order.ASCENDING)
                }
                .decodeList<Message>()
        }
        result.onSuccess { cache?.write(key, ListSerializer(Message.serializer()), it) }
        if (result.isFailure) {
            cache?.read(key, ListSerializer(Message.serializer()))?.let {
                return@withContext Result.success(it)
            }
        }
        result
    }

    suspend fun sendMessage(incidentId: Long, body: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = currentUserId() ?: error("Not signed in")
            supabase.postgrest.from("incident_messages").insert(MessageInsert(incidentId, uid, body.trim()))
            Unit
        }
    }

    suspend fun startWorkPending(incidentId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                supabase.postgrest.rpc("start_work_pending", buildJsonObject { put("p_incident", incidentId) })
                Unit
            }
        }

    suspend fun changeStatus(incidentId: Long, status: IncidentStatus, note: String? = null): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                supabase.postgrest.from("incidents").update(StatusUpdate(status, note?.trim())) {
                    filter { eq("id", incidentId) }
                }
                if (status != IncidentStatus.RESOLVED) {
                    appContext?.let { ClosureScheduler.cancel(it, incidentId) }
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

    fun incidentRecordUpdates(): Flow<IncidentRow> =
        changes<PostgresAction.Update>("incidents").map { it.decodeRecord<IncidentRow>() }

    fun incidentRecordInserts(): Flow<IncidentRow> =
        changes<PostgresAction.Insert>("incidents").map { it.decodeRecord<IncidentRow>() }

    fun allNewMessages(): Flow<MessageRecord> =
        changes<PostgresAction.Insert>("incident_messages").map { it.decodeRecord<MessageRecord>() }

    suspend fun incidentRows(): Result<List<IncidentRow>> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.from("incidents")
                .select(Columns.raw("id, status, latitude, longitude, operator_near_at"))
                .decodeList<IncidentRow>()
        }
    }

    suspend fun activeIncidentRows(): Result<List<IncidentRow>> =
        incidentRows().map { list -> list.filter { it.status.active } }

    @OptIn(ExperimentalTime::class)
    suspend fun markOperatorNear(id: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.from("incidents").update(
                mapOf("operator_near_at" to Clock.System.now().toString())
            ) {
                filter { eq("id", id) }
            }
            Unit
        }
    }

    private inline fun <reified T : PostgresAction> changes(table: String, column: String? = null, id: Long? = null): Flow<T> = flow {
        while (true) {
            val channel = supabase.channel("$table-$id-${System.nanoTime()}")
            try {
                val updates = channel.postgresChangeFlow<T>("public") {
                    this.table = table
                    if (column != null && id != null) filter(column, FilterOperator.EQ, id)
                }
                channel.subscribe()
                emitAll(updates)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            } finally {
                withContext(NonCancellable) { runCatching { supabase.realtime.removeChannel(channel) } }
            }
            delay(5000)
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
        @SerialName("active_pct") val activePct: Double? = null,
        @SerialName("avg_resolution_hours") val avgResolutionHours: Double? = null
    )

    suspend fun dashboardStats(): Result<DashboardStatsDto> = withContext(Dispatchers.IO) {
        val result = runCatching {
            supabase.postgrest.rpc("dashboard_stats")
                .decodeList<DashboardStatsDto>()
                .firstOrNull() ?: DashboardStatsDto()
        }
        result.onSuccess { cache?.write("dashboard_stats", DashboardStatsDto.serializer(), it) }
        if (result.isFailure) {
            cache?.read("dashboard_stats", DashboardStatsDto.serializer())?.let {
                return@withContext Result.success(it)
            }
        }
        result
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
