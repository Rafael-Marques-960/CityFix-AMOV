package pt.isec.a2024152576.cityfix

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.isec.a2024152576.cityfix.model.CategoryName
import pt.isec.a2024152576.cityfix.model.Contact
import pt.isec.a2024152576.cityfix.model.Incident
import pt.isec.a2024152576.cityfix.model.IncidentDetail
import pt.isec.a2024152576.cityfix.model.IncidentFilter
import pt.isec.a2024152576.cityfix.model.IncidentMedia
import pt.isec.a2024152576.cityfix.model.IncidentReport
import pt.isec.a2024152576.cityfix.model.IncidentStatus
import pt.isec.a2024152576.cityfix.model.IncidentView
import pt.isec.a2024152576.cityfix.model.MediaType
import pt.isec.a2024152576.cityfix.model.PublicIncident
import pt.isec.a2024152576.cityfix.model.Situation
import pt.isec.a2024152576.cityfix.model.StatusChange
import pt.isec.a2024152576.cityfix.model.Visibility
import pt.isec.a2024152576.cityfix.model.toDetail
import pt.isec.a2024152576.cityfix.model.toSummary
import pt.isec.a2024152576.cityfix.utils.TimeUtils
import pt.isec.a2024152576.cityfix.viewmodel.IncidentDetailUiState
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

class IncidentAndWorkflowTest {

    @Test
    fun publicIncident_toSummary_preservesApproximateCoordinatesAndPublicFlag() {
        val pub = PublicIncident(
            id = 42L,
            categoryName = "Sanitation",
            situation = Situation.FAILURE,
            description = "Fuga na conduta principal",
            status = IncidentStatus.OPEN,
            latitude = 40.21,
            longitude = -8.42,
            createdAt = "2026-11-17T10:00:00Z",
            thumbUrl = "https://example.com/thumb.jpg"
        )

        val summary = pub.toSummary()
        assertEquals(42L, summary.id)
        assertEquals("Sanitation", summary.categoryName)
        assertEquals(40.21, summary.latitude, 1e-6)
        assertEquals(-8.42, summary.longitude, 1e-6)
        assertFalse(summary.isPrivate)
        assertEquals("https://example.com/thumb.jpg", summary.thumbUrl)
    }

    @Test
    fun incident_toDetail_sortsHistoryChronologicallyAndExtractsAuthorContacts() {
        val incident = Incident(
            id = 7L,
            situation = Situation.DAMAGE,
            description = "Sinal caído",
            visibility = Visibility.PRIVATE,
            latitude = 40.18656,
            longitude = -8.41570,
            status = IncidentStatus.IN_RESOLUTION,
            createdAt = "2026-11-16T20:00:00Z",
            category = CategoryName("Signage"),
            history = listOf(
                StatusChange(IncidentStatus.IN_RESOLUTION, "Equipa no local", "2026-11-16T21:00:00Z", "op-1"),
                StatusChange(IncidentStatus.OPEN, null, "2026-11-16T20:00:00Z", "cit-1")
            ),
            reports = listOf(
                IncidentReport(Contact(name = "Rafael Marques", phone = "912345678", email = "rafael@example.com"))
            )
        )

        val detail = incident.toDetail(IncidentView.OPERATOR)
        assertEquals(IncidentView.OPERATOR, detail.view)
        assertTrue(detail.isPrivate)
        assertEquals(2, detail.history.size)
        assertEquals(IncidentStatus.OPEN, detail.history[0].status)
        assertEquals(IncidentStatus.IN_RESOLUTION, detail.history[1].status)
        assertEquals(1, detail.contacts.size)
        assertEquals("912345678", detail.contacts[0].phone)
    }

    @Test
    fun operatorWorkflow_requiresProofPhotoBeforeResolving() {
        val baseDetail = IncidentDetail(
            id = 10L,
            view = IncidentView.OPERATOR,
            categoryName = "Water",
            situation = Situation.DAMAGE,
            status = IncidentStatus.IN_RESOLUTION,
            createdAt = "2026-11-16T10:00:00Z",
            resolvedAt = null,
            description = "Rotura",
            latitude = 40.2096,
            longitude = -8.4195,
            media = listOf(
                IncidentMedia(1L, MediaType.IMAGE, "https://example.com/1.jpg", proof = false)
            ),
            isPrivate = false
        )

        val stateWithoutProof = IncidentDetailUiState(incident = baseDetail, isLoading = false)
        assertTrue(stateWithoutProof.canAddProof)
        assertFalse(stateWithoutProof.canResolve)

        val detailWithProof = baseDetail.copy(
            media = baseDetail.media + IncidentMedia(2L, MediaType.IMAGE, "https://example.com/proof.jpg", proof = true)
        )
        val stateWithProof = IncidentDetailUiState(incident = detailWithProof, isLoading = false)
        assertTrue(stateWithProof.canResolve)
    }

