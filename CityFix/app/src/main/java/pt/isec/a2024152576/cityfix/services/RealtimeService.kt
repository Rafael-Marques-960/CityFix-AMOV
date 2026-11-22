package pt.isec.a2024152576.cityfix.services

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.ProfileType
import pt.isec.a2024152576.cityfix.utils.NotificationHelper

class RealtimeService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        val notification = NotificationHelper.serviceNotification(
            this,
            R.string.realtime_service_title,
            R.string.realtime_service_text
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NotificationHelper.REALTIME_SERVICE_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NotificationHelper.REALTIME_SERVICE_ID, notification)
            }
        } catch (_: Exception) {
            stopSelf()
            return
        }

        serviceScope.launch {
            val app = applicationContext as CityFixApp
            app.supabase.auth.awaitInitialization()
            val uid = app.supabase.auth.currentUserOrNull()?.id
            if (uid == null) {
                stopSelf()
                return@launch
            }
            val isOperator = app.authRepository.getCurrentProfile()?.profileType == ProfileType.OPERATOR
            RealtimeNotifier(app).run(uid, isOperator)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onTimeout(startId: Int, fgsType: Int) {
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
