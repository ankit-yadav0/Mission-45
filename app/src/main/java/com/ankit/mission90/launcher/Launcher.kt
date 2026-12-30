package com.ankit.mission90.launcher

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankit.mission90.MainActivity
import com.ankit.mission90.data.LocalStorage
import com.ankit.mission90.data.MissionRepository
import com.ankit.mission90.model.AppTab
import com.ankit.mission90.model.AppUiState
import com.ankit.mission90.ui.theme.*
import com.ankit.mission90.viewmodel.MissionViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppItem(val label: String, val pkg: String)

private val DEFAULT_DELAYED = listOf(
    "org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram",
    "com.google.android.youtube", "com.instagram.android", "com.android.chrome"
)

// In-memory cache so returning to Home never lags querying PackageManager again
private object InstalledAppsCache {
    @Volatile
    var cached: List<AppItem> = emptyList()

    suspend fun getOrLoad(context: Context, force: Boolean = false): List<AppItem> {
        if (!force && cached.isNotEmpty()) return cached
        return withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val list = pm.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
                0
            )
                .map { AppItem(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
                .filter { it.pkg != context.packageName }
                .distinctBy { it.pkg }
                .sortedBy { it.label.lowercase() }
            cached = list
            list
        }
    }
}

fun isDefaultLauncher(context: Context): Boolean {
    return try {
        val resolved = context.packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.MATCH_DEFAULT_ONLY
        )
        resolved?.activityInfo?.packageName == context.packageName
    } catch (_: Exception) {
        false
    }
}

fun openDefaultLauncherSettings(context: Context) {
    val intents = listOf(
        Intent(Settings.ACTION_HOME_SETTINGS),
        Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
        Intent(Settings.ACTION_SETTINGS)
    )
    for (intent in intents) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        } catch (_: Exception) {
        }
    }
    Toast.makeText(context, "Settings → Apps → Default apps → Home app me Mission 90+ chuno", Toast.LENGTH_LONG).show()
}

private fun defaultPins(c: Context, apps: List<AppItem>): List<String> {
    if (apps.isEmpty()) return emptyList()
    fun find(vararg keys: String) =
        keys.firstNotNullOfOrNull { k -> apps.firstOrNull { it.label.contains(k, true) } }?.pkg
    val dialer = runCatching {
        c.packageManager.resolveActivity(Intent(Intent.ACTION_DIAL), 0)?.activityInfo?.packageName
    }.getOrNull()

    val preferred = listOfNotNull(
        apps.firstOrNull { it.pkg == dialer }?.pkg ?: find("phone", "dialer", "call"),
        apps.firstOrNull { it.pkg == "com.whatsapp" }?.pkg ?: find("whatsapp", "messages", "sms"),
        find("notes", "keep", "pdf", "docs", "drive"),
        find("files", "file manager", "my files"),
        find("calculator", "clock", "camera")
    ).distinct().toMutableList()

    // Guarantee dock is never empty even on OEM ROMs with custom names
    if (preferred.size < 4) {
        apps.filter { it.pkg !in preferred && it.pkg !in DEFAULT_DELAYED }
            .take(4 - preferred.size)
            .forEach { preferred.add(it.pkg) }
    }
    return preferred.take(5)
}

