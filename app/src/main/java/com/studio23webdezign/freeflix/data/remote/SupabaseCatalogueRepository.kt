package com.studio23webdezign.freeflix.data.remote

import com.studio23webdezign.freeflix.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.IOException
import java.util.concurrent.TimeUnit

data class CatalogueCard(
    val id: String,
    val title: String,
    val kind: String,
    val releaseYear: Int,
    val synopsis: String?
)

class SupabaseCatalogueRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .callTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    suspend fun loadPublishedTitles(
        limit: Int = 24,
        kind: String? = null,
        search: String? = null
    ): Result<List<CatalogueCard>> = withContext(Dispatchers.IO) {
        if (BuildConfig.SUPABASE_URL.isBlank() || BuildConfig.SUPABASE_PUBLISHABLE_KEY.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
        }

        val safeLimit = limit.coerceIn(1, 50)
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/') + "/rest/v1/titles"
        val url = baseUrl.toHttpUrl().newBuilder()
            .addQueryParameter("select", "id,display_title,kind,release_year,synopsis")
            .addQueryParameter("publication_status", "eq.published")
            .addQueryParameter("order", "release_year.desc,display_title.asc")
            .addQueryParameter("limit", safeLimit.toString())
            .apply {
                kind?.takeIf { it in setOf("movie", "series", "documentary") }?.let {
                    addQueryParameter("kind", "eq.$it")
                }
                search?.trim()?.takeIf { it.length >= 2 }?.let {
                    val escaped = it.replace("%", "\\%").replace("_", "\\_")
                    addQueryParameter("or", "(display_title.ilike.*$escaped*,synopsis.ilike.*$escaped*)")
                }
            }
            .build()
        val request = Request.Builder()
            .url(url)
            .header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            .header("Accept", "application/json")
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("Catalogue request failed with HTTP ${response.code}.")
                    )
                }
                val body = response.body?.string()
                    ?: return@withContext Result.failure(IOException("Catalogue response was empty."))
                val json = JSONArray(body)
                val items = buildList {
                    for (index in 0 until json.length()) {
                        val item = json.getJSONObject(index)
                        add(
                            CatalogueCard(
                                id = item.getString("id"),
                                title = item.getString("display_title"),
                                kind = item.getString("kind"),
                                releaseYear = item.getInt("release_year"),
                                synopsis = item.optString("synopsis")
                                    .takeUnless { it == "null" || it.isBlank() }
                            )
                        )
                    }
                }
                Result.success(items)
            }
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
}
