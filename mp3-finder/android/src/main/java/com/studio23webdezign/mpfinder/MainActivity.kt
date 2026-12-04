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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Ink = Color(0xFF101820)
private val Gold = Color(0xFFD6AD55)
private val Muted = Color(0xFF84909C)

data class AudioResult(val title: String, val url: String, val source: String, val format: String)

class SearchViewModel : ViewModel() {
    private val searchEngine = NativeGoogleSearch()
    var query by mutableStateOf("")
    var results by mutableStateOf<List<AudioResult>>(emptyList())
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var searched by mutableStateOf(false)

    fun search(context: Context) {
        val term = query.trim()
        if (term.isEmpty() || loading) return
        loading = true
        error = null
        searched = true
        viewModelScope.launch {
            try {
                val found = withContext(Dispatchers.IO) { searchEngine.search(term) }
                results = found
                withContext(Dispatchers.IO) { NativeStore(context).recordSearch(term, found.size) }
                if (found.isEmpty()) error = "No audio files found in the indexed directories. Try the artist and track name."
            } catch (e: Exception) {
                results = emptyList()
                error = e.message ?: "Search failed. Check your internet connection and try again."
            } finally {
                loading = false
            }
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
                Text("Search Google for indexed audio directories. No account, API key or separate server.", color = Muted, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(22.dp))
                OutlinedTextField(
                    value = vm.query, onValueChange = { vm.query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Artist, song or album") },
                    singleLine = true, shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.search(context) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Gold, unfocusedBorderColor = Color(0xFF34414D),
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White
                    )
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { vm.search(context) },
                    enabled = !vm.loading && vm.query.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)
                ) {
                    if (vm.loading) CircularProgressIndicator(Modifier.size(19.dp), color = Ink, strokeWidth = 2.dp)
                    else { Icon(Icons.Default.Search, null); Spacer(Modifier.width(8.dp)); Text("SEARCH MUSIC", fontWeight = FontWeight.Bold) }
                }
                Spacer(Modifier.height(24.dp))
                Text("SEARCH RESULTS", color = Gold, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                vm.error?.let { Text(it, color = Color(0xFFFF8A80), style = MaterialTheme.typography.bodySmall) }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(vm.results, key = { it.url }) { result ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF19232D)), shape = RoundedCornerShape(14.dp)) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MusicNote, null, tint = Gold, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(result.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                    Text("${result.format} · ${result.source}", color = Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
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
    val filename = result.title.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._ -]"), "_").take(100)
    val request = DownloadManager.Request(Uri.parse(result.url))
        .setTitle(filename)
        .setDescription("Downloading with MP3 Finder")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setDestinationInExternalPublicDir(Environment.DIRECTORY_MUSIC, filename)
        .setAllowedOverMetered(true).setAllowedOverRoaming(false)
    (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
}