    @OptIn(ExperimentalTime::class)
    @Test
    fun citizenReopenWindow_allowsReopenWithin5Days_andBlocksAfter5Days() {
        val nowMs = System.currentTimeMillis()
        val twoDaysAgoIso = Instant.fromEpochMilliseconds(nowMs - 2 * TimeUtils.DAY_MS).toString()
        val sixDaysAgoIso = Instant.fromEpochMilliseconds(nowMs - 6 * TimeUtils.DAY_MS).toString()

        val recentResolved = IncidentDetail(
            id = 11L,
            view = IncidentView.CITIZEN,
            categoryName = "Water",
            situation = Situation.DAMAGE,
            status = IncidentStatus.RESOLVED,
            createdAt = sixDaysAgoIso,
            resolvedAt = twoDaysAgoIso,
            description = "Rotura reparada",
            latitude = 40.2096,
            longitude = -8.4195,
            media = emptyList(),
            isPrivate = false
        )

        val expiredResolved = recentResolved.copy(resolvedAt = sixDaysAgoIso)
        val operatorResolved = recentResolved.copy(view = IncidentView.OPERATOR)

        assertTrue(IncidentDetailUiState(incident = recentResolved, isLoading = false).canReopen)
        assertFalse(IncidentDetailUiState(incident = expiredResolved, isLoading = false).canReopen)
        assertFalse(IncidentDetailUiState(incident = operatorResolved, isLoading = false).canReopen)
    }

    @OptIn(ExperimentalTime::class)
    @Test
    fun shortenedReopenLimit_blocksReopenImmediatelyAfterShortLimitExpires() {
        val shortenedLimitMs = 5_000L // 5 seconds shortened limit
        val nowMs = System.currentTimeMillis()
        val twoSecondsAgoIso = Instant.fromEpochMilliseconds(nowMs - 2_000L).toString()
        val sixSecondsAgoIso = Instant.fromEpochMilliseconds(nowMs - 6_000L).toString()

        val withinShortLimit = TimeUtils.millis(twoSecondsAgoIso) + shortenedLimitMs > nowMs
        val pastShortLimit = TimeUtils.millis(sixSecondsAgoIso) + shortenedLimitMs > nowMs

        assertTrue(withinShortLimit)
        assertFalse(pastShortLimit)
    }

    @Test
    fun infoRequestAnswer_onlyAllowedForCounterparty() {
        val detail = IncidentDetail(
            id = 12L,
            view = IncidentView.CITIZEN,
            categoryName = "Lighting",
            situation = Situation.FAILURE,
            status = IncidentStatus.INFO_REQUEST,
            createdAt = "2026-11-16T10:00:00Z",
            resolvedAt = null,
            description = "Candeeiro apagado",
            latitude = 40.2096,
            longitude = -8.4195,
            media = emptyList(),
            isPrivate = false,
            history = listOf(
                StatusChange(IncidentStatus.INFO_REQUEST, "Qual o número do poste?", "2026-11-16T11:00:00Z", "operator-uid")
            )
        )

        val citizenState = IncidentDetailUiState(incident = detail, userId = "citizen-uid", isLoading = false)
        val requesterState = IncidentDetailUiState(incident = detail, userId = "operator-uid", isLoading = false)

        assertTrue(citizenState.canAnswer)
        assertFalse(requesterState.canAnswer)
    }

    @Test
    fun incidentFilter_setsMatchSpecificationByRole() {
        assertTrue(IncidentFilter.RESOLVED.statuses.contains(IncidentStatus.RESOLVED))
        assertTrue(IncidentFilter.RESOLVED.statuses.contains(IncidentStatus.CLOSED))
        assertFalse(IncidentFilter.public.contains(IncidentFilter.RESOLVED))
        assertTrue(IncidentFilter.citizen.contains(IncidentFilter.RESOLVED))
        assertTrue(IncidentFilter.operator.contains(IncidentFilter.INFO_REQUEST))
    }
}
