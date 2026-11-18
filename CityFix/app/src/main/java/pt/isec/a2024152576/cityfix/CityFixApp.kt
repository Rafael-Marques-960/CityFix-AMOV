package pt.isec.a2024152576.cityfix

import android.app.Application
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import org.osmdroid.config.Configuration
import pt.isec.a2024152576.cityfix.data.AuthRepository
import pt.isec.a2024152576.cityfix.data.CategoryRepository
import pt.isec.a2024152576.cityfix.data.IncidentRepository
import pt.isec.a2024152576.cityfix.data.JsonCache
import pt.isec.a2024152576.cityfix.data.LocationRepository
import pt.isec.a2024152576.cityfix.data.MediaRepository
import pt.isec.a2024152576.cityfix.data.UploadQueue
import pt.isec.a2024152576.cityfix.utils.NotificationHelper
import java.io.File

class CityFixApp : Application() {
    val supabase by lazy {
        createSupabaseClient(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY) {
            install(Auth) {
                enableLifecycleCallbacks = false
            }
            install(Postgrest)
            install(Storage)
            install(Realtime)
        }
    }

    val jsonCache by lazy { JsonCache(this) }
    val authRepository by lazy { AuthRepository(supabase, jsonCache, this) }
    val categoryRepository by lazy { CategoryRepository(supabase, jsonCache) }
    val incidentRepository by lazy { IncidentRepository(supabase, jsonCache, File(filesDir, "pending")) }
    val locationRepository by lazy { LocationRepository(this) }
    val mediaRepository by lazy { MediaRepository(this, supabase) }
    val uploadQueue by lazy { UploadQueue(this) }

    var openIncidentId: Long? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        Configuration.getInstance().apply {
            userAgentValue = packageName
            osmdroidBasePath = File(cacheDir, "osmdroid")
            osmdroidTileCache = File(osmdroidBasePath, "tiles")
        }
    }
}
