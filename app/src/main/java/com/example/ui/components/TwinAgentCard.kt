package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.ByteArrayInputStream

/** The way in to the agent: the whole Synthia page, body and swarm and voice, kept in the app's own files. */
@Composable
fun TwinAgentCard(modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().testTag("twin_agent_card"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { open = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("twin_agent_open")) {
            Text("Open the agent")
        }
    }
    if (open) {
        Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        // Closing only hides her. What she keeps is in the page's own storage and is there next time.
                        TextButton(onClick = { open = false }, modifier = Modifier.testTag("twin_agent_close")) { Text("Close") }
                    }
                    AgentPage(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}

private const val AGENT_HOST = "appassets.androidplatform.net"

/** The agent page, served from the app's own files. Nothing else can be loaded in it. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun AgentPage(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true // what she keeps (localStorage and indexedDB) is still there next time
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                        request.url.host != AGENT_HOST

                    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                        if (request.url.scheme == "blob" || request.url.scheme == "data") return null
                        if (request.url.host != AGENT_HOST || request.url.lastPathSegment != "index.html") {
                            return WebResourceResponse("text/plain", "utf-8", 404, "Not here", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                        }
                        return WebResourceResponse("text/html", "utf-8", ctx.assets.open("agent/index.html"))
                    }
                }
                loadUrl("https://$AGENT_HOST/agent/index.html")
            }
        },
        onRelease = { it.destroy() },
    )
}
