package com.studio23webdezign.freeflix

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.net.Uri
import android.os.Environment
import android.webkit.DownloadListener
import android.webkit.URLUtil
import android.webkit.CookieManager
import android.webkit.SafeBrowsingResponse
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray
import org.json.JSONObject

private val VaultBg = Color(0xFF080D16)
private val VaultPanel = Color(0xFF121C2A)
private val VaultAccent = Color(0xFF39C8D5)
private val VaultMuted = Color(0xFF94A5B9)
private const val YOUTUBE_HOME = "https://m.youtube.com/"

@Composable
fun StreamVaultApp(sharedUrl: String? = null) {
    MaterialTheme { StreamVaultScreen(sharedUrl) }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun StreamVaultScreen(sharedUrl: String?) {
    val context = LocalContext.current
    var pageTitle by remember { mutableStateOf("YouTube") }
    var video by remember { mutableStateOf<YouTubeVideo?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var showPaste by remember { mutableStateOf(false) }
    var pastedUrl by remember { mutableStateOf("") }
    var showDirectDownload by remember { mutableStateOf(false) }
    var directDownloadUrl by remember { mutableStateOf("") }
    var browserMessage by remember { mutableStateOf<String?>(null) }
    var initialLoadDone by remember { mutableStateOf(false) }

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.mediaPlaybackRequiresUserGesture = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                val isVideo = mimeType?.startsWith("video/") == true ||
                    url.substringBefore("?").substringBefore("#").lowercase()
                        .let { it.endsWith(".mp4") || it.endsWith(".m4v") || it.endsWith(".webm") ||
                            it.endsWith(".mov") || it.endsWith(".mkv") || it.endsWith(".3gp") ||
                            it.endsWith(".avi") || it.endsWith(".mpeg") || it.endsWith(".mpg") }
                if (isVideo) {
                    enqueueVideoDownload(context, url, userAgent, contentDisposition, mimeType) { message ->
                        browserMessage = message
                    }
                } else {
                    browserMessage = "This link was not identified as a direct video file."
                }
            })
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView, newProgress: Int) {
                    progress = newProgress
                    if (newProgress >= 85) syncPageMetadata(view) { url, title ->
                        video = YouTubeUrlParser.parse(url)
                        if (title.isNotBlank()) pageTitle = cleanTitle(title)
                    }
                    canGoBack = view.canGoBack()
                    canGoForward = view.canGoForward()
                }
                override fun onReceivedTitle(view: WebView, title: String?) {
                    if (!title.isNullOrBlank()) pageTitle = cleanTitle(title)
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    if (!request.isForMainFrame) return false
                    if (isAllowedYouTubeHost(request.url.host)) return false
                    browserMessage = "This link is outside YouTube. Open external links in your browser instead."
                    return true
                }
                override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                    video = YouTubeUrlParser.parse(url)
                    progress = 0
                }
                override fun onPageFinished(view: WebView, url: String?) {
                    syncPageMetadata(view) { pageUrl, title ->
                        video = YouTubeUrlParser.parse(pageUrl)
                        if (title.isNotBlank()) pageTitle = cleanTitle(title)
                    }
                    canGoBack = view.canGoBack()
                    canGoForward = view.canGoForward()
                }
                override fun onSafeBrowsingHit(view: WebView, request: WebResourceRequest, threatType: Int, callback: SafeBrowsingResponse) {
                    callback.backToSafety(true)
                    browserMessage = "Android Safe Browsing blocked a potentially unsafe page."
                }
            }
        }
    }

    LaunchedEffect(sharedUrl) {
        if (!initialLoadDone) {
            initialLoadDone = true
            val parsed = YouTubeUrlParser.parse(sharedUrl)
            webView.loadUrl(parsed?.canonicalUrl ?: YOUTUBE_HOME)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.webChromeClient = null
            webView.webViewClient = WebViewClient()
            webView.destroy()
        }
    }

    BackHandler(enabled = canGoBack) {
        webView.goBack()
        canGoBack = webView.canGoBack()
        canGoForward = webView.canGoForward()
    }

    Scaffold(containerColor = VaultBg) { padding ->
        Column(Modifier.fillMaxSize().background(VaultBg).padding(padding)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("STREAMVAULT", color = VaultAccent, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("YOUTUBE PLAYER", color = VaultMuted, fontSize = 9.sp, letterSpacing = 2.sp)
                }
                Surface(color = VaultPanel, shape = RoundedCornerShape(50)) {
                    Text("WEB PLAYER", color = Color.White, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = { if (webView.canGoBack()) webView.goBack() }, enabled = canGoBack) {
                    Icon(Icons.Default.ArrowBack, "Back", tint = if (canGoBack) Color.White else VaultMuted)
                }
                IconButton(onClick = { if (webView.canGoForward()) webView.goForward() }, enabled = canGoForward) {
                    Icon(Icons.Default.ArrowForward, "Forward", tint = if (canGoForward) Color.White else VaultMuted)
                }
                IconButton(onClick = { webView.loadUrl(YOUTUBE_HOME) }) { Icon(Icons.Default.Home, "YouTube home", tint = Color.White) }
                IconButton(onClick = { webView.reload() }) { Icon(Icons.Default.Refresh, "Reload", tint = Color.White) }
                Button(
                    onClick = { showPaste = true },
                    colors = ButtonDefaults.buttonColors(containerColor = VaultPanel, contentColor = VaultAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Link, null, modifier = Modifier.size(16.dp))
                    Text("  Open link", fontSize = 12.sp)
                }
            }
            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = VaultAccent,
                    trackColor = VaultPanel
                )
            }
            AndroidView(factory = { webView }, modifier = Modifier.weight(1f).fillMaxWidth())
            Surface(color = VaultPanel, shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Text("NOW DETECTED", color = VaultAccent, fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        if (video != null) pageTitle else "Browse YouTube to detect a video",
                        color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2
                    )
                    Text(
                        video?.let { "Video ID: ${it.videoId}" } ?: "The current YouTube page will appear here.",
                        color = VaultMuted, fontSize = 11.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { showDirectDownload = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = VaultAccent, contentColor = VaultBg),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                        Text("  DOWNLOAD", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                    Text("Direct video links download to your Downloads folder. A YouTube watch page is not a direct media file.", color = VaultMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 7.dp))
                }
            }
        }
    }

    if (showPaste) {
        AlertDialog(
            onDismissRequest = { showPaste = false },
            title = { Text("Open YouTube link") },
            text = {
                OutlinedTextField(
                    value = pastedUrl,
                    onValueChange = { pastedUrl = it },
                    label = { Text("YouTube URL") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = YouTubeUrlParser.parse(pastedUrl)
                    if (parsed != null) {
                        webView.loadUrl(parsed.canonicalUrl)
                        showPaste = false
                        pastedUrl = ""
                    } else browserMessage = "Enter a valid YouTube video URL."
                }) { Text("OPEN") }
            },
            dismissButton = { TextButton(onClick = { showPaste = false }) { Text("CANCEL") } }
        )
    }

    if (showDirectDownload) {
        AlertDialog(
            onDismissRequest = { showDirectDownload = false },
            title = { Text("Download video") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (video != null) "The detected YouTube link is a watch page, not a direct video file. Paste a direct video-file URL below, or tap a downloadable video link in the browser."
                        else "Paste a direct video-file URL. The file will be saved to your phone's Downloads folder."
                    )
                    OutlinedTextField(
                        value = directDownloadUrl,
                        onValueChange = { directDownloadUrl = it },
                        label = { Text("Direct video URL") },
                        placeholder = { Text("https://example.com/video.mp4") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = directDownloadUrl.trim()
                    enqueueVideoDownload(context, value, null, null, null) { message ->
                        browserMessage = message
                    }
                    showDirectDownload = false
                    directDownloadUrl = ""
                }) { Text("DOWNLOAD") }
            },
            dismissButton = { TextButton(onClick = { showDirectDownload = false }) { Text("CANCEL") } }
        )
    }
    browserMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { browserMessage = null },
            title = { Text("StreamVault") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { browserMessage = null }) { Text("OK") } }
        )
    }
}

