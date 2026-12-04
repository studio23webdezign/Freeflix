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

data class VerifiedOffer(
    val id: String,
    val sourceName: String,
    val watchUrl: String,
    val offerType: String,
    val playbackMethod: String,
    val accountRequired: Boolean
)

class SupabaseCatalogueRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .callTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private fun configured() = BuildConfig.SUPABASE_URL.isNotBlank() &&
        BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()

    suspend fun loadPublishedTitles(
        limit: Int = 24,
        kind: String? = null,
        search: String? = null
    ): Result<List<CatalogueCard>> = withContext(Dispatchers.IO) {
        if (!configured()) return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
        val url = (BuildConfig.SUPABASE_URL.trimEnd('/') + "/rest/v1/titles").toHttpUrl().newBuilder()
            .addQueryParameter("select", "id,display_title,kind,release_year,synopsis")
            .addQueryParameter("publication_status", "eq.published")
            .addQueryParameter("order", "release_year.desc,display_title.asc")
            .addQueryParameter("limit", limit.coerceIn(1, 50).toString())
            .apply {
                kind?.takeIf { it in setOf("movie", "series", "documentary") }?.let { addQueryParameter("kind", "eq.$it") }
                search?.trim()?.takeIf { it.length >= 2 }?.let {
                    val escaped = it.replace("%", "\\%").replace("_", "\\_")
                    addQueryParameter("or", "(display_title.ilike.*$escaped*,synopsis.ilike.*$escaped*)")
                }
            }.build()
        request(url.toString()).use { response ->
            if (!response.isSuccessful) return@withContext Result.failure(IOException("Catalogue request failed with HTTP ${response.code}."))
            val body = response.body?.string() ?: return@withContext Result.failure(IOException("Catalogue response was empty."))
            try { Result.success(parseTitles(JSONArray(body))) }
            catch (error: Exception) { Result.failure(error) }
        }
    }

    suspend fun loadPublishedTitle(titleId: String): Result<CatalogueCard> = withContext(Dispatchers.IO) {
        if (!configured()) return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
        val url = (BuildConfig.SUPABASE_URL.trimEnd('/') + "/rest/v1/titles").toHttpUrl().newBuilder()
            .addQueryParameter("select", "id,display_title,kind,release_year,synopsis")
            .addQueryParameter("id", "eq.$titleId")
            .addQueryParameter("publication_status", "eq.published")
            .addQueryParameter("limit", "1").build()
        request(url.toString()).use { response ->
            if (!response.isSuccessful) return@withContext Result.failure(IOException("Title request failed with HTTP ${response.code}."))
            val body = response.body?.string() ?: "[]"
            try {
                val rows = parseTitles(JSONArray(body))
                rows.firstOrNull()?.let { Result.success(it) }
                    ?: Result.failure(NoSuchElementException("This title is no longer published."))
            } catch (error: Exception) { Result.failure(error) }
        }
    }

    suspend fun loadVerifiedOffers(titleId: String, territory: String = "ZA"): Result<List<VerifiedOffer>> = withContext(Dispatchers.IO) {
        if (!configured()) return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
        val url = (BuildConfig.SUPABASE_URL.trimEnd('/') + "/functions/v1/catalogue-offers").toHttpUrl().newBuilder()
            .addQueryParameter("title_id", titleId)
            .addQueryParameter("territory", territory).build()
        request(url.toString()).use { response ->
            if (!response.isSuccessful) return@withContext Result.failure(IOException("Availability request failed with HTTP ${response.code}."))
            val body = response.body?.string() ?: return@withContext Result.failure(IOException("Availability response was empty."))
            try {
                val rows = org.json.JSONObject(body).optJSONArray("offers") ?: JSONArray()
                Result.success(buildList {
                    for (i in 0 until rows.length()) {
                        val row = rows.getJSONObject(i)
                        add(VerifiedOffer(
                            id = row.getString("offer_id"),
                            sourceName = row.optString("source_name", "Provider"),
                            watchUrl = row.getString("official_watch_url"),
                            offerType = row.optString("offer_type"),
                            playbackMethod = row.optString("playback_method"),
                            accountRequired = row.optBoolean("account_required")
                        ))
                    }
                })
            } catch (error: Exception) { Result.failure(error) }
        }
    }

    private fun request(url: String) = client.newCall(
        Request.Builder().url(url).header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            .header("Accept", "application/json").get().build()
    ).execute()

    private fun parseTitles(json: JSONArray) = buildList {
        for (index in 0 until json.length()) {
            val item = json.getJSONObject(index)
            add(CatalogueCard(
                id = item.getString("id"),
                title = item.getString("display_title"),
                kind = item.getString("kind"),
                releaseYear = item.getInt("release_year"),
                synopsis = item.optString("synopsis").takeUnless { it == "null" || it.isBlank() }
            ))
        }
    }
}
