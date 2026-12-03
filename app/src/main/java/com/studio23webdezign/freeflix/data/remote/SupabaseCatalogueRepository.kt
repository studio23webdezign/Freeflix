package com.studio23webdezign.freeflix.data.remote

import com.studio23webdezign.freeflix.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    suspend fun loadPublishedTitles(limit: Int = 24): Result<List<CatalogueCard>> =
        withContext(Dispatchers.IO) {
            if (BuildConfig.SUPABASE_URL.isBlank() || BuildConfig.SUPABASE_PUBLISHABLE_KEY.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
            }

            val safeLimit = limit.coerceIn(1, 50)
            val endpoint = BuildConfig.SUPABASE_URL.trimEnd('/') +
                "/rest/v1/titles?select=id,display_title,kind,release_year,synopsis" +
                "&publication_status=eq.published&order=release_year.desc&limit=$safeLimit"
            val request = Request.Builder()
                .url(endpoint)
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
                                    synopsis = item.optString("synopsis").takeUnless { it == "null" || it.isBlank() }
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