private fun isAllowedYouTubeHost(host: String?): Boolean {
    val value = host?.lowercase() ?: return false
    return value == "youtu.be" ||
        value == "youtube.com" || value.endsWith(".youtube.com") ||
        value == "youtube-nocookie.com" || value.endsWith(".youtube-nocookie.com") ||
        value == "accounts.google.com" || value == "consent.google.com"
}

private fun cleanTitle(title: String): String =
    title.removeSuffix(" - YouTube").removeSuffix(" - YouTube Music").ifBlank { "YouTube" }

private fun syncPageMetadata(webView: WebView, onData: (String, String) -> Unit) {
    val script = "(function(){return JSON.stringify({url:location.href,title:document.title});})()"
    webView.evaluateJavascript(script) { raw ->
        runCatching {
            val jsonString = JSONArray("[$raw]").optString(0)
            val data = JSONObject(jsonString)
            onData(data.optString("url"), data.optString("title"))
        }
    }
}


private fun enqueueVideoDownload(
    context: android.content.Context,
    rawUrl: String,
    userAgent: String?,
    contentDisposition: String?,
    mimeType: String?,
    onResult: (String) -> Unit
) {
    val uri = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull()
    if (uri == null || (uri.scheme != "https" && uri.scheme != "http") || uri.host.isNullOrBlank()) {
        onResult("Enter a valid direct HTTP or HTTPS video-file URL.")
        return
    }
    val path = uri.path.orEmpty().lowercase()
    val hasVideoExtension = listOf(".mp4", ".m4v", ".webm", ".mov", ".mkv", ".3gp", ".avi", ".mpeg", ".mpg")
        .any { path.endsWith(it) }
    if (mimeType?.startsWith("video/") != true && !hasVideoExtension) {
        onResult("This URL does not identify itself as a direct video file. Use a direct video link, not a webpage URL.")
        return
    }
    runCatching {
        val request = DownloadManager.Request(uri)
            .setTitle(URLUtil.guessFileName(rawUrl, contentDisposition, mimeType))
            .setDescription("Downloading video with StreamVault")
            .setMimeType(mimeType ?: "video/*")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                URLUtil.guessFileName(rawUrl, contentDisposition, mimeType)
            )
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
        if (!userAgent.isNullOrBlank()) request.addRequestHeader("User-Agent", userAgent)
        val manager = context.getSystemService(android.content.Context.DOWNLOAD_SERVICE) as DownloadManager
        val id = manager.enqueue(request)
        onResult("Download queued (ID $id). Check your phone's Downloads folder or notification.")
    }.onFailure { error ->
        onResult("Could not start download: ${error.localizedMessage ?: "unknown error"}")
    }
}
