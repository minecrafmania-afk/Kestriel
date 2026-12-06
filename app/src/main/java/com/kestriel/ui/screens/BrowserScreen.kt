package com.kestriel.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.kestriel.KestrielApp
import com.kestriel.cobalt.CobaltResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BrowserTab(
    val id: Int,
    val title: String = "New tab",
    val url: String = "about:blank",
    val progress: Int = 0,
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val app = context.applicationContext as KestrielApp
    val scope = rememberCoroutineScope()

    var nextId by remember { mutableIntStateOf(1) }
    val tabs = remember {
        mutableStateListOf(BrowserTab(id = 0, title = "Home", url = "https://www.google.com"))
    }
    var activeIndex by remember { mutableIntStateOf(0) }
    var address by remember { mutableStateOf(tabs[0].url) }
    var status by remember { mutableStateOf("") }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun normalizeAddress(raw: String): String {
        val t = raw.trim()
        if (t.isEmpty()) return "about:blank"
        if (t.startsWith("http://", true) || t.startsWith("https://", true) || t == "about:blank") {
            return t
        }
        if (t.contains('.') && !t.contains(' ')) return "https://$t"
        return "https://www.google.com/search?q=${android.net.Uri.encode(t)}"
    }

    fun currentTab(): BrowserTab = tabs.getOrNull(activeIndex) ?: tabs[0]

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, tab ->
                FilterChip(
                    selected = i == activeIndex,
                    onClick = {
                        activeIndex = i
                        address = tab.url
                        webViewRef?.loadUrl(tab.url)
                    },
                    label = {
                        Text(
                            tab.title.take(18).ifBlank { "Tab ${tab.id}" },
                            maxLines = 1,
                        )
                    },
                    trailingIcon = {
                        if (tabs.size > 1) {
                            IconButton(
                                onClick = {
                                    val closingActive = i == activeIndex
                                    tabs.removeAt(i)
                                    if (tabs.isEmpty()) {
                                        tabs.add(BrowserTab(id = nextId++, url = "about:blank"))
                                        activeIndex = 0
                                    } else if (closingActive) {
                                        activeIndex = (i - 1).coerceAtLeast(0)
                                    } else if (i < activeIndex) {
                                        activeIndex -= 1
                                    }
                                    address = currentTab().url
                                    webViewRef?.loadUrl(currentTab().url)
                                },
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close tab")
                            }
                        }
                    },
                )
            }
            IconButton(
                onClick = {
                    tabs.add(BrowserTab(id = nextId++, url = "about:blank", title = "New tab"))
                    activeIndex = tabs.lastIndex
                    address = "about:blank"
                    webViewRef?.loadUrl("about:blank")
                },
            ) {
                Icon(Icons.Default.Add, contentDescription = "New tab")
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = { webViewRef?.goBack() },
                enabled = canGoBack,
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            IconButton(
                onClick = { webViewRef?.goForward() },
                enabled = canGoForward,
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
            }
            IconButton(onClick = { webViewRef?.reload() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Reload")
            }
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                singleLine = true,
                modifier = Modifier.weight(1f),
                label = { Text("Address") },
            )
            Button(
                onClick = {
                    val target = normalizeAddress(address)
                    address = target
                    if (activeIndex in tabs.indices) {
                        tabs[activeIndex] = tabs[activeIndex].copy(url = target)
                    }
                    webViewRef?.loadUrl(target)
                },
            ) { Text("Go") }
        }

        val progress = currentTab().progress
        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(
                onClick = {
                    val pageUrl = webViewRef?.url ?: address
                    val name = pageUrl.substringAfterLast('/').substringBefore('?')
                        .ifBlank { "download.bin" }
                    app.container.coordinator.enqueueAndPump(
                        url = pageUrl,
                        filename = name,
                        destination = "library",
                        source = "browser-direct",
                    )
                    status = "Direct enqueue: $pageUrl"
                },
            ) {
                Icon(Icons.Default.Download, contentDescription = null)
                Text(" Direct")
            }
            TextButton(
                onClick = {
                    scope.launch {
                        val pageUrl = webViewRef?.url ?: address
                        val snap = app.container.settings.settings.first()
                        if (snap.cobaltUrl.isBlank()) {
                            status = "Set Cobalt URL in Settings first"
                            return@launch
                        }
                        status = "Cobalt…"
                        val result = withContext(Dispatchers.IO) {
                            app.container.cobalt.request(snap.cobaltUrl, snap.cobaltKey, pageUrl)
                        }
                        when (result) {
                            is CobaltResult.Tunnel -> {
                                app.container.coordinator.enqueueAndPump(
                                    url = result.url,
                                    filename = result.filename ?: "cobalt.bin",
                                    destination = "library",
                                    source = "cobalt",
                                    resolvedUrl = result.url,
                                )
                                status = "Cobalt tunnel enqueued"
                            }
                            is CobaltResult.Redirect -> {
                                app.container.coordinator.enqueueAndPump(
                                    url = result.url,
                                    filename = result.filename ?: "cobalt.bin",
                                    destination = "library",
                                    source = "cobalt",
                                    resolvedUrl = result.url,
                                )
                                status = "Cobalt redirect enqueued"
                            }
                            is CobaltResult.Picker -> {
                                val first = result.items.firstOrNull()
                                if (first == null) {
                                    status = "Empty picker"
                                } else {
                                    app.container.coordinator.enqueueAndPump(
                                        url = first.url,
                                        filename = "cobalt-pick.bin",
                                        destination = "library",
                                        source = "cobalt",
                                        resolvedUrl = first.url,
                                    )
                                    status = "Picker: first of ${result.items.size}"
                                }
                            }
                            is CobaltResult.Error -> status = result.message
                        }
                    }
                },
            ) { Text("Cobalt") }
        }
        if (status.isNotBlank()) {
            Text(
                status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.userAgentString = settings.userAgentString + " Kestriel/1.0"
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            if (activeIndex in tabs.indices) {
                                tabs[activeIndex] = tabs[activeIndex].copy(progress = newProgress)
                            }
                        }

                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            if (activeIndex in tabs.indices && !title.isNullOrBlank()) {
                                tabs[activeIndex] = tabs[activeIndex].copy(title = title)
                            }
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean = false

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            if (url != null) {
                                address = url
                                if (activeIndex in tabs.indices) {
                                    tabs[activeIndex] = tabs[activeIndex].copy(url = url)
                                }
                            }
                            canGoBack = view?.canGoBack() == true
                            canGoForward = view?.canGoForward() == true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            canGoBack = view?.canGoBack() == true
                            canGoForward = view?.canGoForward() == true
                            if (url != null && activeIndex in tabs.indices) {
                                tabs[activeIndex] = tabs[activeIndex].copy(url = url, progress = 100)
                                address = url
                            }
                        }
                    }
                    loadUrl(currentTab().url)
                    webViewRef = this
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            update = { view ->
                webViewRef = view
            },
        )

        DisposableEffect(Unit) {
            onDispose {
                webViewRef?.apply {
                    stopLoading()
                    destroy()
                }
                webViewRef = null
            }
        }
    }
}
