package pt.isec.a2024152576.cityfix.services

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.IncidentStatus
import pt.isec.a2024152576.cityfix.ui.label
import pt.isec.a2024152576.cityfix.utils.NotificationHelper
import java.util.concurrent.ConcurrentHashMap

class RealtimeNotifier(private val app: CityFixApp) {

    private val repository = app.incidentRepository
    private val lastStatus = ConcurrentHashMap<Long, IncidentStatus>()
    private val lastNear = ConcurrentHashMap<Long, String>()

    suspend fun run(userId: String, isOperator: Boolean) = coroutineScope {
        while (isActive) {
            var loaded = false
            repository.incidentRows().onSuccess { rows ->
                for (row in rows) {
                    lastStatus[row.id] = row.status
                    lastNear[row.id] = row.operatorNearAt.orEmpty()
                }
                loaded = true
            }
            if (loaded) break
            delay(5000)
        }

        launch {
            while (isActive) {
                delay(15_000L)
                repository.incidentRows().onSuccess { rows ->
                    for (row in rows) {
                        val oldStatus = lastStatus.put(row.id, row.status)
                        val oldNear = lastNear.put(row.id, row.operatorNearAt.orEmpty())
                        if (oldStatus != null && oldStatus != row.status && app.openIncidentId != row.id) {
                            NotificationHelper.notify(
                                app,
                                NotificationHelper.CHANNEL_STATUS,
                                row.id.toInt() + NotificationHelper.STATUS_OFFSET,
                                app.getString(R.string.notif_status_title, row.id),
                                app.getString(row.status.label),
                                NotificationHelper.incidentIntent(app, row.id)
                            )
                        }
                        if (!isOperator && oldNear != null && !row.operatorNearAt.isNullOrEmpty() && row.operatorNearAt != oldNear) {
                            NotificationHelper.notify(
                                app,
                                NotificationHelper.CHANNEL_PROXIMITY,
                                row.id.toInt() + NotificationHelper.PROXIMITY_OFFSET,
                                app.getString(R.string.notif_status_title, row.id),
                                app.getString(R.string.notif_proximity_text),
                                NotificationHelper.incidentIntent(app, row.id)
                            )
                        }
                    }
                }
            }
        }

        launch {
            repository.incidentRecordInserts()
                .catch { }
                .collect { row ->
                    lastStatus.putIfAbsent(row.id, row.status)
                    lastNear.putIfAbsent(row.id, row.operatorNearAt.orEmpty())
                }
        }

        launch {
            repository.incidentRecordUpdates()
                .catch { }
                .collect { row ->
                    val oldStatus = lastStatus.put(row.id, row.status)
                    val oldNear = lastNear.put(row.id, row.operatorNearAt.orEmpty())
                    val hadNear = oldNear != null

                    if (oldStatus != null && oldStatus != row.status && app.openIncidentId != row.id) {
                        NotificationHelper.notify(
                            app,
                            NotificationHelper.CHANNEL_STATUS,
                            row.id.toInt() + NotificationHelper.STATUS_OFFSET,
                            app.getString(R.string.notif_status_title, row.id),
                            app.getString(row.status.label),
                            NotificationHelper.incidentIntent(app, row.id)
                        )
                    }

                    if (!isOperator && hadNear && row.operatorNearAt != null && row.operatorNearAt != oldNear) {
                        NotificationHelper.notify(
                            app,
                            NotificationHelper.CHANNEL_PROXIMITY,
                            row.id.toInt() + NotificationHelper.PROXIMITY_OFFSET,
                            app.getString(R.string.notif_status_title, row.id),
                            app.getString(R.string.notif_proximity_text),
                            NotificationHelper.incidentIntent(app, row.id)
                        )
                    }
                }
        }

        launch {
            repository.allNewMessages()
                .catch { }
                .collect { message ->
                    if (message.senderId != userId && app.openIncidentId != message.incidentId) {
                        NotificationHelper.notify(
                            app,
                            NotificationHelper.CHANNEL_MESSAGES,
                            message.incidentId.toInt() + NotificationHelper.MESSAGE_OFFSET,
                            app.getString(R.string.notif_message_title, message.incidentId),
                            message.body,
                            NotificationHelper.incidentIntent(app, message.incidentId)
                        )
                    }
                }
        }
    }
}
