package com.ankit.mission90.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankit.mission90.model.AppUiState
import com.ankit.mission90.ui.theme.*
import com.ankit.mission90.viewmodel.MissionViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val SUBJECTS = listOf("Physics", "Chemistry", "Maths", "English", "PE")

fun extrasPrefs(c: Context) = c.getSharedPreferences("mission90_extras", Context.MODE_PRIVATE)
private fun day(back: Int = 0, pattern: String = "yyyy-MM-dd"): String =
    SimpleDateFormat(pattern, Locale.US).format(Calendar.getInstance().apply { add(Calendar.DATE, -back) }.time)

@Composable
fun Chips(items: List<String>, selected: String?, onPick: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { FilterChip(selected = it == selected, onClick = { onPick(it) }, label = { Text(it) }) }
    }
}

@Composable
fun PyqCard() {
    val prefs = extrasPrefs(LocalContext.current)
    val key = "pyq_" + day()
    var n by remember { mutableIntStateOf(prefs.getInt(key, 0)) }
    fun add(d: Int) { n = (n + d).coerceAtLeast(0); prefs.edit().putInt(key, n).apply() }
    SectionCard {
        CardHeader("Aaj khud solve kiye (PYQs)", "$n / 30-40", if (n >= 30) AccentGreen else AccentAmber)
        LinearProgressIndicator(
            progress = { (n / 30f).coerceAtMost(1f) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            color = AccentGreen
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 5, -1).forEach { d ->
                Button(onClick = { add(d) }, shape = RoundedCornerShape(9.dp)) {
                    Text(if (d > 0) "+$d" else "$d", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun StudyHoursCard(version: Int) {
    val prefs = extrasPrefs(LocalContext.current)
    val data = remember(version) {
        (6 downTo 0).map { day(it, "EEE") to prefs.getInt("study_" + day(it), 0) / 3600f }
    }
    SectionCard {
        CardHeader("Actual Study Hours", "Aaj %.1f / 10h".format(data.last().second), AccentBlue)
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            data.forEach { (label, h) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("%.1f".format(h), color = TextMuted, fontSize = 10.sp)
                    Box(
                        Modifier
                            .width(26.dp)
                            .height((h.coerceAtMost(12f) * 8 + 2).dp)
                            .background(if (h >= 10f) AccentGreen else AccentBlue, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    )
                    Text(label, color = TextMuted, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun NotesHubCard() {
    val context = LocalContext.current
    val prefs = extrasPrefs(context)
    var subject by remember { mutableStateOf(SUBJECTS[0]) }
    var notes by remember { mutableStateOf((prefs.getStringSet("notes", emptySet()) ?: emptySet()).toSet()) }
    fun save(s: Set<String>) { notes = s; prefs.edit().putStringSet("notes", s).apply() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) try {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            var name = "Notes.pdf"
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) name = it.getString(0) ?: name
            }
            save(notes + "$subject\n$uri\n$name")
        } catch (_: Exception) {
            Toast.makeText(context, "PDF add nahi ho paya", Toast.LENGTH_SHORT).show()
        }
    }
    SectionCard {
        CardHeader("Offline PDF Notes", "${notes.size} files", AccentPurple)
        Spacer(Modifier.height(6.dp))
        Chips(SUBJECTS, subject) { subject = it }
        notes.filter { it.startsWith("$subject\n") }.sorted().forEach { item ->
            val parts = item.split("\n", limit = 3)
            if (parts.size == 3) {
                val uri = parts[1]
                val name = parts[2]
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f).clickable {
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW)
                                        .setDataAndType(Uri.parse(uri), "application/pdf")
                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                )
                            } catch (_: Exception) {
                                Toast.makeText(context, "File ya PDF viewer nahi mila", Toast.LENGTH_SHORT).show()
                            }
                        }.padding(vertical = 10.dp)
                    )
                    TextButton(onClick = { save(notes - item) }) { Text("✕", color = AccentRed) }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Button(onClick = { picker.launch(arrayOf("application/pdf")) }, shape = RoundedCornerShape(9.dp)) {
            Text("+ $subject PDF", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun NightCheckInCard(state: AppUiState, vm: MissionViewModel) {
    val prefs = extrasPrefs(LocalContext.current)
    var dump by remember { mutableStateOf("") }
    var top by remember { mutableStateOf(prefs.getString("top3", "") ?: "") }
    val today = com.ankit.mission90.data.MissionRepository.todayDayNumber()
    val habit = "d${today}_h4"
    SectionCard {
        CardHeader("10:15 PM Night Check-in", if (habit in state.completedHabits) "Clean Day ✓" else "60 sec", AccentPink)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(dump, { dump = it }, Modifier.fillMaxWidth(), label = { Text("Dimaag me kya chal raha hai?") }, maxLines = 2)
        TextButton(onClick = { dump = ""; vm.vibrate(40L) }) { Text("Clear Mind") }
        OutlinedTextField(
            top,
            { top = it; prefs.edit().putString("top3", it).apply() },
            Modifier.fillMaxWidth(),
            label = { Text("Kal ke top 3 topics") },
            minLines = 2
        )
        if (habit !in state.completedHabits) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { vm.toggleHabit(today, "h4") },
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color(0xFF052E16)),
                shape = RoundedCornerShape(9.dp)
            ) { Text("Aaj Clean Day raha ✓", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun UrgeTags() {
    val prefs = extrasPrefs(LocalContext.current)
    var log by remember { mutableStateOf((prefs.getStringSet("urges", emptySet()) ?: emptySet()).toSet()) }
    val weekAgo = System.currentTimeMillis() - 7 * 86_400_000L
    val recent = log.mapNotNull { entry ->
        val parts = entry.split("|")
        val ts = parts.getOrNull(0)?.toLongOrNull()
        val tag = parts.getOrNull(1)
        if (ts != null && !tag.isNullOrBlank() && ts > weekAgo) ts to tag else null
    }
    Chips(listOf("Bored", "Stress", "Late Night", "Overthinking"), null) { tag ->
        log = log + "${System.currentTimeMillis()}|$tag"
        prefs.edit().putStringSet("urges", log).apply()
    }
    if (recent.isNotEmpty()) {
        val byTag = recent.groupingBy { it.second }.eachCount().entries.joinToString { "${it.key} ${it.value}" }
        val peak = recent.groupingBy {
            Calendar.getInstance().apply { timeInMillis = it.first }.get(Calendar.HOUR_OF_DAY)
        }.eachCount().maxByOrNull { it.value }?.key
        val peakLine = if (peak != null) "\nSabse zyada: $peak:00 - ${(peak + 1) % 24}:00" else ""
        Text("7 din: $byTag$peakLine", color = TextMuted, fontSize = 12.sp)
    }
}

@Composable
fun ZenClock(state: AppUiState, vm: MissionViewModel) {
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    val prefs = extrasPrefs(LocalContext.current)
    var subject by remember { mutableStateOf(prefs.getString("subject", SUBJECTS[0]) ?: SUBJECTS[0]) }
    BackHandler { vm.minimizeZenClock() }
    Column(
        Modifier.fillMaxSize().background(Color.Black).clickable(enabled = true, onClick = {}).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("DEEP FOCUS MODE", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(10.dp))
        val s = state.timerSecondsLeft
        Text(
            "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60),
            color = Color.White,
            fontSize = 64.sp,
            fontWeight = FontWeight.Black
        )
        Text(
            "$subject ▾",
            color = AccentGreen,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable {
                subject = SUBJECTS[(SUBJECTS.indexOf(subject) + 1) % SUBJECTS.size]
                prefs.edit().putString("subject", subject).apply()
            }.padding(16.dp)
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { vm.minimizeZenClock() },
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color(0xFF052E16)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Minimize (Use App)", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { vm.pauseStudyTimer() },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentRed),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Pause & Exit", fontWeight = FontWeight.Bold)
            }
        }
    }
}
