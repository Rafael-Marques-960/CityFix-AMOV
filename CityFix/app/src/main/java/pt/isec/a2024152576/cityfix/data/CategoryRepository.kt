package pt.isec.a2024152576.cityfix.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pt.isec.a2024152576.cityfix.model.Category

class CategoryRepository(private val supabase: SupabaseClient) {

    suspend fun active(): Result<List<Category>> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.from("categories")
                .select {
                    filter { eq("active", true) }
                    order("name", Order.ASCENDING)
                }
                .decodeList<Category>()
        }
    }
}
