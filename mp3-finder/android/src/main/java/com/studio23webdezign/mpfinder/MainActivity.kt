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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

class SearchViewModel : ViewModel() {
    var diagnostics by mutableStateOf<List<String>>(emptyList())
    private val searchEngine = NativeGoogleSearch(onDiagnostic = { line ->
        viewModelScope.launch { diagnostics = (diagnostics + line).takeLast(100) }
    })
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
        results = emptyList()
        searched = true
        diagnostics = emptyList()
        diagnostics = listOf("UI_SEARCH_START query=$term")

        viewModelScope.launch {
            try {
                val found = withContext(Dispatchers.IO) { searchEngine.search(term) }
                results = found
                withContext(Dispatchers.IO) { NativeStore(context.applicationContext).recordSearch(term, found.size) }
                if (found.isEmpty()) {
                    error = "No audio results were parsed. Open the debug log below to see whether Google blocked the request or the page parser found no links."
                }
            } catch (e: Exception) {
                results = emptyList()
                error = e.message ?: "Search failed. Check your internet connection and try again."
                diagnostics = (diagnostics + "UI_SEARCH_ERROR ${e.javaClass.simpleName}: ${e.message}").takeLast(100)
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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var showDiagnostics by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = darkColorScheme(primary = Gold, background = Ink, surface = Color(0xFF19232D))) {
        Scaffold(
            containerColor = Ink,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = Gold, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(9.dp))
                    Text("MP3 FINDER", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = Color.White)
                    Spacer(Modifier.weight(1f))
                    Text("BETA", color = Gold, style = MaterialTheme.typography.labelSmall)
                }

                Spacer(Modifier.height(30.dp))
                Text("Find your music.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Search Google for indexed audio directories. No account, API key or separate server.",
                    color = Muted,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(22.dp))

                OutlinedTextField(
                    value = vm.query,
                    onValueChange = { vm.query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Artist, song or album") },
                    singleLine = true,
                    enabled = !vm.loading,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.search(context) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Gold,
                        unfocusedBorderColor = Color(0xFF34414D),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Gold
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
                    if (vm.loading) {
                        CircularProgressIndicator(Modifier.size(19.dp), color = Ink, strokeWidth = 2.dp)
                        Spacer(Modifier.width(9.dp))
                        Text("SEARCHING GOOGLE", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Search, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("SEARCH MUSIC", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(24.dp))
                Text("SEARCH RESULTS", color = Gold, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))

                when {
                    vm.loading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = Gold, strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Cycling Google dorks and checking indexed pages…", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    vm.error != null -> {
                        Text(vm.error.orEmpty(), color = Color(0xFFFF8A80), style = MaterialTheme.typography.bodySmall)
                    }
                    vm.results.isNotEmpty() -> {
                        Text("${vm.results.size} matching audio files", color = Muted, style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(8.dp))
                    }
                    !vm.searched -> {
                        Text("Enter an artist, track or album to begin.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { showDiagnostics = !showDiagnostics }) {
                        Text(
                            if (showDiagnostics) "HIDE DEBUG LOG" else "SHOW DEBUG LOG",
                            color = Gold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        enabled = vm.diagnostics.isNotEmpty(),
                        onClick = {
                            clipboard.setText(AnnotatedString(vm.diagnostics.joinToString("\\n")))
                            scope.launch { snackbarHostState.showSnackbar("Debug log copied") }
                        }
                    ) {
                        Text("COPY LOG", color = if (vm.diagnostics.isNotEmpty()) Gold else Muted)
                    }
                }
                if (showDiagnostics) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 210.dp),
                        color = Color(0xFF0B1117),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            if (vm.diagnostics.isEmpty()) {
                                Text("No diagnostics yet. Run a search first.", color = Muted)
                            } else {
                                vm.diagnostics.forEach { line ->
                                    Text(
                                        line,
                                        color = Color(0xFFB9C7D3),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(vm.results, key = { it.url }) { result ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF19232D)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = Gold, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(result.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                    Text(
                                        "${result.format} · ${result.source}",
                                        color = Muted,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val message = enqueueDownload(context, result)
                                        scope.launch { snackbarHostState.showSnackbar(message) }
                                    }
                                ) {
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

private fun enqueueDownload(context: Context, result: AudioResult): String {
    return try {
        val uri = Uri.parse(result.url)
        require(uri.scheme == "https" || uri.scheme == "http") { "This result has an invalid download URL." }
        require(!uri.host.isNullOrBlank()) { "This result has an invalid download host." }

        val rawName = result.title.substringAfterLast('/').ifBlank { "audio_file.${result.format.lowercase()}" }
        val safeName = rawName.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(120)
            .ifBlank { "audio_file.${result.format.lowercase()}" }

        val request = DownloadManager.Request(uri)
            .setTitle(safeName)
            .setDescription("Downloading with MP3 Finder")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_MUSIC, safeName)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)

        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            ?: return "Android download service is unavailable."
        manager.enqueue(request)
        "Download queued: $safeName"
    } catch (e: Exception) {
        "Could not start download: ${e.message ?: "invalid audio link"}"
    }
}
