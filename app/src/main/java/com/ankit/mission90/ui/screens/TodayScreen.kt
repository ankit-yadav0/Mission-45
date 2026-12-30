package com.ankit.mission90.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankit.mission90.data.MissionRepository
import com.ankit.mission90.model.AppUiState
import com.ankit.mission90.ui.components.CardHeader
import com.ankit.mission90.ui.components.CheckableRow
import com.ankit.mission90.ui.components.FlashcardsCard
import com.ankit.mission90.ui.components.NightCheckInCard
import com.ankit.mission90.ui.components.NotesHubCard
import com.ankit.mission90.ui.components.PillBadge
import com.ankit.mission90.ui.components.PlanEditCard
import com.ankit.mission90.ui.components.PyqCard
import com.ankit.mission90.ui.components.SectionCard
import com.ankit.mission90.ui.components.StudyHoursCard
import com.ankit.mission90.ui.theme.AccentAmber
import com.ankit.mission90.ui.theme.AccentBlue
import com.ankit.mission90.ui.theme.AccentGreen
import com.ankit.mission90.ui.theme.AccentPink
import com.ankit.mission90.ui.theme.AccentPurple
import com.ankit.mission90.ui.theme.AccentRed
import com.ankit.mission90.ui.theme.BorderColor
import com.ankit.mission90.ui.theme.CardElevated
import com.ankit.mission90.ui.theme.TextMuted
import com.ankit.mission90.ui.theme.TextPrimary
import com.ankit.mission90.viewmodel.MissionViewModel

@Composable
fun TodayScreen(
    state: AppUiState,
    vm: MissionViewModel
) {
    val plan = MissionRepository.days.getOrElse(state.selectedDay - 1) { MissionRepository.days.first() }
    val doneSubjects = vm.dayTaskDoneCount(plan.dayNumber, state)
    val doneHabits = MissionRepository.habits.count {
        state.completedHabits.contains("d${plan.dayNumber}_${it.id}")
    }
    val phaseText = when (plan.phase) {
        1 -> "Phase 1: Syllabus + PYQs"
        2 -> "Phase 2: 10-Yr PYQs"
        else -> "Phase 3: 3-Hr Board Mocks"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Day Switcher & Progress
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { vm.selectDay(plan.dayNumber - 1) },
                        enabled = plan.dayNumber > 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(CardElevated)
                            .border(1.dp, BorderColor, RoundedCornerShape(10.dp))
                    ) {
                        Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Prev", tint = TextPrimary)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${plan.shortTitle} • ${plan.dateLabel}",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = phaseText,
                            color = AccentBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    IconButton(
                        onClick = { vm.selectDay(plan.dayNumber + 1) },
                        enabled = plan.dayNumber < MissionRepository.days.size,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(CardElevated)
                            .border(1.dp, BorderColor, RoundedCornerShape(10.dp))
                    ) {
                        Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next", tint = TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Aaj ka Progress", color = TextMuted, fontSize = 12.sp)
                    Text("$doneSubjects / 5 Subjects Done", color = AccentGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { doneSubjects / 5f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = AccentGreen,
                    trackColor = Color(0xFF0C1426)
                )
            }
        }

        // 2. Focus Study Timer
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Focus Study Timer", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    PillBadge(
                        text = state.timerStatus,
                        accent = if (state.timerRunning) AccentGreen else AccentBlue
                    )
                }

                val mins = state.timerSecondsLeft / 60
                val secs = state.timerSecondsLeft % 60
                Text(
                    text = "%02d:%02d".format(mins, secs),
                    color = AccentBlue,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(25 to "25m", 60 to "60m", 90 to "90m", 150 to "2.5h", 180 to "3h").forEach { (m, lbl) ->
                        OutlinedButton(
                            onClick = { vm.setStudyPreset(m) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 5.dp, horizontal = 2.dp)
                        ) {
                            Text(lbl, fontSize = 11.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { if (state.timerRunning) vm.openZenClock() else vm.startStudyTimer() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color(0xFF052E16)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(if (state.timerRunning) "Zen View" else "Start", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { vm.pauseStudyTimer() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Pause", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { vm.resetStudyTimer() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentRed),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Reset", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. 5 Study Targets (Maths Non-Calculus & Calculus Split)
        item {
            SectionCard {
                CardHeader(
                    title = "Aaj Ke 5 Study Targets (40/60 Rule)",
                    badgeText = plan.dateLabel,
                    badgeColor = AccentGreen
                )
                Spacer(modifier = Modifier.height(10.dp))

                val subjects = listOf(
                    Triple("nc", "Maths: Non-Calculus (1 hr)", Pair(plan.mathsNonCalc, AccentBlue)),
                    Triple("c", "Maths: Calculus (1.5 hr)", Pair(plan.mathsCalc, AccentPurple)),
                    Triple("phy", "Physics (2.5 hr)", Pair(plan.physics, AccentGreen)),
                    Triple("chem", "Chemistry (2.5 hr)", Pair(plan.chemistry, AccentAmber)),
                    Triple("oth", "Practical / Eng / PE / Yoga (1 hr)", Pair(plan.other, AccentPink))
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    subjects.forEach { (key, tag, data) ->
                        CheckableRow(
                            title = data.first,
                            subtitleTag = tag,
                            tagColor = data.second,
                            checked = state.completedTasks.contains("d${plan.dayNumber}_$key"),
                            onClick = { vm.toggleTask(plan.dayNumber, key) }
                        )
                    }
                }
            }
        }

        // 4. Daily Discipline Habits
        item {
            SectionCard {
                CardHeader(
                    title = "Daily Discipline & Control Habits",
                    badgeText = "$doneHabits / 5",
                    badgeColor = AccentAmber
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MissionRepository.habits.forEach { habit ->
                        CheckableRow(
                            title = habit.label,
                            checked = state.completedHabits.contains("d${plan.dayNumber}_${habit.id}"),
                            onClick = { vm.toggleHabit(plan.dayNumber, habit.id) }
                        )
                    }
                }
            }
        }

        // 5. Extra Study Tools
        item { PyqCard() }
        item { PlanEditCard(state) }
        item { FlashcardsCard() }
        item { StudyHoursCard(state.studyHoursVersion) }
        item { NotesHubCard() }
        item { NightCheckInCard(state, vm) }
    }
}
