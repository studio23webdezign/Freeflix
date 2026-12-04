package com.studio23webdezign.mpfinder

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private val Ink = Color(0xFF101820)
private val Gold = Color(0xFFD6AD55)
private val Muted = Color(0xFF84909C)
private const val PREFS = "mp3_finder_settings"
private const val API_URL_KEY = "api_base_url"

data class AudioResult(val title: String, val url: String, val source: String, val format: String)

class SearchRepository {
    private val client = OkHttpClient.Builder().callTimeout(35, TimeUnit.SECONDS).build()
    fun search(query: String, baseUrl: String): List<AudioResult> {
        val body = JSONObject().put("query", query).toString()
        val endpoint = baseUrl.trim().trimEnd('/') + "/api/search"
        val request = Request.Builder().url(endpoint)
            .post(body.toRequestBody("application/json".toMediaType())).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Search service returned HTTP ${response.code}")
            val json = JSONObject(response.body?.string() ?: "{}")
            val items = json.optJSONArray("results") ?: return emptyList()
            return (0 until items.length()).map { i ->
                val item = items.getJSONObject(i)
                AudioResult(item.optString("title", "Audio file"), item.getString("url"),
                    item.optString("source", ""), item.optString("format", "audio"))
            }
        }
    }
}

class SearchViewModel : ViewModel() {
    private val repository = SearchRepository()
    var query by mutableStateOf("")
    var results by mutableStateOf<List<AudioResult>>(emptyList())
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var searched by mutableStateOf(false)

    fun search(baseUrl: String) {
        val term = query.trim()
        if (term.isEmpty() || loading) return
        if (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://")) {
            error = "Enter a backend address beginning with http:// or https://"
            return
        }
        loading = true; error = null; searched = true
        viewModelScope.launch {
            try { results = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { repository.search(term, baseUrl) } }
            catch (e: Exception) {
                val message = e.message.orEmpty()
                error = if (message.contains("10.0.2.2")) {
                    "Cannot reach the emulator address from this phone. Set Backend server to your computer's Wi-Fi IP (for example http://192.168.1.10:8000) or your deployed HTTPS backend."
                } else "Connection failed: ${message.ifBlank { "Check the backend address and that the server is running." }}"
                results = emptyList()
            }
            finally { loading = false }
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Mp3FinderApp(this) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Mp3FinderApp(context: Context, vm: SearchViewModel = viewModel()) {
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var apiBaseUrl by remember {
        mutableStateOf(prefs.getString(API_URL_KEY, BuildConfig.API_BASE_URL) ?: BuildConfig.API_BASE_URL)
    }
    MaterialTheme(colorScheme = darkColorScheme(primary = Gold, background = Ink, surface = Color(0xFF19232D))) {
        Scaffold(containerColor = Ink) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MusicNote, null, tint = Gold, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(9.dp))
                    Text("MP3 FINDER", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = Color.White)
                    Spacer(Modifier.weight(1f))
                    Text("BETA", color = Gold, style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.height(30.dp))
                Text("Find your music.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(Modifier.height(6.dp))
                Text("Search artists, tracks and audio files across indexed directories.", color = Muted, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(18.dp))
                Text("BACKEND SERVER", color = Gold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                OutlinedTextField(
                    value = apiBaseUrl,
                    onValueChange = {
                        apiBaseUrl = it
                        prefs.edit().putString(API_URL_KEY, it).apply()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("https://your-backend.example.com") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color(0xFF34414D), focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                Text("On a phone, use your computer's Wi-Fi IP or a deployed HTTPS URL — not 10.0.2.2.", color = Muted, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = vm.query, onValueChange = { vm.query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Artist, song or album") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.search(apiBaseUrl) }),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color(0xFF34414D), focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = { vm.search(apiBaseUrl) }, enabled = !vm.loading && vm.query.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)) {
                    if (vm.loading) CircularProgressIndicator(Modifier.size(19.dp), color = Ink, strokeWidth = 2.dp)
                    else { Icon(Icons.Default.Search, null); Spacer(Modifier.width(8.dp)); Text("SEARCH MUSIC", fontWeight = FontWeight.Bold) }
                }
                Spacer(Modifier.height(24.dp))
                Text(if (vm.searched) "SEARCH RESULTS" else "READY TO SEARCH", color = Gold, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                vm.error?.let { Text(it, color = Color(0xFFFF8A80), style = MaterialTheme.typography.bodySmall) }
                if (vm.searched && !vm.loading && vm.results.isEmpty() && vm.error == null) {
                    Text("No matching audio files found. Try another search.", color = Muted, modifier = Modifier.padding(top = 20.dp))
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(vm.results) { result ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF19232D)), shape = RoundedCornerShape(14.dp)) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MusicNote, null, tint = Gold, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(result.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                    Text("${result.format.uppercase()} · ${result.source}", color = Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                                IconButton(onClick = { enqueueDownload(context, result) }) {
                                    Icon(Icons.Default.Download, contentDescription = "Download ${result.title}", tint = Gold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun enqueueDownload(context: Context, result: AudioResult) {
    val request = DownloadManager.Request(Uri.parse(result.url))
        .setTitle(result.title)
        .setDescription("Downloading with MP3 Finder")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setDestinationInExternalPublicDir(Environment.DIRECTORY_MUSIC, result.title.substringAfterLast('/').take(100))
        .setAllowedOverMetered(true).setAllowedOverRoaming(false)
    (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
}
