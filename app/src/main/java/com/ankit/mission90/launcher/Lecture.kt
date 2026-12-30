package com.ankit.mission90.launcher

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.text.Html
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ankit.mission90.ui.theme.*
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private data class Video(val id: String, val title: String, val info: String)

fun openLink(c: Context, url: String) {
    try {
        c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        Toast.makeText(c, "Link kholne wala app nahi mila", Toast.LENGTH_SHORT).show()
    }
}

fun youtubeSearchUrl(q: String) = "https://www.youtube.com/results?search_query=" + Uri.encode(q)

private suspend fun searchLectures(q: String, key: String): List<Video> = withContext(Dispatchers.IO) {
    fun get(path: String): JSONArray {
        val c = URL("https://www.googleapis.com/youtube/v3/$path&key=${Uri.encode(key)}").openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 10_000
        try {
            val ok = c.responseCode == 200
            val body = JSONObject((if (ok) c.inputStream else c.errorStream).bufferedReader().use { it.readText() })
            if (!ok) error(body.getJSONObject("error").getString("message"))
            return body.getJSONArray("items")
        } finally {
            c.disconnect()
        }
    }
    val found = get("search?part=snippet&type=video&maxResults=8&videoEmbeddable=true&q=${Uri.encode(q)}")
    val items = (0 until found.length()).map { found.getJSONObject(it) }
    if (items.isEmpty()) return@withContext emptyList<Video>()
    val details = get("videos?part=contentDetails&id=" + items.joinToString(",") { it.getJSONObject("id").getString("videoId") })
    val length = (0 until details.length()).map { details.getJSONObject(it) }
        .associate { it.getString("id") to it.getJSONObject("contentDetails").getString("duration") }
    items.mapNotNull {
        val id = it.getJSONObject("id").getString("videoId")
        val d = length[id] ?: return@mapNotNull null
        val minutes = Regex("(\\d+)M").find(d)?.groupValues?.get(1)?.toInt() ?: 0
        if ('H' !in d && minutes < 4) return@mapNotNull null // Shorts hatao
        val s = it.getJSONObject("snippet")
        Video(
            id, Html.fromHtml(s.getString("title"), Html.FROM_HTML_MODE_LEGACY).toString(),
            s.getString("channelTitle") + " • " + d.removePrefix("PT").lowercase()
        )
    }
}

@Composable
fun LectureScreen(query: String, key: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var videos by remember(query) { mutableStateOf<List<Video>?>(null) }
    var problem by remember(query) { mutableStateOf<String?>(null) }
    var playing by remember { mutableStateOf<Video?>(null) }
    LaunchedEffect(query) {
        try {
            videos = searchLectures(query, key)
        } catch (e: Exception) {
            problem = e.message ?: "Network error"
        }
    }
    BackHandler(onBack = onClose)
    val p = playing
    if (p != null) {
        LecturePlayer(p.id, p.title) { playing = null }
        return
    }
    Column(Modifier.fillMaxSize().padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onClose) { Text("← Home") }
            Text(query, fontSize = 15.sp)
        }
        val error = problem
        val list = videos
        Box(Modifier.weight(1f)) {
            if (error != null) Text(error, color = AccentRed)
            else if (list == null) Text("Dhundh raha hoon...", color = TextMuted)
            else if (list.isEmpty()) Text("Koi lecture nahi mila", color = TextMuted)
            else LazyColumn {
                items(list, key = { it.id }) { v ->
                    Column(Modifier.fillMaxWidth().clickable { playing = v }.padding(vertical = 10.dp)) {
                        Text(v.title, fontSize = 15.sp)
                        Text(v.info, color = TextMuted, fontSize = 12.sp)
                    }
                }
            }
        }
        TextButton(onClick = { openLink(context, youtubeSearchUrl(query)) }) { Text("YouTube par search kholo") }
    }
}

private class FullscreenChrome(private val activity: Activity) : WebChromeClient() {
    var full: View? = null
    private var callback: WebChromeClient.CustomViewCallback? = null

    override fun onShowCustomView(view: View, cb: WebChromeClient.CustomViewCallback) {
        full = view
        callback = cb
        (activity.window.decorView as FrameLayout).addView(view, FrameLayout.LayoutParams(-1, -1))
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    override fun onHideCustomView() {
        val v = full ?: return
        full = null
        (activity.window.decorView as FrameLayout).removeView(v)
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        callback?.onCustomViewHidden()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LecturePlayer(videoId: String, title: String, close: () -> Unit) {
    val activity = LocalContext.current as Activity
    val screen = LocalView.current
    var reminder by remember { mutableStateOf(false) }
    var due by remember { mutableStateOf(false) }
    val chrome = remember { FullscreenChrome(activity) }
    val web = remember {
        WebView(activity).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            setBackgroundColor(android.graphics.Color.BLACK)
            webChromeClient = chrome
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = request.isForMainFrame
            }
            // YouTube ko Referer chahiye, warna Error 153 aata hai
            val html = "<html><body style='margin:0;background:#000'><iframe width='100%' height='100%' frameborder='0' " +
                "allow='autoplay; encrypted-media; fullscreen' allowfullscreen referrerpolicy='strict-origin' " +
                "src='https://www.youtube-nocookie.com/embed/$videoId?rel=0&modestbranding=1&playsinline=1'></iframe></body></html>"
            loadDataWithBaseURL("https://com.ankit.mission90", html, "text/html", "utf-8", null)
        }
    }
    DisposableEffect(Unit) {
        screen.keepScreenOn = true
        onDispose {
            screen.keepScreenOn = false
            chrome.onHideCustomView()
            web.destroy()
        }
    }
    LaunchedEffect(reminder) { if (reminder) { delay(60 * 60_000L); due = true } }
    BackHandler { if (chrome.full != null) chrome.onHideCustomView() else close() }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = close) { Text("← Back") }
            FilterChip(selected = reminder, onClick = { reminder = !reminder }, label = { Text("60 min reminder") })
        }
        AndroidView({ web }, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
        Text(title, color = TextPrimary, modifier = Modifier.padding(14.dp))
        OutlinedButton(
            onClick = { openLink(activity, "https://www.youtube.com/watch?v=$videoId") },
            modifier = Modifier.padding(horizontal = 14.dp)
        ) { Text("Fallback: Open Video Only") }
    }
    if (due) AlertDialog(
        onDismissRequest = { due = false },
        confirmButton = { TextButton(onClick = { due = false; reminder = false }) { Text("OK") } },
        text = { Text("60 minute ho gaye. 5 min break lo, phir khud questions solve karo.") }
    )
}
