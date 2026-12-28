package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.TwinCharacter
import java.io.ByteArrayInputStream

/** How the twin looks, and the way into the station where its character is made. */
@Composable
fun TwinCharacterCard(
    character: TwinCharacter?,
    canGoBack: Boolean,
    onWear: (lookJson: String, pictureBase64: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().testTag("twin_character_card"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        character?.let { c ->
            val picture = remember(c.savedAtMs, c.lookJson) { BitmapFactory.decodeFile(c.pictureFile.path)?.asImageBitmap() }
            picture?.let {
                Image(
                    bitmap = it,
                    contentDescription = "The twin's character, ${c.name}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).clip(MaterialTheme.shapes.large).testTag("twin_character_picture"),
                )
            }
            Text(c.name, style = MaterialTheme.typography.titleSmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { open = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("twin_character_open")) {
                Text(if (character == null) "Make its character" else "Change its look")
            }
            if (canGoBack) {
                OutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp).testTag("twin_character_back")) {
                    Text("Put the last one back")
                }
            }
        }
    }
    if (open) {
        Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { open = false }) { Text("Close") }
                    }
                    CharacterStation(
                        onWear = { look, picture -> onWear(look, picture); open = false },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private const val STATION_HOST = "appassets.androidplatform.net"

/** The character station, served from the app's own files. Nothing else can be loaded in it. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun CharacterStation(onWear: (String, String) -> Unit, modifier: Modifier = Modifier) {
    val wear by rememberUpdatedState(onWear)
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true // its unfinished character is still there next time
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                        request.url.host != STATION_HOST

                    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                        if (request.url.scheme == "blob" || request.url.scheme == "data") return null
                        val name = request.url.lastPathSegment.orEmpty()
                        val type = when (name) {
                            "index.html" -> "text/html"
                            "station.js" -> "text/javascript"
                            else -> null
                        }
                        if (request.url.host != STATION_HOST || type == null) {
                            return WebResourceResponse("text/plain", "utf-8", 404, "Not here", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                        }
                        return WebResourceResponse(type, "utf-8", ctx.assets.open("station/$name"))
                    }
                }
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun wear(look: String, picture: String) {
                            post { wear(look, picture) }
                        }
                    },
                    "Twin",
                )
                loadUrl("https://$STATION_HOST/station/index.html")
            }
        },
        onRelease = { it.destroy() },
    )
}
