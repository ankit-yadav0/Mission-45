package com.ankit.mission90.launcher

import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankit.mission90.MainActivity
import com.ankit.mission90.data.LocalStorage
import com.ankit.mission90.data.MissionRepository
import com.ankit.mission90.model.AppTab
import com.ankit.mission90.model.AppUiState
import com.ankit.mission90.ui.components.SectionCard
import com.ankit.mission90.ui.theme.*
import com.ankit.mission90.viewmodel.MissionViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class AppItem(val label: String, val pkg: String)

private val DEFAULT_DELAYED = listOf(
    "org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram",
    "com.google.android.youtube", "com.instagram.android", "com.android.chrome"
)

private fun loadApps(c: Context): List<AppItem> {
    val pm = c.packageManager
    return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .map { AppItem(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
        .filter { it.pkg != c.packageName }
        .distinctBy { it.pkg }
        .sortedBy { it.label.lowercase() }
}

private fun defaultPins(c: Context, apps: List<AppItem>): List<String> {
    fun find(vararg keys: String) = keys.firstNotNullOfOrNull { k -> apps.firstOrNull { it.label.contains(k, true) } }?.pkg
    val dialer = c.packageManager.resolveActivity(Intent(Intent.ACTION_DIAL), 0)?.activityInfo?.packageName
    return listOfNotNull(
        apps.firstOrNull { it.pkg == dialer }?.pkg ?: apps.firstOrNull { it.label.equals("Phone", true) }?.pkg,
        apps.firstOrNull { it.pkg == "com.whatsapp" }?.pkg,
        find("notes", "keep", "pdf"),
        find("files", "file manager"),
        find("calculator")
    ).distinct()
}

private class PullUp(val onOpen: () -> Unit) : NestedScrollConnection {
    private var sum = 0f
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        sum = if (source == NestedScrollSource.UserInput && available.y < 0f) sum - available.y else 0f
        if (sum > 150f) { sum = 0f; onOpen() }
        return Offset.Zero
    }
    override suspend fun onPreFling(available: Velocity): Velocity { sum = 0f; return Velocity.Zero }
}

@Composable
fun LauncherHome(state: AppUiState, vm: MissionViewModel, onOpenTab: (AppTab) -> Unit, onSos: () -> Unit, onSettings: () -> Unit) {
    val context = LocalContext.current
    val store = remember { LocalStorage(context) }
    var pinned by remember { mutableStateOf(store.getList("pinned")) }
    var hidden by remember { mutableStateOf(store.getList("hidden") ?: emptyList()) }
    var delayed by remember { mutableStateOf(store.getList("delayed") ?: DEFAULT_DELAYED) }
    LaunchedEffect(MainActivity.settingsTick) {
        pinned = store.getList("pinned")
        hidden = store.getList("hidden") ?: emptyList()
        delayed = store.getList("delayed") ?: DEFAULT_DELAYED
    }
    val apps by produceState(emptyList<AppItem>(), MainActivity.resumeTick) {
        value = withContext(Dispatchers.IO) { loadApps(context) }
    }
    val defaults = remember(apps) { defaultPins(context, apps) }
    val pins = pinned ?: defaults
    var drawer by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<AppItem?>(null) }
    var lecture by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(MainActivity.homeSignal) { drawer = false; pending = null; lecture = null }

    fun start(a: AppItem) {
        pending = null
        drawer = false
        val i = context.packageManager.getLaunchIntentForPackage(a.pkg) ?: return
        runCatching { context.startActivity(i) }
    }
    fun open(a: AppItem) { if (a.pkg in delayed) pending = a else start(a) }
    fun toggle(key: String, pkg: String) {
        val cur = when (key) {
            "pinned" -> pins.filter { p -> apps.any { it.pkg == p } }
            "hidden" -> hidden
            else -> delayed
        }
        val next = if (pkg in cur) cur - pkg else if (key == "pinned" && cur.size >= 5) return else cur + pkg
        store.putList(key, next)
        when (key) { "pinned" -> pinned = next; "hidden" -> hidden = next; else -> delayed = next }
    }
    fun search(q: String) {
        if (q.isBlank()) return
        if (store.youtubeKey.isBlank()) openLink(context, youtubeSearchUrl(q)) else lecture = q
    }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(MainActivity.resumeTick) {
        while (true) { now = System.currentTimeMillis(); delay(60_000L - now % 60_000L) }
    }
    fun fmt(p: String) = SimpleDateFormat(p, Locale.US).format(Date(now))
    val dayNum = 1 - MissionRepository.daysUntil(2026, Calendar.DECEMBER, 31)
    val today = MissionRepository.todayDayNumber()
    val left = MissionRepository.daysUntil(2027, Calendar.FEBRUARY, 16).coerceAtLeast(0)
    fun clean(d: Int) = "d${d}_h4" in state.completedHabits
    var day = if (clean(today)) today else today - 1
    var streak = 0
    while (day >= 1 && clean(day)) { streak++; day-- }
    val minutes = Calendar.getInstance().apply { timeInMillis = now }.let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
    val slot = MissionRepository.dailyRoutine.firstOrNull {
        (minutes - it.startMinute + 1440) % 1440 < (it.endMinute - it.startMinute + 1440) % 1440
    }

    Surface(Modifier.fillMaxSize(), color = BgDark, contentColor = TextPrimary) {
        Box(Modifier.safeDrawingPadding()) {
            val query = lecture
            if (query != null) LectureScreen(query, store.youtubeKey) { lecture = null }
            else if (drawer) AppDrawer(apps, pins, hidden, delayed, ::open, ::toggle) { drawer = false }
            else Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                val pull = remember { PullUp { drawer = true } }
                Column(
                    Modifier.weight(1f).nestedScroll(pull).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(fmt("d MMM"), color = TextMuted, fontSize = 13.sp)
                        Text(if (dayNum < 1) "Day 1: 31 Dec" else "Mission Day $dayNum", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Clean ${streak}d", color = AccentGreen, fontSize = 13.sp)
                        TextButton(onClick = onSettings) { Text("⚙", fontSize = 18.sp) }
                    }
                    Text(
                        "16 FEB BOARD EXAM: $left DAYS LEFT", color = AccentGreen, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                            .background(AccentGreen.copy(alpha = 0.12f), RoundedCornerShape(50))
                            .border(1.5.dp, AccentGreen, RoundedCornerShape(50))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(fmt("hh:mm a"), fontSize = 50.sp, fontWeight = FontWeight.Black)
                        Text(fmt("EEEE, d MMMM"), color = TextMuted)
                    }
                    SectionCard {
                        if (slot == null) Text("Free slot", color = TextMuted) else {
                            Text(slot.title, fontWeight = FontWeight.Bold)
                            Text(slot.timeRange, color = TextMuted, fontSize = 12.sp)
                            val done = (minutes - slot.startMinute + 1440) % 1440
                            val total = (slot.endMinute - slot.startMinute + 1440) % 1440
                            LinearProgressIndicator(progress = { done.toFloat() / total }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), color = AccentGreen)
                        }
                    }
                    VoiceBox(::search)
                    if (state.timerRunning && !state.zenClockVisible) {
                        val m = state.timerSecondsLeft / 60
                        val s = state.timerSecondsLeft % 60
                        Row(
                            Modifier.fillMaxWidth()
                                .background(AccentGreen.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                                .border(1.dp, AccentGreen, RoundedCornerShape(12.dp))
                                .clickable { vm.openZenClock() }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("⏱ Focus Timer Active: %02d:%02d".format(m, s), color = AccentGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Zen View →", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    SectionCard {
                        val p = MissionRepository.days.getOrElse(today - 1) { MissionRepository.days.first() }
                        listOf(
                            Triple("nc", "Maths NC", p.mathsNonCalc), Triple("c", "Calculus", p.mathsCalc), Triple("phy", "Physics", p.physics),
                            Triple("chem", "Chemistry", p.chemistry), Triple("oth", "Other", p.other)
                        ).forEach { (k, name, topic) ->
                            Row(Modifier.fillMaxWidth().clickable { vm.toggleTask(today, k) }, verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = "d${today}_$k" in state.completedTasks, onCheckedChange = { vm.toggleTask(today, k) })
                                Text("$name: $topic", fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    listOf(
                        listOf("Focus Timer" to AppTab.TODAY, "45-Day Roadmap" to AppTab.ROADMAP, "3D Workout" to AppTab.WORKOUT),
                        listOf("Mistakes & Mocks" to AppTab.MOCKS, "Control" to AppTab.CONTROL, "SOS Reset" to null)
                    ).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { (label, tab) ->
                                Text(
                                    label, textAlign = TextAlign.Center, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                                    color = if (tab == null) AccentRed else TextPrimary,
                                    modifier = Modifier.weight(1f).background(CardBg, RoundedCornerShape(50))
                                        .clickable { if (tab == null) onSos() else onOpenTab(tab) }.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
                Column(
                    Modifier.fillMaxWidth().pointerInput(Unit) { detectVerticalDragGestures { _, dy -> if (dy < -12f) drawer = true } },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(Modifier.fillMaxWidth()) {
                        pins.mapNotNull { p -> apps.find { it.pkg == p } }.forEach { a ->
                            Text(
                                a.label, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, fontSize = 13.sp,
                                modifier = Modifier.weight(1f).clickable { open(a) }.padding(vertical = 12.dp)
                            )
                        }
                    }
                    Text("Swipe up for apps • 5s Delay Active", color = TextMuted, fontSize = 11.sp, modifier = Modifier.clickable { drawer = true }.padding(8.dp))
                }
            }
            pending?.let { a -> DelayGate(a.label, { pending = null }, { start(a) }) }
        }
    }
}

@Composable
private fun VoiceBox(search: (String) -> Unit) {
    val context = LocalContext.current
    var typing by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    val mic = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(search)
    }
    Row(
        Modifier.fillMaxWidth().background(CardBg, RoundedCornerShape(50))
            .border(1.dp, AccentGreen.copy(alpha = 0.5f), RoundedCornerShape(50))
            .clickable {
                try {
                    mic.launch(
                        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
                    )
                } catch (_: Exception) {
                    Toast.makeText(context, "Voice input available nahi hai, type karo", Toast.LENGTH_SHORT).show()
                    typing = true
                }
            }.padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("🎙 Bol kar lecture dhundo (e.g. Semiconductor Class 12)...", color = TextMuted, fontSize = 12.sp, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
        TextButton(onClick = { typing = !typing }) { Text("⌨") }
    }
    if (typing) OutlinedTextField(
        text, { text = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Topic type karo") },
        trailingIcon = { TextButton(onClick = { search(text) }) { Text("Go") } }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppDrawer(
    apps: List<AppItem>, pins: List<String>, hidden: List<String>, delayed: List<String>,
    open: (AppItem) -> Unit, toggle: (String, String) -> Unit, close: () -> Unit
) {
    var q by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf<AppItem?>(null) }
    BackHandler(onBack = close)
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            q, { q = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Search apps") },
            trailingIcon = { TextButton(onClick = close) { Text("✕") } }
        )
        LazyColumn {
            items(if (q.isBlank()) apps.filter { it.pkg !in hidden } else apps.filter { it.label.contains(q, true) }, key = { it.pkg }) { a ->
                Text(
                    a.label, fontSize = 18.sp,
                    modifier = Modifier.fillMaxWidth().combinedClickable(onClick = { open(a) }, onLongClick = { menu = a }).padding(vertical = 13.dp)
                )
            }
        }
    }
    menu?.let { a ->
        AlertDialog(
            onDismissRequest = { menu = null },
            title = { Text(a.label) },
            confirmButton = { TextButton(onClick = { menu = null }) { Text("Done") } },
            text = {
                Column {
                    TextButton(onClick = { toggle("pinned", a.pkg) }) { Text(if (a.pkg in pins) "Unpin from dock" else "Pin to dock (max 5)") }
                    TextButton(onClick = { toggle("hidden", a.pkg) }) { Text(if (a.pkg in hidden) "Unhide" else "Hide from drawer") }
                    TextButton(onClick = { toggle("delayed", a.pkg) }) { Text(if (a.pkg in delayed) "5s Mindful Delay: ON" else "5s Mindful Delay: OFF") }
                }
            }
        )
    }
}

@Composable
private fun DelayGate(label: String, back: () -> Unit, proceed: () -> Unit) {
    var left by remember { mutableIntStateOf(5) }
    LaunchedEffect(Unit) { while (left > 0) { delay(1000L); left-- } }
    BackHandler(onBack = back)
    Column(
        Modifier.fillMaxSize().background(Color.Black).clickable(onClick = {}).padding(28.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(if (left > 0) "$left" else "✓", fontSize = 64.sp, color = AccentGreen, fontWeight = FontWeight.Black)
        Text("Kya abhi ye zaroori hai? (16 Feb Board Exam)", color = TextPrimary, textAlign = TextAlign.Center, fontSize = 18.sp, modifier = Modifier.padding(vertical = 20.dp))
        Button(onClick = back, modifier = Modifier.fillMaxWidth()) { Text("Go Back to Study") }
        TextButton(onClick = proceed, enabled = left == 0) { Text("Continue to $label") }
    }
}
