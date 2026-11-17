package pt.isec.a2024152576.cityfix.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import pt.isec.a2024152576.cityfix.model.Category

class CategoryRepository(
    private val supabase: SupabaseClient,
    private val cache: JsonCache? = null
) {

    suspend fun active(): Result<List<Category>> = withContext(Dispatchers.IO) {
        val result = runCatching {
            supabase.postgrest.from("categories")
                .select {
                    filter { eq("active", true) }
                    order("name", Order.ASCENDING)
                }
                .decodeList<Category>()
        }
        result.onSuccess { cache?.write("categories_active", ListSerializer(Category.serializer()), it) }
        if (result.isFailure) {
            cache?.read("categories_active", ListSerializer(Category.serializer()))?.let {
                return@withContext Result.success(it)
            }
        }
        result
    }

    suspend fun all(): Result<List<Category>> = withContext(Dispatchers.IO) {
        val result = runCatching {
            supabase.postgrest.from("categories")
                .select {
                    order("name", Order.ASCENDING)
                }
                .decodeList<Category>()
        }
        result.onSuccess { cache?.write("categories_all", ListSerializer(Category.serializer()), it) }
        if (result.isFailure) {
            cache?.read("categories_all", ListSerializer(Category.serializer()))?.let {
                return@withContext Result.success(it)
            }
        }
        result
    }

    suspend fun toggle(id: Long, active: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.from("categories").update(
                buildJsonObject { put("active", active) }
            ) {
                filter { eq("id", id) }
            }
            Unit
        }
    }

    suspend fun create(name: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.from("categories").insert(
                buildJsonObject {
                    put("name", name.trim())
                    put("active", true)
                }
            )
            Unit
        }
    }

    suspend fun rename(id: Long, name: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.postgrest.from("categories").update(
                buildJsonObject { put("name", name.trim()) }
            ) {
                filter { eq("id", id) }
            }
            Unit
        }
    }
}
