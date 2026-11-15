package pt.isec.a2024152576.cityfix.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pt.isec.a2024152576.cityfix.model.SubmitIncidentParams

class IncidentRepository(private val supabase: SupabaseClient) {

    suspend fun submit(params: SubmitIncidentParams): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.rpc("submit_incident", params).decodeAs<Long>()
        }
    }
}
