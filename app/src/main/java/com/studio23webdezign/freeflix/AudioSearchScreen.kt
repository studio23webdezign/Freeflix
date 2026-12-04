package com.studio23webdezign.freeflix

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.util.Log
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalFocusManager
import android.view.ViewGroup
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private val AudioInk = Color(0xFF090D16)
private val AudioPanel = Color(0xFF151D2B)
private val AudioAccent = Color(0xFF35D0C2)
private val AudioMuted = Color(0xFF9AA8BA)

/**
 * Artist/song search using the user's chosen single Google dork.
 * Google renders its own result page; selected result pages remain inside this WebView.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AudioSearchScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf<String?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var pageError by remember { mutableStateOf<String?>(null) }

    fun submitSearch() {
        val term = query.trim()
        if (term.isEmpty()) return
        keyboard?.hide()
        focusManager.clearFocus()
        pageError = null
        val safeTerm = term.replace("\r", " ").replace("\n", " ").replace("\"", " ").trim()
        val dork = """intitle:"index of" "$safeTerm" (mp3 OR m4a)"""
        Log.i("AudioSearch", "AUDIO_SEARCH_START query=$safeTerm dork=$dork")
        val encoded = URLEncoder.encode(dork, StandardCharsets.UTF_8.toString())
        val url = "https://www.google.com/search?q=$encoded"
        currentUrl = url
        webView?.loadUrl(url)
    }

    BackHandler(enabled = canGoBack) {
        webView?.goBack()
        canGoBack = webView?.canGoBack() == true
    }

    Column(modifier.fillMaxSize().background(AudioInk).padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(18.dp))
        Text("AUDIO SEARCH", color = AudioAccent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Find indexed audio pages", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text("Search by artist or song. Open a result to view its page here, then use Back to return to results.", color = AudioMuted, fontSize = 12.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Artist or song") },
                placeholder = { Text("e.g. Mariah Carey") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
                shape = RoundedCornerShape(14.dp)
            )
            Button(
                onClick = { submitSearch() },
                enabled = query.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AudioAccent, contentColor = AudioInk),
                modifier = Modifier.height(56.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Search, contentDescription = "Search")
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (canGoBack) {
                IconButton(onClick = {
                    webView?.goBack()
                    canGoBack = webView?.canGoBack() == true
                }) { Icon(Icons.Default.ArrowBack, contentDescription = "Back to results", tint = Color.White) }
                Text("Back to results", color = AudioMuted, fontSize = 12.sp)
            } else {
                Text("Search pattern: intitle:\"index of\" (mp3 OR m4a)", color = AudioMuted, fontSize = 10.sp)
            }
            Spacer(Modifier.weight(1f))
            if (loading) CircularProgressIndicator(color = AudioAccent, modifier = Modifier.height(18.dp))
        }
        Spacer(Modifier.height(8.dp))
        Surface(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            color = AudioPanel,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
        ) {
            if (currentUrl == null) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = AudioAccent)
                    Spacer(Modifier.height(12.dp))
                    Text("Search for an artist or track", color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Google results will appear in this panel. Tap a result to open its page without leaving the app.", color = AudioMuted, fontSize = 12.sp, lineHeight = 18.sp)
                }
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = {
                        WebView(context).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.loadsImagesAutomatically = true
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            settings.javaScriptCanOpenWindowsAutomatically = false
                            settings.setSupportMultipleWindows(false)
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            settings.safeBrowsingEnabled = true
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                    val scheme = request.url.scheme?.lowercase()
                                    return scheme != "https" && scheme != "http"
                                }

                                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                                    loading = true
                                    pageError = null
                                    Log.d("AudioSearch", "AUDIO_PAGE_START url=$url")
                                }

                                override fun onPageFinished(view: WebView, url: String?) {
                                    loading = false
                                    canGoBack = view.canGoBack()
                                    Log.i("AudioSearch", "AUDIO_PAGE_FINISHED url=$url canGoBack=$canGoBack")
                                }

                                override fun onReceivedError(
                                    view: WebView,
                                    request: WebResourceRequest,
                                    error: android.webkit.WebResourceError
                                ) {
                                    if (request.isForMainFrame) {
                                        loading = false
                                        pageError = "Page could not load: ${error.description}"
                                        Log.e("AudioSearch", "AUDIO_WEB_ERROR url=${request.url} code=${error.errorCode} description=${error.description}")
                                    }
                                }

                                override fun onReceivedHttpError(
                                    view: WebView,
                                    request: WebResourceRequest,
                                    errorResponse: android.webkit.WebResourceResponse
                                ) {
                                    if (request.isForMainFrame) {
                                        val status = errorResponse.statusCode
                                        loading = false
                                        pageError = if (status == 429) {
                                            "Google temporarily rate-limited this search (HTTP 429). Wait before trying again."
                                        } else {
                                            "Search page returned HTTP $status."
                                        }
                                        Log.w("AudioSearch", "AUDIO_HTTP_ERROR url=${request.url} status=$status reason=${errorResponse.reasonPhrase}")
                                    }
                                }
                            }
                            webView = this
                            currentUrl?.let { loadUrl(it) }
                        }
                    },
                    update = { view ->
                        if (webView !== view) webView = view
                    },
                    onRelease = { view ->
                        if (webView === view) webView = null
                        view.stopLoading()
                        view.destroy()
                    }
                )
            }
        }
        pageError?.let {
            Text(it, color = Color(0xFFFF8A80), fontSize = 11.sp, modifier = Modifier.padding(vertical = 6.dp))
        }
    }

}
