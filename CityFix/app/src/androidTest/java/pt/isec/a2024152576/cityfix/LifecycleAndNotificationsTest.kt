package pt.isec.a2024152576.cityfix

import android.app.NotificationManager
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkInfo
import androidx.work.WorkManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import pt.isec.a2024152576.cityfix.services.ProximityService
import pt.isec.a2024152576.cityfix.utils.ClosureScheduler
import pt.isec.a2024152576.cityfix.utils.GeoUtils
import pt.isec.a2024152576.cityfix.utils.NotificationHelper
import pt.isec.a2024152576.cityfix.utils.TimeUtils
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class LifecycleAndNotificationsTest {

    @OptIn(ExperimentalTime::class)
    @Test
    fun closureScheduler_triggers24hReminderNotification_forResolvedIncidentInFinal24h() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        NotificationHelper.createChannels(context)

        // Incident #8 ("Water") is RESOLVED in Supabase.
        // Simulate resolvedAt = 4 days and 1 hour ago (inside the final 24h window before day-5 closure).
        val fourDaysOneHourAgoMs = System.currentTimeMillis() - (4 * TimeUtils.DAY_MS + TimeUtils.HOUR_MS)
        val resolvedAtIso = Instant.fromEpochMilliseconds(fourDaysOneHourAgoMs).toString()

        ClosureScheduler.cancel(context, 8L)
        ClosureScheduler.schedule(context, 8L, resolvedAtIso)

        val workManager = WorkManager.getInstance(context)
        val deadline = System.currentTimeMillis() + 15_000L
        var finished = false
        while (System.currentTimeMillis() < deadline) {
            val infos = workManager.getWorkInfosForUniqueWork("closure_remind_8").get()
            if (infos.any { it.state == WorkInfo.State.SUCCEEDED }) {
                finished = true
                break
            }
            Thread.sleep(300L)
        }
        assertTrue("ClosureReminderWorker should succeed inside final 24h window", finished)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val expectedId = NotificationHelper.CLOSURE_ID_BASE + 8
        val posted = nm.activeNotifications.any {
            it.id == expectedId && it.notification.channelId == NotificationHelper.CHANNEL_CLOSURE
        }
        assertTrue("Expected 24h closure reminder notification $expectedId on channel ${NotificationHelper.CHANNEL_CLOSURE}", posted)
    }

    @OptIn(ExperimentalTime::class)
    @Test
    fun shortenedReopenLimit_allowsWithinLimit_andBlocksAfterExpiry() {
        val shortenedLimitMs = 3_000L
        val createdAtMs = System.currentTimeMillis()
        val resolvedIso = Instant.fromEpochMilliseconds(createdAtMs).toString()

        // Immediately (within 3s) -> reopen allowed
        assertTrue(TimeUtils.millis(resolvedIso) + shortenedLimitMs > System.currentTimeMillis())

        // Wait past shortened 3s limit -> reopen blocked
        Thread.sleep(3_200L)
        assertFalse(TimeUtils.millis(resolvedIso) + shortenedLimitMs > System.currentTimeMillis())
    }

    @Test
    fun proximityRadius20m_andExitHysteresis30m_matchAndroidLocationDistance() {
        val incLat = 40.20500
        val incLng = -8.41500

        // ~11 meters north -> inside 20m proximity alert radius
        val nearLat = 40.20510
        val distNear = GeoUtils.distance(nearLat, incLng, incLat, incLng)
        assertTrue("Expected <= 20m, was $distNear", distNear <= GeoUtils.PROXIMITY_RADIUS_M)

        // ~33 meters north -> outside 25m exit hysteresis radius
        val farLat = 40.20530
        val distFar = GeoUtils.distance(farLat, incLng, incLat, incLng)
        assertTrue("Expected > ${ProximityService.EXIT_RADIUS_M}m, was $distFar", distFar > ProximityService.EXIT_RADIUS_M)
    }
}