@Composable
fun LauncherHome(
    state: AppUiState,
    vm: MissionViewModel,
    onOpenTab: (AppTab) -> Unit,
    onSos: () -> Unit,
    onSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { LocalStorage(context) }

    var pinned by remember { mutableStateOf(store.getList("pinned")) }
    var hidden by remember { mutableStateOf(store.getList("hidden") ?: emptyList()) }
    var delayed by remember { mutableStateOf(store.getList("delayed") ?: DEFAULT_DELAYED) }
    var apps by remember { mutableStateOf(InstalledAppsCache.cached) }
    var isDefault by remember { mutableStateOf(isDefaultLauncher(context)) }

    // Load installed apps ONCE asynchronously (zero lag on resume)
    LaunchedEffect(Unit) {
        if (apps.isEmpty()) {
            apps = InstalledAppsCache.getOrLoad(context, force = false)
        }
    }

    LaunchedEffect(MainActivity.resumeTick) {
        isDefault = isDefaultLauncher(context)
    }

    LaunchedEffect(MainActivity.settingsTick) {
        pinned = store.getList("pinned")
        hidden = store.getList("hidden") ?: emptyList()
        delayed = store.getList("delayed") ?: DEFAULT_DELAYED
    }

    val defaults = remember(apps) { defaultPins(context, apps) }
    val pins = if (!pinned.isNullOrEmpty()) pinned!! else defaults

    var drawer by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<AppItem?>(null) }
    var lecture by remember { mutableStateOf<String?>(null) }

    // Native Android RoleManager Home Launcher Request (API 29+) + Settings fallback
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault = isDefaultLauncher(context)
        if (!isDefault) {
            openDefaultLauncherSettings(context)
        }
    }

    fun requestDefaultHome() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                try {
                    roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    return
                } catch (_: Exception) {
                }
            }
        }
        openDefaultLauncherSettings(context)
    }

    LaunchedEffect(MainActivity.homeSignal) {
        drawer = false
        pending = null
        lecture = null
    }

    fun start(a: AppItem) {
        pending = null
        drawer = false
        val i = context.packageManager.getLaunchIntentForPackage(a.pkg) ?: return
        runCatching { context.startActivity(i) }
    }

    fun open(a: AppItem) {
        if (a.pkg in delayed) pending = a else start(a)
    }

    fun toggle(key: String, pkg: String) {
        val cur = when (key) {
            "pinned" -> pins.filter { p -> apps.any { it.pkg == p } }
            "hidden" -> hidden
            else -> delayed
        }
        val next = if (pkg in cur) cur - pkg else if (key == "pinned" && cur.size >= 5) return else cur + pkg
        store.putList(key, next)
        when (key) {
            "pinned" -> pinned = next
            "hidden" -> hidden = next
            else -> delayed = next
        }
    }

    fun search(q: String) {
        if (q.isBlank()) return
        if (store.youtubeKey.isBlank()) openLink(context, youtubeSearchUrl(q)) else lecture = q
    }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(MainActivity.resumeTick) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000L - now % 60_000L)
        }
    }

    fun fmt(p: String) = SimpleDateFormat(p, Locale.US).format(Date(now))
    val dayNum = 1 - MissionRepository.daysUntil(2026, Calendar.DECEMBER, 31)
    val today = MissionRepository.todayDayNumber()
    val left = MissionRepository.daysUntil(2027, Calendar.FEBRUARY, 16).coerceAtLeast(0)

    fun clean(d: Int) = "d${d}_h4" in state.completedHabits
    var day = if (clean(today)) today else today - 1
    var streak = 0
    while (day >= 1 && clean(day)) {
        streak++
        day--
    }

    val minutes = remember(now) {
        Calendar.getInstance().apply { timeInMillis = now }.let {
            it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE)
        }
    }
    val slot = remember(minutes) {
        MissionRepository.dailyRoutine.firstOrNull {
            (minutes - it.startMinute + 1440) % 1440 < (it.endMinute - it.startMinute + 1440) % 1440
        }
    }

    Surface(Modifier.fillMaxSize(), color = BgDark, contentColor = TextPrimary) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val query = lecture
            if (query != null) {
                LectureScreen(query, store.youtubeKey) { lecture = null }
            } else if (drawer) {
                AppDrawer(
                    apps = apps,
                    pins = pins,
                    hidden = hidden,
                    delayed = delayed,
                    open = ::open,
                    toggle = ::toggle,
                    onRefresh = {
                        scope.launch {
                            apps = InstalledAppsCache.getOrLoad(context, force = true)
                            Toast.makeText(context, "Apps list updated", Toast.LENGTH_SHORT).show()
                        }
                    },
                    close = { drawer = false }
                )
            } else {
                // ZERO-SCROLL SINGLE-SCREEN HOME LAUNCHER + INSTANT SWIPE-UP ANYWHERE
                var dragAccum by remember { mutableFloatStateOf(0f) }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { dragAccum = 0f },
                                onDragEnd = { dragAccum = 0f },
                                onDragCancel = { dragAccum = 0f },
                                onVerticalDrag = { _, dy ->
                                    if (dy < 0f) {
                                        dragAccum += -dy
                                        if (dragAccum > 55f) {
                                            dragAccum = 0f
                                            drawer = true
                                        }
                                    } else {
                                        dragAccum = 0f
                                    }
                                }
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // TOP SECTION: Status + Default Banner + Countdown + Clock
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        // Top Status Row (Never clipped!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${fmt("d MMM")} • ${if (dayNum < 1) "Day 1: 31 Dec" else "Day $dayNum"}",
                                color = TextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Clean ${streak}d 🔥",
                                    color = AccentGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = TextMuted,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable(onClick = onSettings)
                                )
                            }
                        }

                        // One-tap Default Launcher Banner (auto-hides once set as default!)
                        if (!isDefault) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AccentAmber.copy(alpha = 0.14f))
                                    .border(1.dp, AccentAmber.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                    .clickable { requestDefaultHome() }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Default Launcher set nahi hai",
                                    color = AccentAmber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Set Now →",
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        // Countdown Pill
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "16 FEB BOARD EXAM • $left DAYS LEFT",
                                color = AccentGreen,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .background(AccentGreen.copy(alpha = 0.12f), RoundedCornerShape(50))
                                    .border(1.2.dp, AccentGreen, RoundedCornerShape(50))
                                    .padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }

                        // Crisp Compact Clock
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = fmt("hh:mm a"),
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Black,
                                lineHeight = 40.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = fmt("EEEE, d MMMM"),
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }

                        // Minimized Focus Timer Live Pill (only when timer is running)
                        if (state.timerRunning && !state.zenClockVisible) {
                            val m = state.timerSecondsLeft / 60
                            val s = state.timerSecondsLeft % 60
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AccentGreen.copy(alpha = 0.16f))
                                    .border(1.dp, AccentGreen, RoundedCornerShape(10.dp))
                                    .clickable { vm.openZenClock() }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "⏱ Focus Active: %02d:%02d".format(m, s),
                                    color = AccentGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text("Zen View →", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Compact Live Routine Slot Strip
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CardBg)
                                .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            if (slot == null) {
                                Text("Free / Rest Slot", color = TextMuted, fontSize = 12.sp)
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "● ${slot.title}",
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = slot.timeRange,
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                val done = (minutes - slot.startMinute + 1440) % 1440
                                val total = ((slot.endMinute - slot.startMinute + 1440) % 1440).coerceAtLeast(1)
                                LinearProgressIndicator(
                                    progress = { (done.toFloat() / total).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = AccentGreen,
                                    trackColor = Color(0xFF0C1426)
                                )
                            }
                        }

                        // Voice Lecture Box (Single-Line Capsule)
                        VoiceBox(::search)
                    }

                    // MIDDLE SECTION: Compact Today's 5 Targets (Zero Scroll!)
                    val p = MissionRepository.days.getOrElse(today - 1) { MissionRepository.days.first() }
                    val doneToday = vm.dayTaskDoneCount(today, state)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(CardBg)
                            .border(1.dp, BorderColor, RoundedCornerShape(13.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TODAY'S 5 TARGETS",
                                color = TextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = "$doneToday/5 Done",
                                color = AccentGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        listOf(
                            Triple("nc", "Non-Calc", p.mathsNonCalc),
                            Triple("c", "Calculus", p.mathsCalc),
                            Triple("phy", "Physics", p.physics),
                            Triple("chem", "Chem", p.chemistry),
                            Triple("oth", "Other", p.other)
                        ).forEach { (k, name, topic) ->
                            val isChecked = "d${today}_$k" in state.completedTasks
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .clickable { vm.toggleTask(today, k) }
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(17.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (isChecked) AccentGreen else Color.Transparent)
                                        .border(
                                            1.6.dp,
                                            if (isChecked) AccentGreen else Color(0xFF475569),
                                            RoundedCornerShape(5.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isChecked) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF052E16),
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    text = "$name: $topic",
                                    color = if (isChecked) TextMuted else TextPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // BOTTOM SECTION: Quick Actions + Always-Visible Text Dock + Instant Swipe Hint
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        listOf(
                            listOf("Focus Timer" to AppTab.TODAY, "45-Day" to AppTab.ROADMAP, "3D Workout" to AppTab.WORKOUT),
                            listOf("Mocks" to AppTab.MOCKS, "Control" to AppTab.CONTROL, "SOS Reset" to null)
                        ).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                row.forEach { (label, tab) ->
                                    Text(
                                        text = label,
                                        textAlign = TextAlign.Center,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = if (tab == null) Color(0xFFFCA5A5) else TextPrimary,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(50))
                                            .background(if (tab == null) AccentRed.copy(alpha = 0.16f) else CardBg)
                                            .border(
                                                1.dp,
                                                if (tab == null) AccentRed.copy(alpha = 0.4f) else BorderColor,
                                                RoundedCornerShape(50)
                                            )
                                            .clickable { if (tab == null) onSos() else onOpenTab(tab) }
                                            .padding(vertical = 8.dp, horizontal = 4.dp)
                                    )
                                }
                            }
                        }

                        // Pinned Essential Text Dock (Always Visible)
                        val dockApps = pins.mapNotNull { pkg -> apps.find { it.pkg == pkg } }
                        if (dockApps.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                dockApps.forEach { a ->
                                    Text(
                                        text = a.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { open(a) }
                                            .padding(vertical = 6.dp, horizontal = 2.dp)
                                    )
                                }
                            }
                        }

                        // Tap OR Swipe Up Handle
                        Text(
                            text = "⌃ Swipe up or tap for all apps • 5s Delay Active",
                            color = TextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { drawer = true }
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(CardBg)
                .border(1.dp, AccentGreen.copy(alpha = 0.55f), RoundedCornerShape(50))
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
                }
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "🎙 Bol kar lecture dhundo (e.g. Semiconductor)...",
                color = TextMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp)
            )
            TextButton(
                onClick = { typing = !typing },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("⌨", fontSize = 16.sp, color = AccentGreen)
            }
        }
        if (typing) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Lecture topic type karo...", fontSize = 12.sp) },
                trailingIcon = {
                    TextButton(onClick = { search(text) }) {
                        Text("Go", fontWeight = FontWeight.Bold, color = AccentGreen)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppDrawer(
    apps: List<AppItem>,
    pins: List<String>,
    hidden: List<String>,
    delayed: List<String>,
    open: (AppItem) -> Unit,
    toggle: (String, String) -> Unit,
    onRefresh: () -> Unit,
    close: () -> Unit
) {
    var q by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf<AppItem?>(null) }
    val filtered = remember(apps, q, hidden) {
        if (q.isBlank()) apps.filter { it.pkg !in hidden }
        else apps.filter { it.label.contains(q, true) }
    }

    BackHandler(onBack = close)
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = q,
                onValueChange = { q = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("Search apps (${apps.size})") },
                trailingIcon = {
                    TextButton(onClick = close) { Text("✕", color = TextPrimary) }
                }
            )
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh apps", tint = TextMuted)
            }
        }
        Text(
            text = "Long-press any app to Pin / Hide / 5s Delay",
            color = TextMuted,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(filtered, key = { it.pkg }) { a ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(onClick = { open(a) }, onLongClick = { menu = a })
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(a.label, fontSize = 17.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (a.pkg in delayed) {
                        Text("5s", color = AccentAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    } else if (a.pkg in pins) {
                        Text("Pinned", color = AccentGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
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
                    TextButton(onClick = { toggle("pinned", a.pkg) }) {
                        Text(if (a.pkg in pins) "Unpin from dock" else "Pin to dock (max 5)")
                    }
                    TextButton(onClick = { toggle("hidden", a.pkg) }) {
                        Text(if (a.pkg in hidden) "Unhide" else "Hide from drawer")
                    }
                    TextButton(onClick = { toggle("delayed", a.pkg) }) {
                        Text(if (a.pkg in delayed) "5s Mindful Delay: ON" else "5s Mindful Delay: OFF")
                    }
                }
            }
        )
    }
}

@Composable
private fun DelayGate(label: String, back: () -> Unit, proceed: () -> Unit) {
    var left by remember { mutableIntStateOf(5) }
    LaunchedEffect(Unit) {
        while (left > 0) {
            delay(1000L)
            left--
        }
    }
    BackHandler(onBack = back)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(onClick = {})
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(if (left > 0) "$left" else "✓", fontSize = 64.sp, color = AccentGreen, fontWeight = FontWeight.Black)
        Text(
            text = "Kya abhi ye zaroori hai? (16 Feb Board Exam)",
            color = TextPrimary,
            textAlign = TextAlign.Center,
            fontSize = 18.sp,
            modifier = Modifier.padding(vertical = 20.dp)
        )
        Button(
            onClick = back,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color(0xFF052E16))
        ) {
            Text("Go Back to Study", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = proceed, enabled = left == 0) {
            Text(if (left == 0) "Continue to $label" else "Wait ${left}s...")
        }
    }
}
