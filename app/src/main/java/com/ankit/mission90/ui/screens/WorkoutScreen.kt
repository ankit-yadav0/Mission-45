package com.ankit.mission90.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankit.mission90.data.MissionRepository
import com.ankit.mission90.model.AppUiState
import com.ankit.mission90.ui.components.CardHeader
import com.ankit.mission90.ui.components.CheckableRow
import com.ankit.mission90.ui.components.PillBadge
import com.ankit.mission90.ui.components.SectionCard
import com.ankit.mission90.ui.components.Workout3DStudio
import com.ankit.mission90.ui.theme.AccentAmber
import com.ankit.mission90.ui.theme.AccentBlue
import com.ankit.mission90.ui.theme.AccentGreen
import com.ankit.mission90.ui.theme.BgSurface
import com.ankit.mission90.ui.theme.BorderColor
import com.ankit.mission90.ui.theme.CardElevated
import com.ankit.mission90.ui.theme.TextMuted
import com.ankit.mission90.ui.theme.TextPrimary
import com.ankit.mission90.viewmodel.MissionViewModel
import java.util.Calendar

@Composable
fun WorkoutScreen(
    state: AppUiState,
    vm: MissionViewModel
) {
    val context = LocalContext.current
    val defaultDayIdx = remember {
        val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) // 1=Sun, 2=Mon..7=Sat
        if (dow == Calendar.SUNDAY) 6 else dow - 2
    }
    var selectedDayIdx by remember { mutableIntStateOf(defaultDayIdx) }
    var selectedExIdx by remember { mutableIntStateOf(0) }

    val workoutDay = MissionRepository.workoutSplit.getOrElse(selectedDayIdx) { MissionRepository.workoutSplit.first() }
    val activeEx = workoutDay.exercises.getOrElse(selectedExIdx) { workoutDay.exercises.first() }
    val todayKey = remember { vm.todayDateKey() }

    val dietDoneCount = MissionRepository.dietChecklist.indices.count {
        state.completedDietItems.contains("${todayKey}_diet_$it")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Split selector + Native 3D Form Studio
        item {
            SectionCard {
                CardHeader(
                    title = "Outdoor Calisthenics (5:30–7:30 PM)",
                    badgeText = workoutDay.focusTitle,
                    badgeColor = AccentGreen
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MissionRepository.workoutSplit.forEachIndexed { idx, wd ->
                        val active = idx == selectedDayIdx
                        OutlinedButton(
                            onClick = {
                                vm.vibrate(14L)
                                selectedDayIdx = idx
                                selectedExIdx = 0
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) AccentGreen.copy(alpha = 0.16f) else BgSurface,
                                contentColor = if (active) AccentGreen else TextMuted
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(wd.shortName, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Workout3DStudio(
                    exercise = activeEx,
                    onWatchYoutube = { url ->
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        } catch (_: Exception) {
                            Toast.makeText(context, "YouTube/Browser open nahi ho paya", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }

        // Exercise Cards + Set Logger
        item {
            SectionCard {
                val restLabel = if (state.restRunning) "Rest: ${state.restSecondsLeft}s" else "Rest: Ready"
                CardHeader(
                    title = "Aaj Ki Exercises + Set Logger",
                    badgeText = restLabel,
                    badgeColor = if (state.restRunning) AccentAmber else AccentBlue
                )
                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    workoutDay.exercises.forEachIndexed { idx, ex ->
                        val isSelected = idx == selectedExIdx
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BgSurface)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) AccentGreen else BorderColor,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedExIdx = idx }
                                .padding(11.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ex.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${ex.sets} sets × ${ex.reps} • Rest ${ex.restSeconds}s",
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                PillBadge(text = ex.angleTag, accent = AccentAmber)
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (s in 0 until ex.sets) {
                                    val done = state.completedWorkoutSets.contains("${todayKey}_${ex.id}_$s")
                                    Button(
                                        onClick = {
                                            selectedExIdx = idx
                                            vm.toggleWorkoutSet(ex.id, s, ex.restSeconds, selectedDayIdx)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (done) AccentGreen else CardElevated,
                                            contentColor = if (done) Color(0xFF052E16) else TextMuted
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (done) "S${s + 1} ✓" else "S${s + 1}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Ground Mode Audio Timer (Plank / Dead Hang / Rest)
        item { com.ankit.mission90.ui.components.GroundTimerCard(vm) }

        // 4. Pull-Up Unlock Tracker
        item {
            SectionCard {
                CardHeader(
                    title = "Pull-Up Unlock Tracker (Goal: 10 Strict)",
                    badgeText = "${state.pullUpCount} / 10",
                    badgeColor = AccentGreen
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { vm.setPullUpCount(state.pullUpCount - 1) },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("-1", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = state.pullUpCount.toFloat(),
                        onValueChange = { vm.setPullUpCount(it.toInt()) },
                        valueRange = 0f..10f,
                        steps = 9,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = AccentGreen, activeTrackColor = AccentGreen)
                    )
                    Button(
                        onClick = { vm.setPullUpCount(state.pullUpCount + 1) },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color(0xFF052E16)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("+1", fontWeight = FontWeight.Bold)
                    }
                }
                val tip = when {
                    state.pullUpCount == 0 -> "Stage 1: Dead hang 45s + 5s slow Negative Pull-ups."
                    state.pullUpCount < 4 -> "Stage 2: 3–4 clean reps! Har din subah 2 grease-the-groove sets lagao."
                    state.pullUpCount < 8 -> "Stage 3: Solid Back Strength! Chest-to-bar pull-ups try karo."
                    else -> "Beast Mode! 10 Strict Pull-ups unlocked — weighted backpack try kar sakte ho."
                }
                Text(tip, color = TextMuted, fontSize = 12.sp)
            }
        }

        // 5. Weekly Strength & Weight Progress
        item { com.ankit.mission90.ui.components.ProgressCard(vm) }

        // 6. Desi Muscle-Gain Fuel Checklist
        item {
            SectionCard {
                CardHeader(
                    title = "Desi Muscle-Gain Fuel (Daily Checklist)",
                    badgeText = "$dietDoneCount / ${MissionRepository.dietChecklist.size}",
                    badgeColor = AccentAmber
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MissionRepository.dietChecklist.forEachIndexed { idx, itemText ->
                        CheckableRow(
                            title = itemText,
                            checked = state.completedDietItems.contains("${todayKey}_diet_$idx"),
                            onClick = { vm.toggleDietItem(idx) }
                        )
                    }
                }
            }
        }
    }
}
